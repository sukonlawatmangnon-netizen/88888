package com.greatone.forgotten;

import com.greatone.forgotten.entity.GreatOneBoss;
import com.greatone.forgotten.entity.GreatOneSheep;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, GreatOneMod.MODID);

    public static final RegistryObject<EntityType<GreatOneSheep>> COMPANION = ENTITIES.register("great_one_sheep",
            () -> EntityType.Builder.of(GreatOneSheep::new, MobCategory.CREATURE)
                    .sized(0.9f, 1.3f)
                    .clientTrackingRange(10)
                    .build("great_one_sheep"));

    public static final RegistryObject<EntityType<GreatOneBoss>> BOSS = ENTITIES.register("forgotten_one",
            () -> EntityType.Builder.of(GreatOneBoss::new, MobCategory.MONSTER)
                    .sized(1.7f, 3.0f)
                    .fireImmune()
                    .clientTrackingRange(32)
                    .updateInterval(2)
                    .build("forgotten_one"));
}
