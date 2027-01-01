package org.restor.droneage.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.restor.droneage.entity.CarriedCargoEntity;

public class CarriedCargoRenderer extends EntityRenderer<CarriedCargoEntity> {
    public CarriedCargoRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public net.minecraft.resources.ResourceLocation getTextureLocation(CarriedCargoEntity entity) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
            org.restor.droneage.DroneAge.MODID, "textures/entity/drone.png");
    }

    @Override
    public void render(CarriedCargoEntity cargo, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        ItemStack stack = cargo.getContainerItem();
        if (stack.isEmpty()) return;
        Player carrier = cargo.getVehicle() instanceof Player p ? p : null;
        poseStack.pushPose();
        if (carrier != null) {
            Vec3 view = carrier.getViewVector(1.0f);
            double rot = Math.toRadians(carrier.getYRot());
            Vec3 right = new Vec3(-Math.cos(rot), 0.0, -Math.sin(rot));
            Vec3 hand = carrier.getEyePosition()
                .add(view.scale(0.42)).add(right.scale(0.26)).add(0.0, -0.30, 0.0);
            Vec3 offset = hand.subtract(cargo.position());
            poseStack.translate(offset.x, offset.y, offset.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(-carrier.getYRot()));
            poseStack.mulPose(Axis.XP.rotationDegrees(carrier.getXRot()));
            poseStack.scale(0.55f, 0.55f, 0.55f);
        } else {
            poseStack.translate(0, 0.32, 0);
            poseStack.mulPose(Axis.YP.rotationDegrees(-cargo.getYRot()));
            poseStack.scale(0.55f, 0.55f, 0.55f);
        }
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
            packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
    }
}
