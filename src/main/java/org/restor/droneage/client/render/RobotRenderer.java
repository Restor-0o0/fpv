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

/** Renders a robot from Blockbench item models; the dog uses animated two-segment legs. */
public class RobotRenderer<T extends RobotUnitEntity> extends EntityRenderer<T> {
    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(org.restor.droneage.DroneAge.MODID, "textures/entity/drone.png");
    private static final float[][] DOG_HIPS = {
        {4.0f, 9.7f, 11.7f}, {12.0f, 9.7f, 11.7f},
        {4.0f, 9.7f, 4.4f}, {12.0f, 9.7f, 4.4f}
    };
    private static final float[] DOG_PHASE = {0.0f, Mth.PI, Mth.PI, 0.0f};
    private static final float DOG_THIGH_LEN = 4.6f;
    private static final float DOG_BASE_HIP = 30.0f;
    private static final float DOG_BASE_KNEE = -40.0f;

    private final ItemStack modelStack;
    private final ItemStack bodyStack;
    private final ItemStack upperLegStack;
    private final ItemStack lowerLegStack;
    private final float scale;
    private final boolean quadruped;

    public RobotRenderer(EntityRendererProvider.Context ctx, Item modelItem, float scale) {
        this(ctx, modelItem, null, null, null, scale);
    }

    public RobotRenderer(EntityRendererProvider.Context ctx, Item modelItem,
                         Item bodyItem, Item upperLegItem, Item lowerLegItem, float scale) {
        super(ctx);
        this.modelStack = new ItemStack(modelItem);
        this.bodyStack = bodyItem == null ? ItemStack.EMPTY : new ItemStack(bodyItem);
        this.upperLegStack = upperLegItem == null ? ItemStack.EMPTY : new ItemStack(upperLegItem);
        this.lowerLegStack = lowerLegItem == null ? ItemStack.EMPTY : new ItemStack(lowerLegItem);
        this.quadruped = !bodyStack.isEmpty() && !upperLegStack.isEmpty() && !lowerLegStack.isEmpty();
        this.scale = scale;
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
        pose.pushPose();
        float yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        // Blockbench models are authored facing +Z (south), unlike vanilla mob models (-Z).
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        float walk = entity.walkAnimation.position(partialTick);
        float speed = Mth.clamp((float) (entity.getDeltaMovement().horizontalDistance() * 5.0), 0f, 1f);
        float bob = Mth.sin(walk * 2.0f) * (quadruped ? 0.018f : 0.025f) * Math.max(0.35f, speed);
        float roll = Mth.sin(walk) * (quadruped ? 0.8f : 1.8f) * speed;
        pose.mulPose(Axis.ZP.rotationDegrees(roll));
        pose.scale(scale, scale, scale);
        // Item models are centred on (0.5, 0.5, 0.5); lift so feet sit on entity y=0.
        pose.translate(0f, 0.5f + bob / scale, 0f);
        if (!quadruped) {
            Minecraft.getInstance().getItemRenderer().renderStatic(modelStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, pose, buffer, null, 0);
        } else {
            Minecraft.getInstance().getItemRenderer().renderStatic(bodyStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, pose, buffer, null, 0);
            for (int i = 0; i < 4; i++) {
                float[] hip = DOG_HIPS[i];
                float ph = walk + DOG_PHASE[i];
                float swing = Mth.sin(ph) * 14.0f * speed;
                float kneeBend = Mth.sin(ph + 1.15f) * 10.0f * speed;
                float upperAngle = DOG_BASE_HIP + swing;
                float kneeAngle = DOG_BASE_KNEE + kneeBend;
                pose.pushPose();
                pose.translate((hip[0] - 8f) / 16f, (hip[1] - 8f) / 16f, (hip[2] - 8f) / 16f);
                pose.mulPose(Axis.XP.rotationDegrees(upperAngle));
                Minecraft.getInstance().getItemRenderer().renderStatic(upperLegStack, ItemDisplayContext.NONE,
                    packedLight, OverlayTexture.NO_OVERLAY, pose, buffer, null, 0);
                pose.translate(0f, -DOG_THIGH_LEN / 16f, 0f);
                pose.mulPose(Axis.XP.rotationDegrees(kneeAngle));
                Minecraft.getInstance().getItemRenderer().renderStatic(lowerLegStack, ItemDisplayContext.NONE,
                    packedLight, OverlayTexture.NO_OVERLAY, pose, buffer, null, 0);
                pose.popPose();
            }
        }
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return TEXTURE;
    }
}
