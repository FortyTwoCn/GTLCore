package org.gtlcore.gtlcore.mixin.ae2.crafting;

import com.google.common.base.Stopwatch;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/** Standalone regression checks for the AE2 hooks used by Thunderbolt, without loading a world. */
public final class CraftingCalculationMixinTest {

    public static void main(String[] args) throws Exception {
        checkPlannerEntry();
        checkTickWakeup();
        System.out.println("Passed crafting planner entry, repeated wakeup and completion checks.");
    }

    private static void checkPlannerEntry() throws Exception {
        ClassNode type = new ClassNode();
        try (var stream = CraftingCalculationMixin.class.getResourceAsStream("CraftingCalculationMixin.class")) {
            new ClassReader(stream).accept(type, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }

        // A second call in a helper bypasses Thunderbolt's @WrapOperation on run().
        int calls = 0;
        boolean registered = false;
        for (var method : type.methods) {
            for (var instruction : method.instructions) {
                if (!(instruction instanceof MethodInsnNode call)) continue;
                if (method.name.equals("run") && call.owner.equals("appeng/hooks/ticking/TickHandler") &&
                        call.name.equals("registerCraftingSimulation")) {
                    registered = true;
                }
                if (call.owner.equals(type.name) && call.name.equals("computePlan")) {
                    if (!method.name.equals("run") || !registered) {
                        throw new AssertionError("computePlan must run directly after tick registration in run()");
                    }
                    calls++;
                }
            }
        }
        if (calls != 1) throw new AssertionError("Expected a single computePlan call, got " + calls);
    }

    private static void checkTickWakeup() throws Exception {
        var job = new CraftingCalculationMixin() {};
        Object monitor = new Object();
        field("monitor").set(job, monitor);
        field("watch").set(job, Stopwatch.createUnstarted());
        Field running = field("running");

        for (int i = 0; i < 2; i++) {
            var paused = new CountDownLatch(1);
            var worker = new FutureTask<Void>(() -> {
                synchronized (monitor) {
                    running.setBoolean(job, false);
                    paused.countDown();
                    while (!running.getBoolean(job)) monitor.wait();
                }
                return null;
            });
            Thread.startVirtualThread(worker);
            if (!paused.await(5, TimeUnit.SECONDS)) throw new AssertionError("Worker did not start");
            var tick = new FutureTask<>(() -> job.simulateFor(Integer.MAX_VALUE));
            Thread.startVirtualThread(tick);
            if (!tick.get(5, TimeUnit.SECONDS)) throw new AssertionError("Live job was removed");
            worker.get(5, TimeUnit.SECONDS);
        }

        var finish = CraftingCalculationMixin.class.getDeclaredMethod("finish");
        finish.setAccessible(true);
        finish.invoke(job);
        if (job.simulateFor(Integer.MAX_VALUE) || running.getBoolean(job)) {
            throw new AssertionError("Finished job was resumed or retained");
        }
    }

    private static Field field(String name) throws ReflectiveOperationException {
        Field field = CraftingCalculationMixin.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}
