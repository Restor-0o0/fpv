package org.restor.fpv.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.restor.fpv.entity.RoverEntity;
import org.restor.fpv.item.ModItems;

public class RoverRenderer extends EntityRenderer<RoverEntity, RoverRenderer.State> {
    public static class State extends net.minecraft.client.renderer.entity.state.EntityRenderState {
        RoverEntity entity;
    }

    private static final float SCALE = 1.65f;
    private static final float[][] WHEELS = {
        { -6.2f, -3.0f, -4.0f, 1f },   // front-left
        {  6.2f, -3.0f, -4.0f, 1f },   // front-right
        { -6.2f, -3.0f,  4.0f, 0f },   // rear-left
        {  6.2f, -3.0f,  4.0f, 0f },   // rear-right
    };

    private final ItemStack chassisStack;
    private final ItemStack wheelStack;
    private final ItemStack cameraStack;
    private final ItemStack mastStack;
    private final ItemStack basketStack;
    private final ItemStack mountStack;

    public RoverRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.chassisStack = new ItemStack(ModItems.ROVER_CHASSIS.get());
        this.wheelStack = new ItemStack(ModItems.ROVER_WHEEL.get());
        this.cameraStack = new ItemStack(ModItems.ROVER_CAMERA.get());
        this.mastStack = new ItemStack(ModItems.ROVER_MAST.get());
        this.basketStack = new ItemStack(ModItems.ROVER_CARGO_BASKET.get());
        this.mountStack = new ItemStack(ModItems.ROVER_WEAPON_MOUNT.get());
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(RoverEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.entity = entity;
    }

    @Override
    public void submit(State state, PoseStack poseStack, net.minecraft.client.renderer.SubmitNodeCollector collector,
                       net.minecraft.client.renderer.state.CameraRenderState camera) {
        SubmitBuffers buffer = new SubmitBuffers(collector);
        render(state.entity, state.partialTick, poseStack, buffer, state.lightCoords);
        buffer.flush();
        super.submit(state, poseStack, collector, camera);
    }


    // Vanilla item models (chest, trapped/ender chest, barrel, shulker, backpacks) scaled
    // down to fit on the platform or inside the cargo basket.
    private void renderCargoItem(ItemStack stack, PoseStack poseStack, SubmitBuffers buffer,
                                 int packedLight, float cx, float baseY, float cz) {
        if (stack.isEmpty() || !RoverEntity.isOpenable(stack)) return;
        boolean block = stack.getItem() instanceof net.minecraft.world.item.BlockItem;
        float sx = block ? 0.38f : 0.30f;
        float sy = block ? 0.25f : 0.30f;
        float sz = block ? 0.225f : 0.30f;
        float cy = baseY + 8f * sy;
        poseStack.pushPose();
        poseStack.translate((cx - 8f) / 16f, (cy - 8f) / 16f, (cz - 8f) / 16f);
        poseStack.mulPose(Axis.YP.rotationDegrees(180f));
        poseStack.scale(sx, sy, sz);
        buffer.item(stack, poseStack, packedLight);
        poseStack.popPose();
    }

