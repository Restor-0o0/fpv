package org.restor.droneage.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.restor.droneage.assembly.DroneAssembly;
import org.restor.droneage.assembly.DroneVisual;
import org.restor.droneage.assembly.FrameSpec;
import org.restor.droneage.assembly.ModularDroneEntity;
import org.restor.droneage.Config;
import org.restor.droneage.assembly.MountPoint;
import org.restor.droneage.entity.DroneEntity;

/**
 * Composes the drone visual from the PART ITEM MODELS: the frame model is rendered
 * at the entity center and every installed component's model at its FrameSpec mount
 * point. Give a part a 3D Blockbench model (assets/fpv/models/item/<part>.json) and
 * it is rendered assembled — no code changes needed.
 */
public class ModularDroneRenderer extends EntityRenderer<ModularDroneEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("droneage", "textures/entity/drone.png");

    public ModularDroneRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(ModularDroneEntity entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        Minecraft mc = Minecraft.getInstance();
        boolean fpvSelf = mc.getCameraEntity() != null
            && (mc.getCameraEntity() == entity || mc.getCameraEntity().getVehicle() == entity)
            && mc.options.getCameraType() == net.minecraft.client.CameraType.FIRST_PERSON;

        DroneAssembly assembly = entity.getAssembly();
        FrameSpec spec = assembly.frameSpec();

        if (fpvSelf) {
            if ((!Config.FPV_PROPS_IN_VIEW.get() && !org.restor.droneage.assembly.CameraViewState.isExternal()) || spec == null) return;
            DroneVisual v = DroneVisual.of(spec);
            float modelScale = v.scale() * Config.FPV_PROPS_SCALE.get().floatValue();
            MountPoint viewMount = org.restor.droneage.assembly.CameraViewState.isExternal()
                ? DroneRenderer.externalViewMount(entity, false, modelScale)
                : DroneRenderer.fpvViewMount(spec);
            float nearRadius = spec.isHeavyLift() ? 0.06f : spec.isTailsitter() ? 0.015f : 0.11f;
            poseStack.pushPose();
            DroneRenderer.applyFpvModelViewPose(poseStack, entity, partialTick,
                DroneRenderer.modelOrientation(entity, partialTick), modelScale, viewMount);
            MultiBufferSource clipped = org.restor.droneage.assembly.CameraViewState.isExternal()
                ? buffer : DroneRenderer.nearClipSource(buffer, poseStack, viewMount, nearRadius, modelScale);
            renderAssembly(entity, assembly, spec, poseStack, clipped, packedLight, partialTick, true);
            poseStack.popPose();
            return;
        }

        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);

        poseStack.pushPose();
        poseStack.translate(0, entity.getBbHeight() / 2, 0);
        Quaternionf q = new Quaternionf(modelQuat(entity.yRotO, entity.xRotO, entity.getPrevRoll()))
            .slerp(modelQuat(entity.getYRot(), entity.getXRot(), entity.getRoll()), partialTick);
        poseStack.mulPose(q);
        if (spec != null && spec.isTailsitter()) {
            poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90));
        }
        float s = DroneVisual.of(spec).scale();
        poseStack.scale(s, s, s);
        renderAssembly(entity, assembly, spec, poseStack, buffer, packedLight, partialTick, false);
        poseStack.popPose();
    }

    /** Draws the assembled drone. */
    private void renderAssembly(ModularDroneEntity entity, DroneAssembly assembly, FrameSpec spec,
                                 PoseStack poseStack, MultiBufferSource buffer, int packedLight, float partialTick,
                                 boolean selfView) {
        DroneVisual v = DroneVisual.of(spec);
        FrameModels.render(assembly.frame, poseStack, buffer, packedLight, v.frameScale());
        if (spec == null) return;
        if (!selfView || org.restor.droneage.assembly.CameraViewState.isExternal()) {
            renderPart(assembly.battery, poseStack, buffer, packedLight,
                spec.batteryMount().x(), spec.batteryMount().y(), spec.batteryMount().z(), 0, v.batteryScale());
            renderCameraPart(assembly.camera, poseStack, buffer, packedLight,
                spec.cameraMount().x(), spec.cameraMount().y(), spec.cameraMount().z(), v.cameraScale());
        }
        if (!selfView || org.restor.droneage.assembly.CameraViewState.isExternal()) {
            renderPart(assembly.module, poseStack, buffer, packedLight,
                spec.moduleMount().x(), spec.moduleMount().y(), spec.moduleMount().z(), 0, v.moduleScale());
            renderPart(assembly.fc, poseStack, buffer, packedLight,
                DronePartMounts.FC.x(), DronePartMounts.FC.y(), DronePartMounts.FC.z(), 0,
                DronePartMounts.fcScale(v));
            renderPart(assembly.vtx, poseStack, buffer, packedLight,
                DronePartMounts.VTX.x(), DronePartMounts.VTX.y(), DronePartMounts.VTX.z(), 0,
                DronePartMounts.vtxScale(v));
            renderPart(assembly.firmware, poseStack, buffer, packedLight,
                DronePartMounts.FIRMWARE.x(), DronePartMounts.FIRMWARE.y(), DronePartMounts.FIRMWARE.z(), 0,
                DronePartMounts.firmwareScale(v));
        }

        boolean axial = spec.role() == org.restor.droneage.assembly.FrameRole.INTERCEPTOR;
        for (int i = 0; i < spec.motorCount(); i++) {
            MountPoint m = spec.motorMounts().get(i);
            float x = m.x() * v.armSpread();
            float z = m.z() * v.armSpread();
            float rpm = DroneRenderer.motorRpm(entity, assembly.motors[i], assembly.battery);
            float spin = DroneRenderer.propSpinDegrees(entity, i, partialTick, rpm);
            if ((i & 1) != 0) spin = 360.0f - spin; // props-out: odd motors spin the other way
            if (axial) {
                float y = m.y() * v.armSpread();
                renderRotorPart(assembly.motors[i], poseStack, buffer, packedLight, x, y, z, 0,
                    v.motorScale());
                renderRotorPart(assembly.props[i], poseStack, buffer, packedLight,
                    x, y, z - v.propLift(), spin, v.propScale());
                continue;
            }
            renderPart(assembly.motors[i], poseStack, buffer, packedLight, x, m.y(), z, 0, v.motorScale());
            renderPart(assembly.props[i], poseStack, buffer, packedLight,
                x, m.y() + v.propLift(), z, spin, v.propScale());
        }
    }

    private void renderPart(ItemStack stack, PoseStack poseStack, MultiBufferSource buffer,
                            int light, float x, float y, float z, float spinDeg, float scale) {
        if (stack.isEmpty()) return;
        poseStack.pushPose();
        boolean rocketPod = stack.is(org.restor.droneage.component.ModComponents.MODULE_ROCKET_POD.get());
        if (rocketPod) {
            scale *= 0.5f;
            y -= 0.34f * scale;
        }
        poseStack.translate(x, y, z);
        poseStack.scale(scale, scale, scale);
        if (spinDeg != 0) {
            poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(spinDeg));
        }
        if (stack.is(org.restor.droneage.component.ModComponents.MODULE_ROCKET_POD.get())) poseStack.translate(0.5f, 0.5f, 0.5f);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
            light, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
    }

    /** Lays a rotor on its side so its thrust axis runs along the fuselage. */
    private void renderRotorPart(ItemStack stack, PoseStack poseStack, MultiBufferSource buffer,
                                 int light, float x, float y, float z, float spinDeg, float scale) {
        if (stack.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
        poseStack.scale(scale, scale, scale);
        if (spinDeg != 0) poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(spinDeg));
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
            light, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
    }

    private void renderCameraPart(ItemStack stack, PoseStack poseStack, MultiBufferSource buffer,
                                  int light, float x, float y, float z, float scale) {
        if (stack.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(22.5f));
        poseStack.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
            light, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
    }

    // Same composition as DroneRenderer: Ry(yaw−180)·Rx(−pitch)·Rz(roll).
    private static Quaternionf modelQuat(float yaw, float pitch, float roll) {
        return new Quaternionf()
            .rotateY((float) Math.toRadians(180f - yaw))
            .rotateX((float) Math.toRadians(-pitch))
            .rotateZ((float) Math.toRadians(-roll));
    }

    @Override
    public ResourceLocation getTextureLocation(ModularDroneEntity entity) {
        return TEXTURE;
    }
}
