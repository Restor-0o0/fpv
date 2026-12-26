package org.restor.fpv.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.item.ItemStack;
import org.restor.fpv.entity.MineEntity;
import org.restor.fpv.item.ModItems;

public class MineRenderer extends EntityRenderer<MineEntity, MineRenderer.State> {
    public static class State extends EntityRenderState {
        boolean antiTank;
    }

    public MineRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MineEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.antiTank = entity.isAntiTank();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        SubmitBuffers buffer = new SubmitBuffers(collector);
        ItemStack stack = new ItemStack(state.antiTank ? ModItems.MINE_AT.get() : ModItems.MINE_AP.get());
        poseStack.pushPose();
        poseStack.translate(0.0, 0.36, 0.0);
        poseStack.scale(0.85f, 0.85f, 0.85f);
        buffer.item(stack, poseStack, state.lightCoords);
        poseStack.popPose();
        buffer.flush();
        super.submit(state, poseStack, collector, camera);
    }
}
