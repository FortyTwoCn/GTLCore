import net.minecraft.client.gui.components.AbstractWidget;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipFile;

/** Inspect the packaged classes, including client code, without loading Minecraft. */
public final class CraftingCPUActionsTest {

    private static final String MENU = "appeng/menu/me/crafting/";
    private static final String GT = "org/gtlcore/gtlcore/mixin/ae2/";
    private static final String TOGGLE = "gtlcore_toggleJobSuspended";

    private static ClassNode read(ZipFile jar, String name) throws IOException {
        var node = new ClassNode();
        try (var input = jar.getInputStream(jar.getEntry(name + ".class"))) {
            new ClassReader(input).accept(node, ClassReader.SKIP_DEBUG);
        }
        return node;
    }

    private static void check(boolean success, String message) {
        if (!success) throw new AssertionError(message);
    }

    private static List<String> actions(ClassNode type, String operation) {
        var result = new ArrayList<String>();
        for (var method : type.methods) {
            String key = null;
            for (var insn : method.instructions) {
                if (insn instanceof LdcInsnNode ldc && ldc.cst instanceof String value) key = value;
                if (insn instanceof MethodInsnNode call && call.name.equals(operation)) {
                    check(key != null, "No action key for " + type.name + "." + method.name);
                    result.add(key);
                    key = null;
                }
            }
        }
        return result;
    }

    private static boolean usesFlag(ClassNode type, String methodName, int opcode) {
        for (var method : type.methods) {
            if (!method.name.equals(methodName)) continue;
            for (var insn : method.instructions) {
                if (insn instanceof FieldInsnNode f && f.getOpcode() == opcode && f.owner.equals(type.name)
                        && f.name.equals("suspended") && f.desc.equals("Z")) return true;
            }
        }
        return false;
    }

    private static Set<String> clientCalls(ClassNode screen) {
        var calls = new HashSet<String>();
        for (var method : screen.methods) {
            for (var insn : method.instructions) {
                if (insn instanceof MethodInsnNode call) {
                    calls.add(call.owner + "." + call.name + call.desc);
                }
            }
        }
        return calls;
    }

    private static void testButtons() throws ReflectiveOperationException {
        var screen = Class.forName((GT + "gui/CraftingCPUScreenMixin").replace('/', '.'));
        var sync = screen.getDeclaredMethod("gtlcore$syncSuspendButtons",
                AbstractWidget.class, AbstractWidget.class, boolean.class);
        sync.setAccessible(true);
        var custom = new AbstractWidget();
        var nativeButton = new AbstractWidget();
        for (boolean available : new boolean[] { true, false, true }) {
            sync.invoke(null, custom, nativeButton, available);
            check(custom.visible == available && custom.active == available, "GTLCore button state");
            check(nativeButton.visible != custom.visible, "Exactly one visible pause button");
        }
        nativeButton.active = false;
        sync.invoke(null, custom, nativeButton, false);
        check(!nativeButton.active && nativeButton.visible, "Respect AE2 disabled state");
        sync.invoke(null, custom, null, true);
        check(custom.visible && custom.active, "Menus without the AE2 button");
    }

    public static void main(String[] args) throws Exception {
        try (var ae = new ZipFile(args[0]); var gt = new ZipFile(args[1])) {
            var cpu = read(ae, MENU + "CraftingCPUMenu");
            var status = read(ae, MENU + "CraftingStatusMenu");
            var mixin = read(gt, GT + "gui/CraftingCPUMenuMixin");
            var keys = new HashSet<String>();
            for (var type : List.of(cpu, status, mixin)) {
                for (String id : actions(type, "registerClientAction")) {
                    check(keys.add(id), "Duplicate client action registered: " + id);
                }
            }
            check(keys.containsAll(Set.of("cancelCrafting", "toggleScheduling", "selectCpu")), "AE2 actions");
            var expected = Set.of(TOGGLE, "suspendAllCrafting", "cancelAllCrafting");
            check(expected.equals(Set.copyOf(actions(mixin, "registerClientAction"))), "GTLCore registrations");
            check(expected.equals(Set.copyOf(actions(mixin, "sendClientAction"))), "GTLCore sends");
            check(actions(cpu, "sendClientAction").contains("toggleScheduling"), "Native pause action");

            var job = read(ae, "appeng/crafting/execution/ExecutingCraftingJob");
            var compat = read(gt, GT + "crafting/ExecutingCraftingJobMixin");
            check(usesFlag(job, "writeToNBT", Opcodes.GETFIELD), "Persisted pause flag");
            check(usesFlag(compat, "gtlcore$isJobSuspended", Opcodes.GETFIELD), "Pause read");
            check(usesFlag(compat, "gtlcore$setJobSuspended", Opcodes.PUTFIELD), "Pause write");

            var screen = read(ae, "appeng/client/gui/me/crafting/CraftingCPUScreen");
            var widget = read(gt, GT + "gui/CraftingCPUScreenMixin");
            check(actions(screen, "addButton").contains("suspend"), "Native pause button");
            check(actions(widget, "get").contains("suspend"), "GTLCore finds native button");
            try (var base = new ZipFile(args[2])) {
                var oldCalls = clientCalls(read(base, GT + "gui/CraftingCPUScreenMixin"));
                var added = clientCalls(widget);
                added.removeAll(oldCalls);
                check(added.size() == 1 && added.iterator().next().startsWith(widget.name + ".gtlcore$syncSuspendButtons("),
                        "Unexpected new client calls: " + added);
            }
            testButtons();
            System.out.println("PASS CPU / status actions, shared pause flag, client calls and button switching");
        }
    }
}
