package com.greatone.forgotten.client;

import com.greatone.forgotten.GreatOneMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** หลอดเลือดบอสแบบตกแต่งพิเศษ: กรอบทอง/ม่วง, ขีดแบ่ง, ออร่าเรืองแสง, ตัวบอกเฟส */
@Mod.EventBusSubscriber(modid = GreatOneMod.MODID, value = Dist.CLIENT)
public class BossBarOverlay {
    private static final int[][] COL = { // {ด้านบน, ด้านล่าง, กรอบ}
            {0xFFFFD27A, 0xFFD9822B, 0xFFE8B84A},
            {0xFFD58CFF, 0xFF6A1FD6, 0xFFB45CFF},
            {0xFFFF7A5A, 0xFF9E0A0A, 0xFFFF3030}
    };

    @SubscribeEvent
    public static void onBar(CustomizeGuiOverlayEvent.BossEventProgress e) {
        LerpingBossEvent be = e.getBossEvent();
        ComponentContents contents = be.getName().getContents();
        if (!(contents instanceof TranslatableContents tc) || !tc.getKey().startsWith("boss.greatone.phase")) return;
        e.setCanceled(true);
        e.setIncrement(46);

        int phase = Mth.clamp(tc.getKey().charAt(tc.getKey().length() - 1) - '0', 1, 3);
        int[] c = COL[phase - 1];
        GuiGraphics g = e.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        int cx = g.guiWidth() / 2;
        int y = e.getY();
        int W = 280;
        int x0 = cx - W / 2;
        float p = Mth.clamp(be.getProgress(), 0f, 1f);
        float t = (Util.getMillis() % 100000L) / 1000f;
        float pulse = 0.5f + 0.5f * Mth.sin(t * 3.0f * (phase == 3 ? 1.6f : 1.0f));

        // ชื่อบอส (ขยาย 1.35 เท่า + เงา)
        g.pose().pushPose();
        g.pose().translate(cx, y - 3, 0);
        g.pose().scale(1.35f, 1.35f, 1f);
        g.drawCenteredString(font, be.getName(), 0, 0, 0xFFFFFF);
        g.pose().popPose();

        int by = y + 16;
        // รัศมีเรืองด้านหลัง
        int glow = ((int) (40 + 50 * pulse) << 24) | (c[2] & 0xFFFFFF);
        g.fill(x0 - 6, by - 4, x0 + W + 6, by + 18, glow);
        // กรอบ
        g.fill(x0 - 3, by - 2, x0 + W + 3, by + 16, 0xFF07040C);
        g.fill(x0 - 3, by - 2, x0 + W + 3, by - 1, c[2]);
        g.fill(x0 - 3, by + 15, x0 + W + 3, by + 16, c[2]);
        g.fill(x0 - 3, by - 2, x0 - 2, by + 16, c[2]);
        g.fill(x0 + W + 2, by - 2, x0 + W + 3, by + 16, c[2]);
        // พื้นหลังหลอด
        g.fill(x0, by + 1, x0 + W, by + 14, 0xFF1A1020);
        // เลือด
        int fw = (int) (W * p);
        g.fillGradient(x0, by + 1, x0 + fw, by + 14, c[0], c[1]);
        g.fill(x0, by + 1, x0 + fw, by + 3, 0x55FFFFFF); // เงาสะท้อนด้านบน
        if (fw > 2) { // ประกายปลายหลอด
            g.fill(x0 + fw - 2, by + 1, x0 + fw, by + 14, 0xCCFFFFFF);
        }
        // ขีดแบ่ง 10%
        for (int i = 1; i < 10; i++) {
            int lx = x0 + W * i / 10;
            g.fill(lx, by + 1, lx + 1, by + 14, 0x99000000);
        }
        // เขาตกแต่งสองข้าง + เพชร
        g.drawString(font, "❖", x0 - 16, by + 3, c[2], true);
        g.drawString(font, "❖", x0 + W + 9, by + 3, c[2], true);
        g.drawCenteredString(font, "◆", cx, by - 11, c[2]);
        g.drawString(font, "⟪", x0 - 28, by + 3, 0xFF888888, true);
        g.drawString(font, "⟫", x0 + W + 21, by + 3, 0xFF888888, true);

        // ตัวบอกเฟส ■ ■ ■
        int px = cx - 22;
        for (int i = 1; i <= 3; i++) {
            int col = i <= phase ? COL[i - 1][2] : 0xFF332A3A;
            g.fill(px + (i - 1) * 16, by + 20, px + (i - 1) * 16 + 12, by + 25, 0xFF000000);
            g.fill(px + (i - 1) * 16 + 1, by + 21, px + (i - 1) * 16 + 11, by + 24, col);
        }
        String pct = (int) Math.ceil(p * 100) + "%";
        g.drawString(font, pct, x0 + W - font.width(pct), by + 19, c[2], true);
    }
}
