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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.restor.droneage.entity.RobotUnitEntity;

/** Renders a robot from its Blockbench item model with a light walk bob. */
public class RobotRenderer<T extends RobotUnitEntity> extends EntityRenderer<T> {
    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(org.restor.droneage.DroneAge.MODID, "textures/entity/drone.png");
    private final ItemStack modelStack;
    private final float scale;

    public RobotRenderer(EntityRendererProvider.Context ctx, Item modelItem, float scale) {
        super(ctx);
        this.modelStack = new ItemStack(modelItem);
        this.scale = scale;
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
        pose.pushPose();
        float yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(180f - yaw));
        float walk = entity.walkAnimation.position(partialTick);
        float bob = Mth.sin(walk * 2.0f) * 0.025f;
        float roll = Mth.sin(walk) * 1.8f;
        // Item models are centred on (0.5, 0.5, 0.5); lift by 0.5 model units so feet sit on y=0.
        pose.translate(0, 0.5f + bob, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(roll));
        pose.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(modelStack, ItemDisplayContext.NONE,
            packedLight, OverlayTexture.NO_OVERLAY, pose, buffer, null, 0);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return TEXTURE;
    }
}
