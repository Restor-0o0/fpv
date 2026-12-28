package org.restor.fpv.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.restor.fpv.entity.AssaultRocketEntity;
import org.restor.fpv.item.ModItems;

/** Renders the heavy assault rocket aligned with its flight path. */
public class RocketEntityRenderer extends EntityRenderer<AssaultRocketEntity> {
    public RocketEntityRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public net.minecraft.resources.ResourceLocation getTextureLocation(AssaultRocketEntity entity) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(org.restor.fpv.Fpv.MODID, "textures/entity/drone.png");
    }

    @Override
    public void render(AssaultRocketEntity entity, float yaw, float partialTick, PoseStack poseStack,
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
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(rYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(rPitch));
        poseStack.scale(1.35f, 1.35f, 1.35f);
        poseStack.translate(0.5f, 0.5f, 0.5f);
        Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(ModItems.ASSAULT_ROCKET.get()),
            ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }
}
