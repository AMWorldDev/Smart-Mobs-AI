package com.smartanimals.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.smartanimals.client.SmartAnimalsClientConfig;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.Map;

public final class MobAlertRenderer3D {

    private MobAlertRenderer3D() {
    }

    private static final float CELL = 0.035F;

    private static final float DEPTH = 0.022F;

    private static final float INSET = 0.03F;

    private static final float SIDE_OFFSET = 0.30F;

    private static final float UP_OFFSET = 0.45F;

    private static final float BOB_SCALE = 0.012F;

    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(MobAlertRenderer3D::render);
    }

    private static void render(LevelSubmitContext ctx) {
        Map<Integer, MobAlertRenderer.Alert> alerts = MobAlertRenderer.alerts();
        if (alerts.isEmpty()) {
            return;
        }

        SmartAnimalsClientConfig cfg = SmartAnimalsClientConfig.getInstance();
        if (!cfg.isAlertGlyphEnabled()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc == null ? null : mc.level;
        if (level == null || ctx.levelState() == null || ctx.levelState().cameraRenderState == null) {
            return;
        }

        Vec3 cam = ctx.levelState().cameraRenderState.pos;
        float partial = ctx.levelState().worldPartialTicks;
        PoseStack poseStack = ctx.poseStack();
        RenderType renderType = RenderTypes.debugQuads();

        long now = System.currentTimeMillis();
        Iterator<Map.Entry<Integer, MobAlertRenderer.Alert>> it = alerts.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, MobAlertRenderer.Alert> entry = it.next();
            MobAlertRenderer.Alert alert = entry.getValue();

            long age = now - alert.startMs;
            if (age < 0L || age > MobAlertRenderer.DISPLAY_MS) {
                it.remove();
                continue;
            }

            Entity entity = level.getEntity(entry.getKey());
            if (entity == null || entity.isRemoved() || !entity.isAlive()) {
                it.remove();
                continue;
            }

            boolean exclam = alert.glyph == 1;
            if (exclam ? !cfg.isAlertExclamEnabled() : !cfg.isAlertQuestionEnabled()) {
                continue;
            }
            float alpha = MobAlertRenderer.markAlpha(age);
            if (alpha <= 0.004F) {
                continue;
            }

            Vec3 eye = entity.getEyePosition(partial);
            double dx = eye.x - cam.x;
            double dy = eye.y - cam.y;
            double dz = eye.z - cam.z;
            if (dx * dx + dy * dy + dz * dz > MobAlertRenderer.MAX_RANGE_SQR) {
                continue;
            }

            double yawRad = Math.toRadians(ctx.levelState().cameraRenderState.yRot);
            double rx = -Math.cos(yawRad);
            double rz = -Math.sin(yawRad);
            double ax = eye.x + rx * SIDE_OFFSET - cam.x;
            double ay = eye.y + UP_OFFSET
                    + MobAlertRenderer.flightOffset(age, 1) * BOB_SCALE - cam.y;
            double az = eye.z + rz * SIDE_OFFSET - cam.z;

            float faceYaw = (float) Math.toDegrees(Math.atan2(-ax, -az));

            poseStack.pushPose();
            poseStack.translate(ax, ay, az);
            poseStack.rotateDegrees(Axis.YP, faceYaw);

            String[] bitmap = exclam ? MobAlertRenderer.EXCLAIM : MobAlertRenderer.QUESTION;
            int ink = exclam ? MobAlertRenderer.EXCLAIM_INK : MobAlertRenderer.QUESTION_INK;
            int rows = bitmap.length;

            ctx.submitNodeCollector().order(0).submitCustomGeometry(
                    poseStack,
                    renderType,
                    (pose, vertices) -> drawGlyph(vertices, pose, bitmap, rows, ink, alpha)
            );
            poseStack.popPose();
        }
    }

    private static void drawGlyph(VertexConsumer vertices, PoseStack.Pose pose,
                                  String[] bitmap, int rows, int inkRgb, float alpha) {
        float w = MobAlertRenderer.GLYPH_W * CELL;
        float h = rows * CELL;
        float halfW = w * 0.5F;
        float halfH = h * 0.5F;
        float cell = CELL;
        float inset = CELL * INSET;
        float depth = DEPTH;

        int inkR = (inkRgb >> 16) & 0xFF;
        int inkG = (inkRgb >> 8) & 0xFF;
        int inkB = inkRgb & 0xFF;

        for (int py = 0; py < rows; py++) {
            String row = bitmap[py];
            for (int px = 0; px < row.length(); px++) {
                if (row.charAt(px) != '#') {
                    continue;
                }
                float x0 = px * cell - halfW + inset;
                float x1 = (px + 1) * cell - halfW - inset;
                float y0 = (rows - 1 - py) * cell - halfH + inset;
                float y1 = (rows - py) * cell - halfH - inset;
                float z0 = inset;
                float z1 = depth - inset;

                face(vertices, pose, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1,
                        inkR, inkG, inkB, alpha);

                face(vertices, pose, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0,
                        (int) (inkR * 0.72F), (int) (inkG * 0.72F), (int) (inkB * 0.72F), alpha);
                face(vertices, pose, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1,
                        (int) (inkR * 0.72F), (int) (inkG * 0.72F), (int) (inkB * 0.72F), alpha);

                face(vertices, pose, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0,
                        Math.min(255, (int) (inkR * 1.25F)),
                        Math.min(255, (int) (inkG * 1.25F)),
                        Math.min(255, (int) (inkB * 1.25F)), alpha);
                face(vertices, pose, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1,
                        (int) (inkR * 0.5F), (int) (inkG * 0.5F), (int) (inkB * 0.5F), alpha);
            }
        }
    }

    private static void face(VertexConsumer vertices, PoseStack.Pose pose,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             int r, int g, int b, float alpha) {
        int a = (int) (alpha * 255.0F) & 0xFF;
        vertices.addVertex(pose, x0, y0, z0).setColor(r, g, b, a);
        vertices.addVertex(pose, x1, y1, z1).setColor(r, g, b, a);
        vertices.addVertex(pose, x2, y2, z2).setColor(r, g, b, a);
        vertices.addVertex(pose, x3, y3, z3).setColor(r, g, b, a);
    }
}
