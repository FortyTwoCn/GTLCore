import java.nio.file.Path;
import java.util.*;
import java.util.zip.*;
import java.io.StringWriter;
import java.io.PrintWriter;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.util.TraceClassVisitor;

/** Compare all fields, methods, flags, instructions and annotations except additions of @OnlyIn(CLIENT). */
public final class VerifyClientMethods {
    static String trace(ClassNode c) {
        StringWriter text = new StringWriter();
        c.accept(new TraceClassVisitor(new PrintWriter(text)));
        return text.toString();
    }
    static ClassNode read(byte[] data) {
        var node = new ClassNode();
        new ClassReader(data).accept(node,0);
        return node;
    }
    public static void main(String[] args) throws Exception {
        int marked = 0;
        try (var oldJar = new ZipFile(args[0]); var newJar = new ZipFile(args[1])) {
            for (var entry : Collections.list(newJar.entries())) {
                var name = entry.getName();
                byte[] before = oldJar.getInputStream(oldJar.getEntry(name)).readAllBytes();
                byte[] after = newJar.getInputStream(entry).readAllBytes();
                if (Arrays.equals(before, after)) continue;
                if (!name.endsWith(".class")) throw new IllegalStateException(name);
                var orig = read(before); var curr = read(after);
                for (int i = 0; i < curr.methods.size(); i++) {
                    var method = curr.methods.get(i);
                    int oldCount = orig.methods.get(i).visibleAnnotations == null ? 0 : orig.methods.get(i).visibleAnnotations.size();
                    if (method.visibleAnnotations == null || method.visibleAnnotations.size() == oldCount) continue;
                    var a = method.visibleAnnotations.remove(0);
                    if (!a.desc.equals("Lnet/neoforged/api/distmarker/OnlyIn;")
                            || !a.values.get(0).equals("value")
                            || !Arrays.equals((String[]) a.values.get(1), new String[]{"Lnet/neoforged/api/distmarker/Dist;","CLIENT"})) {
                        throw new IllegalStateException(name + method.name);
                    }
                    marked++;
                    System.out.println(name + " " + method.name);
                }
                if (!trace(orig).equals(trace(curr))) throw new AssertionError("Unexpected edit: "+name);
            }
        }
        if(marked!=Integer.parseInt(args[2]))throw new AssertionError(marked);
        System.out.println("PASS annotations="+marked+" code unchanged");
    }
}
