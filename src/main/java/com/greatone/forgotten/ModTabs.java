package com.greatone.forgotten;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GreatOneMod.MODID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.greatone"))
            .icon(() -> new ItemStack(ModItems.JUDGMENT.get()))
            .displayItems((params, out) -> {
                out.accept(ModItems.JUDGMENT.get());
                out.accept(ModItems.CHOSEN_SWORD.get());
                out.accept(ModItems.CHOSEN_BOW.get());
                out.accept(ModItems.GUARDIAN_FANG.get());
                out.accept(ModItems.HERO_HELMET.get());
                out.accept(ModItems.HERO_CHESTPLATE.get());
                out.accept(ModItems.HERO_LEGGINGS.get());
                out.accept(ModItems.HERO_BOOTS.get());
                out.accept(ModItems.FUTURE_HELMET.get());
                out.accept(ModItems.FUTURE_CHESTPLATE.get());
                out.accept(ModItems.FUTURE_LEGGINGS.get());
                out.accept(ModItems.FUTURE_BOOTS.get());
                out.accept(ModItems.COMPANION_EGG.get());
                out.accept(ModItems.BOSS_EGG.get());
            })
            .build());
}
