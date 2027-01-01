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
import net.minecraft.world.item.Items;
import org.restor.droneage.entity.ShellCasingEntity;

public class ShellCasingRenderer extends EntityRenderer<ShellCasingEntity> {
    public ShellCasingRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public net.minecraft.resources.ResourceLocation getTextureLocation(ShellCasingEntity entity) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
            org.restor.droneage.DroneAge.MODID, "textures/entity/drone.png");
    }

    @Override
    public void render(ShellCasingEntity entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        float spin = (entity.tickCount + partialTick) * 37.0f;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.mulPose(Axis.XP.rotationDegrees(spin * 0.71f));
        poseStack.scale(0.16f, 0.16f, 0.16f);
        Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(Items.GOLD_NUGGET),
            ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }
}
