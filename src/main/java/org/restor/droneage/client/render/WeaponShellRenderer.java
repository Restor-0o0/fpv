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
import org.restor.droneage.combat.ModGunItem;
import org.restor.droneage.entity.WeaponShellEntity;
import org.restor.droneage.item.ModItems;

/** Renders vehicle-fired shells (AGS / mortar / SAM / MG) aligned with their flight path. */
public class WeaponShellRenderer extends EntityRenderer<WeaponShellEntity> {
    private final ItemStack mortarStack = new ItemStack(ModItems.MORTAR_SHELL.get());
    private final ItemStack agsStack = new ItemStack(ModItems.PROJECTILE_AGS.get());
    private final ItemStack samStack = new ItemStack(ModItems.PROJECTILE_SAM.get());
    private final ItemStack bulletStack = new ItemStack(ModItems.PROJECTILE_BULLET.get());

    public WeaponShellRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public net.minecraft.resources.ResourceLocation getTextureLocation(WeaponShellEntity entity) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
            org.restor.droneage.DroneAge.MODID, "textures/entity/drone.png");
    }

    @Override
    public void render(WeaponShellEntity entity, float yaw, float partialTick, PoseStack poseStack,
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
        ItemStack stack;
        float scale;
        switch (entity.kind()) {
            case MORTAR -> { stack = mortarStack; scale = 0.78f; }
            case AGS -> { stack = agsStack; scale = 0.62f; }
            case SAM -> { stack = samStack; scale = 0.72f; }
            default -> { stack = bulletStack; scale = 0.40f; }
        }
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
