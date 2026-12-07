package com.greatone.forgotten.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.greatone.forgotten.Scheduler;
import com.greatone.forgotten.entity.GreatOneBoss;
import com.greatone.forgotten.entity.GreatOneSheep;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * ดาบในตำนาน 3 เล่ม
 *  - JUDGMENT : พลังแรงโน้มถ่วง (คลิกขวา = Gravity Collapse ดูดทุกอย่างแล้วทุบลง)
 *  - CHOSEN   : ดาบผู้ถูกเลือก (ฟ้าผ่าทุกครั้งที่ตี, คลิกขวา = พุ่งตัดฟ้า)
 *  - FANG     : เขี้ยวผู้พิทักษ์ (รางวัลจบเกมแบบสันติ ดูดเลือด + เยียวยา)
 */
public class LegendarySwordItem extends SwordItem {
    public enum Kind { JUDGMENT, CHOSEN, FANG }

    private static final UUID U_HP = UUID.fromString("7c1d2a10-0001-4a11-9a11-aa0000000001");
    private static final UUID U_AR = UUID.fromString("7c1d2a10-0002-4a11-9a11-aa0000000002");
    private static final UUID U_TO = UUID.fromString("7c1d2a10-0003-4a11-9a11-aa0000000003");
    private static final UUID U_KB = UUID.fromString("7c1d2a10-0004-4a11-9a11-aa0000000004");
    private static final UUID U_SP = UUID.fromString("7c1d2a10-0005-4a11-9a11-aa0000000005");
    private static final UUID U_LK = UUID.fromString("7c1d2a10-0006-4a11-9a11-aa0000000006");

    private final Kind kind;

