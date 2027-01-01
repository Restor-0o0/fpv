package org.restor.droneage.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.Entity;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.restor.droneage.Config;
import org.restor.droneage.DroneAge;
import org.restor.droneage.assembly.DroneVisual;
import org.restor.droneage.assembly.PlaneProfiles;
import org.restor.droneage.assembly.FrameSpec;
import org.restor.droneage.assembly.FrameSpecs;
import org.restor.droneage.assembly.MountPoint;
import org.restor.droneage.component.ModComponents;
import org.restor.droneage.entity.DroneEntity;
import org.restor.droneage.entity.PlaneEntity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class DroneRenderer extends EntityRenderer<DroneEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "textures/entity/drone.png");
    private static final double FAR_RENDER_DISTANCE_SQR = 1024.0 * 1024.0;
    public DroneRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public boolean shouldRender(DroneEntity entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double camX, double camY, double camZ) {
        if (entity instanceof org.restor.droneage.entity.KamikazeDroneEntity) {
            double dx = entity.getX() - camX;
            double dy = entity.getY() - camY;
            double dz = entity.getZ() - camZ;
            if (dx * dx + dy * dy + dz * dz < FAR_RENDER_DISTANCE_SQR) return true;
        }
        return super.shouldRender(entity, frustum, camX, camY, camZ);
    }

    @Override
    public void render(DroneEntity entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        // First-person self-view draws the whole drone normally in world space; the
        // camera is positioned behind it (DroneEntity.positionRider) so the real model
        // is visible in front of the pilot. Only the drone's own camera item is omitted
        // from the self copy so it cannot block the view.
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        boolean fpvSelf = mc.getCameraEntity() != null
            && (mc.getCameraEntity() == entity || mc.getCameraEntity().getVehicle() == entity)
            && mc.options.getCameraType() == net.minecraft.client.CameraType.FIRST_PERSON;
        if (fpvSelf && !Config.FPV_PROPS_IN_VIEW.get() && !org.restor.droneage.assembly.CameraViewState.isExternal()) return;
        float scale = getScale(entity);
        if (fpvSelf) {
            DefaultBuild sb = defaultBuild(entity);
            DroneVisual sv = sb.visual();
            float modelScale = sv.scale() * Config.FPV_PROPS_SCALE.get().floatValue();
            MountPoint viewMount = org.restor.droneage.assembly.CameraViewState.isExternal()
                ? externalViewMount(entity, false, modelScale) : fpvViewMount(sb.spec);
            float nearRadius = sb.spec.isHeavyLift() ? 0.06f : sb.spec.isTailsitter() ? 0.015f : 0.11f;
            poseStack.pushPose();
            applyFpvModelViewPose(poseStack, entity, partialTick,
                modelOrientation(entity, partialTick), modelScale, viewMount);
            MultiBufferSource clipped = org.restor.droneage.assembly.CameraViewState.isExternal()
                ? buffer : nearClipSource(buffer, poseStack, viewMount, nearRadius, modelScale);
            renderAssembledDrone(entity, poseStack, clipped, packedLight, partialTick, true);
            poseStack.popPose();
            return;
        }

        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);

        poseStack.pushPose();
        poseStack.translate(0, entity.getBbHeight() / 2, 0);

        // Interpolate orientation as one quaternion — per-axis Euler lerps jerk near
        // pitch ±90 where the decomposition flips yaw/roll by 180°.
        Quaternionf q = new Quaternionf(modelQuat(entity.yRotO, entity.xRotO, entity.getPrevRoll()))
            .slerp(modelQuat(entity.getYRot(), entity.getXRot(), entity.getRoll()), partialTick);
        poseStack.mulPose(q);
        if (entity.isTailsitter()) poseStack.mulPose(Axis.XP.rotationDegrees(90));

        poseStack.scale(scale, scale, scale);

        renderAssembledDrone(entity, poseStack, buffer, packedLight, partialTick, fpvSelf);
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        renderPayload(entity, consumer, poseStack, packedLight);

        poseStack.popPose();
    }

    /** World orientation of the drone model (same composition as the world renderer). */
    public static Quaternionf modelOrientation(DroneEntity entity, float partialTick) {
        Quaternionf q = new Quaternionf(modelQuat(entity.yRotO, entity.xRotO, entity.getPrevRoll()))
            .slerp(modelQuat(entity.getYRot(), entity.getXRot(), entity.getRoll()), partialTick);
        if (entity.isTailsitter()) q.rotateX((float) Math.toRadians(90));
        return q;
    }

    /** World orientation of a fixed-wing model (same composition as PlaneRenderer). */
    public static Quaternionf planeOrientation(PlaneEntity entity, float partialTick) {
        if (entity instanceof org.restor.droneage.entity.KamikazeWingEntity wing && wing.isAttackRun()
            && entity.getDeltaMovement().lengthSqr() > 1.0e-4) {
            Vec3 v = entity.getDeltaMovement();
            double len = v.length();
            float vyaw = (float) Math.toDegrees(Math.atan2(-v.x, v.z));
            float vpitch = (float) -Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, v.y / len))));
            return modelQuat(vyaw, vpitch, 0f);
        }
        return new Quaternionf(modelQuat(entity.yRotO, entity.xRotO, entity.getPrevRoll()))
            .slerp(modelQuat(entity.getYRot(), entity.getXRot(), entity.getRoll()), partialTick);
    }

    /**
     * Places a model in camera space around the FPV camera: the model's orientation is its
     * real world orientation, its camera mount is moved onto the camera origin and it is
     * scaled exactly like the world model. Because the game's view matrix still rotates by
     * the actual camera (including gimbals and camera uptilt), the resulting view is exact
     * for every drone, tailsitter and plane without hardcoded angle offsets.
     */
    public static void applyFpvModelViewPose(PoseStack ps, Entity e, float partialTick,
                                             Quaternionf modelOrientation, float modelScale,
                                             MountPoint viewMount) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        Vec3 camPos = mc.gameRenderer.getMainCamera().getPosition();
        double ex = Mth.lerp(partialTick, e.xOld, e.getX());
        double ey = Mth.lerp(partialTick, e.yOld, e.getY());
        double ez = Mth.lerp(partialTick, e.zOld, e.getZ());
        ps.translate(camPos.x - ex, camPos.y - ey, camPos.z - ez);
        ps.mulPose(modelOrientation);
        ps.translate(-viewMount.x() * modelScale, -viewMount.y() * modelScale,
            -viewMount.z() * modelScale);
        ps.scale(modelScale, modelScale, modelScale);
    }


    /** Model-space anchor for the current external recording camera view. */
    public static MountPoint externalViewMount(net.minecraft.world.entity.Entity e, boolean plane, float modelScale) {
        double span = plane && e instanceof org.restor.droneage.entity.PlaneEntity p
            ? 1.95 * p.getModelScale() : e.getBbWidth();
        double[] off = org.restor.droneage.assembly.CameraViewState.localOffset(
            org.restor.droneage.assembly.CameraViewState.get(), plane, span, e.getBbHeight());
        return new MountPoint((float) (off[0] / modelScale), (float) (off[1] / modelScale),
            (float) (off[2] / modelScale));
    }

    /** Camera anchor per frame/model, in model-local, calibrated pixel coordinates. */
    public static MountPoint fpvViewMount(org.restor.droneage.assembly.FrameSpec spec) {
        MountPoint m = spec.cameraMount();
        if (spec.isFixedWing()) {
            // Put the FPV eye ahead of the rounded nose cowl and lens so hull geometry
            // never crosses the near clip plane.
            float y = spec == org.restor.droneage.assembly.FrameSpecs.PLANE_GLIDER ? m.y() - 0.03f : m.y();
            return new MountPoint(m.x(), y, m.z() - 0.17f);
        }
        if (spec.isHeavyLift()) {
            // Hexa/octo carry an underslung camera turret; eye sits just ahead of it.
            return new MountPoint(m.x(), m.y() - 0.02f, m.z() - 0.18f);
        }
        if (spec.isTailsitter()) {
            return m;
        }
        // Small optical offset from the camera mount pivot to the lens: slightly up/back
        // keeps the front prop discs in the lower corners and drops the nose cage behind.
        float forward = Math.max(0.25f, Config.FPV_PROPS_FORWARD.get().floatValue()) / 0.80f;
        float down = Config.FPV_PROPS_DOWN.get().floatValue();
        float yOff = 0.060f + (down + 0.45f) * 0.08f;
        float zOff = 0.050f * forward;
        return new MountPoint(m.x(), m.y() + yOff, m.z() + zOff);
    }

    /** Drops model quads closer than nearRadius to the cockpit camera (prevents clipping walls). */
    public static MultiBufferSource nearClipSource(MultiBufferSource delegate, PoseStack poseStack,
                                                   MountPoint viewMount, float nearRadiusBlocks,
                                                   float modelScale) {
        Matrix4f cameraToLocal = new Matrix4f(poseStack.last().pose()).invert();
        float localRadius = nearRadiusBlocks / Math.max(0.05f, modelScale);
        return new NearClipSource(delegate, cameraToLocal, viewMount, localRadius * localRadius);
    }

    private static final class NearClipSource implements MultiBufferSource {
        private final MultiBufferSource delegate;
        private final Matrix4f cameraToLocal;
        private final MountPoint mount;
        private final float radiusSqr;

        NearClipSource(MultiBufferSource delegate, Matrix4f cameraToLocal, MountPoint mount, float radiusSqr) {
            this.delegate = delegate;
            this.cameraToLocal = cameraToLocal;
            this.mount = mount;
            this.radiusSqr = radiusSqr;
        }

        @Override
        public VertexConsumer getBuffer(RenderType type) {
            return new NearClipConsumer(delegate.getBuffer(type), cameraToLocal, mount, radiusSqr);
        }
    }

    private static final class NearClipConsumer implements VertexConsumer {
        private final VertexConsumer delegate;
        private final Matrix4f cameraToLocal;
        private final MountPoint mount;
        private final float radiusSqr;
        private final Vector3f tmp = new Vector3f();

        NearClipConsumer(VertexConsumer delegate, Matrix4f cameraToLocal, MountPoint mount, float radiusSqr) {
            this.delegate = delegate;
            this.cameraToLocal = cameraToLocal;
            this.mount = mount;
            this.radiusSqr = radiusSqr;
        }

        private boolean keep(PoseStack.Pose pose, BakedQuad quad) {
            int[] v = quad.getVertices();
            for (int base = 0; base < v.length; base += 8) {
                tmp.set(Float.intBitsToFloat(v[base]), Float.intBitsToFloat(v[base + 1]),
                    Float.intBitsToFloat(v[base + 2]));
                pose.pose().transformPosition(tmp);
                cameraToLocal.transformPosition(tmp);
                float dx = tmp.x - mount.x();
                float dy = tmp.y - mount.y();
                float dz = tmp.z - mount.z();
                if (dx * dx + dy * dy + dz * dz < radiusSqr) return false;
            }
            return true;
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float[] colorModulator,
                                float red, float green, float blue, float alpha, int[] packedLight,
                                int packedOverlay, boolean readExistingColor) {
            if (keep(pose, quad)) {
                delegate.putBulkData(pose, quad, colorModulator, red, green, blue, alpha,
                    packedLight, packedOverlay, readExistingColor);
            }
        }

        @Override public VertexConsumer addVertex(float x, float y, float z) { delegate.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { delegate.setColor(r, g, b, a); return this; }
        @Override public VertexConsumer setUv(float u, float v) { delegate.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { delegate.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { delegate.setUv2(u, v); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { delegate.setNormal(x, y, z); return this; }
    }

    /**
     * Actual propeller RPM from the motor KV, pack voltage and spooled throttle.
     * Calibrated against MiniQuadTestBench data for a 2207 ~2450KV motor on 4S with HQ 5x4x3
     * (tested 2425KV: idle ~5.7k, 25% ~10.9k, 50% ~18.6k, 75% ~25.7k, 100% ~31.8k RPM).
     */
    public static float propRpm(float kv, int cells, float throttle, boolean armed) {
        float t = Math.max(0.0f, Math.min(1.0f, throttle));
        if (armed) t = Math.max(t, 0.07f); // ESC idle duty
        if (t <= 0.0f) return 0.0f;
        float loadRatio = 0.102f + 0.714f * t;
        return kv * Math.max(1, cells) * 4.0f * loadRatio;
    }

    public static float motorRpm(ItemStack motorStack, ItemStack batteryStack, float throttle, boolean armed) {
        float kv = 2000.0f;
        int cells = 4;
        if (!motorStack.isEmpty() && motorStack.getItem() instanceof org.restor.droneage.component.ComponentItem ci) {
            kv = ci.getStats().motorKv();
        }
        if (!batteryStack.isEmpty() && batteryStack.getItem() instanceof org.restor.droneage.component.ComponentItem bi) {
            cells = Math.max(1, bi.getStats().batteryCells());
        }
        return propRpm(kv, cells, throttle, armed);
    }

    public static float motorRpm(DroneEntity entity, ItemStack motorStack, ItemStack batteryStack) {
        return motorRpm(motorStack, batteryStack, entity.getVisualThrottle(), entity.isArmed());
    }

    public static float planeRpm(PlaneEntity entity, org.restor.droneage.component.ComponentStats motor,
                                 org.restor.droneage.component.ComponentStats battery) {
        if (motor == null || battery == null) return 0f;
        return propRpm(motor.motorKv(), battery.batteryCells(), entity.getVisualThrottle(), entity.isArmed());
    }

    private static final java.util.Map<Entity, PropAnimation> PROP_ANIMATIONS = new java.util.WeakHashMap<>();

    private static final class PropAnimation {
        final float[] phase = new float[16];
        final double[] lastTime = new double[16];
    }

    /** Integrates prop angle from real RPM with smooth frame-rate independent phase. */
    public static float propSpinDegrees(Entity entity, int slot, float partialTick, float rpm) {
        return propSpinDegrees(entity, slot, partialTick, rpm, 0.015f);
    }

    /** Plane props use a calmer visual rate so the big blades stay out of the way. */
    public static float planePropSpinDegrees(Entity entity, int slot, float partialTick, float rpm) {
        return propSpinDegrees(entity, slot, partialTick, rpm, 0.009f);
    }

    public static float propSpinDegrees(Entity entity, int slot, float partialTick, float rpm, float rate) {
        PropAnimation anim;
        synchronized (PROP_ANIMATIONS) {
            anim = PROP_ANIMATIONS.computeIfAbsent(entity, k -> new PropAnimation());
        }
        int idx = Math.floorMod(slot, anim.phase.length);
        double now = entity.tickCount + partialTick;
        double last = anim.lastTime[idx];
        if (last == 0.0) last = now;
        double dt = now - last;
        if (dt < 0.0) dt = 0.0;
        if (dt > 0.25) dt = 0.25;
        // Real RPM is far above 60 fps. The drone prop model is visually asymmetric and
        // stays readable just below 180 deg/frame. Scale RPM linearly with no low-throttle
        // plateau: idle ~28 deg/frame, 25% ~58, 50% ~99, 75% ~136, 100% ~160 (at 60 fps).
        float visualRpm = Math.min(rpm, 34000.0f);
        double next = anim.phase[idx] + dt * visualRpm * rate;
        next %= 360.0;
        if (next < 0.0) next += 360.0;
        anim.phase[idx] = (float) next;
        anim.lastTime[idx] = now;
        return anim.phase[idx];
    }

    // Same composition the old Axis-based code produced: Ry(yaw−180)·Rx(−pitch)·Rz(roll).
    public static Quaternionf modelQuat(float yaw, float pitch, float roll) {
        return new Quaternionf()
            .rotateY((float) Math.toRadians(180f - yaw))
            .rotateX((float) Math.toRadians(-pitch))
            .rotateZ((float) Math.toRadians(-roll));
    }

    private float getScale(DroneEntity entity) {
        return defaultBuild(entity).visual().scale();
    }

    private void renderAssembledDrone(DroneEntity entity, PoseStack poseStack, MultiBufferSource buffer,
                                      int packedLight, float partialTick, boolean selfView) {
        DefaultBuild build = defaultBuild(entity);
        FrameModels.render(build.frame, poseStack, buffer, packedLight, build.visual().frameScale());
        if (!selfView || org.restor.droneage.assembly.CameraViewState.isExternal()) {
            renderPart(build.flightController, poseStack, buffer, packedLight,
                0, 0.03f, -0.01f, 0, build.visual().electronicsScale());
            renderPart(build.videoTransmitter, poseStack, buffer, packedLight,
                0, 0.04f, 0.12f, 0, build.visual().electronicsScale() * 0.9f);
            renderPart(build.battery, poseStack, buffer, packedLight,
                build.spec.batteryMount().x(), build.spec.batteryMount().y(), build.spec.batteryMount().z(), 0,
                build.visual().batteryScale());
            renderCameraPart(build.camera, poseStack, buffer, packedLight,
                build.spec.cameraMount().x(), build.spec.cameraMount().y(), build.spec.cameraMount().z(),
                build.visual().cameraScale());
            renderPart(build.module, poseStack, buffer, packedLight,
                build.spec.moduleMount().x(), build.spec.moduleMount().y(), build.spec.moduleMount().z(), 0,
                build.visual().moduleScale());
        }

        boolean axial = build.spec.role() == org.restor.droneage.assembly.FrameRole.INTERCEPTOR;
        float rpm = motorRpm(entity, build.motor, build.battery);
        for (int i = 0; i < build.spec.motorCount(); i++) {
            MountPoint m = build.spec.motorMounts().get(i);
            float x = m.x() * build.visual().armSpread();
            float z = m.z() * build.visual().armSpread();
            float spin = propSpinDegrees(entity, i, partialTick, rpm);
            if ((i & 1) != 0) spin = 360.0f - spin; // opposite rotor direction (props-out)
            if (axial) {
                float y = m.y() * build.visual().armSpread();
                renderRotorPart(build.motor, poseStack, buffer, packedLight, x, y, z, 0,
                    build.visual().motorScale());
                renderRotorPart(build.prop, poseStack, buffer, packedLight,
                    x, y, z + build.visual().propLift(), spin,
                    build.visual().propScale());
                continue;
            }
            renderPart(build.motor, poseStack, buffer, packedLight, x, m.y(), z, 0,
                build.visual().motorScale());
            renderPart(build.prop, poseStack, buffer, packedLight,
                x, m.y() + build.visual().propLift(), z, spin,
                build.visual().propScale());
        }
        renderTypeDetails(entity, build, poseStack, buffer, packedLight);
    }

    private void renderPart(ItemStack stack, PoseStack poseStack, MultiBufferSource buffer,
                            int light, float x, float y, float z, float spinDeg) {
        renderPart(stack, poseStack, buffer, light, x, y, z, spinDeg, 1.0f);
    }

    private void renderPart(ItemStack stack, PoseStack poseStack, MultiBufferSource buffer,
                            int light, float x, float y, float z, float spinDeg, float scale) {
        if (stack.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.scale(scale, scale, scale);
        if (spinDeg != 0) poseStack.mulPose(Axis.YP.rotationDegrees(spinDeg));
        net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
            light, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
    }

    /** Lays a rotor on its side so its thrust axis runs along the fuselage. */
    private void renderRotorPart(ItemStack stack, PoseStack poseStack, MultiBufferSource buffer,
                                 int light, float x, float y, float z, float spinDeg, float scale) {
        if (stack.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.XP.rotationDegrees(-90));
        poseStack.scale(scale, scale, scale);
        if (spinDeg != 0) poseStack.mulPose(Axis.YP.rotationDegrees(spinDeg));
        net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
            light, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
    }

    private void renderCameraPart(ItemStack stack, PoseStack poseStack, MultiBufferSource buffer,
                                  int light, float x, float y, float z, float scale) {
        if (stack.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.XP.rotationDegrees(22.5f));
        poseStack.scale(scale, scale, scale);
        net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
            light, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
    }

    private void renderTypeDetails(DroneEntity entity, DefaultBuild build, PoseStack poseStack,
                                   MultiBufferSource buffer, int packedLight) {
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        if (entity instanceof org.restor.droneage.entity.TinyWhoopDroneEntity
            || entity instanceof org.restor.droneage.entity.CinewhoopDroneEntity) {
            float radius = entity instanceof org.restor.droneage.entity.TinyWhoopDroneEntity ? 0.12f : 0.16f;
            for (MountPoint m : build.spec.motorMounts()) {
                renderDuct(consumer, poseStack, packedLight, m.x() * build.visual().armSpread(), m.y() + 0.01f, m.z() * build.visual().armSpread(), radius);
            }
        }
        if (entity instanceof org.restor.droneage.entity.RemoteRacingDroneEntity) {
            Matrix4f mat = poseStack.last().pose();
            renderBox(consumer, mat, packedLight, 0.14f, 0.08f, 0.10f, 0.17f, 0.42f, 0.13f, 0.02f, 0.02f, 0.02f);
            renderBox(consumer, mat, packedLight, -0.17f, 0.08f, 0.10f, -0.14f, 0.34f, 0.13f, 0.02f, 0.02f, 0.02f);
        }
        if (entity instanceof org.restor.droneage.entity.RacingDroneEntity || entity instanceof org.restor.droneage.entity.RemoteRacingDroneEntity) {
            Matrix4f mat = poseStack.last().pose();
            renderBox(consumer, mat, packedLight, -0.10f, 0.11f, -0.02f, 0.10f, 0.13f, 0.02f, 0.03f, 0.03f, 0.03f);
        }
    }

    private static DefaultBuild defaultBuild(DroneEntity entity) {
        if (entity instanceof org.restor.droneage.entity.TinyWhoopDroneEntity) {
            return new DefaultBuild(FrameSpecs.FRAME_TINY_WHOOP,
                new ItemStack(ModComponents.FRAME_TINY_WHOOP.get()),
                new ItemStack(ModComponents.MOTOR_1103_8000.get()),
                new ItemStack(ModComponents.PROP_65MM.get()),
                new ItemStack(ModComponents.BATTERY_1S_300.get()),
                new ItemStack(ModComponents.CAMERA_STANDARD.get()),
                new ItemStack(ModComponents.FC_F411.get()),
                new ItemStack(ModComponents.VTX_25MW.get()),
                ItemStack.EMPTY);
        }
        if (entity instanceof org.restor.droneage.entity.CinewhoopDroneEntity) {
            return new DefaultBuild(FrameSpecs.FRAME_CINEWHOOP,
                new ItemStack(ModComponents.FRAME_CINEWHOOP.get()),
                new ItemStack(ModComponents.MOTOR_1404_4500.get()),
                new ItemStack(ModComponents.PROP_3X2X3.get()),
                new ItemStack(ModComponents.BATTERY_4S_650.get()),
                new ItemStack(ModComponents.CAMERA_WIDE.get()),
                new ItemStack(ModComponents.FC_F411.get()),
                new ItemStack(ModComponents.VTX_200MW.get()),
                ItemStack.EMPTY);
        }
        ItemStack stockModule = entity instanceof org.restor.droneage.entity.KamikazeDroneEntity
            ? new ItemStack(ModComponents.MODULE_WARHEAD.get())
            : new ItemStack(ModComponents.MODULE_PAYLOAD_BAY.get());
        return new DefaultBuild(FrameSpecs.FRAME_5INCH,
            new ItemStack(ModComponents.FRAME_5INCH.get()),
            new ItemStack(ModComponents.MOTOR_2207_2450.get()),
            new ItemStack(ModComponents.PROP_5X4X3.get()),
            new ItemStack(ModComponents.BATTERY_4S_1300.get()),
            new ItemStack(ModComponents.CAMERA_STANDARD.get()),
            new ItemStack(ModComponents.FC_H7.get()),
            new ItemStack(ModComponents.VTX_800MW.get()),
            stockModule);
    }

    private record DefaultBuild(FrameSpec spec, ItemStack frame, ItemStack motor, ItemStack prop,
                                ItemStack battery, ItemStack camera, ItemStack flightController,
                                ItemStack videoTransmitter, ItemStack module) {
        org.restor.droneage.assembly.DroneVisual visual() {
            return org.restor.droneage.assembly.DroneVisual.of(spec);
        }
    }

    private void renderFrame(DroneEntity entity, VertexConsumer consumer, PoseStack poseStack, int packedLight) {
        Matrix4f mat = poseStack.last().pose();
        boolean tiny = entity instanceof org.restor.droneage.entity.TinyWhoopDroneEntity;
        boolean cine = entity instanceof org.restor.droneage.entity.CinewhoopDroneEntity;
        boolean remote = entity instanceof org.restor.droneage.entity.RemoteRacingDroneEntity;
        boolean kamikaze = entity instanceof org.restor.droneage.entity.KamikazeDroneEntity;

        // Central body
        renderBox(consumer, mat, packedLight, -0.22f, -0.08f, -0.18f, 0.22f, 0.08f, 0.22f,
            kamikaze ? 0.18f : 0.12f, kamikaze ? 0.20f : 0.12f, kamikaze ? 0.12f : 0.12f);
        // Top plate and battery strap make the stock quads read as assembled drones.
        renderBox(consumer, mat, packedLight, -0.16f, 0.08f, -0.12f, 0.16f, 0.14f, 0.18f, 0.05f, 0.05f, 0.05f);
        renderBox(consumer, mat, packedLight, -0.06f, 0.14f, -0.16f, 0.06f, 0.18f, 0.20f, 0.8f, 0.12f, 0.08f);

        float al = tiny ? 0.42f : cine ? 0.48f : 0.55f;
        float at = tiny ? 0.025f : 0.04f;

        renderBox(consumer, mat, packedLight, 0.0f, -at, -0.0f, al, at, -al, 0.4f, 0.4f, 0.4f);
        renderBox(consumer, mat, packedLight, -0.0f, -at, -0.0f, -al, at, -al, 0.4f, 0.4f, 0.4f);
        renderBox(consumer, mat, packedLight, 0.0f, -at, 0.0f, al, at, al, 0.4f, 0.4f, 0.4f);
        renderBox(consumer, mat, packedLight, -0.0f, -at, 0.0f, -al, at, al, 0.4f, 0.4f, 0.4f);

        if (cine || tiny) {
            float duct = tiny ? 0.16f : 0.20f;
            renderDuct(consumer, poseStack, packedLight, al, 0.01f, -al, duct);
            renderDuct(consumer, poseStack, packedLight, -al, 0.01f, -al, duct);
            renderDuct(consumer, poseStack, packedLight, al, 0.01f, al, duct);
            renderDuct(consumer, poseStack, packedLight, -al, 0.01f, al, duct);
        }
        if (remote) {
            renderBox(consumer, mat, packedLight, 0.18f, 0.12f, 0.10f, 0.22f, 0.48f, 0.14f, 0.02f, 0.02f, 0.02f);
            renderBox(consumer, mat, packedLight, -0.22f, 0.12f, 0.10f, -0.18f, 0.40f, 0.14f, 0.02f, 0.02f, 0.02f);
        }
    }

    private void renderMotorsAndProps(DroneEntity entity, VertexConsumer consumer, PoseStack poseStack, int packedLight,
                                       float tick, float throttle) {
        float al = entity instanceof org.restor.droneage.entity.TinyWhoopDroneEntity ? 0.42f
            : entity instanceof org.restor.droneage.entity.CinewhoopDroneEntity ? 0.48f : 0.55f;
        float spin = throttle * 40;

        renderMotorAt(consumer, poseStack, packedLight, al, 0, -al, tick, spin, true);
        renderMotorAt(consumer, poseStack, packedLight, -al, 0, -al, tick, spin, false);
        renderMotorAt(consumer, poseStack, packedLight, al, 0, al, tick, spin, false);
        renderMotorAt(consumer, poseStack, packedLight, -al, 0, al, tick, spin, true);
    }

    private void renderDuct(VertexConsumer consumer, PoseStack poseStack, int packedLight,
                            float x, float y, float z, float radius) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        Matrix4f mat = poseStack.last().pose();
        float t = radius * 0.22f;
        renderBox(consumer, mat, packedLight, -radius, -0.025f, -radius, radius, 0.025f, -radius + t, 0.08f, 0.08f, 0.08f);
        renderBox(consumer, mat, packedLight, -radius, -0.025f, radius - t, radius, 0.025f, radius, 0.08f, 0.08f, 0.08f);
        renderBox(consumer, mat, packedLight, -radius, -0.025f, -radius, -radius + t, 0.025f, radius, 0.08f, 0.08f, 0.08f);
        renderBox(consumer, mat, packedLight, radius - t, -0.025f, -radius, radius, 0.025f, radius, 0.08f, 0.08f, 0.08f);
        poseStack.popPose();
    }

    private void renderMotorAt(VertexConsumer consumer, PoseStack poseStack, int packedLight,
                               float x, float y, float z, float tick, float spinRate, boolean cw) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);

        // Motor bell
        Matrix4f mat = poseStack.last().pose();
        renderBox(consumer, mat, packedLight, -0.06f, -0.03f, -0.06f, 0.06f, 0.06f, 0.06f, 0.3f, 0.3f, 0.3f);
        renderBox(consumer, mat, packedLight, -0.08f, 0.02f, -0.08f, 0.08f, 0.03f, 0.08f, 0.25f, 0.25f, 0.25f);

        // Propeller (spinning blur when throttle > 0)
        if (spinRate > 1) {
            float angle = tick * spinRate * (cw ? 1 : -1);
            poseStack.mulPose(Axis.YP.rotationDegrees(angle));
            float pr = 0.2f, pw = 0.015f;
            renderBox(consumer, poseStack.last().pose(), packedLight,
                -pr, 0.04f, -pw, pr, 0.05f, pw, 0.4f, 0.6f, 0.9f);
            renderBox(consumer, poseStack.last().pose(), packedLight,
                -pw, 0.04f, -pr, pw, 0.05f, pr, 0.4f, 0.6f, 0.9f);
        } else {
            // Static props
            renderBox(consumer, poseStack.last().pose(), packedLight,
                -0.15f, 0.04f, -0.01f, 0.15f, 0.05f, 0.01f, 0.4f, 0.6f, 0.9f);
            renderBox(consumer, poseStack.last().pose(), packedLight,
                -0.01f, 0.04f, -0.15f, 0.01f, 0.05f, 0.15f, 0.4f, 0.6f, 0.9f);
        }

        poseStack.popPose();
    }

    private void renderCamera(VertexConsumer consumer, PoseStack poseStack, int packedLight) {
        Matrix4f mat = poseStack.last().pose();
        // Camera on front
        renderBox(consumer, mat, packedLight, -0.05f, 0.03f, -0.25f, 0.05f, 0.08f, -0.18f, 0.1f, 0.1f, 0.1f);
        renderBox(consumer, mat, packedLight, -0.025f, 0.04f, -0.26f, 0.025f, 0.07f, -0.25f, 0.3f, 0.6f, 1.0f);
    }

    private void renderPayload(DroneEntity entity, VertexConsumer consumer, PoseStack poseStack, int packedLight) {
        // The fixed warhead is now the same painted item model used by modular builds.
        // Preset drones with a payload bay still draw their currently loaded charges here.
        if (!(entity instanceof org.restor.droneage.entity.KamikazeDroneEntity)) {
            renderDropCharges(entity, consumer, poseStack, packedLight);
        }
    }

    // Small dark charges strapped under the belly, one per loaded payload (FPV_IDEAS §4).
    private void renderDropCharges(DroneEntity entity, VertexConsumer consumer, PoseStack poseStack, int packedLight) {
        int ammo = entity.getPayloadAmmo();
        if (ammo <= 0) return;
        Matrix4f mat = poseStack.last().pose();
        float startX = -0.06f * (ammo - 1);
        for (int i = 0; i < ammo; i++) {
            float cx = startX + i * 0.12f;
            renderBox(consumer, mat, packedLight, cx - 0.045f, -0.18f, -0.06f, cx + 0.045f, -0.09f, 0.06f,
                0.55f, 0.15f, 0.12f);
        }
    }

    private void renderBox(VertexConsumer consumer, Matrix4f mat, int packedLight,
                           float x1, float y1, float z1, float x2, float y2, float z2,
                           float r, float g, float b) {
        float u1 = 0, v1 = 0, u2 = 1, v2 = 1;

        // Top
        consumer.addVertex(mat, x1, y2, z1).setColor(r, g, b, 1).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 1, 0);
        consumer.addVertex(mat, x2, y2, z1).setColor(r, g, b, 1).setUv(u2, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 1, 0);
        consumer.addVertex(mat, x2, y2, z2).setColor(r, g, b, 1).setUv(u2, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 1, 0);
        consumer.addVertex(mat, x1, y2, z2).setColor(r, g, b, 1).setUv(u1, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 1, 0);

        // Bottom
        consumer.addVertex(mat, x1, y1, z1).setColor(r, g, b, 1).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, -1, 0);
        consumer.addVertex(mat, x1, y1, z2).setColor(r, g, b, 1).setUv(u2, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, -1, 0);
        consumer.addVertex(mat, x2, y1, z2).setColor(r, g, b, 1).setUv(u2, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, -1, 0);
        consumer.addVertex(mat, x2, y1, z1).setColor(r, g, b, 1).setUv(u1, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, -1, 0);

        // Front
        consumer.addVertex(mat, x1, y1, z1).setColor(r, g, b, 1).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 0, -1);
        consumer.addVertex(mat, x2, y1, z1).setColor(r, g, b, 1).setUv(u2, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 0, -1);
        consumer.addVertex(mat, x2, y2, z1).setColor(r, g, b, 1).setUv(u2, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 0, -1);
        consumer.addVertex(mat, x1, y2, z1).setColor(r, g, b, 1).setUv(u1, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 0, -1);

        // Back
        consumer.addVertex(mat, x1, y1, z2).setColor(r, g, b, 1).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 0, 1);
        consumer.addVertex(mat, x1, y2, z2).setColor(r, g, b, 1).setUv(u2, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 0, 1);
        consumer.addVertex(mat, x2, y2, z2).setColor(r, g, b, 1).setUv(u2, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 0, 1);
        consumer.addVertex(mat, x2, y1, z2).setColor(r, g, b, 1).setUv(u1, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(0, 0, 1);

        // Right
        consumer.addVertex(mat, x2, y1, z1).setColor(r, g, b, 1).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(1, 0, 0);
        consumer.addVertex(mat, x2, y1, z2).setColor(r, g, b, 1).setUv(u2, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(1, 0, 0);
        consumer.addVertex(mat, x2, y2, z2).setColor(r, g, b, 1).setUv(u2, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(1, 0, 0);
        consumer.addVertex(mat, x2, y2, z1).setColor(r, g, b, 1).setUv(u1, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(1, 0, 0);

        // Left
        consumer.addVertex(mat, x1, y1, z1).setColor(r, g, b, 1).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(-1, 0, 0);
        consumer.addVertex(mat, x1, y2, z1).setColor(r, g, b, 1).setUv(u2, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(-1, 0, 0);
        consumer.addVertex(mat, x1, y2, z2).setColor(r, g, b, 1).setUv(u2, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(-1, 0, 0);
        consumer.addVertex(mat, x1, y1, z2).setColor(r, g, b, 1).setUv(u1, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLight).setNormal(-1, 0, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(DroneEntity entity) {
        return TEXTURE;
    }
}
