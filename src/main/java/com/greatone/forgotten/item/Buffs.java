package com.greatone.forgotten.item;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** บัฟแบบไม่โชว์ไอคอนรบกวน ต่ออายุเรื่อยๆ ขณะถือ/สวมใส่ */
public final class Buffs {
    private Buffs() {}

    public static void give(LivingEntity e, MobEffect effect, int amp) {
        e.addEffect(new MobEffectInstance(effect, 260, amp, true, false, true));
    }

    public static void common(LivingEntity e) {
        give(e, MobEffects.NIGHT_VISION, 0);
        give(e, MobEffects.FIRE_RESISTANCE, 0);
        give(e, MobEffects.WATER_BREATHING, 0);
        give(e, MobEffects.DOLPHINS_GRACE, 0);
    }

    public static void judgment(LivingEntity e) {
        common(e);
        give(e, MobEffects.DAMAGE_BOOST, 2);
        give(e, MobEffects.MOVEMENT_SPEED, 1);
        give(e, MobEffects.DIG_SPEED, 2);
        give(e, MobEffects.DAMAGE_RESISTANCE, 1);
        give(e, MobEffects.REGENERATION, 1);
        give(e, MobEffects.JUMP, 1);
        give(e, MobEffects.SLOW_FALLING, 0);
    }

    public static void chosen(LivingEntity e) {
        common(e);
        give(e, MobEffects.DAMAGE_BOOST, 3);
        give(e, MobEffects.MOVEMENT_SPEED, 2);
        give(e, MobEffects.DIG_SPEED, 1);
        give(e, MobEffects.DAMAGE_RESISTANCE, 1);
        give(e, MobEffects.REGENERATION, 0);
    }

    public static void bow(LivingEntity e) {
        common(e);
        give(e, MobEffects.MOVEMENT_SPEED, 1);
        give(e, MobEffects.JUMP, 1);
        give(e, MobEffects.DAMAGE_RESISTANCE, 0);
    }

    public static void fang(LivingEntity e) {
        common(e);
        give(e, MobEffects.DAMAGE_BOOST, 1);
        give(e, MobEffects.REGENERATION, 0);
    }

    public static void heroSet(LivingEntity e) {
        common(e);
        give(e, MobEffects.HEALTH_BOOST, 4);          // +20 HP
        give(e, MobEffects.DAMAGE_RESISTANCE, 1);
        give(e, MobEffects.DAMAGE_BOOST, 1);
        give(e, MobEffects.MOVEMENT_SPEED, 1);
        give(e, MobEffects.REGENERATION, 0);
        give(e, MobEffects.JUMP, 0);
    }

    public static void futureSet(LivingEntity e) {
        common(e);
        give(e, MobEffects.HEALTH_BOOST, 9);          // +40 HP
        give(e, MobEffects.DAMAGE_RESISTANCE, 2);
        give(e, MobEffects.DAMAGE_BOOST, 3);
        give(e, MobEffects.MOVEMENT_SPEED, 2);
        give(e, MobEffects.REGENERATION, 2);
        give(e, MobEffects.JUMP, 2);
        give(e, MobEffects.DIG_SPEED, 2);
        give(e, MobEffects.ABSORPTION, 4);
        give(e, MobEffects.SATURATION, 0);
    }
}
