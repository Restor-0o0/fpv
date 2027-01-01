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
import org.restor.droneage.entity.MineEntity;
import org.restor.droneage.item.ModItems;

public class MineRenderer extends EntityRenderer<MineEntity> {
    public MineRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public net.minecraft.resources.ResourceLocation getTextureLocation(MineEntity entity) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
            org.restor.droneage.DroneAge.MODID, "textures/entity/drone.png");
    }

    @Override
    public void render(MineEntity entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        ItemStack stack = new ItemStack(entity.isAntiTank() ? ModItems.MINE_AT.get() : ModItems.MINE_AP.get());
        poseStack.pushPose();
        poseStack.translate(0.0, 0.36, 0.0);
        poseStack.scale(0.85f, 0.85f, 0.85f);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
            packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }
}
