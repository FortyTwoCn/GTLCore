package org.gtlcore.gtlcore.api.data.tag;

import org.gtlcore.gtlcore.api.data.chemical.material.info.GTLMaterialFlags;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconType;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;

@SuppressWarnings("unused")
public class GTLTagPrefix {

    public static void init() {}

    public static TagPrefix nanoswarm, milled;
    private static final com.gregtechceu.gtceu.api.registry.registrate.entry.TagPrefixEntry N = com.gregtechceu.gtceu.common.registry.GTRegistration.REGISTRATE.tagPrefix("nanoswarm")
            .idPattern("%s_nanoswarm")
            .defaultTagPath("nanoswarms/%s")
            .unformattedTagPath("nanoswarms")
            .lang(" %s nanoswarm")
            .materialAmount(GTValues.M)
            .materialIconType(new MaterialIconType("nanoswarm"))
            .unificationEnabled(true)
            .generateItem(true)
            .generationCondition(mat -> mat.hasFlag(GTLMaterialFlags.GENERATE_NANOSWARM)).register();

    private static final com.gregtechceu.gtceu.api.registry.registrate.entry.TagPrefixEntry M = com.gregtechceu.gtceu.common.registry.GTRegistration.REGISTRATE.tagPrefix("milled")
            .idPattern("milled_%s")
            .defaultTagPath("milled/%s")
            .unformattedTagPath("milled")
            .lang("Milled %s")
            .materialAmount(GTValues.M)
            .materialIconType(new MaterialIconType("milled"))
            .unificationEnabled(true)
            .generateItem(true)
            .generationCondition(mat -> mat.hasFlag(GTLMaterialFlags.GENERATE_MILLED)).register();
 public static void bind(){nanoswarm=N.value();milled=M.value();}
}