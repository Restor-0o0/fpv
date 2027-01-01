package org.restor.droneage.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.restor.droneage.entity.AssaultRocketEntity;
import org.restor.droneage.entity.MiniRocketEntity;
import org.restor.droneage.item.ModItems;

/** Renders mini and heavy assault rockets aligned with their flight path. */
public class RocketEntityRenderer extends EntityRenderer<MiniRocketEntity> {
    public RocketEntityRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public net.minecraft.resources.ResourceLocation getTextureLocation(MiniRocketEntity entity) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(org.restor.droneage.DroneAge.MODID, "textures/entity/drone.png");
    }

    @Override
    public void render(MiniRocketEntity entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        net.minecraft.world.phys.Vec3 v = entity.getDeltaMovement();
        float rYaw, rPitch;
        if (v.lengthSqr() < 1.0e-6) {
            rYaw = entity.getYRot();
            rPitch = entity.getXRot();
        } else {
            double l = v.length();
            double wx = -v.x / l, wy = -v.y / l, wz = -v.z / l;
            rYaw = (float) Math.toDegrees(Math.atan2(wx, wz));
            rPitch = (float) -Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, wy))));
        }
        boolean heavy = entity instanceof AssaultRocketEntity;
        float scale = heavy ? 1.35f : 0.95f;
        ItemStack stack = new ItemStack(heavy ? ModItems.ASSAULT_ROCKET.get() : ModItems.MINI_ROCKET.get());
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(rYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(rPitch));
        poseStack.scale(scale, scale, scale);
        poseStack.translate(0.5f, 0.5f, 0.5f);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack,
            ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }
}
