package com.greatone.forgotten.client;

import com.greatone.forgotten.GreatOneMod;
import com.greatone.forgotten.ModEntities;
import net.minecraft.client.renderer.entity.SheepRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GreatOneMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(BossModel.P1, BossModel::golem);
        e.registerLayerDefinition(BossModel.P2, BossModel::ram);
        e.registerLayerDefinition(BossModel.P3, BossModel::giant);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.COMPANION.get(), SheepRenderer::new);
        e.registerEntityRenderer(ModEntities.BOSS.get(), GreatOneBossRenderer::new);
    }
}
