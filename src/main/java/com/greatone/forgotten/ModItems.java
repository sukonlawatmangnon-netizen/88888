package com.greatone.forgotten;

import com.greatone.forgotten.item.*;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, GreatOneMod.MODID);

    private static Item.Properties epic() {
        return new Item.Properties().fireResistant().rarity(Rarity.EPIC);
    }

    // ---- อาวุธจากบอส
    public static final RegistryObject<Item> JUDGMENT = ITEMS.register("judgment",
            () -> new LegendarySwordItem(LegendarySwordItem.Kind.JUDGMENT, 54, -2.2f, epic().stacksTo(1)));
    public static final RegistryObject<Item> CHOSEN_SWORD = ITEMS.register("chosen_sword",
            () -> new LegendarySwordItem(LegendarySwordItem.Kind.CHOSEN, 89, -1.8f, epic().stacksTo(1)));
    public static final RegistryObject<Item> CHOSEN_BOW = ITEMS.register("chosen_bow",
            () -> new ChosenBowItem(epic().stacksTo(1).durability(3000)));

    // ---- รางวัลจบเกมแบบสันติ
    public static final RegistryObject<Item> GUARDIAN_FANG = ITEMS.register("guardian_fang",
            () -> new LegendarySwordItem(LegendarySwordItem.Kind.FANG, 39, -2.0f, epic().stacksTo(1)));

    // ---- เกราะของวีรบุรุษ (ดรอปจากบอส)
    public static final RegistryObject<Item> HERO_HELMET = armor("hero_helmet", ModArmorMaterials.HERO, ArmorItem.Type.HELMET, "hero");
    public static final RegistryObject<Item> HERO_CHESTPLATE = armor("hero_chestplate", ModArmorMaterials.HERO, ArmorItem.Type.CHESTPLATE, "hero");
    public static final RegistryObject<Item> HERO_LEGGINGS = armor("hero_leggings", ModArmorMaterials.HERO, ArmorItem.Type.LEGGINGS, "hero");
    public static final RegistryObject<Item> HERO_BOOTS = armor("hero_boots", ModArmorMaterials.HERO, ArmorItem.Type.BOOTS, "hero");

    // ---- เกราะจากอนาคต (บินได้)
    public static final RegistryObject<Item> FUTURE_HELMET = armor("future_helmet", ModArmorMaterials.FUTURE, ArmorItem.Type.HELMET, "future");
    public static final RegistryObject<Item> FUTURE_CHESTPLATE = armor("future_chestplate", ModArmorMaterials.FUTURE, ArmorItem.Type.CHESTPLATE, "future");
    public static final RegistryObject<Item> FUTURE_LEGGINGS = armor("future_leggings", ModArmorMaterials.FUTURE, ArmorItem.Type.LEGGINGS, "future");
    public static final RegistryObject<Item> FUTURE_BOOTS = armor("future_boots", ModArmorMaterials.FUTURE, ArmorItem.Type.BOOTS, "future");

    // ---- ไข่เสก (สำหรับเทส)
    public static final RegistryObject<Item> COMPANION_EGG = ITEMS.register("great_one_sheep_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.COMPANION, 0x8d8d8d, 0xd4af37, new Item.Properties()));
    public static final RegistryObject<Item> BOSS_EGG = ITEMS.register("forgotten_one_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.BOSS, 0x2b2b2b, 0xa020f0, new Item.Properties()));

    private static RegistryObject<Item> armor(String name, ModArmorMaterials mat, ArmorItem.Type type, String key) {
        return ITEMS.register(name, () -> new LegendArmorItem(mat, type, epic(), key));
    }
}
