package com.greatone.forgotten.client;

import com.greatone.forgotten.GreatOneMod;
import com.greatone.forgotten.entity.GreatOneBoss;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;

/**
 * โมเดล 3D ของบอส เขียนด้วยโค้ด (ไม่ต้องใช้ Blockbench) – 3 ร่าง:
 *  variant 1 : แกะร่างโกเล็ม (ไอรอนโกเล็มขนฟู เขาแกะม้วน)
 *  variant 2 : แกะในตำนาน 4 ขา (เขาใหญ่ม้วน กระดูกสันหลังหนาม แผงคอ)
 *  variant 3 : ผู้ยิ่งใหญ่ที่ถูกลืม (ยักษ์ขนยาว 3 ตา จะงอยปาก เขาหลายสิบแฉก แขนยาวแบบกอริลลา)
 *
 * เท็กซ์เจอร์ 256x256 :  ขน = (0..256, 0..192) | ตา = (0..32, 196..212)
 *                        กระดูก/เขา = (40..256, 196..230) | เกราะดำ = (40..256, 230..256)
 */
public class BossModel extends EntityModel<GreatOneBoss> {
    public static final ModelLayerLocation P1 = new ModelLayerLocation(GreatOneMod.id("boss_p1"), "main");
    public static final ModelLayerLocation P2 = new ModelLayerLocation(GreatOneMod.id("boss_p2"), "main");
    public static final ModelLayerLocation P3 = new ModelLayerLocation(GreatOneMod.id("boss_p3"), "main");

    private final ModelPart root;
    private final int variant;
    private final ModelPart head, body;
    private ModelPart armL, armR, legL, legR, foreL, foreR;          // variant 1,3
    private ModelPart legFL, legFR, legBL, legBR, tail;              // variant 2

    public BossModel(ModelPart root, int variant) {
        this.root = root;
        this.variant = variant;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        if (variant == 2) {
            legFL = root.getChild("leg_fl"); legFR = root.getChild("leg_fr");
            legBL = root.getChild("leg_bl"); legBR = root.getChild("leg_br");
            tail = root.getChild("tail");
        } else {
            armL = root.getChild("arm_l"); armR = root.getChild("arm_r");
            legL = root.getChild("leg_l"); legR = root.getChild("leg_r");
            if (variant == 3) { foreL = armL.getChild("fore"); foreR = armR.getChild("fore"); }
        }
    }

    // ===================================================================== geometry
    /** เขาโค้งแบบ "ม้วน" สร้างจากกล่องต่อกันหลายท่อน */
    private static void horn(PartDefinition parent, String name, int side, float x, float y, float z,
                             float size, float len, int segs, float sweep, float drop, int u, int v) {
        float a = 0f;
        for (int i = 0; i < segs; i++) {
            float dx = side * Mth.cos(a), dz = -Mth.sin(a);
            float cx = x + dx * len * 0.5f, cz = z + dz * len * 0.5f;
            float s = size * (1f - 0.68f * i / segs);
            float yaw = (float) Math.atan2(dx, dz);
            parent.addOrReplaceChild(name + i,
                    CubeListBuilder.create().texOffs(u, v).addBox(-s / 2f, -s / 2f, -len / 2f - 0.4f, s, s, len + 0.8f),
                    PartPose.offsetAndRotation(cx, y, cz, 0f, yaw, 0f));
            x += dx * len; z += dz * len; y += drop; a += sweep / segs;
        }
    }

