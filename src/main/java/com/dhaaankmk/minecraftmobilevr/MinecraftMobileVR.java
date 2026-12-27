package com.dhaaankmk.minecraftmobilevr;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * Entrada comum. Sem bloco/item/rede: o jar pode existir num servidor dedicado
 * sem mudar o jogo. Tracking e SBS ficam em {@link MinecraftMobileVRClient}.
 */
@Mod(MinecraftMobileVR.MODID)
public class MinecraftMobileVR {
    public static final String MODID = "minecraftmobilevr";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MinecraftMobileVR(IEventBus modBus) {
        modBus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("MinecraftMobileVR: sem conteudo de jogo. Head tracking e SBS so no cliente.");
    }
}
