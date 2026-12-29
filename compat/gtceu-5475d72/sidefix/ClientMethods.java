import java.nio.file.*;
import java.util.*;
import org.objectweb.asm.*;
import static org.objectweb.asm.Opcodes.*;

/** Adds the standard NeoForge client-side marker only to verified rendering methods.
 * Does not replace method bodies or change the Rhino bindings. */
public final class ClientMethods {
    private static final String ONLY_IN = "Lnet/neoforged/api/distmarker/OnlyIn;";
    private static final String DIST = "Lnet/neoforged/api/distmarker/Dist;";
    private static final String DRAW = "drawOverlay(Lnet/minecraft/client/gui/GuiGraphics;IIF)V";
    private static final Map<String, Set<String>> TARGETS = Map.of(
        "DraggableScrollableWidgetGroup", Set.of("drawOverlay"),
        "SceneWidget", Set.of("lambda$createScene$4", "lambda$setBeforeWorldRender$0"),
        "FluidBuilder", Set.of("lambda$build$8", "lambda$build$5"),
        "GTMaterialBlocks", Set.of("lambda$registerOreBlock$12", "lambda$registerMaterialBlock$5"),
        "GTMaterialItems", Set.of("lambda$generateArmor$14", "lambda$generateTool$8", "lambda$generateMaterialItem$4"),
        "GTMachineUtils", Set.of("lambda$registerDrum$43", "lambda$registerCrate$38", "lambda$registerTransformerMachines$12"),
        "GTItems", Set.of("lambda$modelPredicate$193", "lambda$static$111", "lambda$static$110")
    );

    private static void annotate(Path file) throws Exception {
        ClassReader reader = new ClassReader(Files.readAllBytes(file));
        String owner = reader.getClassName();
        String simple = owner.substring(owner.lastIndexOf('/') + 1);
        Set<String> names = TARGETS.get(simple);
        if (names == null) throw new IllegalArgumentException(owner);
        Set<String> modified = new HashSet<>();
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int flags, String name, String desc, String signature, String[] exceptions) {
                MethodVisitor mv = super.visitMethod(flags, name, desc, signature, exceptions);
                if (!names.contains(name)) return mv;
                boolean lambda = (flags & (ACC_SYNTHETIC | ACC_PRIVATE)) == (ACC_SYNTHETIC | ACC_PRIVATE)
                        && name.startsWith("lambda$") && (desc.contains("Lnet/minecraft/client/") ||
                        desc.contains("Lcom/lowdragmc/lowdraglib/client/scene/WorldSceneRenderer;"));
                if ((!lambda && !(name + desc).equals(DRAW)) || !modified.add(name))
                    throw new IllegalStateException("Unexpected signature " + owner + "." + name + desc);
                AnnotationVisitor marker = mv.visitAnnotation(ONLY_IN, true);
                marker.visitEnum("value", DIST, "CLIENT");
                marker.visitEnd();
                // Force re-emission instead of copying the raw method_info.
                return new MethodVisitor(ASM9, mv) {
                    @Override
                    public AnnotationVisitor visitAnnotation(String annotation, boolean visible) {
                        if (ONLY_IN.equals(annotation)) throw new IllegalStateException("Already marked " + owner + "." + name);
                        return super.visitAnnotation(annotation, visible);
                    }
                };
            }
        }, 0);
        if (!names.equals(modified)) throw new IllegalStateException(owner + " only matched " + modified);
        Files.write(file, writer.toByteArray());
        System.out.println(simple + " " + modified.size() + " client-only methods");
    }

    public static void main(String[] paths) throws Exception {
        for (String file : paths) annotate(Path.of(file));
    }
}
