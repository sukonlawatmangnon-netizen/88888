package com.greatone.forgotten.entity;

import com.greatone.forgotten.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.UUID;

/**
 * "อยากยิ่งใหญ่" – แกะขนเทา เพื่อนคู่ใจ
 * ใช้โมเดล/เท็กซ์เจอร์ของแกะ vanilla (ผ่าน SheepRenderer) ขนสีเทา
 */
public class GreatOneSheep extends Sheep implements OwnableEntity {
    public static final MutableComponent NAME = Component.literal("✦ ").withStyle(ChatFormatting.DARK_PURPLE)
            .append(Component.literal("อยากยิ่งใหญ่").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
            .append(Component.literal(" ✦").withStyle(ChatFormatting.DARK_PURPLE));

    @Nullable private UUID ownerId;
    public int warnCooldown = 0;
    private int petCooldown = 0;

    public GreatOneSheep(EntityType<? extends GreatOneSheep> type, Level level) {
        super(type, level);
        this.setColor(DyeColor.GRAY);
        this.setCustomName(NAME);
        this.setCustomNameVisible(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createCompanionAttributes() {
        return Sheep.createAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    // -------------------------------------------------------------------- owner
    public void setOwnerId(@Nullable UUID id) { this.ownerId = id; }

    @Nullable @Override
    public UUID getOwnerUUID() { return ownerId; }

    @Nullable
    public LivingEntity getOwnerOrNearest() {
        Player owner = ownerId == null ? null : level().getPlayerByUUID(ownerId);
        if (owner != null) return owner;
        return level().getNearestPlayer(this, 64.0);
    }

    // -------------------------------------------------------------------- AI
    @Override
    protected void registerGoals() {
        super.registerGoals(); // ต้องเรียก เพราะ Sheep ใช้ EatBlockGoal ภายใน
        this.goalSelector.getAvailableGoals().removeIf(w -> w.getGoal() instanceof PanicGoal);
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.35, true));
        this.goalSelector.addGoal(2, new FollowOwnerGoal(this, 1.25, 5.0, 26.0));
        this.targetSelector.addGoal(1, new DefendOwnerGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (warnCooldown > 0) warnCooldown--;
        if (petCooldown > 0) petCooldown--;
        if (!level().isClientSide && tickCount % 30 == 0 && level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.4, getZ(), 1, 0.3, 0.2, 0.3, 0.01);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (held.isEmpty() || held.is(Items.WHEAT)) {
            if (!level().isClientSide && level() instanceof ServerLevel sl && petCooldown == 0) {
                petCooldown = 20;
                heal(6.0f);
                sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.4, getZ(), 6, 0.4, 0.3, 0.4, 0.02);
                playSound(SoundEvents.SHEEP_AMBIENT, 1.0f, 1.5f);
                player.displayClientMessage(Component.literal("เมะ~ ...แกะตัวนี้ดูมีความสุข").withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS; // กันย้อมสี/ตัดขน
    }

    @Override
    public boolean readyForShearing() { return false; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) tag.putUUID("GreatOneOwner", ownerId);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("GreatOneOwner")) ownerId = tag.getUUID("GreatOneOwner");
        this.setColor(DyeColor.GRAY);
        this.setCustomName(NAME);
        this.setCustomNameVisible(true);
    }

    public static GreatOneSheep spawn(ServerLevel level, double x, double y, double z, @Nullable UUID owner) {
        GreatOneSheep s = ModEntities.COMPANION.get().create(level);
        if (s == null) return null;
        s.moveTo(x, y, z, level.random.nextFloat() * 360f, 0f);
        s.setOwnerId(owner);
        level.addFreshEntity(s);
        level.sendParticles(ParticleTypes.END_ROD, x, y + 1, z, 30, 0.5, 0.8, 0.5, 0.05);
        return s;
    }

    // -------------------------------------------------------------------- goals
    static class FollowOwnerGoal extends Goal {
        private final GreatOneSheep sheep;
        private final double speed, stop, tele;
        private LivingEntity owner;
        private int recalc;

        FollowOwnerGoal(GreatOneSheep s, double speed, double stop, double tele) {
            this.sheep = s; this.speed = speed; this.stop = stop; this.tele = tele;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override public boolean canUse() {
            owner = sheep.getOwnerOrNearest();
            return owner != null && sheep.distanceToSqr(owner) > stop * stop;
        }

        @Override public boolean canContinueToUse() {
            return owner != null && owner.isAlive() && sheep.distanceToSqr(owner) > (stop * 0.5) * (stop * 0.5);
        }

        @Override public void start() { recalc = 0; }
        @Override public void stop() { sheep.getNavigation().stop(); }

        @Override public void tick() {
            sheep.getLookControl().setLookAt(owner, 10f, sheep.getMaxHeadXRot());
            if (--recalc <= 0) {
                recalc = 8;
                if (sheep.distanceToSqr(owner) > tele * tele) {
                    sheep.moveTo(owner.getX(), owner.getY(), owner.getZ(), sheep.getYRot(), 0f);
                    sheep.getNavigation().stop();
                } else {
                    sheep.getNavigation().moveTo(owner, speed);
                }
            }
        }
    }

    /** โจมตีศัตรูที่ทำร้ายเจ้าของ (ไม่โจมตีผู้เล่น) */
    static class DefendOwnerGoal extends TargetGoal {
        private final GreatOneSheep sheep;
        private LivingEntity attacker;
        private int timestamp;

        DefendOwnerGoal(GreatOneSheep s) {
            super(s, false);
            this.sheep = s;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override public boolean canUse() {
            LivingEntity o = sheep.getOwnerOrNearest();
            if (o == null) return false;
            attacker = o.getLastHurtByMob();
            int t = o.getLastHurtByMobTimestamp();
            return t != timestamp && attacker != null && !(attacker instanceof Player)
                    && !(attacker instanceof GreatOneSheep)
                    && canAttack(attacker, TargetingConditions.DEFAULT);
        }

        @Override public void start() {
            mob.setTarget(attacker);
            LivingEntity o = sheep.getOwnerOrNearest();
            if (o != null) timestamp = o.getLastHurtByMobTimestamp();
            super.start();
        }
    }
}