    private void render(RoverEntity entity, float partialTick, PoseStack poseStack,
                        SubmitBuffers buffer, int packedLight) {
        Minecraft mc = Minecraft.getInstance();
        boolean localRider = mc.player != null && mc.player.getVehicle() == entity;
        boolean showMastAssembly = !localRider || org.restor.fpv.assembly.CameraViewState.isExternal();
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        poseStack.pushPose();
        poseStack.translate(0, entity.getBbHeight() / 2.0, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(180f - yaw));
        poseStack.scale(SCALE, SCALE, SCALE);

        poseStack.pushPose();
        float pitch = entity.getBodyPitch();
        float roll = entity.getBodyRoll();
        if (Math.abs(pitch) > 0.01f) poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        if (Math.abs(roll) > 0.01f) poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
        buffer.item(chassisStack, poseStack, packedLight);
        boolean hasModule = entity.hasCargoModule();
        if (hasModule) {
            buffer.item(basketStack, poseStack, packedLight);
            renderCargoItem(entity.getSlotItem(1), poseStack, buffer, packedLight, 8f, 7.58f, 8.25f);
            renderCargoItem(entity.getSlotItem(2), poseStack, buffer, packedLight, 8f, 7.58f, 11.65f);
        } else {
            renderCargoItem(entity.getSlotItem(0), poseStack, buffer, packedLight, 8f, 7.62f, 9.8f);
        }
        if (showMastAssembly) {
            buffer.item(mastStack, poseStack, packedLight);
        }
        if (showMastAssembly) {
            float camYaw = entity.getCamYaw();
            float camPitch = entity.getCamPitch();
            if (org.restor.fpv.assembly.CameraViewState.isExternal()) {
                camYaw = 0f;
                camPitch = 0f;
            } else if (mc.player != null && mc.player.getVehicle() == entity) {
                camYaw = Mth.wrapDegrees(Mth.rotLerp(partialTick, mc.player.yRotO, mc.player.getYRot()) - yaw);
                camPitch = Mth.clamp(Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot()), -85f, 30f);
            }
            poseStack.pushPose();
            poseStack.translate(4.3f / 16.0f, 9.15f / 16.0f, 5.3f / 16.0f);
            if (Math.abs(camYaw) > 0.01f) poseStack.mulPose(Axis.YP.rotationDegrees(-camYaw));
            if (Math.abs(camPitch) > 0.01f) poseStack.mulPose(Axis.XP.rotationDegrees(-camPitch));
            buffer.item(cameraStack, poseStack, packedLight);
            poseStack.popPose();
        }
        if (entity.hasCombatModule()) {
            buffer.item(mountStack, poseStack, packedLight);
            ItemStack wp = entity.getSlotItem(RoverEntity.SLOT_WEAPON);
            if (!wp.isEmpty()) {
                float camYaw = entity.getCamYaw();
                float camPitch = entity.getCamPitch();
                if (org.restor.fpv.assembly.CameraViewState.isExternal()) {
                    camYaw = 0f; camPitch = 0f;
                } else if (mc.player != null && mc.player.getVehicle() == entity) {
                    camYaw = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(partialTick, mc.player.yRotO, mc.player.getYRot()) - yaw),
                        -RoverEntity.MAX_AIM_YAW, RoverEntity.MAX_AIM_YAW);
                    camPitch = Mth.clamp(Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot()),
                        -RoverEntity.MAX_AIM_UP, RoverEntity.MAX_AIM_DOWN);
                }
                boolean pointBlank = wp.getItem().getClass().getName().startsWith("com.vicmatskiv.pointblank.");
                poseStack.pushPose();
                poseStack.translate((5.4f - 8f) / 16f, (11.55f - 8f) / 16f, (10.15f - 8f) / 16f);
                poseStack.mulPose(Axis.YP.rotationDegrees(-camYaw));
                poseStack.mulPose(Axis.XP.rotationDegrees(-camPitch));
                poseStack.scale(0.42f, 0.42f, 0.42f);
                Object taczPrev = beginTaczThirdPerson(wp, mc);
                buffer.item(wp, pointBlank ? net.minecraft.world.item.ItemDisplayContext.GROUND
                    : net.minecraft.world.item.ItemDisplayContext.NONE, poseStack, packedLight, null);
                endTaczThirdPerson(taczPrev);
                poseStack.popPose();
            }
        }
        poseStack.popPose();

        for (float[] w : WHEELS) {
            float spin = w[0] < 0f ? entity.getLeftWheelSpinDegrees(partialTick)
                                   : entity.getRightWheelSpinDegrees(partialTick);
            poseStack.pushPose();
            poseStack.translate(w[0] / 16f, w[1] / 16f, w[2] / 16f);
            if (Math.abs(spin) > 0.01f) poseStack.mulPose(Axis.XP.rotationDegrees(-spin));
            buffer.item(wheelStack, poseStack, packedLight);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private static java.lang.reflect.Field taczCurrentEntityField;
    private static boolean taczFieldResolved;

    private static Object beginTaczThirdPerson(ItemStack stack, Minecraft mc) {
        if (stack.isEmpty() || !stack.getItem().getClass().getName().startsWith("com.tacz.guns.")) return null;
        try {
            if (!taczFieldResolved) {
                taczFieldResolved = true;
                taczCurrentEntityField = Class.forName("com.tacz.guns.client.particle.ThirdPersonMuzzleParticleManager")
                    .getField("currentEntity");
            }
            if (taczCurrentEntityField == null) return null;
            Object prev = taczCurrentEntityField.get(null);
            taczCurrentEntityField.set(null, mc.player);
            return prev;
        } catch (Throwable ignored) { return null; }
    }

    private static void endTaczThirdPerson(Object prev) {
        try { if (taczCurrentEntityField != null) taczCurrentEntityField.set(null, prev); } catch (Throwable ignored) {}
    }
}
