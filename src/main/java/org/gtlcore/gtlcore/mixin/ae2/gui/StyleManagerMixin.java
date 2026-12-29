package org.gtlcore.gtlcore.mixin.ae2.gui;

import appeng.client.gui.style.StyleManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * @author EasterFG on 2024/9/12
 */
@Mixin(StyleManager.class)
public abstract class StyleManagerMixin {

    @ModifyVariable(method = "loadStyleDoc", at = @At("HEAD"), argsOnly = true, remap = false)
    private static String loadStyleDocHooks(String path) {
        // Add-on screens (e.g. Tianshu) can share a filename suffix but need their own widgets.
        return switch (path) {
            case "/screens/craft_confirm.json" -> "/screens/modify_craft_confirm.json";
            case "/screens/crafting_status.json" -> "/screens/modify_crafting_status.json";
            case "/screens/wtlib/wireless_pattern_encoding_terminal.json" ->
                    "/screens/wtlib/modify_wireless_pattern_encoding_terminal.json";
            case "/screens/terminals/pattern_encoding_terminal.json" ->
                    "/screens/terminals/modify_pattern_encoding_terminal.json";
            default -> path;
        };
    }
}
