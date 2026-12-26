package org.restor.fpv.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.restor.fpv.entity.CarriedCargoEntity;

public class CarriedCargoRenderer extends EntityRenderer<CarriedCargoEntity, CarriedCargoRenderer.State> {
    public static class State extends net.minecraft.client.renderer.entity.state.EntityRenderState {
        CarriedCargoEntity entity;
    }

    public CarriedCargoRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CarriedCargoEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.entity = entity;
    }

    @Override
    public void submit(State state, PoseStack poseStack, net.minecraft.client.renderer.SubmitNodeCollector collector,
                       net.minecraft.client.renderer.state.level.CameraRenderState camera) {
        CarriedCargoEntity cargo = state.entity;
        if (cargo != null) {
            SubmitBuffers buffer = new SubmitBuffers(collector);
            render(cargo, poseStack, buffer, state.lightCoords);
            buffer.flush();
        }
        super.submit(state, poseStack, collector, camera);
    }

    private void render(CarriedCargoEntity cargo, PoseStack poseStack, SubmitBuffers buffer, int light) {
        ItemStack stack = cargo.getContainerItem();
        if (stack.isEmpty()) return;
        Player carrier = cargo.getVehicle() instanceof Player p ? p : null;
        poseStack.pushPose();
        if (carrier != null) {
            Vec3 view = carrier.getViewVector(1.0f);
            double yaw = Math.toRadians(carrier.getYRot());
            Vec3 right = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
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
        buffer.item(stack, ItemDisplayContext.NONE, poseStack, light, null);
        poseStack.popPose();
    }
}
