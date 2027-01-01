package org.restor.droneage.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.restor.droneage.DroneAge;
import org.restor.droneage.assembly.DroneAssembly;
import org.restor.droneage.assembly.DroneVisual;
import org.restor.droneage.assembly.FrameSpec;
import org.restor.droneage.assembly.MountPoint;
import org.restor.droneage.entity.NpcDroneEntity;

/** NPC drones are real builds, so they render from the same part models as a player drone. */
public class NpcDroneRenderer extends EntityRenderer<NpcDroneEntity> {
    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "textures/entity/drone.png");

    public NpcDroneRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(NpcDroneEntity e, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        super.render(e, entityYaw, partialTick, pose, buffer, packedLight);

        DroneAssembly assembly = e.getAssembly();
        FrameSpec spec = assembly.frameSpec();
        DroneVisual v = DroneVisual.of(spec);

        pose.pushPose();
        pose.translate(0, e.getBbHeight() * 0.5, 0);
        float yaw = Mth.rotLerp(partialTick, e.yBodyRotO, e.yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(180f - yaw));
        // Bank into the turn a little so the AI flight doesn't read as a sliding brick.
        float bank = Mth.clamp((float) e.getDeltaMovement().horizontalDistance() * 55f, 0f, 18f);
        pose.mulPose(Axis.XP.rotationDegrees(-bank));
        pose.scale(v.scale(), v.scale(), v.scale());

        part(assembly.frame, pose, buffer, packedLight, 0, 0, 0, 0, v.frameScale());
        if (spec != null) {
            part(assembly.battery, pose, buffer, packedLight,
                spec.batteryMount().x(), spec.batteryMount().y(), spec.batteryMount().z(), 0, v.batteryScale());
            cameraPart(assembly.camera, pose, buffer, packedLight,
                spec.cameraMount().x(), spec.cameraMount().y(), spec.cameraMount().z(), v.cameraScale());
            part(assembly.module, pose, buffer, packedLight,
                spec.moduleMount().x(), spec.moduleMount().y(), spec.moduleMount().z(), 0, v.moduleScale());
            MountPoint fc = DronePartMounts.FC;
            part(assembly.fc, pose, buffer, packedLight, fc.x(), fc.y(), fc.z(), 0, DronePartMounts.fcScale(v));
            MountPoint vtx = DronePartMounts.VTX;
            part(assembly.vtx, pose, buffer, packedLight, vtx.x(), vtx.y(), vtx.z(), 0, DronePartMounts.vtxScale(v));
            MountPoint fw = DronePartMounts.FIRMWARE;
            part(assembly.firmware, pose, buffer, packedLight, fw.x(), fw.y(), fw.z(), 0,
                DronePartMounts.firmwareScale(v));

            boolean axial = spec.role() == org.restor.droneage.assembly.FrameRole.INTERCEPTOR;
            float spin = (e.tickCount + partialTick) * 45f;
            for (int i = 0; i < spec.motorCount(); i++) {
                MountPoint m = spec.motorMounts().get(i);
                float x = m.x() * v.armSpread();
                float z = m.z() * v.armSpread();
                float propSpin = i % 2 == 0 ? spin : -spin;
                if (axial) {
                    float y = m.y() * v.armSpread();
                    rotorPart(assembly.motors[i], pose, buffer, packedLight, x, y, z, 0, v.motorScale());
                    rotorPart(assembly.props[i], pose, buffer, packedLight,
                        x, y, z - v.propLift(), propSpin, v.propScale());
                    continue;
                }
                part(assembly.motors[i], pose, buffer, packedLight, x, m.y(), z, 0, v.motorScale());
                part(assembly.props[i], pose, buffer, packedLight,
                    x, m.y() + v.propLift(), z, propSpin, v.propScale());
            }
        }
        pose.popPose();
    }

    private void part(ItemStack stack, PoseStack pose, MultiBufferSource buffer,
                      int light, float x, float y, float z, float spinDeg, float scale) {
        if (stack.isEmpty()) return;
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(scale, scale, scale);
        if (spinDeg != 0) pose.mulPose(Axis.YP.rotationDegrees(spinDeg));
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
            light, OverlayTexture.NO_OVERLAY, pose, buffer, null, 0);
        pose.popPose();
    }

    private void cameraPart(ItemStack stack, PoseStack pose, MultiBufferSource buffer,
                            int light, float x, float y, float z, float scale) {
        if (stack.isEmpty()) return;
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.XP.rotationDegrees(22.5f));
        pose.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
            light, OverlayTexture.NO_OVERLAY, pose, buffer, null, 0);
        pose.popPose();
    }

    private void rotorPart(ItemStack stack, PoseStack pose, MultiBufferSource buffer,
                           int light, float x, float y, float z, float spinDeg, float scale) {
        if (stack.isEmpty()) return;
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.XP.rotationDegrees(-90f));
        pose.scale(scale, scale, scale);
        if (spinDeg != 0) pose.mulPose(Axis.YP.rotationDegrees(spinDeg));
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
            light, OverlayTexture.NO_OVERLAY, pose, buffer, null, 0);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(NpcDroneEntity entity) {
        return TEXTURE;
    }
}
