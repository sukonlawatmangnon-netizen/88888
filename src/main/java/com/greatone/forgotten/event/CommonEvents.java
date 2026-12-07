package com.greatone.forgotten.event;

import com.greatone.forgotten.*;
import com.greatone.forgotten.entity.GreatOneBoss;
import com.greatone.forgotten.entity.GreatOneSheep;
import com.greatone.forgotten.item.Buffs;
import com.greatone.forgotten.item.ModArmorMaterials;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.List;

/** อีเวนต์ฝั่ง Forge bus: ตรรกะเรื่องราวทั้งหมด */
@Mod.EventBusSubscriber(modid = GreatOneMod.MODID)
public class CommonEvents {

    // ------------------------------------------------------------ tick
    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) Scheduler.tick();
    }

    // ------------------------------------------------------------ เริ่มเกม: ได้แกะ
    @SubscribeEvent
    public static void onJoin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        GreatOneData d = GreatOneData.get(p.server);
        if (d.given) return;
        d.given = true;
        d.owner = p.getUUID();
        d.setDirty();
        Scheduler.later(60, () -> {
            ServerLevel sl = p.serverLevel();
            GreatOneSheep.spawn(sl, p.getX() + 1.5, p.getY(), p.getZ() + 1.5, p.getUUID());
            p.sendSystemMessage(Msg.companion("เมะ~ ข้าคือ \"อยากยิ่งใหญ่\"... ข้าจะอยู่เคียงข้างเจ้าจนจบเกม"));
            p.sendSystemMessage(Component.literal("ดูแลมันให้ดี... อย่าทำร้ายมัน").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        });
    }

    // ------------------------------------------------------------ คำเตือนทุกครั้งที่พยายามฆ่า
    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent e) {
        if (!(e.getEntity() instanceof GreatOneSheep sheep) || sheep.level().isClientSide) return;
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        if (sheep.warnCooldown > 0) return;
        sheep.warnCooldown = 15;
        GreatOneData d = GreatOneData.get(p.server);
        int k = d.kills;
        ChatFormatting col = k >= 7 ? ChatFormatting.DARK_RED : k >= 4 ? ChatFormatting.RED : ChatFormatting.YELLOW;
        String text;
        if (k == 0) text = "⚠ อย่าทำร้ายข้า... ข้าคือเพื่อนของเจ้า";
        else if (k < 5) text = "⚠ ข้ายังจำได้ว่าเจ้าทำอะไรลงไป... อย่าทำอีก";
        else if (k < 9) text = "⚠ ความอดทนของข้ากำลังจะสิ้นสุด... ข้าเตือนเจ้าแล้ว";
        else text = "☠ อีกครั้งเดียว... แล้วเจ้าจะได้เห็นสิ่งที่ถูกลืม";
        p.sendSystemMessage(Component.literal("").append(Msg.companion("")).append(Component.literal(text).withStyle(col, ChatFormatting.BOLD)));
        p.displayClientMessage(Component.literal("⚠ ความไว้ใจ  " + k + " / 10").withStyle(col, ChatFormatting.BOLD), true);
        sheep.playSound(SoundEvents.SHEEP_HURT, 1.0f, 0.5f);
        if (k >= 5) ((ServerLevel) sheep.level()).playSound(null, sheep.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 2f, 0.7f);
    }

    // ------------------------------------------------------------ ตาย
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity().level().isClientSide) return;
        if (e.getEntity() instanceof GreatOneSheep sheep && sheep.level() instanceof ServerLevel sl) {
            companionDied(sl, sheep, e);
        } else if (e.getEntity() instanceof EnderDragon dragon && dragon.level() instanceof ServerLevel sl) {
            dragonDied(sl);
        }
    }

    private static void companionDied(ServerLevel sl, GreatOneSheep sheep, LivingDeathEvent e) {
        GreatOneData d = GreatOneData.get(sl.getServer());
        if (d.bossSpawned) return;
        Vec3 pos = sheep.position();
        boolean byPlayer = e.getSource().getEntity() instanceof ServerPlayer;
        if (byPlayer) { d.kills++; d.setDirty(); }
        int k = d.kills;

        if (byPlayer && k >= 10) {
            d.bossSpawned = true;
            d.setDirty();
            Msg.broadcast(sl, pos, 200, Msg.companion("สิบครั้ง... ข้าอดทนมาถึงสิบครั้ง..."));
            sl.playSound(null, sheep.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 8f, 0.6f);
            Scheduler.later(50, () -> GreatOneBoss.spawnWithIntro(sl, pos.x, pos.y, pos.z));
            return;
        }

        if (byPlayer) {
            String msg;
            if (k == 5) msg = "ห้าครั้งแล้ว... ข้ายังไม่โกรธ. แต่ความอดทนของข้าใกล้ถึงขีดจำกัด";
            else if (k == 9) msg = "เก้าครั้ง... อีกครั้งเดียว";
            else msg = "เจ้าสังหารข้าไปแล้ว " + k + " ครั้ง... แต่ข้ายังเลือกที่จะกลับมา";
            Scheduler.later(60, () -> Msg.broadcast(sl, pos, 200, Msg.companion(msg)));
        }
        // เกิดใหม่เรื่อยๆ
        Scheduler.later(80, () -> {
            LivingEntity owner = d.owner == null ? null : sl.getServer().getPlayerList().getPlayer(d.owner);
            Vec3 at = owner != null ? owner.position() : pos;
            GreatOneSheep.spawn(sl, at.x + 1.5, at.y, at.z + 1.5, d.owner);
        });
    }

    private static void dragonDied(ServerLevel sl) {
        GreatOneData d = GreatOneData.get(sl.getServer());
        if (!d.given || d.kills > 0 || d.bossSpawned || d.futureRewarded) return;
        d.futureRewarded = true;
        d.setDirty();
        Scheduler.later(200, () -> {
            for (ServerPlayer p : sl.getServer().getPlayerList().getPlayers()) {
                p.sendSystemMessage(Msg.companion("เจ้าไม่เคยทำร้ายข้าเลยสักครั้ง... นี่คือของขวัญจากอนาคต"));
                ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(ModItems.FUTURE_HELMET.get()));
                ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(ModItems.FUTURE_CHESTPLATE.get()));
                ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(ModItems.FUTURE_LEGGINGS.get()));
                ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(ModItems.FUTURE_BOOTS.get()));
                if (p.getUUID().equals(d.owner)) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(ModItems.GUARDIAN_FANG.get()));
                ((ServerLevel) p.level()).sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 120, 1, 1.5, 1, 0.5);
                p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1f);
            }
        });
    }

    // ------------------------------------------------------------ โบนัสเซ็ตเกราะ
    private static boolean full(Player p, ModArmorMaterials m) {
        for (ItemStack s : p.getArmorSlots()) {
            if (!(s.getItem() instanceof ArmorItem a) || a.getMaterial() != m) return false;
        }
        return true;
    }

    private static final String FLY_TAG = "greatone_future_flight";

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.side.isClient()) return;
        Player p = e.player;
        if (p.tickCount % 10 != 0) return;
        CompoundTag data = p.getPersistentData();

        if (full(p, ModArmorMaterials.HERO)) Buffs.heroSet(p);

        if (full(p, ModArmorMaterials.FUTURE)) {
            Buffs.futureSet(p);
            if (!p.getAbilities().mayfly) {
                p.getAbilities().mayfly = true;
                p.onUpdateAbilities();
            }
            if (p.getAbilities().getFlyingSpeed() < 0.1f) {
                p.getAbilities().setFlyingSpeed(0.12f);
                p.onUpdateAbilities();
            }
            data.putBoolean(FLY_TAG, true);
        } else if (data.getBoolean(FLY_TAG)) {
            data.remove(FLY_TAG);
            if (!p.isCreative() && !p.isSpectator()) {
                p.getAbilities().mayfly = false;
                p.getAbilities().flying = false;
            }
            p.getAbilities().setFlyingSpeed(0.05f);
            p.onUpdateAbilities();
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent e) {
        if (e.getEntity() instanceof Player p && full(p, ModArmorMaterials.FUTURE)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (full(p, ModArmorMaterials.FUTURE)) {
            e.setAmount(e.getAmount() * 0.6f);
            long now = p.level().getGameTime();
            CompoundTag data = p.getPersistentData();
            if (now >= data.getLong("greatone_pulse")) { // Future Pulse (คูลดาวน์ 5 วิ)
                data.putLong("greatone_pulse", now + 100);
                ServerLevel sl = p.serverLevel();
                sl.sendParticles(ParticleTypes.SONIC_BOOM, p.getX(), p.getY() + 1, p.getZ(), 1, 0, 0, 0, 0);
                sl.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 80, 2.5, 1.0, 2.5, 0.25);
                sl.playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.2f, 1.6f);
                for (LivingEntity t : sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(9),
                        x -> x != p && x.isAlive() && !(x instanceof Player) && !(x instanceof GreatOneSheep)
                                && !(x instanceof OwnableEntity oe && oe.getOwnerUUID() != null))) {
                    Vec3 away = t.position().subtract(p.position()).multiply(1, 0, 1).normalize();
                    t.invulnerableTime = 0;
                    t.hurt(p.damageSources().playerAttack(p), 40f);
                    t.push(away.x * 1.6, 0.6, away.z * 1.6);
                    t.hurtMarked = true;
                }
            }
        } else if (full(p, ModArmorMaterials.HERO)) {
            e.setAmount(e.getAmount() * 0.75f);
        }
    }

    // ------------------------------------------------------------ คำสั่งเทส (ต้องเป็น OP)
    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("greatone").requires(s -> s.hasPermission(2))
                .then(Commands.literal("companion").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    GreatOneData d = GreatOneData.get(p.server);
                    d.given = true; d.owner = p.getUUID(); d.setDirty();
                    GreatOneSheep.spawn(p.serverLevel(), p.getX() + 1.5, p.getY(), p.getZ() + 1.5, p.getUUID());
                    return 1;
                }))
                .then(Commands.literal("boss").then(Commands.argument("phase", IntegerArgumentType.integer(1, 3)).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    int ph = IntegerArgumentType.getInteger(ctx, "phase");
                    Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize().scale(ph == 3 ? 30 : ph == 2 ? 14 : 6);
                    GreatOneBoss.spawnAtPhase(p.serverLevel(), p.getX() + look.x, p.getY(), p.getZ() + look.z, ph);
                    return 1;
                })))
                .then(Commands.literal("kills").then(Commands.argument("n", IntegerArgumentType.integer(0, 10)).executes(ctx -> {
                    GreatOneData d = GreatOneData.get(ctx.getSource().getServer());
                    d.kills = IntegerArgumentType.getInteger(ctx, "n");
                    d.setDirty();
                    ctx.getSource().sendSuccess(() -> Component.literal("kills = " + d.kills), false);
                    return 1;
                })))
                .then(Commands.literal("reset").executes(ctx -> {
                    GreatOneData d = GreatOneData.get(ctx.getSource().getServer());
                    d.given = false; d.owner = null; d.kills = 0; d.bossSpawned = false; d.bossDefeated = false; d.futureRewarded = false;
                    d.setDirty();
                    ctx.getSource().sendSuccess(() -> Component.literal("รีเซ็ตข้อมูลมอดแล้ว (เข้าเกมใหม่เพื่อรับแกะอีกครั้ง หรือใช้ /greatone companion)"), false);
                    return 1;
                })));
    }
}
