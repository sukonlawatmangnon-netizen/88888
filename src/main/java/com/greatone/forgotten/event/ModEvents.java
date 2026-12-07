package com.greatone.forgotten.event;

import com.greatone.forgotten.GreatOneMod;
import com.greatone.forgotten.ModEntities;
import com.greatone.forgotten.entity.GreatOneBoss;
import com.greatone.forgotten.entity.GreatOneSheep;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** อีเวนต์ฝั่ง mod bus */
@Mod.EventBusSubscriber(modid = GreatOneMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModEvents {
    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent e) {
        e.put(ModEntities.COMPANION.get(), GreatOneSheep.createCompanionAttributes().build());
        e.put(ModEntities.BOSS.get(), GreatOneBoss.createBossAttributes().build());
    }
}
