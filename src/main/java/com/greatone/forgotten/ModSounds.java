package com.greatone.forgotten;

import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * เพลงบอส: ค่าเริ่มต้นชี้ไปที่เพลงของ vanilla (ดู sounds.json)
 * ถ้าอยากใช้เพลงของตัวเอง: วางไฟล์ .ogg ที่ assets/greatone/sounds/boss_theme.ogg
 * แล้วแก้ sounds.json เป็น {"name":"greatone:boss_theme","stream":true}
 */
public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, GreatOneMod.MODID);

    public static final RegistryObject<SoundEvent> BOSS_THEME = reg("boss_theme");
    public static final RegistryObject<SoundEvent> BOSS_FINAL = reg("boss_final");

    private static RegistryObject<SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(GreatOneMod.id(name)));
    }
}