    public LegendarySwordItem(Kind kind, int damage, float speed, Properties props) {
        super(ModTiers.LEGEND, damage, speed, props);
        this.kind = kind;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(net.minecraft.world.entity.EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
        if (slot != net.minecraft.world.entity.EquipmentSlot.MAINHAND) return base;
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.putAll(base);
        AttributeModifier.Operation add = AttributeModifier.Operation.ADDITION;
        switch (kind) {
            case JUDGMENT -> {
                b.put(Attributes.MAX_HEALTH, new AttributeModifier(U_HP, "judgment hp", 60, add));
                b.put(Attributes.ARMOR, new AttributeModifier(U_AR, "judgment armor", 16, add));
                b.put(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(U_TO, "judgment tough", 8, add));
                b.put(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(U_KB, "judgment kb", 0.6, add));
                b.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(U_SP, "judgment spd", 0.15, AttributeModifier.Operation.MULTIPLY_TOTAL));
                b.put(Attributes.LUCK, new AttributeModifier(U_LK, "judgment luck", 3, add));
            }
            case CHOSEN -> {
                b.put(Attributes.MAX_HEALTH, new AttributeModifier(U_HP, "chosen hp", 40, add));
                b.put(Attributes.ARMOR, new AttributeModifier(U_AR, "chosen armor", 10, add));
                b.put(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(U_TO, "chosen tough", 4, add));
                b.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(U_SP, "chosen spd", 0.25, AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
            case FANG -> {
                b.put(Attributes.MAX_HEALTH, new AttributeModifier(U_HP, "fang hp", 20, add));
                b.put(Attributes.ARMOR, new AttributeModifier(U_AR, "fang armor", 6, add));
            }
        }
        return b.build();
    }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (level.isClientSide || !selected || !(entity instanceof LivingEntity le) || entity.tickCount % 20 != 0) return;
        switch (kind) {
            case JUDGMENT -> Buffs.judgment(le);
            case CHOSEN -> Buffs.chosen(le);
            case FANG -> Buffs.fang(le);
        }
    }

    // ------------------------------------------------------------------ โจมตี
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean r = super.hurtEnemy(stack, target, attacker);
        if (!(target.level() instanceof ServerLevel sl)) return r;
        switch (kind) {
            case JUDGMENT -> {
                target.setDeltaMovement(target.getDeltaMovement().add(0, -1.2, 0));
                target.hurtMarked = true;
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, target.getX(), target.getY() + 1, target.getZ(), 40, 0.6, 0.8, 0.6, 0.2);
                sl.sendParticles(ParticleTypes.DRAGON_BREATH, target.getX(), target.getY() + 0.2, target.getZ(), 25, 1.2, 0.1, 1.2, 0.03);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(4), x -> isEnemy(attacker, x) && x != target)) {
                    e.invulnerableTime = 0;
                    e.hurt(attacker.damageSources().indirectMagic(attacker, attacker), 18);
                }
                sl.playSound(null, target.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 1.0f, 0.6f);
            }
            case CHOSEN -> {
                net.minecraft.world.entity.LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
                if (bolt != null) {
                    bolt.moveTo(target.getX(), target.getY(), target.getZ());
                    bolt.setVisualOnly(true);
                    sl.addFreshEntity(bolt);
                }
                target.invulnerableTime = 0;
                target.hurt(attacker.damageSources().indirectMagic(attacker, attacker), 22);
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1, target.getZ(), 40, 0.5, 1.0, 0.5, 0.4);
                sl.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1, target.getZ(), 25, 0.4, 0.9, 0.4, 0.15);
            }
            case FANG -> {
                attacker.heal(5.0f);
                sl.sendParticles(ParticleTypes.HEART, attacker.getX(), attacker.getY() + 1.6, attacker.getZ(), 4, 0.4, 0.3, 0.4, 0.0);
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getY() + 1, target.getZ(), 15, 0.4, 0.8, 0.4, 0.05);
            }
        }
        return r;
    }

    private static boolean isEnemy(LivingEntity user, LivingEntity e) {
        if (e == user || !e.isAlive() || e instanceof Player || e instanceof GreatOneSheep || e instanceof ArmorStand) return false;
        if (e instanceof OwnableEntity oe && oe.getOwnerUUID() != null) return false;
        return true;
    }

    // ------------------------------------------------------------------ คลิกขวา
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (p.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (level instanceof ServerLevel sl) {
            switch (kind) {
                case JUDGMENT -> gravityCollapse(sl, p);
                case CHOSEN -> chosenDash(sl, p);
                case FANG -> guardianBond(sl, p);
            }
        }
        p.getCooldowns().addCooldown(this, kind == Kind.JUDGMENT ? 160 : 80);
        p.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private void gravityCollapse(ServerLevel sl, Player p) {
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 c = p.position().add(look.scale(7));
        sl.playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 2.0f, 0.5f);
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y + 1, c.z, 200, 4, 2, 4, 0.3);
        sl.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 1, c.z, 60, 3, 2, 3, 0.1);

        List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(18),
                e -> isEnemy(p, e));
        for (LivingEntity e : victims) {
            if (e instanceof GreatOneBoss) continue;
            Vec3 pull = c.subtract(e.position()).scale(0.3);
            e.setDeltaMovement(pull.x, 0.3, pull.z);
            e.hurtMarked = true;
        }
        Scheduler.later(14, () -> {
            sl.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLOSION, SoundSource.PLAYERS, 3.0f, 0.5f);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.5, c.z, 2, 1.5, 0.2, 1.5, 0);
            sl.sendParticles(ParticleTypes.DRAGON_BREATH, c.x, c.y + 0.3, c.z, 150, 4, 0.2, 4, 0.05);
            for (LivingEntity e : victims) {
                if (!e.isAlive()) continue;
                e.invulnerableTime = 0;
                e.hurt(p.damageSources().playerAttack(p), 55);
                e.setDeltaMovement(0, -1.5, 0);
                e.hurtMarked = true;
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4));
            }
        });
    }

    private void chosenDash(ServerLevel sl, Player p) {
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * 2.6, Math.max(0.2, look.y * 2.0), look.z * 2.6);
        p.hurtMarked = true;
        p.fallDistance = 0;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 4, true, false));
        sl.playSound(null, p.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.5f, 1.6f);
        for (int i = 1; i <= 5; i++) {
            final int k = i;
            Scheduler.later(i * 2, () -> {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 30, 0.5, 0.8, 0.5, 0.3);
                sl.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 10, 0.3, 0.6, 0.3, 0.1);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(4.5), x -> isEnemy(p, x))) {
                    if (k % 2 == 1) {
                        e.invulnerableTime = 0;
                        e.hurt(p.damageSources().playerAttack(p), 40);
                    }
                }
            });
        }
    }

    private void guardianBond(ServerLevel sl, Player p) {
        p.heal(20);
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 3));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 2));
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 2));
        sl.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.5f, 1.2f);
        sl.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.5, p.getZ(), 12, 0.7, 0.5, 0.7, 0);
        sl.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 40, 0.8, 1.0, 0.8, 0.05);
    }

    // ------------------------------------------------------------------ tooltip
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        String k = kind.name().toLowerCase();
        for (int i = 1; i <= 5; i++) {
            tips.add(Component.translatable("tooltip.greatone." + k + "." + i)
                    .withStyle(i == 1 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY));
        }
    }
}
