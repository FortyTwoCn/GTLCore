package org.gtlcore.gtlcore.api.data.chemical.material.info;

import org.gtlcore.gtlcore.client.renderer.item.StereoscopicItemRenderer;

import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconSet;
import com.lowdragmc.lowdraglib.client.renderer.IRenderer;
import net.minecraft.resources.ResourceLocation;




import java.util.function.Supplier;


public class GTLMaterialIconSet extends com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconSet {

    private final Supplier<IRenderer> customRenderer;

    public GTLMaterialIconSet(String name,
                              com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconSet parentIconset,
                              boolean isRootIconset,
                              Supplier<IRenderer> customRenderer) {
        this(ResourceLocation.fromNamespaceAndPath("gtceu", name), parentIconset, isRootIconset, customRenderer);
    }

    public GTLMaterialIconSet(ResourceLocation id,
                              MaterialIconSet parentIconset,
                              boolean isRootIconset,
                              Supplier<IRenderer> customRenderer) {
        super(id, dev.fortytwo.gtl547.PortAPI.asIcon(parentIconset), isRootIconset);
        this.customRenderer = customRenderer;
    }

    public static final GTLMaterialIconSet CUSTOM_TRANSCENDENT_MENTAL = new GTLMaterialIconSet(
            "transcendent_mental",
            MaterialIconSet.METALLIC.value(),
            false,
            () -> StereoscopicItemRenderer.INSTANCE);

    public static final MaterialIconSet LIMPID = new MaterialIconSet(
            ResourceLocation.fromNamespaceAndPath("gtceu", "limpid"), DULL);
public Supplier<IRenderer> getCustomRenderer(){return customRenderer;}
 public static void registerIcons() {
  for(MaterialIconSet s: new MaterialIconSet[]{CUSTOM_TRANSCENDENT_MENTAL,LIMPID})
   net.minecraft.core.Registry.register(com.gregtechceu.gtceu.api.registry.GTRegistries.MATERIAL_ICON_SETS,s.id,s);
 }
}
