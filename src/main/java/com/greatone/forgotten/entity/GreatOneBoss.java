package com.greatone.forgotten.entity;

import com.greatone.forgotten.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import org.joml.Vector3f;

import java.util.*;

/**
 * ผู้ยิ่งใหญ่ที่ถูกลืม (The Forgotten Great One)
 *
 * เอนทิตีเดียว 3 เฟส (ค่า PHASE ซิงก์ไปไคลเอนต์ เพื่อสลับโมเดล/ขนาด)
 *  เฟส 1  "ผู้พิทักษ์แห่งป่า"        – แกะร่างโกเล็ม  600 HP  : พุ่งชน + ทุบหนัก
 *  เฟส 2  "ผู้พิทักษ์โบราณ"          – แกะในตำนาน 4 ขา 2400 HP : ฝูงวิญญาณ, Dominion, Void Dominion
 *  เฟส 3  "ผู้ยิ่งใหญ่ที่ถูกลืม"     – ยักษ์เท่าครึ่งภูเขา 7000 HP : กระทืบ 3 ครั้ง, ทุกตัวเป็นศัตรู, เจาะเกราะ 60%, Nova
 *
 * หมายเหตุ: MAX_HEALTH ของ vanilla จำกัดที่ 1024 จึงใช้ "พูลเลือด" จริงของแต่ละเฟส (POOL)
 * แล้วสเกลดาเมจลงเป็นหลอด 1000 หน่วย
 */
