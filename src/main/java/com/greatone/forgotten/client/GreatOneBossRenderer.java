package com.greatone.forgotten.client;

import com.greatone.forgotten.GreatOneMod;
import com.greatone.forgotten.entity.GreatOneBoss;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** เรนเดอร์บอส: สลับโมเดลตามเฟส + ตาเรืองแสง + ออร่าพลังหมุนวน */
public class GreatOneBossRenderer extends MobRenderer<GreatOneBoss, BossModel> {
    private static final ResourceLocation TEX = GreatOneMod.id("textures/entity/forgotten_one.png");
    private static final ResourceLocation[] EYES = {
            GreatOneMod.id("textures/entity/forgotten_one_eyes1.png"),
            GreatOneMod.id("textures/entity/forgotten_one_eyes2.png"),
            GreatOneMod.id("textures/entity/forgotten_one_eyes3.png")
    };
    private static final float[] SCALE = {0, 1.0f, 2.6f, 6.0f};
    private static final float[][] AURA_COL = {{0.9f, 0.6f, 0.15f}, {0.55f, 0.2f, 1.0f}, {1.0f, 0.15f, 0.1f}};

    private final BossModel[] models = new BossModel[3];

    public GreatOneBossRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new BossModel(ctx.bakeLayer(BossModel.P1), 1), 1.0f);
        models[0] = this.model;
        models[1] = new BossModel(ctx.bakeLayer(BossModel.P2), 2);
        models[2] = new BossModel(ctx.bakeLayer(BossModel.P3), 3);
        addLayer(new GlowEyes(this));
        addLayer(new AuraLayer(this));
    }

    @Override
    public void render(GreatOneBoss e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        int ph = e.phase();
        this.model = models[ph - 1];
        this.shadowRadius = ph == 1 ? 1.2f : ph == 2 ? 3.8f : 7.0f;
        super.render(e, yaw, pt, ps, buf, light);
    }

    @Override
    protected void scale(GreatOneBoss e, PoseStack ps, float pt) {
        float s = SCALE[e.phase()];
        if (e.getAnim() == GreatOneBoss.A_ROAR || e.getAnim() == GreatOneBoss.A_CHARGE) {
            s *= 1.0f + Mth.sin((e.tickCount + pt) * 1.7f) * 0.012f; // สั่นสะเทือนตอนรวบรวมพลัง
        }
        if (e.deathTime > 0) s *= 1.0f - Math.min(0.35f, e.deathTime / 170f * 0.35f);
        ps.scale(s, s, s);
    }

    @Override
    protected float getFlipDegrees(GreatOneBoss e) { return 0.0f; }

    @Override
    protected boolean shouldShowName(GreatOneBoss e) { return false; }

    @Override
    public ResourceLocation getTextureLocation(GreatOneBoss e) { return TEX; }

    // ---------------------------------------------------------------- layers
    private static class GlowEyes extends RenderLayer<GreatOneBoss, BossModel> {
        GlowEyes(GreatOneBossRenderer r) { super(r); }

        @Override
        public void render(PoseStack ps, MultiBufferSource buf, int light, GreatOneBoss e, float limb, float limbAmt,
                           float pt, float age, float yaw, float pitch) {
            if (e.isInvisible()) return;
            VertexConsumer vc = buf.getBuffer(RenderType.eyes(EYES[e.phase() - 1]));
            getParentModel().renderToBuffer(ps, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
        }
    }

    private static class AuraLayer extends RenderLayer<GreatOneBoss, BossModel> {
        AuraLayer(GreatOneBossRenderer r) { super(r); }

        @Override
        public void render(PoseStack ps, MultiBufferSource buf, int light, GreatOneBoss e, float limb, float limbAmt,
                           float pt, float age, float yaw, float pitch) {
            if (e.isInvisible()) return;
            float t = e.tickCount + pt;
            float[] c = AURA_COL[e.phase() - 1];
            float pulse = 0.55f + 0.25f * Mth.sin(t * 0.12f);
            ps.pushPose();
            ps.translate(0f, 1.5f, 0f);          // หมุนสเกลรอบเท้า (เท้าอยู่ที่ y = 24px = 1.5 บล็อก)
            float s = 1.045f + 0.012f * Mth.sin(t * 0.2f);
            ps.scale(s, s, s);
            ps.translate(0f, -1.5f, 0f);
            VertexConsumer vc = buf.getBuffer(RenderType.energySwirl(TEX, (t * 0.008f) % 1f, (t * 0.012f) % 1f));
            getParentModel().renderToBuffer(ps, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, c[0] * pulse, c[1] * pulse, c[2] * pulse, 1f);
            ps.popPose();
        }
    }
}
