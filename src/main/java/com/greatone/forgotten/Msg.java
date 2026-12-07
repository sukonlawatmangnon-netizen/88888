package com.greatone.forgotten;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** ข้อความ/ไตเติลที่ใช้ทั้งมอด */
public final class Msg {
    private Msg() {}

    public static Component companion(String s) {
        return Component.literal("[อยากยิ่งใหญ่] ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(s).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    public static Component boss(String s) {
        return Component.literal("[ผู้ยิ่งใหญ่ที่ถูกลืม] ").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)
                .append(Component.literal(s).withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC));
    }

    public static void broadcast(ServerLevel level, Vec3 c, double range, Component msg) {
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(c) < range * range) p.sendSystemMessage(msg);
        }
    }

    public static void actionbar(ServerLevel level, Vec3 c, double range, Component msg) {
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(c) < range * range) p.displayClientMessage(msg, true);
        }
    }

    public static void title(ServerLevel level, Vec3 c, double range, Component title, Component sub) {
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(c) < range * range) {
                p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 70, 25));
                p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
                p.connection.send(new ClientboundSetTitleTextPacket(title));
            }
        }
    }
}
