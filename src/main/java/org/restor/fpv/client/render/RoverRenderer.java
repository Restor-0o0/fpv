package org.restor.fpv.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.restor.fpv.entity.RoverEntity;
import org.restor.fpv.item.ModItems;

public class RoverRenderer extends EntityRenderer<RoverEntity> {
    private static final float SCALE = 1.65f;
    private static final float[][] WHEELS = {
        { -6.2f, -3.0f, -4.0f, 1f },
        {  6.2f, -3.0f, -4.0f, 1f },
        { -6.2f, -3.0f,  4.0f, 0f },
        {  6.2f, -3.0f,  4.0f, 0f },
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
    public net.minecraft.resources.ResourceLocation getTextureLocation(RoverEntity entity) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
            org.restor.fpv.Fpv.MODID, "textures/entity/drone.png");
    }


    private void renderCargoItem(ItemStack stack, PoseStack poseStack, MultiBufferSource buffer,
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
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
            packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
    }

    @Override
    public void render(RoverEntity entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        Minecraft mc = Minecraft.getInstance();
        boolean localRider = mc.player != null && mc.player.getVehicle() == entity;
        boolean showMastAssembly = !localRider || org.restor.fpv.assembly.CameraViewState.isExternal();
        float y = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        poseStack.pushPose();
        poseStack.translate(0, entity.getBbHeight() / 2.0, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(180f - y));
        poseStack.scale(SCALE, SCALE, SCALE);

        poseStack.pushPose();
        float pitch = entity.getBodyPitch();
        float roll = entity.getBodyRoll();
        if (Math.abs(pitch) > 0.01f) poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        if (Math.abs(roll) > 0.01f) poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
        Minecraft.getInstance().getItemRenderer().renderStatic(chassisStack, ItemDisplayContext.NONE,
            packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        boolean hasModule = entity.hasCargoModule();
        if (hasModule) {
            Minecraft.getInstance().getItemRenderer().renderStatic(basketStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
            renderCargoItem(entity.getSlotItem(1), poseStack, buffer, packedLight, 8f, 7.58f, 8.25f);
            renderCargoItem(entity.getSlotItem(2), poseStack, buffer, packedLight, 8f, 7.58f, 11.65f);
        } else {
            renderCargoItem(entity.getSlotItem(0), poseStack, buffer, packedLight, 8f, 7.62f, 9.8f);
        }
        if (showMastAssembly) {
            Minecraft.getInstance().getItemRenderer().renderStatic(mastStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        }
        if (showMastAssembly) {
            float camYaw = entity.getCamYaw();
            float camPitch = entity.getCamPitch();
            if (org.restor.fpv.assembly.CameraViewState.isExternal()) {
                camYaw = 0f;
                camPitch = 0f;
            } else if (mc.player != null && mc.player.getVehicle() == entity) {
                camYaw = Mth.wrapDegrees(Mth.rotLerp(partialTick, mc.player.yRotO, mc.player.getYRot()) - y);
                camPitch = Mth.clamp(Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot()), -85f, 30f);
            }
            poseStack.pushPose();
            poseStack.translate(4.3f / 16.0f, 9.15f / 16.0f, 5.3f / 16.0f);
            if (Math.abs(camYaw) > 0.01f) poseStack.mulPose(Axis.YP.rotationDegrees(-camYaw));
            if (Math.abs(camPitch) > 0.01f) poseStack.mulPose(Axis.XP.rotationDegrees(-camPitch));
            Minecraft.getInstance().getItemRenderer().renderStatic(cameraStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
            poseStack.popPose();
        }
        if (entity.hasCombatModule()) {
            Minecraft.getInstance().getItemRenderer().renderStatic(mountStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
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
                // PointBlank layers (muzzle flash, attachments) only render in third-person item
                // contexts. Render its BEWLR as THIRD_PERSON_RIGHT_HAND while keeping the same
                // ground-model transform that seats the gun on the mount, and expose the local
                // player as PointBlank's current living entity for the renderer.
                boolean pointBlank = wp.getItem().getClass().getName().startsWith("com.vicmatskiv.pointblank.");
                poseStack.pushPose();
                poseStack.translate((5.4f - 8f) / 16f, (11.55f - 8f) / 16f, (10.15f - 8f) / 16f);
                poseStack.mulPose(Axis.YP.rotationDegrees(-camYaw));
                poseStack.mulPose(Axis.XP.rotationDegrees(-camPitch));
                poseStack.scale(0.42f, 0.42f, 0.42f);
                if (pointBlank) {
                    renderPointBlankWeapon(wp, poseStack, buffer, packedLight, mc);
                } else {
                    boolean tacz = wp.getItem().getClass().getName().startsWith("com.tacz.guns.");
                    Object taczPrev = beginTaczThirdPerson(wp, mc);
                    Minecraft.getInstance().getItemRenderer().renderStatic(wp, ItemDisplayContext.NONE,
                        packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                    if (tacz) {
                        boolean captured = false;
                        Throwable captureError = null;
                        try {
                            captured = captureTaczMuzzle(poseStack, wp);
                        } catch (Throwable t) {
                            captureError = t;
                        }
                        org.restor.fpv.client.RoverNativeEffects.taCzCaptureResult(captured, captureError);
                    }
                    endTaczThirdPerson(taczPrev);
                }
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
            Minecraft.getInstance().getItemRenderer().renderStatic(wheelStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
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

    private static java.lang.reflect.Field pbCurrentEntityField;
    private static boolean pbFieldResolved;

    private static void renderPointBlankWeapon(ItemStack stack, PoseStack poseStack,
                                               net.minecraft.client.renderer.MultiBufferSource buffer,
                                               int packedLight, Minecraft mc) {
        Object prev = null;
        try {
            if (!pbFieldResolved) {
                pbFieldResolved = true;
                pbCurrentEntityField = Class.forName("com.vicmatskiv.pointblank.client.ClientEventHandler")
                    .getDeclaredField("currentEntityLiving");
                pbCurrentEntityField.setAccessible(true);
            }
            if (pbCurrentEntityField != null) prev = pbCurrentEntityField.get(null);
            if (pbCurrentEntityField != null) pbCurrentEntityField.set(null, mc.player);
        } catch (Throwable ignored) {}

        boolean rendered = false;
        poseStack.pushPose();
        try {
            var itemRenderer = Minecraft.getInstance().getItemRenderer();
            var model = itemRenderer.getModel(stack, null, null, 0);
            model.applyTransform(ItemDisplayContext.GROUND, poseStack, false);
            poseStack.translate(-0.5f, -0.5f, -0.5f);
            net.neoforged.neoforge.client.extensions.common.IClientItemExtensions.of(stack)
                .getCustomRenderer().renderByItem(stack, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                    poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
            rendered = true;
        } catch (Throwable ignored) {
            rendered = false;
        }
        poseStack.popPose();
        try { if (pbCurrentEntityField != null) pbCurrentEntityField.set(null, prev); } catch (Throwable ignored) {}
        if (!rendered) {
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.GROUND,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        }
    }

    /** Runs TaCZ's own third-person muzzle capture after the fallback model render. */
    private static boolean captureTaczMuzzle(PoseStack poseStack, ItemStack stack) throws Exception {
        Class<?> api = Class.forName("com.tacz.guns.api.TimelessAPI");
        Object displayOpt = api.getMethod("getGunDisplay", ItemStack.class).invoke(null, stack);
        if (!(displayOpt instanceof java.util.Optional<?> o) || o.isEmpty()) return false;
        Object display = o.get();
        Object model = display.getClass().getMethod("getGunModel").invoke(display);
        if (model == null) return false;
            Object transform = display.getClass().getMethod("getTransform").invoke(display);
            Object scale = transform == null ? null : transform.getClass().getMethod("getScale").invoke(transform);
            poseStack.pushPose();
            poseStack.translate(-0.5f, -0.5f, -0.5f);
            Class<?> ctxClass = Class.forName("net.minecraft.world.item.ItemDisplayContext");
            Object none = Enum.valueOf(ctxClass.asSubclass(Enum.class), "NONE");
            Class<?> scaleClass = Class.forName("com.tacz.guns.client.resource.pojo.TransformScale");
            Class<?> modelClass = Class.forName("com.tacz.guns.client.model.BedrockGunModel");
            Class.forName("com.tacz.guns.client.renderer.item.GunItemTransforms")
                .getMethod("apply", ctxClass, scaleClass, modelClass, PoseStack.class)
                .invoke(null, none, scale, model, poseStack);
            Class.forName("com.tacz.guns.client.renderer.item.GunItemRendererWrapper")
                .getMethod("captureThirdPersonMuzzle", PoseStack.class, modelClass)
                .invoke(null, poseStack, model);
            poseStack.popPose();
            return true;
    }
}
