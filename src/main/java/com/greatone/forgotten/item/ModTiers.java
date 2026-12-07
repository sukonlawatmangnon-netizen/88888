package com.greatone.forgotten.item;

import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

public enum ModTiers implements Tier {
    LEGEND(4, 6000, 12.0f, 0.0f, 40);

    private final int level, uses, enchant;
    private final float speed, bonus;

    ModTiers(int level, int uses, float speed, float bonus, int enchant) {
        this.level = level; this.uses = uses; this.speed = speed; this.bonus = bonus; this.enchant = enchant;
    }

    @Override public int getUses() { return uses; }
    @Override public float getSpeed() { return speed; }
    @Override public float getAttackDamageBonus() { return bonus; }
    @Override public int getLevel() { return level; }
    @Override public int getEnchantmentValue() { return enchant; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
}
