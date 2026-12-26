package org.restor.fpv.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.restor.fpv.entity.ShellCasingEntity;

public class ShellCasingRenderer extends EntityRenderer<ShellCasingEntity, ShellCasingRenderer.State> {
    public static class State extends EntityRenderState {
        float spin;
    }

    public ShellCasingRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ShellCasingEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.spin = (entity.tickCount + partialTick) * 37.0f;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        SubmitBuffers buffer = new SubmitBuffers(collector);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(state.spin));
        poseStack.mulPose(Axis.XP.rotationDegrees(state.spin * 0.71f));
        poseStack.scale(0.16f, 0.16f, 0.16f);
        buffer.item(new ItemStack(Items.GOLD_NUGGET), ItemDisplayContext.NONE, poseStack, state.lightCoords, null);
        poseStack.popPose();
        buffer.flush();
        super.submit(state, poseStack, collector, camera);
    }
}