    /** ร่าง 1 : แกะโกเล็ม */
    public static LayerDefinition golem() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition r = m.getRoot();
        for (int s = -1; s <= 1; s += 2) {
            String n = s < 0 ? "r" : "l";
            r.addOrReplaceChild("leg_" + n, CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-3.5f, 0, -3.5f, 7, 13, 7)
                    .texOffs(40, 230).addBox(-4.2f, 9.5f, -5f, 8.4f, 3.5f, 9.5f),
                    PartPose.offset(s * 5.5f, 11, 0));
            r.addOrReplaceChild("arm_" + n, CubeListBuilder.create()
                    .texOffs(0, 50).addBox(-3.5f, -2, -3.5f, 7, 24, 7)
                    .texOffs(40, 230).addBox(-5.5f, -4.5f, -5.5f, 11, 6, 11)
                    .texOffs(0, 110).addBox(-4.5f, 14, -4.5f, 9, 8, 9),
                    PartPose.offset(s * 13.5f, -7, 0));
        }
        PartDefinition head = r.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5f, -9, -4.5f, 9, 9, 9)
                .texOffs(40, 196).addBox(-2.5f, -4.5f, -8.5f, 5, 5, 4)
                .texOffs(0, 200).addBox(-3.9f, -6.5f, -5.1f, 2, 2, 1)
                .texOffs(0, 200).addBox(1.9f, -6.5f, -5.1f, 2, 2, 1)
                .texOffs(0, 110).addBox(-5.5f, -2, -3, 11, 4, 8),
                PartPose.offset(0, -12, -1));
        for (int s = -1; s <= 1; s += 2) {
            String n = s < 0 ? "r" : "l";
            horn(head, "horn_" + n, s, s * 4.2f, -7.5f, 0f, 3.2f, 2.6f, 7, 2.5f, 0.3f, 40, 196);
        }
        r.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 50).addBox(-7, -12, -5, 14, 12, 10)
                .texOffs(0, 80).addBox(-10, -23, -6.5f, 20, 11, 13)
                .texOffs(0, 110).addBox(-8, -26, -7, 16, 5, 14)
                .texOffs(40, 230).addBox(-5, -20, -7.5f, 10, 8, 1.5f),
                PartPose.offset(0, 11, 0));
        return LayerDefinition.create(m, 256, 256);
    }

    /** ร่าง 2 : แกะในตำนาน 4 ขา */
    public static LayerDefinition ram() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition r = m.getRoot();
        r.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-11, -9, -14, 22, 18, 28)
                .texOffs(0, 50).addBox(-12.5f, -10, -19, 25, 20, 14)
                .texOffs(0, 80).addBox(-11.5f, -9.5f, 6, 23, 19, 11)
                .texOffs(40, 230).addBox(-6, -11, -10, 12, 3, 20),
                PartPose.offset(0, 2, 0));
        for (int i = 0; i < 6; i++) { // กระดูกสันหลังหนาม
            r.addOrReplaceChild("spike" + i, CubeListBuilder.create().texOffs(40, 196).addBox(-1.4f, -9 - i % 2 * 2, -1.4f, 2.8f, 11, 2.8f),
                    PartPose.offsetAndRotation(0, -5, -14 + i * 5.5f, -0.35f, 0, 0));
        }
        PartDefinition head = r.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 110).addBox(-6, -6, -9, 12, 12, 11)
                .texOffs(40, 196).addBox(-3, 0, -14, 6, 5, 6)
                .texOffs(40, 230).addBox(-5, -7.5f, -8, 10, 2, 7)
                .texOffs(0, 200).addBox(-5.4f, -3f, -9.3f, 3, 2, 1)
                .texOffs(0, 200).addBox(2.4f, -3f, -9.3f, 3, 2, 1),
                PartPose.offset(0, -3, -18));
        for (int s = -1; s <= 1; s += 2) {
            String n = s < 0 ? "r" : "l";
            horn(head, "horn_" + n, s, s * 5.5f, -4.5f, -1f, 6f, 4.6f, 8, 2.9f, 0.55f, 40, 196);
            r.addOrReplaceChild("leg_f" + n, CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-3.5f, 0, -3.5f, 7, 14, 7)
                    .texOffs(0, 50).addBox(-4.3f, 0, -4.3f, 8.6f, 6, 8.6f)
                    .texOffs(40, 230).addBox(-3.9f, 11, -3.9f, 7.8f, 3, 7.8f),
                    PartPose.offset(s * 8f, 10, -11));
            r.addOrReplaceChild("leg_b" + n, CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-3.5f, 0, -3.5f, 7, 14, 7)
                    .texOffs(0, 50).addBox(-4.3f, 0, -4.3f, 8.6f, 6, 8.6f)
                    .texOffs(40, 230).addBox(-3.9f, 11, -3.9f, 7.8f, 3, 7.8f),
                    PartPose.offset(s * 8f, 10, 11));
        }
        r.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2f, -2f, 0, 4, 4, 10)
                .texOffs(0, 50).addBox(-3f, -3f, 6, 6, 6, 6),
                PartPose.offset(0, -2, 17));
        return LayerDefinition.create(m, 256, 256);
    }

    /** ร่าง 3 : ผู้ยิ่งใหญ่ที่ถูกลืม */
    public static LayerDefinition giant() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition r = m.getRoot();
        for (int s = -1; s <= 1; s += 2) {
            String n = s < 0 ? "r" : "l";
            r.addOrReplaceChild("leg_" + n, CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-5.5f, 0, -5.5f, 11, 22, 11)
                    .texOffs(0, 50).addBox(-7, -2, -7, 14, 10, 14)
                    .texOffs(40, 230).addBox(-6.5f, 19, -10, 13, 5, 15)
                    .texOffs(40, 196).addBox(-5f, 20, -13, 2.4f, 3.5f, 4)
                    .texOffs(40, 196).addBox(-1.2f, 20, -13, 2.4f, 3.5f, 4)
                    .texOffs(40, 196).addBox(2.6f, 20, -13, 2.4f, 3.5f, 4),
                    PartPose.offset(s * 9f, 2, 0));
            PartDefinition arm = r.addOrReplaceChild("arm_" + n, CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-6, -3, -6, 12, 24, 12)
                    .texOffs(40, 230).addBox(-9, -8, -9, 18, 9, 18)
                    .texOffs(40, 230).addBox(-7.5f, -10, -3, 3, 5, 6)
                    .texOffs(0, 110).addBox(-7.5f, 8, -7.5f, 15, 10, 15),
                    PartPose.offset(s * 20f, -34, 0));
            arm.addOrReplaceChild("fore", CubeListBuilder.create()
                    .texOffs(0, 50).addBox(-7, 0, -7, 14, 22, 14)
                    .texOffs(40, 230).addBox(-7.6f, 11, -7.6f, 15.2f, 5, 15.2f)
                    .texOffs(0, 110).addBox(-8, 16, -8, 16, 8, 16)
                    .texOffs(40, 196).addBox(-6, 22, -6, 12, 8, 12)
                    .texOffs(40, 196).addBox(-5.5f, 30, -6.5f, 2.4f, 7, 2.4f)
                    .texOffs(40, 196).addBox(-1.2f, 30, -6.5f, 2.4f, 7, 2.4f)
                    .texOffs(40, 196).addBox(3.1f, 30, -6.5f, 2.4f, 7, 2.4f),
                    PartPose.offset(0, 21, 0));
        }
        r.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-12, -16, -8, 24, 18, 16)
                .texOffs(0, 50).addBox(-15, -36, -10, 30, 22, 20)
                .texOffs(0, 95).addBox(-17, -40, -11, 34, 8, 22)
                .texOffs(0, 80).addBox(-12, -42, 2, 24, 12, 12)
                .texOffs(40, 230).addBox(-8, -32, -11.6f, 16, 10, 2)
                .texOffs(40, 230).addBox(-3, -22, -11.2f, 6, 14, 1.5f)
                .texOffs(0, 0).addBox(-13.5f, -8, -9.5f, 27, 10, 19),
                PartPose.offset(0, 2, 0));
        PartDefinition head = r.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 110).addBox(-9, -14, -9, 18, 16, 16)
                .texOffs(0, 50).addBox(-13, -18, -3, 26, 24, 14)
                .texOffs(40, 196).addBox(-2.5f, -4, -16, 5, 12, 8)
                .texOffs(40, 196).addBox(-1.5f, 5, -18.5f, 3, 6, 4)
                .texOffs(40, 230).addBox(-9.5f, -12, -9.6f, 19, 3, 3)
                .texOffs(0, 200).addBox(-7f, -8.5f, -9.4f, 3, 3, 1)
                .texOffs(0, 200).addBox(4f, -8.5f, -9.4f, 3, 3, 1)
                .texOffs(0, 200).addBox(-1.5f, -11.5f, -9.6f, 3, 3, 1)
                .texOffs(16, 200).addBox(-0.6f, -15f, -9.5f, 1.2f, 7, 0.8f),
                PartPose.offset(0, -36, -6));
        for (int s = -1; s <= 1; s += 2) {
            String n = s < 0 ? "r" : "l";
            horn(head, "horn_" + n, s, s * 8f, -11f, -2f, 6.5f, 5f, 9, 2.4f, -1.1f, 40, 196);
            horn(head, "horn2_" + n, s, s * 6f, -13f, 1f, 4f, 4.2f, 6, 1.6f, -1.5f, 40, 196);
            for (int j = 0; j < 5; j++) {
                head.addOrReplaceChild("spike_" + n + j, CubeListBuilder.create().texOffs(40, 196)
                                .addBox(-1.5f, -18 - j, -1.5f, 3, 18 + j * 2, 3),
                        PartPose.offsetAndRotation(s * (2 + j * 3f), -13, 3 + j * 1.8f, -0.25f, 0, s * (0.2f + 0.14f * j)));
            }
        }
        return LayerDefinition.create(m, 256, 256);
    }

    // ===================================================================== animation
    @Override
    public void setupAnim(GreatOneBoss e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        int anim = e.getAnim();
        head.yRot = yaw * Mth.DEG_TO_RAD;
        head.xRot = pitch * Mth.DEG_TO_RAD;
        head.zRot = 0;
        body.xRot = 0; body.yRot = 0; body.zRot = 0;
        if (variant == 2) animQuad(anim, limbSwing, limbSwingAmount, age, pitch);
        else animBiped(anim, limbSwing, limbSwingAmount, age, pitch);
    }

    private void animBiped(int anim, float limbSwing, float limbSwingAmount, float age, float pitch) {
        float spd = variant == 3 ? 0.3f : 0.55f;
        float amp = variant == 3 ? 0.9f : 1.2f;
        float sw = Mth.cos(limbSwing * spd) * amp * limbSwingAmount;
        float sway = Mth.cos(age * 0.08f) * 0.03f;
        legL.xRot = sw; legR.xRot = -sw;
        legL.zRot = 0; legR.zRot = 0;
        armL.xRot = -sw * 0.7f; armR.xRot = sw * 0.7f;
        armL.zRot = -0.08f - sway; armR.zRot = 0.08f + sway;
        armL.yRot = 0; armR.yRot = 0;
        if (foreL != null) { foreL.xRot = -0.35f; foreR.xRot = -0.35f; }
        body.xRot = Mth.sin(age * 0.06f) * 0.015f;

        switch (anim) {
            case 1 -> { // ง้างแขน/ตั้งท่า
                float t = Mth.sin(age * 0.9f) * 0.08f;
                armL.xRot = -2.3f + t; armR.xRot = -2.3f - t;
                body.xRot = -0.18f;
                head.xRot -= 0.2f;
                if (foreL != null) { foreL.xRot = -0.3f; foreR.xRot = -0.3f; }
            }
            case 2 -> { // พุ่งชน
                body.xRot = 0.55f;
                head.xRot += 0.35f;
                armL.xRot = 0.9f; armR.xRot = 0.9f;
                legL.xRot = Mth.cos(age * 1.2f) * 0.9f; legR.xRot = -legL.xRot;
            }
            case 3 -> { // กระทืบเท้า
                float c = Mth.sin(age * 0.35f);
                armL.xRot = -1.2f; armR.xRot = -1.2f; armL.zRot = -0.6f; armR.zRot = 0.6f;
                legL.xRot = c > 0 ? -1.1f * c : 0; legR.xRot = c < 0 ? 1.1f * c : 0;
                head.xRot -= 0.15f;
            }
            case 4 -> { // คำราม
                armL.zRot = -1.5f; armR.zRot = 1.5f; armL.xRot = -0.2f; armR.xRot = -0.2f;
                head.xRot = -0.55f; body.xRot = -0.25f;
            }
            case 5 -> { // รวบรวมพลัง
                float sh = Mth.sin(age * 2.2f) * 0.06f;
                armL.xRot = -3.0f + sh; armR.xRot = -3.0f - sh; armL.zRot = -0.35f; armR.zRot = 0.35f;
                head.xRot = -0.5f; body.xRot = -0.12f;
                if (foreL != null) { foreL.xRot = -0.2f; foreR.xRot = -0.2f; }
            }
            case 6 -> { // ฟาดกรงเล็บ
                float sw2 = age * 1.05f;
                armR.xRot = -1.9f + Mth.sin(sw2) * 1.7f;
                armL.xRot = -1.9f + Mth.sin(sw2 + Mth.PI) * 1.7f;
                body.yRot = Mth.sin(sw2) * 0.25f;
                if (foreL != null) { foreL.xRot = -1.2f; foreR.xRot = -1.2f; }
            }
            default -> {
                if (attackTime > 0) {
                    float a = Mth.sin(attackTime * Mth.PI);
                    armR.xRot = -2.2f * a; armL.xRot = -2.0f * a;
                    body.yRot = Mth.sin(Mth.sqrt(attackTime) * Mth.TWO_PI) * 0.2f;
                }
            }
        }
    }

    private void animQuad(int anim, float limbSwing, float limbSwingAmount, float age, float pitch) {
        float sw = Mth.cos(limbSwing * 0.6662f) * 1.3f * limbSwingAmount;
        legFL.xRot = sw; legBR.xRot = sw; legFR.xRot = -sw; legBL.xRot = -sw;
        tail.xRot = 0.5f + Mth.sin(age * 0.1f) * 0.1f;
        tail.yRot = Mth.sin(age * 0.07f) * 0.3f;

        switch (anim) {
            case 1 -> { // ตะกุยพื้น
                head.xRot = pitch * Mth.DEG_TO_RAD + 0.55f;
                legFL.xRot = -1.0f + Mth.sin(age * 1.3f) * 0.7f;
                legFR.xRot = -0.4f;
            }
            case 2 -> { // วิ่งพุ่ง
                head.xRot += 0.5f;
                float g = Mth.cos(age * 1.1f) * 1.1f;
                legFL.xRot = g; legFR.xRot = g; legBL.xRot = -g; legBR.xRot = -g;
            }
            case 3 -> {
                float c = Mth.abs(Mth.sin(age * 0.5f));
                legFL.xRot = -0.5f - 0.9f * c; legFR.xRot = -0.5f - 0.9f * (1 - c);
                head.xRot -= 0.2f;
            }
            case 4, 5 -> {
                head.xRot = -0.5f;
                legFL.xRot = -1.3f; legFR.xRot = -1.3f;
                tail.xRot = 0.9f;
            }
            case 6 -> {
                float s = Mth.sin(age * 1.1f);
                head.xRot += s * 0.5f;
                legFL.xRot = -1.2f * Math.max(0, s); legFR.xRot = -1.2f * Math.max(0, -s);
            }
            default -> {
                if (attackTime > 0) {
                    float a = Mth.sin(attackTime * Mth.PI);
                    head.xRot += -a * 0.6f; legFL.xRot -= a * 1.4f; legFR.xRot -= a * 1.4f;
                }
            }
        }
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        root.render(ps, vc, light, overlay, r, g, b, a);
    }
}
