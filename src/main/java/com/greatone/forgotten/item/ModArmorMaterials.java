package com.greatone.forgotten.item;

import com.greatone.forgotten.GreatOneMod;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

public enum ModArmorMaterials implements ArmorMaterial {
    /** เกราะของวีรบุรุษ (ดรอปจากบอส) */
    HERO("hero", 70, new int[]{5, 9, 7, 5}, 30, SoundEvents.ARMOR_EQUIP_NETHERITE, 6.0f, 0.15f),
    /** เกราะจากอนาคต (รางวัลจบเกมแบบสันติ) */
    FUTURE("future", 100, new int[]{6, 12, 9, 6}, 40, SoundEvents.ARMOR_EQUIP_NETHERITE, 8.0f, 0.25f);

    private static final int[] BASE_DURABILITY = {11, 16, 15, 13}; // HELMET, CHESTPLATE, LEGGINGS, BOOTS

    private final String name;
    private final int durabilityMul;
    private final int[] defense;
    private final int enchant;
    private final SoundEvent sound;
    private final float toughness, knockback;

    ModArmorMaterials(String name, int durabilityMul, int[] defense, int enchant, SoundEvent sound,
                      float toughness, float knockback) {
        this.name = name; this.durabilityMul = durabilityMul; this.defense = defense;
        this.enchant = enchant; this.sound = sound; this.toughness = toughness; this.knockback = knockback;
    }

    @Override public int getDurabilityForType(ArmorItem.Type type) { return BASE_DURABILITY[type.ordinal()] * durabilityMul; }
    @Override public int getDefenseForType(ArmorItem.Type type) { return defense[type.ordinal()]; }
    @Override public int getEnchantmentValue() { return enchant; }
    @Override public SoundEvent getEquipSound() { return sound; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
    @Override public String getName() { return GreatOneMod.MODID + ":" + name; }
    @Override public float getToughness() { return toughness; }
    @Override public float getKnockbackResistance() { return knockback; }
}