public class GreatOneBoss extends Monster {
    public static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(GreatOneBoss.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> ANIM = SynchedEntityData.defineId(GreatOneBoss.class, EntityDataSerializers.INT);

    public static final int A_IDLE = 0, A_WINDUP = 1, A_DASH = 2, A_STOMP = 3, A_ROAR = 4, A_CHARGE = 5, A_SWING = 6;

    // ---- ค่าบาลานซ์ (ปรับได้ตามใจ) -------------------------------------------------
    private static final float[] POOL = {0, 600f, 2400f, 7000f};     // เลือดจริงของแต่ละเฟส
    private static final float[] CAP = {0, 150f, 110f, 80f};         // ดาเมจสูงสุดต่อการโจมตี 1 ครั้ง (กันปืนโกง)
    private static final double[] SPEED = {0, 0.21, 0.30, 0.27};
    private static final float[][] SIZE = {{0, 0}, {1.7f, 3.0f}, {6.0f, 5.5f}, {12.0f, 28.0f}};
    private static final int NOVA_COUNT = 3;
    private static final double[] NOVA_AT = {0.66, 0.33, 0.12};

    private static final int NONE = 0, SLAM = 1, CHARGE = 2, SUMMON = 3, DOMINION = 4, VOID = 5,
            CLAW = 6, STOMP = 7, REND = 8, GRAVITY = 9, NOVA = 10;

    private static final DustColorTransitionOptions[] AURA = {
            new DustColorTransitionOptions(new Vector3f(1.0f, 0.75f, 0.2f), new Vector3f(1.0f, 0.3f, 0.0f), 1.6f),
            new DustColorTransitionOptions(new Vector3f(0.65f, 0.2f, 1.0f), new Vector3f(0.1f, 0.9f, 1.0f), 2.2f),
            new DustColorTransitionOptions(new Vector3f(1.0f, 0.15f, 0.1f), new Vector3f(1.0f, 0.95f, 0.7f), 3.5f)
    };
    private static final DustColorTransitionOptions DUST_RED = new DustColorTransitionOptions(new Vector3f(1f, 0.1f, 0.1f), new Vector3f(1f, 0.6f, 0.2f), 1.4f);
    private static final DustColorTransitionOptions DUST_VOID = new DustColorTransitionOptions(new Vector3f(0.6f, 0.1f, 1f), new Vector3f(0.05f, 0.0f, 0.2f), 2.0f);

    private static class Ring {
        Vec3 c; double r, speed, max, height; float dmg; boolean pierce, falloff; int delay;
        final Set<UUID> hit = new HashSet<>();
    }

    private final ServerBossEvent bossEvent = new ServerBossEvent(Component.translatable("boss.greatone.phase1"),
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_20);

    private final List<Ring> rings = new ArrayList<>();
    private final Map<UUID, Integer> attackers = new HashMap<>();
    private final Set<UUID> hit = new HashSet<>();

    private int transformTicks = 0, transformTo = 1;
    private int current = NONE, atkTick = 0, cooldown = 60;
    private Vec3 dashDir = Vec3.ZERO;
    private int dominionTicks = 0, summonCd = 200, voidCd = 300;
    private Vec3 arenaCenter = Vec3.ZERO;
    private int arenaTicks = 0;
    private double arenaR = 28;
    private int novaDone = 0;
    private boolean hateActive = false;
    private int lastHurtTick = 0, musicTimer = 0, stepTimer = 0;

    public GreatOneBoss(EntityType<? extends GreatOneBoss> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.setPersistenceRequired();
        applyPhaseStats(1);
    }

    public static AttributeSupplier.Builder createBossAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0)
                .add(Attributes.MOVEMENT_SPEED, 0.21)
                .add(Attributes.ATTACK_DAMAGE, 30.0)
                .add(Attributes.FOLLOW_RANGE, 96.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 0.0);
    }

    // ============================================================ spawn helpers
    /** เรียกตอนฆ่าแกะครบ 10 ครั้ง: เกิดพร้อมฉากกลายร่าง */
    public static GreatOneBoss spawnWithIntro(ServerLevel level, double x, double y, double z) {
        GreatOneBoss b = ModEntities.BOSS.get().create(level);
        if (b == null) return null;
        b.moveTo(x, y, z, level.random.nextFloat() * 360f, 0f);
        b.transformTicks = 110;
        b.transformTo = 1;
        b.entityData.set(ANIM, A_ROAR);
        level.addFreshEntity(b);
        return b;
    }

    /** สำหรับคำสั่งเทส: เกิดที่เฟสที่กำหนดทันที */
    public static GreatOneBoss spawnAtPhase(ServerLevel level, double x, double y, double z, int phase) {
        GreatOneBoss b = ModEntities.BOSS.get().create(level);
        if (b == null) return null;
        b.moveTo(x, y, z, 0f, 0f);
        b.applyPhase(phase);
        b.setHealth(b.getMaxHealth());
        b.hateActive = phase == 3;
        level.addFreshEntity(b);
        return b;
    }

    // ============================================================ data
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(PHASE, 1);
        this.entityData.define(ANIM, 0);
    }

    public int phase() { return Mth.clamp(this.entityData.get(PHASE), 1, 3); }
    public int getAnim() { return this.entityData.get(ANIM); }
    private void setAnim(int a) { this.entityData.set(ANIM, a); }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PHASE.equals(key)) this.refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        int p = phase();
        return EntityDimensions.scalable(SIZE[p][0], SIZE[p][1]);
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dims) { return dims.height * 0.82f; }

    private void applyPhaseStats(int p) {
        var spd = getAttribute(Attributes.MOVEMENT_SPEED);
        if (spd != null) spd.setBaseValue(SPEED[p]);
        var atk = getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null) atk.setBaseValue(p == 1 ? 40 : p == 2 ? 55 : 30);
        bossEvent.setColor(p == 1 ? BossEvent.BossBarColor.WHITE : p == 2 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED);
        bossEvent.setName(Component.translatable("boss.greatone.phase" + p));
    }

    private void applyPhase(int p) {
        this.entityData.set(PHASE, p);
        applyPhaseStats(p);
        refreshDimensions();
        stopMusic();
        musicTimer = 0;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BossPhase", phase());
        tag.putInt("NovaDone", novaDone);
        tag.putBoolean("Hate", hateActive);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int p = Math.max(1, tag.getInt("BossPhase"));
        applyPhase(p);
        novaDone = tag.getInt("NovaDone");
        hateActive = tag.getBoolean("Hate");
    }

    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); bossEvent.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); bossEvent.removePlayer(p); }
    @Override public void remove(RemovalReason reason) { super.remove(reason); bossEvent.removeAllPlayers(); }

    // ============================================================ misc overrides
    @Override protected void registerGoals() { /* ใช้ AI แบบเขียนเองใน customServerAiStep */ }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeLeashed(Player p) { return false; }
    @Override public void checkDespawn() { /* ไม่หายไปไหน */ }
    @Override public boolean canBeAffected(MobEffectInstance e) {
        return e.getEffect() != MobEffects.WITHER && e.getEffect() != MobEffects.POISON;
    }
    @Override public boolean isInvulnerableTo(DamageSource s) {
        return super.isInvulnerableTo(s) || s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.FALL)
                || s.is(DamageTypes.DROWN) || s.is(DamageTypes.CRAMMING) || s.is(DamageTypes.FLY_INTO_WALL)
                || s.is(DamageTypes.FALLING_BLOCK);
    }
    @Override protected SoundEvent getHurtSound(DamageSource s) {
        return phase() == 1 ? SoundEvents.IRON_GOLEM_HURT : phase() == 2 ? SoundEvents.RAVAGER_HURT : SoundEvents.WARDEN_HURT;
    }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_DEATH; }
    @Override protected SoundEvent getAmbientSound() { return null; }
    @Override protected void playStepSound(BlockPos pos, BlockState state) { }
    @Override protected float getSoundVolume() { return 3.0f + phase() * 2f; }
    @Override protected void dropAllDeathLoot(DamageSource s) { /* ดรอปเองตอนจบฉาก */ }

    // ============================================================ damage
    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (level().isClientSide) return false;
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(src, amount);
        if (transformTicks > 0 || isDeadOrDying()) return false;
        Entity att = src.getEntity();
        if (att instanceof GreatOneBoss || (att != null && isMinion(att))) return false;
        if (att instanceof LivingEntity le && att != this) {
            attackers.put(le.getUUID(), tickCount);
            if (getTarget() != le && random.nextInt(4) == 0 && isTargetable(le)) setTarget(le);
        }
        lastHurtTick = tickCount;
        float capped = Math.min(amount, CAP[phase()]);
        float scaled = capped * 1000f / POOL[phase()];
        if (current == NOVA) scaled *= 0.5f;
        if (phase() < 3 && getHealth() - scaled <= 0.5f) {
            startTransform();
            return false;
        }
        return super.hurt(src, scaled);
    }

    @Override
    public void die(DamageSource src) {
        if (phase() < 3 && !src.is(DamageTypes.GENERIC_KILL)) {
            setHealth(1.0f);
            if (transformTicks <= 0 && !level().isClientSide) startTransform();
            return;
        }
        super.die(src);
        if (level() instanceof ServerLevel) stopMusic();
    }

    // ============================================================ main brain
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel sl = (ServerLevel) level();
        bossEvent.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0f, 1f));

        tickCommon(sl);
        if (transformTicks > 0) { tickTransform(sl); return; }

        retarget(sl);
        LivingEntity t = getTarget();
        if (t != null && !t.isAlive()) t = null;

        if (current == NONE) {
            if (getAnim() != A_IDLE) setAnim(A_IDLE);
            if (cooldown > 0) cooldown--;
            if (t != null) {
                if (cooldown <= 0) pickAttack(sl, t);
                else chase(t, dominionTicks > 0 ? 1.35 : 1.0);
            }
            // ท่าไม้ตายเมื่อเลือดลดตามเกณฑ์
            if (phase() == 3 && novaDone < NOVA_COUNT && getHealth() / getMaxHealth() < NOVA_AT[novaDone]) {
                novaDone++;
                begin(NOVA);
            }
        } else {
            tickAttack(sl, t);
            atkTick++;
        }
    }

    private void begin(int id) { current = id; atkTick = 0; hit.clear(); }

    private void endAttack(int cd) {
        current = NONE; atkTick = 0; setAnim(A_IDLE);
        cooldown = (int) (cd * (dominionTicks > 0 ? 0.4 : 1.0));
    }

    private void pickAttack(ServerLevel sl, LivingEntity t) {
        double d = hdist(t) - getBbWidth() / 2.0;
        int ph = phase();
        RandomSource r = random;
        if (ph == 1) {
            if (d > 7 && r.nextInt(3) > 0) begin(CHARGE);
            else if (d <= 5) begin(SLAM);
            else cooldown = 6;
        } else if (ph == 2) {
            if (arenaTicks <= 0 && voidCd <= 0 && getHealth() < getMaxHealth() * 0.9f) begin(VOID);
            else if (dominionTicks <= 0 && r.nextInt(5) == 0) begin(DOMINION);
            else if (summonCd <= 0 && r.nextInt(3) == 0) begin(SUMMON);
            else if (d > 9) begin(CHARGE);
            else if (d <= 8) begin(SLAM);
            else cooldown = 6;
        } else {
            int roll = r.nextInt(100);
            if (arenaTicks <= 0 && voidCd <= 0 && roll < 10) begin(VOID);
            else if (roll < 22 && summonCd <= 0) begin(SUMMON);
            else if (roll < 36) begin(STOMP);
            else if (roll < 50) begin(GRAVITY);
            else if (roll < 70 && d < 22) begin(REND);
            else if (d < 18) begin(CLAW);
            else cooldown = 4;
        }
    }

    private void tickAttack(ServerLevel sl, LivingEntity t) {
        switch (current) {
            case SLAM -> tickSlam(sl, t);
            case CHARGE -> tickCharge(sl, t);
            case SUMMON -> tickSummon(sl, t);
            case DOMINION -> tickDominion(sl, t);
            case VOID -> tickVoid(sl, t);
            case CLAW -> tickClaw(sl, t);
            case STOMP -> tickStomp(sl);
            case REND -> tickRend(sl, t);
            case GRAVITY -> tickGravity(sl);
            case NOVA -> tickNova(sl);
            default -> endAttack(10);
        }
    }

    // ============================================================ attacks
    private void tickSlam(ServerLevel sl, LivingEntity t) {
        int wind = phase() == 1 ? 24 : 14;
        stopMoving();
        if (t != null) face(t);
        if (atkTick == 0) { setAnim(A_WINDUP); playSound(SoundEvents.IRON_GOLEM_ATTACK, 3f, 0.5f); }
        if (atkTick == wind) {
            setAnim(A_SWING);
            swing(InteractionHand.MAIN_HAND);
            double reach = phase() == 1 ? 4.5 : 9.0;
            playSound(SoundEvents.GENERIC_EXPLOSION, 3f, 0.7f);
            Vec3 f = Vec3.directionFromRotation(0, getYRot()).scale(getBbWidth() / 2.0 + 1.5);
            fx(ParticleTypes.EXPLOSION, getX() + f.x, getY() + 0.3, getZ() + f.z, 4, reach * 0.3, 0.1, reach * 0.3, 0);
            fx(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX() + f.x, getY() + 0.3, getZ() + f.z, 12, reach * 0.3, 0.1, reach * 0.3, 0.05);
            frontHit(sl, reach, phase() == 1 ? 32f : 42f, 1.4, false, -0.2);
        }
        if (atkTick >= wind + 14) endAttack(phase() == 1 ? 34 : 16);
    }

    private void tickCharge(ServerLevel sl, LivingEntity t) {
        int wind = phase() == 1 ? 36 : 22, dash = 30, rec = phase() == 1 ? 44 : 16;
        if (atkTick < wind) {
            stopMoving();
            if (t != null) face(t);
            setAnim(A_WINDUP);
            if (atkTick == 0) playSound(SoundEvents.RAVAGER_ROAR, 4f, 0.6f);
            if (atkTick % 2 == 0) { // เส้นเตือนทิศทางพุ่ง
                Vec3 d = Vec3.directionFromRotation(0, getYRot());
                for (int i = 2; i < 28; i += 2)
                    fx(DUST_RED, getX() + d.x * i, getY() + 0.15, getZ() + d.z * i, 1, 0.35, 0, 0.35, 0);
            }
            fx(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.2, getZ(), 2, getBbWidth() * 0.4, 0.05, getBbWidth() * 0.4, 0.02);
        } else if (atkTick < wind + dash) {
            if (atkTick == wind) {
                dashDir = Vec3.directionFromRotation(0, getYRot());
                setAnim(A_DASH);
                playSound(SoundEvents.RAVAGER_ATTACK, 4f, 0.5f);
            }
            double sp = phase() == 1 ? 1.1 : 1.5;
            setDeltaMovement(dashDir.x * sp, getDeltaMovement().y, dashDir.z * sp);
            fx(ParticleTypes.CLOUD, getX(), getY() + 0.3, getZ(), 6, getBbWidth() * 0.4, 0.1, getBbWidth() * 0.4, 0.02);
            AABB bb = getBoundingBox().inflate(0.8, 0.2, 0.8);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, bb, this::isTargetable)) {
                if (!hit.add(e.getUUID())) continue;
                if (e instanceof IronGolem) e.hurt(damageSources().mobAttack(this), 1000f); // โกเล็มตายทันที
                else dealDamage(e, phase() == 1 ? 48f : 60f, false);
                e.push(dashDir.x * 2.2, 0.7, dashDir.z * 2.2);
                e.hurtMarked = true;
                playSound(SoundEvents.IRON_GOLEM_DAMAGE, 3f, 0.6f);
            }
            if (horizontalCollision && atkTick > wind + 8) { // ชนกำแพง = มึน
                playSound(SoundEvents.GENERIC_EXPLOSION, 4f, 0.5f);
                fx(ParticleTypes.EXPLOSION, getX() + dashDir.x * 2, getY() + 1, getZ() + dashDir.z * 2, 6, 1.5, 1, 1.5, 0);
                setDeltaMovement(Vec3.ZERO);
                atkTick = wind + dash;
            }
        } else {
            setAnim(A_IDLE);
            stopMoving();
            if (atkTick >= wind + dash + rec) endAttack(phase() == 1 ? 30 : 12);
        }
    }

    private void tickSummon(ServerLevel sl, LivingEntity t) {
        stopMoving();
        if (t != null) face(t);
        if (atkTick == 0) {
            setAnim(A_ROAR);
            say("ฝูงวิญญาณแห่งป่า... ตื่นขึ้นมารับใช้ข้า!");
            playSound(SoundEvents.WITHER_SPAWN, 4f, 1.3f);
        }
        fx(ParticleTypes.SOUL, getX(), getY() + 1, getZ(), 6, getBbWidth() * 0.5, getBbHeight() * 0.4, getBbWidth() * 0.5, 0.05);
        if (atkTick == 30) {
            int existing = countMinions(sl);
            int n = Math.min(phase() == 2 ? 5 : 8, 18 - existing);
            for (int i = 0; i < n; i++) spawnMinion(sl, i, Math.max(n, 1));
            summonCd = 600;
        }
        if (atkTick >= 50) endAttack(30);
    }

    private void spawnMinion(ServerLevel sl, int i, int n) {
        Vex v = EntityType.VEX.create(sl);
        if (v == null) return;
        double a = i * Math.PI * 2 / n;
        double rad = getBbWidth() / 2.0 + 2.0;
        v.moveTo(getX() + Math.cos(a) * rad, getY() + 1 + random.nextDouble() * getBbHeight() * 0.4, getZ() + Math.sin(a) * rad, 0, 0);
        v.setOwner(this);
        v.setBoundOrigin(blockPosition());
        v.setLimitedLife(20 * 50);
        v.getPersistentData().putBoolean("greatone_minion", true);
        v.setCustomName(Component.literal("วิญญาณผู้พิทักษ์").withStyle(ChatFormatting.LIGHT_PURPLE));
        var dmg = v.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) dmg.setBaseValue(14);
        var hp = v.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(40);
        v.setHealth(40);
        v.setPersistenceRequired();
        sl.addFreshEntity(v);
        fx(ParticleTypes.PORTAL, v.getX(), v.getY() + 0.5, v.getZ(), 30, 0.4, 0.5, 0.4, 0.4);
    }

    private int countMinions(ServerLevel sl) {
        return sl.getEntitiesOfClass(Vex.class, getBoundingBox().inflate(120), this::isMinion).size();
    }

    private void tickDominion(ServerLevel sl, LivingEntity t) {
        stopMoving();
        if (t != null) face(t);
        if (atkTick == 0) { setAnim(A_ROAR); say("จงสยบต่ออำนาจของข้า... DOMINION!"); playSound(SoundEvents.ENDER_DRAGON_GROWL, 5f, 0.6f); }
        if (atkTick == 30) {
            dominionTicks = 360;
            addRing(position(), 1.0, 24, 0.6, 14f, false, 0, false);
            playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 6f, 0.8f);
            Msg.title(sl, position(), 100, Component.literal("DOMINION").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD),
                    Component.literal("การโจมตีเร็วขึ้น รุนแรงขึ้น").withStyle(ChatFormatting.GRAY));
        }
        if (atkTick >= 50) endAttack(20);
    }

    private void tickVoid(ServerLevel sl, LivingEntity t) {
        stopMoving();
        if (t != null) face(t);
        if (atkTick == 0) {
            setAnim(A_CHARGE);
            say("อาณาเขตแห่งความว่างเปล่า... เจ้าจะไม่มีทางหนีพ้น");
            playSound(SoundEvents.PORTAL_TRIGGER, 4f, 0.5f);
        }
        fx(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1, getZ(), 20, getBbWidth(), getBbHeight() * 0.4, getBbWidth(), 0.2);
        if (atkTick == 45) {
            arenaCenter = position();
            arenaR = phase() == 2 ? 28 : 46;
            arenaTicks = 720;
            addRing(arenaCenter, 1.2, arenaR, 0.6, 12f, false, 0, false);
            playSound(SoundEvents.END_PORTAL_SPAWN, 8f, 0.7f);
            Msg.title(sl, position(), 120, Component.literal("VOID DOMINION").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
                    Component.literal("อย่าก้าวออกนอกอาณาเขต • กระโดดข้ามคลื่นพลัง!").withStyle(ChatFormatting.GRAY));
        }
        if (atkTick >= 60) endAttack(30);
    }

    private void tickClaw(ServerLevel sl, LivingEntity t) {
        if (t != null) {
            face(t);
            if (hdist(t) - getBbWidth() / 2 > 8) chase(t, 1.2); else stopMoving();
        }
        if (atkTick == 0) setAnim(A_SWING);
        if (atkTick == 10 || atkTick == 18 || atkTick == 26 || atkTick == 34) {
            swing(InteractionHand.MAIN_HAND);
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 6f, 0.4f);
            playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 4f, 0.6f);
            Vec3 f = Vec3.directionFromRotation(0, getYRot()).scale(getBbWidth() * 0.5 + 6);
            fx(ParticleTypes.SWEEP_ATTACK, getX() + f.x, getY() + 3 + random.nextInt(5), getZ() + f.z, 6, 4, 2, 4, 0);
            fx(ParticleTypes.CRIT, getX() + f.x, getY() + 3, getZ() + f.z, 25, 4, 3, 4, 0.4);
            frontHit(sl, 15, 9f, 0.9, false, 0.1);
        }
        if (atkTick >= 46) endAttack(16);
    }

    private void tickRend(ServerLevel sl, LivingEntity t) {
        stopMoving();
        if (t != null && atkTick < 26) face(t);
        if (atkTick == 0) {
            setAnim(A_WINDUP);
            Msg.actionbar(sl, position(), 100, Component.literal("⚠ ท่าเจาะเกราะ 60% — หลบ! ⚠").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            playSound(SoundEvents.WARDEN_SONIC_CHARGE, 8f, 0.6f);
        }
        if (atkTick < 26 && atkTick % 2 == 0) {
            Vec3 d = Vec3.directionFromRotation(0, getYRot());
            for (int i = 4; i < 30; i += 3) fx(DUST_RED, getX() + d.x * i, getY() + 0.2, getZ() + d.z * i, 1, 1.5, 0, 1.5, 0);
        }
        if (atkTick == 26) {
            setAnim(A_SWING);
            swing(InteractionHand.MAIN_HAND);
            playSound(SoundEvents.WARDEN_SONIC_BOOM, 8f, 0.7f);
            Vec3 f = Vec3.directionFromRotation(0, getYRot());
            for (int i = 3; i < 26; i += 2)
                fx(ParticleTypes.SONIC_BOOM, getX() + f.x * i, getY() + 4, getZ() + f.z * i, 1, 0, 0, 0, 0);
            frontHit(sl, 22, 55f, 2.0, true, -0.1);
        }
        if (atkTick >= 44) endAttack(24);
    }

    private void tickStomp(ServerLevel sl) {
        stopMoving();
        if (atkTick == 0) { setAnim(A_STOMP); }
        if (atkTick == 14 || atkTick == 36 || atkTick == 58) {
            int n = atkTick == 14 ? 1 : atkTick == 36 ? 2 : 3;
            playSound(SoundEvents.GENERIC_EXPLOSION, 10f, 0.4f);
            playSound(SoundEvents.WARDEN_ROAR, 6f, 0.5f);
            addRing(position(), 1.0, 48, 0.6, 20f, false, 0, false);
            for (int i = 0; i < 10; i++) {
                double a = i * Math.PI / 5;
                fx(ParticleTypes.EXPLOSION, getX() + Math.cos(a) * getBbWidth() * 0.5, getY() + 0.3, getZ() + Math.sin(a) * getBbWidth() * 0.5, 1, 0, 0, 0, 0);
            }
            fx(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.5, getZ(), 40, getBbWidth(), 0.3, getBbWidth(), 0.1);
            for (ServerPlayer p : sl.players()) if (p.distanceToSqr(this) < 30 * 30) { p.push(0, 0.5, 0); p.hurtMarked = true; }
            if (n == 3) {
                hateActive = true;
                applyHate(sl);
                say("สรรพสิ่งบนผืนดินนี้... จงมองเจ้าเป็นศัตรู!");
                Msg.title(sl, position(), 120, Component.literal("ทุกสรรพสิ่งมองเจ้าเป็นศัตรู").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                        Component.literal("ยกเว้นพันธมิตรของเจ้าเท่านั้น").withStyle(ChatFormatting.GRAY));
            }
        }
        if (atkTick >= 80) endAttack(40);
    }

    private void tickGravity(ServerLevel sl) {
        stopMoving();
        if (atkTick == 0) { setAnim(A_CHARGE); say("จงถูกดึงเข้ามา... สู่แรงโน้มถ่วงของข้า"); playSound(SoundEvents.WARDEN_SONIC_CHARGE, 8f, 0.4f); }
        if (atkTick < 50) {
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(50, 30, 50), this::isTargetable)) {
                Vec3 dir = position().subtract(e.position());
                dir = new Vec3(dir.x, 0, dir.z).normalize();
                e.push(dir.x * 0.09, 0.02, dir.z * 0.09);
                e.hurtMarked = true;
            }
            for (int i = 0; i < 8; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = 8 + random.nextDouble() * 22;
                fx(ParticleTypes.REVERSE_PORTAL, getX() + Math.cos(a) * r, getY() + random.nextDouble() * 6, getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0.3);
            }
        }
        if (atkTick == 50) {
            setAnim(A_STOMP);
            playSound(SoundEvents.GENERIC_EXPLOSION, 10f, 0.4f);
            addRing(position(), 1.2, 18, 0.6, 28f, false, 0, false);
            frontHit(sl, 16, 30f, 2.5, false, -1.0);
        }
        if (atkTick >= 62) endAttack(30);
    }

    private void tickNova(ServerLevel sl) {
        stopMoving();
        double w = getBbWidth();
        if (atkTick == 0) {
            setAnim(A_CHARGE);
            say("ข้ารวบรวมพลังทั้งหมดที่ข้ามี... จงสลายไปกับแสงสุดท้าย!");
            Msg.title(sl, position(), 150, Component.literal("☠ NOVA ☠").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                    Component.literal("ผู้ยิ่งใหญ่กำลังรวบรวมพลัง • กระโดดข้ามคลื่นลูกแรก!").withStyle(ChatFormatting.GRAY));
        }
        if (atkTick < 150) {
            double prog = atkTick / 150.0;
            for (int i = 0; i < 14; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = (1 - prog) * w * 3 + 2 + random.nextDouble() * 3;
                double y = random.nextDouble() * getBbHeight();
                fx(ParticleTypes.END_ROD, getX() + Math.cos(a) * r, getY() + y, getZ() + Math.sin(a) * r, 0, -Math.cos(a) * 0.3, 0, -Math.sin(a) * 0.3, 1.0);
            }
            fx(AURA[2], getX(), getY() + getBbHeight() * 0.5, getZ(), 6, w * 0.4, getBbHeight() * 0.4, w * 0.4, 0);
            if (atkTick % 15 == 0) playSound(SoundEvents.BEACON_AMBIENT, 10f, 0.5f + (float) prog * 1.2f);
            if (atkTick % 30 == 0) playSound(SoundEvents.WARDEN_HEARTBEAT, 10f, 0.6f);
        }
        if (atkTick == 150) {
            setAnim(A_ROAR);
            playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 12f, 0.5f);
            playSound(SoundEvents.GENERIC_EXPLOSION, 12f, 0.3f);
            playSound(SoundEvents.ENDER_DRAGON_GROWL, 12f, 0.5f);
            addRing(position(), 1.4, 75, 0.6, 45f, true, 0, false);
            addRing(position(), 1.4, 75, 0.6, 45f, true, 20, false);
            addRing(position(), 1.4, 85, 90, 80f, true, 48, true); // คลื่นสูง หลบด้วยการอยู่ไกล
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3;
                fx(ParticleTypes.EXPLOSION_EMITTER, getX() + Math.cos(a) * w, getY() + 1, getZ() + Math.sin(a) * w, 1, 0, 0, 0, 0);
            }
            fx(ParticleTypes.FLASH, getX(), getY() + getBbHeight() * 0.5, getZ(), 3, 2, 2, 2, 0);
            Msg.title(sl, position(), 150, Component.literal("คลื่นพลังแห่งการสิ้นสุด").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
                    Component.literal("").withStyle(ChatFormatting.GRAY));
        }
        if (atkTick == 215) setAnim(A_IDLE);
        if (atkTick >= 230) endAttack(80);
    }

    // ============================================================ damage helpers
    private void dealDamage(LivingEntity e, float dmg, boolean pierce60) {
        if (dominionTicks > 0) dmg *= 1.25f;
        e.invulnerableTime = 0;
        if (pierce60) {
            e.hurt(damageSources().mobAttack(this), dmg * 0.4f);
            e.invulnerableTime = 0;
            e.hurt(damageSources().magic(), dmg * 0.6f); // magic = ข้ามเกราะ (เจาะเกราะ 60%)
        } else {
            e.hurt(damageSources().mobAttack(this), dmg);
        }
    }

    private void frontHit(ServerLevel sl, double reach, float dmg, double kb, boolean pierce, double minDot) {
        Vec3 look = Vec3.directionFromRotation(0, getYRot());
        AABB box = getBoundingBox().inflate(reach, Math.max(3, reach * 0.4), reach);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, this::isTargetable)) {
            Vec3 to = new Vec3(e.getX() - getX(), 0, e.getZ() - getZ());
            double d = to.length();
            if (d - getBbWidth() / 2.0 > reach) continue;
            if (d > getBbWidth() * 0.5 && to.normalize().dot(look) < minDot) continue;
            dealDamage(e, dmg, pierce);
            Vec3 dir = d > 0.001 ? to.normalize() : look;
            e.push(dir.x * kb, 0.35 + kb * 0.15, dir.z * kb);
            e.hurtMarked = true;
        }
    }

    private void addRing(Vec3 c, double speed, double max, double height, float dmg, boolean pierce, int delay, boolean falloff) {
        Ring g = new Ring();
        g.c = c; g.r = 1; g.speed = speed; g.max = max; g.height = height; g.dmg = dmg;
        g.pierce = pierce; g.delay = delay; g.falloff = falloff;
        rings.add(g);
    }

    private void tickRings(ServerLevel sl) {
        Iterator<Ring> it = rings.iterator();
        while (it.hasNext()) {
            Ring g = it.next();
            if (g.delay > 0) { g.delay--; continue; }
            g.r += g.speed;
            if (g.r > g.max) { it.remove(); continue; }
            int n = Mth.clamp((int) (g.r * 1.1) + 10, 10, 70);
            for (int i = 0; i < n; i++) {
                double a = i * 2 * Math.PI / n + g.r * 0.05;
                double x = g.c.x + Math.cos(a) * g.r, z = g.c.z + Math.sin(a) * g.r;
                ParticleOptions p = i % 3 == 0 ? ParticleTypes.END_ROD : (g.pierce ? DUST_RED : DUST_VOID);
                fx(p, x, g.c.y + 0.3, z, 1, 0.1, g.height > 5 ? 3.0 : 0.3, 0.1, 0.01);
            }
            AABB bb = new AABB(g.c.x - g.r - 3, g.c.y - 6, g.c.z - g.r - 3, g.c.x + g.r + 3, g.c.y + Math.min(g.height, 90) + 1, g.c.z + g.r + 3);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, bb, this::isTargetable)) {
                double d = Math.hypot(e.getX() - g.c.x, e.getZ() - g.c.z);
                if (Math.abs(d - g.r) > g.speed + 0.7) continue;
                if (e.getY() >= g.c.y + g.height) continue; // กระโดดข้ามได้
                if (!g.hit.add(e.getUUID())) continue;
                float dm = g.falloff ? Math.max(20f, (float) (g.dmg - d * 0.9)) : g.dmg;
                if (dm > 0) dealDamage(e, dm, g.pierce);
                Vec3 away = new Vec3(e.getX() - g.c.x, 0, e.getZ() - g.c.z);
                if (away.lengthSqr() > 0.001) away = away.normalize();
                e.push(away.x * 0.6, 0.45, away.z * 0.6);
                e.hurtMarked = true;
            }
        }
    }

    // ============================================================ passive / world
    private void tickCommon(ServerLevel sl) {
        if (dominionTicks > 0) dominionTicks--;
        if (summonCd > 0) summonCd--;
        if (voidCd > 0) voidCd--;

        if (tickCount % 2 == 0) aura();
        tickRings(sl);
        tickArena(sl);

        // รีเจน: ปกติช้า ถ้าไม่โดนตีนานจะฟื้นเร็วขึ้น
        if (tickCount % 20 == 0 && getHealth() < getMaxHealth()) {
            heal(tickCount - lastHurtTick > 200 ? 10f : 1.5f);
        }
        if (tickCount % 200 == 0) attackers.entrySet().removeIf(en -> tickCount - en.getValue() > 600);

        // เสียงฝีเท้า
        if (phase() >= 2 && onGround() && getDeltaMovement().horizontalDistanceSqr() > 2.5E-4) {
            if (++stepTimer >= (phase() == 3 ? 24 : 14)) {
                stepTimer = 0;
                playSound(phase() == 3 ? SoundEvents.WARDEN_STEP : SoundEvents.RAVAGER_STEP, phase() == 3 ? 8f : 3f, phase() == 3 ? 0.4f : 0.7f);
                if (phase() == 3) addRing(position(), 0.7, 16, 0.6, 6f, false, 0, false);
            }
        }
        if (phase() == 3 && tickCount % 40 == 0) playSound(SoundEvents.WARDEN_HEARTBEAT, 8f, 0.6f);

        // เพลงประกอบ
        if (phase() >= 2 && !isDeadOrDying() && --musicTimer <= 0) {
            musicTimer = phase() == 2 ? 2960 : 3600;
            SoundEvent s = (phase() == 2 ? ModSounds.BOSS_THEME : ModSounds.BOSS_FINAL).get();
            sl.playSound(null, getX(), getY(), getZ(), s, SoundSource.RECORDS, 10f, 1f);
        }

        if (phase() >= 2 && tickCount % 4 == 0) trample(sl);
        if (phase() == 3 && hateActive && tickCount % 40 == 0) applyHate(sl);
    }

    private void aura() {
        int ph = phase();
        float w = getBbWidth(), h = getBbHeight();
        DustColorTransitionOptions dust = AURA[ph - 1];
        int arms = 2 + ph * 2;
        for (int i = 0; i < arms; i++) {
            double a = tickCount * 0.12 + i * Math.PI * 2 / arms;
            double rad = w * 0.55 + Math.sin(tickCount * 0.07 + i) * w * 0.08;
            double yy = ((tickCount * 0.04 + i * 0.37) % 1.0) * h;
            fx(dust, getX() + Math.cos(a) * rad, getY() + yy, getZ() + Math.sin(a) * rad, 1, 0, 0, 0, 0);
        }
        if (tickCount % 6 == 0) {
            fx(ph == 3 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD, getX(), getY() + h * 0.5, getZ(), ph * 3, w * 0.5, h * 0.4, w * 0.5, 0.02);
        }
        if (ph >= 2 && tickCount % 4 == 0) {
            double a = random.nextDouble() * Math.PI * 2;
            fx(ParticleTypes.SOUL_FIRE_FLAME, getX() + Math.cos(a) * w * 0.7, getY() + 0.1, getZ() + Math.sin(a) * w * 0.7, 1, 0, 0.1, 0, 0.03);
        }
        if (dominionTicks > 0 && tickCount % 2 == 0) {
            fx(DUST_VOID, getX(), getY() + h * 0.5, getZ(), 5, w * 0.6, h * 0.4, w * 0.6, 0);
        }
    }

    private void tickArena(ServerLevel sl) {
        if (arenaTicks <= 0) return;
        arenaTicks--;
        if (tickCount % 3 == 0) { // ขอบเขตอาณาเขต
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI * 2 / 48 + tickCount * 0.01;
                fx(ParticleTypes.SOUL_FIRE_FLAME, arenaCenter.x + Math.cos(a) * arenaR, arenaCenter.y + random.nextDouble() * 5,
                        arenaCenter.z + Math.sin(a) * arenaR, 1, 0, 0.2, 0, 0.01);
            }
        }
        for (ServerPlayer p : sl.players()) {
            if (p.isCreative() || p.isSpectator() || p.distanceToSqr(arenaCenter) > 200 * 200) continue;
            double d = Math.hypot(p.getX() - arenaCenter.x, p.getZ() - arenaCenter.z);
            if (d > arenaR) {
                Vec3 in = new Vec3(arenaCenter.x - p.getX(), 0, arenaCenter.z - p.getZ()).normalize();
                p.setDeltaMovement(in.x * 0.8, p.getDeltaMovement().y, in.z * 0.8);
                p.hurtMarked = true;
                if (tickCount % 10 == 0) p.hurt(damageSources().magic(), 6f);
                p.displayClientMessage(Component.literal("⚠ ถูกบีบออกนอกอาณาเขต! กลับเข้าไป!").withStyle(ChatFormatting.DARK_PURPLE), true);
            }
        }
        if (arenaTicks % 60 == 0 && arenaTicks > 0) {
            addRing(arenaCenter, 0.8, arenaR + 4, 0.6, phase() == 2 ? 16f : 20f, false, 0, false);
            if ((arenaTicks / 60) % 3 == 0) addRing(arenaCenter, 0.8, arenaR + 4, 0.6, 16f, false, 14, false);
        }
        if (arenaTicks == 0) {
            say("อาณาเขตสลายไป... แต่ข้ายังไม่จบ");
            voidCd = 1100;
        }
    }

    private void trample(ServerLevel sl) {
        if (!ForgeEventFactory.getMobGriefingEvent(sl, this)) return;
        double inf = phase() == 3 ? 1.5 : 1.0;
        AABB b = getBoundingBox().inflate(inf, 0, inf).move(0, 0.15, 0);
        int cnt = 0;
        for (BlockPos p : BlockPos.betweenClosed(Mth.floor(b.minX), Mth.floor(b.minY), Mth.floor(b.minZ),
                Mth.floor(b.maxX), Mth.floor(b.maxY), Mth.floor(b.maxZ))) {
            BlockState s = sl.getBlockState(p);
            if (s.isAir() || !s.getFluidState().isEmpty()) continue;
            float h = s.getDestroySpeed(sl, p);
            if (h < 0 || h > 8f) continue;
            sl.destroyBlock(p.immutable(), false);
            if (++cnt > 350) break;
        }
    }

    /** ทุกสิ่งมีชีวิตที่โจมตีได้ มองผู้เล่นเป็นศัตรู ยกเว้นพันธมิตร (สัตว์เลี้ยง/โกเล็ม/แกะ) */
    private void applyHate(ServerLevel sl) {
        List<ServerPlayer> players = new ArrayList<>();
        for (ServerPlayer p : sl.players())
            if (!p.isCreative() && !p.isSpectator() && p.distanceToSqr(this) < 130 * 130) players.add(p);
        if (players.isEmpty()) return;
        for (Mob m : sl.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(110, 60, 110))) {
            if (m == this || isMinion(m) || m instanceof GreatOneSheep || m instanceof IronGolem) continue;
            if (m instanceof OwnableEntity oe && oe.getOwnerUUID() != null) continue;
            if (m.getAttribute(Attributes.ATTACK_DAMAGE) == null) continue;
            ServerPlayer best = null; double bd = Double.MAX_VALUE;
            for (ServerPlayer p : players) { double d = p.distanceToSqr(m); if (d < bd) { bd = d; best = p; } }
            if (best != null && !(m.getTarget() instanceof Player)) m.setTarget(best);
        }
        for (ServerPlayer p : players) p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 220, 0, false, false));
    }

    // ============================================================ transform
    private void startTransform() {
        transformTicks = 110;
        transformTo = Math.min(3, phase() + 1);
        current = NONE; atkTick = 0; rings.clear();
        setAnim(A_ROAR);
        ServerLevel sl = (ServerLevel) level();
        if (transformTo == 2) {
            say("เจ้าคิดว่าร่างเล็กๆ นี้คือทั้งหมดของข้าหรือ? ตื่นเถิด... ตำนานแห่งป่าโบราณ!");
        } else {
            say("พอแล้ว... ความอดทนของป่าสิ้นสุดลงแล้ว. จงมองดู 'ผู้ยิ่งใหญ่ที่ถูกลืม' เป็นครั้งสุดท้าย!");
        }
        playSound(SoundEvents.WITHER_SPAWN, 8f, 0.6f);
    }

    private void tickTransform(ServerLevel sl) {
        transformTicks--;
        int t = 110 - transformTicks;
        stopMoving();
        setTarget(null);
        double w = getBbWidth(), h = getBbHeight();
        for (int i = 0; i < 6; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = w * (0.5 + random.nextDouble());
            fx(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME, getX() + Math.cos(a) * r, getY() + random.nextDouble() * h, getZ() + Math.sin(a) * r, 1, 0, 0.3, 0, 0.1);
        }
        if (t % 15 == 0) playSound(SoundEvents.WARDEN_HEARTBEAT, 8f, 0.5f);
        if (t == 1 && transformTo == 1) {
            say("สิบครั้ง... เจ้าฆ่าข้าไปแล้วสิบครั้ง. ข้า จะ ไม่ ทน อีกต่อไป!");
            Msg.title(sl, position(), 120, Component.literal("ผู้พิทักษ์แห่งป่า").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.literal("ความไว้ใจสิ้นสุดลงแล้ว").withStyle(ChatFormatting.GRAY));
            LightningBolt lb = EntityType.LIGHTNING_BOLT.create(sl);
            if (lb != null) { lb.moveTo(getX(), getY(), getZ()); lb.setVisualOnly(true); sl.addFreshEntity(lb); }
        }
        if (t == 55) {
            if (transformTo != phase()) applyPhase(transformTo);
            playSound(SoundEvents.GENERIC_EXPLOSION, 12f, 0.4f);
            playSound(SoundEvents.ENDER_DRAGON_GROWL, 12f, phase() == 3 ? 0.4f : 0.7f);
            addRing(position(), 1.5, 40, 0.6, 0f, false, 0, false);
            fx(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1, getZ(), 3, getBbWidth() * 0.4, 1, getBbWidth() * 0.4, 0);
            fx(ParticleTypes.FLASH, getX(), getY() + h * 0.5, getZ(), 2, 1, 1, 1, 0);
            LightningBolt lb = EntityType.LIGHTNING_BOLT.create(sl);
            if (lb != null) { lb.moveTo(getX(), getY(), getZ()); lb.setVisualOnly(true); sl.addFreshEntity(lb); }
            if (phase() == 2)
                Msg.title(sl, position(), 150, Component.literal("ผู้พิทักษ์โบราณ").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
                        Component.literal("แกะในตำนาน • เฟส 2").withStyle(ChatFormatting.GRAY));
            if (phase() == 3)
                Msg.title(sl, position(), 200, Component.literal("ผู้ยิ่งใหญ่ที่ถูกลืม").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                        Component.literal("ผู้พิทักษ์ป่าโบราณ • เฟสสุดท้าย").withStyle(ChatFormatting.GRAY));
        }
        if (t > 55) setHealth(Math.max(1f, getMaxHealth() * ((t - 55) / 55f)));
        else setHealth(Math.max(1f, getHealth()));
        if (transformTicks <= 0) {
            setHealth(getMaxHealth());
            setAnim(A_IDLE);
            cooldown = 40;
            if (phase() == 3) begin(STOMP); // กระทืบ 3 ครั้ง
        }
    }

    // ============================================================ death scene
    @Override
    protected void tickDeath() {
        deathTime++;
        if (level().isClientSide || !(level() instanceof ServerLevel sl)) return;
        double w = getBbWidth(), h = getBbHeight();
        for (int i = 0; i < 10; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble() * w * 0.6;
            fx(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME, getX() + Math.cos(a) * r, getY() + random.nextDouble() * h, getZ() + Math.sin(a) * r, 1, 0, 0.4, 0, 0.15);
        }
        if (deathTime % 20 == 0) playSound(SoundEvents.WARDEN_HEARTBEAT, 10f, 0.4f);
        if (deathTime == 1) {
            stopMusic();
            say("ข้า... ถูกลืมมานานเหลือเกิน...");
            playSound(SoundEvents.ENDER_DRAGON_DEATH, 12f, 0.5f);
        }
        if (deathTime == 50) say("ถึงอย่างนั้น... ครั้งหนึ่งข้าก็เคยเป็นเพื่อนของเจ้า");
        if (deathTime == 100) say("ขอบคุณ... ที่ทำให้ข้าได้จดจำ... ว่าตัวข้าเคยยิ่งใหญ่");
        if (deathTime == 140) playSound(SoundEvents.BEACON_DEACTIVATE, 12f, 0.5f);
        if (deathTime >= 170) {
            finishDeath(sl);
            this.remove(RemovalReason.KILLED);
        }
    }

    private void finishDeath(ServerLevel sl) {
        playSound(SoundEvents.GENERIC_EXPLOSION, 14f, 0.3f);
        playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 14f, 0.5f);
        playSound(SoundEvents.TOTEM_USE, 10f, 0.6f);
        fx(ParticleTypes.FLASH, getX(), getY() + 6, getZ(), 6, 2, 2, 2, 0);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            fx(ParticleTypes.EXPLOSION_EMITTER, getX() + Math.cos(a) * 5, getY() + 2, getZ() + Math.sin(a) * 5, 1, 0, 0, 0, 0);
        }
        fx(ParticleTypes.TOTEM_OF_UNDYING, getX(), getY() + 8, getZ(), 300, 6, 8, 6, 0.6);
        fx(ParticleTypes.END_ROD, getX(), getY() + 8, getZ(), 200, 6, 10, 6, 0.3);
        for (int i = 0; i < 4; i++) {
            LightningBolt lb = EntityType.LIGHTNING_BOLT.create(sl);
            if (lb != null) { lb.moveTo(getX() + random.nextInt(12) - 6, getY(), getZ() + random.nextInt(12) - 6); lb.setVisualOnly(true); sl.addFreshEntity(lb); }
        }
        Msg.title(sl, position(), 250, Component.literal("ผู้ยิ่งใหญ่ที่ถูกลืม").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.literal("...หลับใหลอีกครั้ง. ตำนานจะไม่ถูกลืมอีก").withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC));
        Msg.broadcast(sl, position(), 250, Msg.boss("...ลาก่อน ผู้กล้า"));

        ItemStack[] drops = {
                new ItemStack(ModItems.JUDGMENT.get()), new ItemStack(ModItems.CHOSEN_SWORD.get()), new ItemStack(ModItems.CHOSEN_BOW.get()),
                new ItemStack(ModItems.HERO_HELMET.get()), new ItemStack(ModItems.HERO_CHESTPLATE.get()),
                new ItemStack(ModItems.HERO_LEGGINGS.get()), new ItemStack(ModItems.HERO_BOOTS.get())
        };
        for (ItemStack s : drops) {
            ItemEntity ie = new ItemEntity(sl, getX() + random.nextDouble() * 6 - 3, getY() + 3, getZ() + random.nextDouble() * 6 - 3, s);
            ie.setDeltaMovement(random.nextDouble() * 0.4 - 0.2, 0.7, random.nextDouble() * 0.4 - 0.2);
            ie.setGlowingTag(true);
            ie.setInvulnerable(true);
            ie.setUnlimitedLifetime();
            sl.addFreshEntity(ie);
        }
        ExperienceOrb.award(sl, position(), 12000);
        GreatOneData d = GreatOneData.get(sl.getServer());
        d.bossDefeated = true;
        d.setDirty();
    }

    // ============================================================ target / utility
    private void retarget(ServerLevel sl) {
        LivingEntity cur = getTarget();
        boolean curOk = cur != null && cur.isAlive();
        if (curOk && tickCount % 80 != 0) return;
        List<LivingEntity> c = sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(90, 60, 90), this::isTargetable);
        if (c.isEmpty()) { setTarget(null); return; }
        List<LivingEntity> recent = new ArrayList<>();
        for (LivingEntity e : c) {
            Integer t = attackers.get(e.getUUID());
            if (t != null && tickCount - t < 160) recent.add(e);
        }
        if (!recent.isEmpty() && random.nextInt(4) != 0) {
            setTarget(recent.get(random.nextInt(recent.size())));
        } else if (!curOk || !c.contains(cur)) {
            LivingEntity best = null; double bd = Double.MAX_VALUE;
            for (LivingEntity e : c) { double d = e.distanceToSqr(this); if (d < bd) { bd = d; best = e; } }
            setTarget(best);
        }
    }

    private boolean isMinion(Entity e) { return e.getPersistentData().getBoolean("greatone_minion"); }

    private boolean isTargetable(LivingEntity e) {
        if (e == this || !e.isAlive() || e.isSpectator()) return false;
        if (e instanceof Player p) return !p.isCreative();
        if (e instanceof GreatOneBoss || e instanceof GreatOneSheep || isMinion(e)) return false;
        Integer t = attackers.get(e.getUUID());
        if (t != null && tickCount - t < 400) return true;
        if (e instanceof IronGolem) return true;
        return e instanceof Mob m && m.getTarget() == this;
    }

    private double hdist(Entity e) { return Math.hypot(e.getX() - getX(), e.getZ() - getZ()); }

    private void chase(LivingEntity t, double speed) {
        getLookControl().setLookAt(t, 30f, 30f);
        getMoveControl().setWantedPosition(t.getX(), t.getY(), t.getZ(), speed);
    }

    private void stopMoving() {
        getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0.0);
        getNavigation().stop();
    }

    private void face(LivingEntity t) {
        double dx = t.getX() - getX(), dz = t.getZ() - getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90f;
        setYRot(yaw); yBodyRot = yaw; yHeadRot = yaw;
    }

    private void say(String s) {
        if (level() instanceof ServerLevel sl) Msg.broadcast(sl, position(), 150, Msg.boss(s));
    }

    private void stopMusic() {
        if (!(level() instanceof ServerLevel sl)) return;
        for (ServerPlayer p : sl.players()) {
            p.connection.send(new ClientboundStopSoundPacket(ModSounds.BOSS_THEME.getId(), SoundSource.RECORDS));
            p.connection.send(new ClientboundStopSoundPacket(ModSounds.BOSS_FINAL.getId(), SoundSource.RECORDS));
        }
    }

    /** ส่งพาร์ติเคิลแบบบังคับ (มองเห็นไกลถึง 128 บล็อก) */
    private void fx(ParticleOptions p, double x, double y, double z, int n, double dx, double dy, double dz, double sp) {
        if (!(level() instanceof ServerLevel sl)) return;
        for (ServerPlayer pl : sl.players()) {
            if (pl.distanceToSqr(x, y, z) < 128 * 128) sl.sendParticles(pl, p, true, x, y, z, n, dx, dy, dz, sp);
        }
    }
}
