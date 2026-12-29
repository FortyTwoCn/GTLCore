package org.gtlcore.gtlcore.mixin.ae2.gui;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

/** Exercise the actual injection handler on a plain JVM, without starting Minecraft. */
public final class StyleManagerRoutingTest {

    public static void main(String[] args) throws ReflectiveOperationException {
        Method route = StyleManagerMixin.class.getDeclaredMethod("loadStyleDocHooks", String.class);
        route.setAccessible(true);
        var expected = Map.of(
                "/screens/craft_confirm.json", "/screens/modify_craft_confirm.json",
                "/screens/crafting_status.json", "/screens/modify_crafting_status.json",
                "/screens/wtlib/wireless_pattern_encoding_terminal.json", "/screens/wtlib/modify_wireless_pattern_encoding_terminal.json",
                "/screens/terminals/pattern_encoding_terminal.json", "/screens/terminals/modify_pattern_encoding_terminal.json");
        for (var entry : expected.entrySet()) {
            check(route, entry.getKey(), entry.getValue());
            check(route, entry.getValue(), entry.getValue());
        }
        for (String path : List.of(
                "/screens/wireless_tianshu_pattern_encoding_terminal.json",
                "/screens/terminals/tianshu_pattern_encoding_terminal.json",
                "/screens/ae2lt_craft_confirm.json",
                "/screens/custom_crafting_status.json",
                "/screens/another_mod/wireless_pattern_encoding_terminal.json",
                "/screens/another_mod/pattern_encoding_terminal.json",
                "/screens/terminals/pattern_encoding_terminal.json.bak",
                "/screens/terminals/crafting_terminal.json")) {
            check(route, path, path);
        }
        System.out.println("Passed 16 AE2 style routing checks.");
    }

    private static void check(Method route, String path, String expected) throws ReflectiveOperationException {
        Object actual = route.invoke(null, path);
        if (!expected.equals(actual)) {
            throw new AssertionError(path + " routed to " + actual + ", expected " + expected);
        }
    }
}
