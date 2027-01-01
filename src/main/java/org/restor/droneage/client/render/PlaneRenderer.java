package org.restor.droneage.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.restor.droneage.Config;
import org.restor.droneage.DroneAge;
import org.restor.droneage.assembly.DroneVisual;
import org.restor.droneage.assembly.FrameSpec;
import org.restor.droneage.assembly.MountPoint;
import org.restor.droneage.assembly.PlaneProfiles;
import org.restor.droneage.entity.PlaneEntity;
import org.restor.droneage.item.ModItems;

public class PlaneRenderer extends EntityRenderer<PlaneEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "textures/entity/plane.png");
    private static final double FAR_RENDER_DISTANCE_SQR = 2048.0 * 2048.0;
    public static final float MODEL_SCALE = 1.95f;

    private final java.util.Map<Item, ItemStack> models = new java.util.IdentityHashMap<>();

    public PlaneRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public boolean shouldRender(PlaneEntity entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double camX, double camY, double camZ) {
        if (entity instanceof org.restor.droneage.entity.KamikazeWingEntity) {
            double dx = entity.getX() - camX;
            double dy = entity.getY() - camY;
            double dz = entity.getZ() - camZ;
            if (dx * dx + dy * dy + dz * dz < FAR_RENDER_DISTANCE_SQR) return true;
        }
        return super.shouldRender(entity, frustum, camX, camY, camZ);
    }

    @Override
    public void render(PlaneEntity entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        Minecraft mc = Minecraft.getInstance();
        boolean fpvSelf = mc.getCameraEntity() != null
            && (mc.getCameraEntity() == entity || mc.getCameraEntity().getVehicle() == entity)
            && mc.options.getCameraType() == CameraType.FIRST_PERSON;
        if (fpvSelf && !Config.FPV_PROPS_IN_VIEW.get() && !org.restor.droneage.assembly.CameraViewState.isExternal()) return;

        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
        PlaneProfiles.Profile profile = PlaneProfiles.of(entity);
        FrameSpec spec = profile.frame();
        if (spec == null) return;
        Quaternionf q = DroneRenderer.planeOrientation(entity, partialTick);

        if (fpvSelf) {
            float modelScale = MODEL_SCALE * entity.getModelScale()
                * Config.FPV_PROPS_SCALE.get().floatValue();
            MountPoint viewMount = org.restor.droneage.assembly.CameraViewState.isExternal()
                ? DroneRenderer.externalViewMount(entity, true, modelScale)
                : DroneRenderer.fpvViewMount(spec);
            poseStack.pushPose();
            DroneRenderer.applyFpvModelViewPose(poseStack, entity, partialTick, q, modelScale, viewMount);
            MultiBufferSource clipped = org.restor.droneage.assembly.CameraViewState.isExternal()
                ? buffer : DroneRenderer.nearClipSource(buffer, poseStack, viewMount, 0.020f, modelScale);
            mc.getItemRenderer().renderStatic(modelStack(entity), ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, clipped, null, 0);
            renderExtras(entity, partialTick, poseStack, clipped, packedLight, true);
            poseStack.popPose();
            return;
        }

        poseStack.pushPose();
        poseStack.translate(0, entity.getBbHeight() / 2, 0);
        poseStack.mulPose(q);
        float scale = MODEL_SCALE * entity.getModelScale();
        poseStack.scale(scale, scale, scale);
        mc.getItemRenderer().renderStatic(modelStack(entity), ItemDisplayContext.NONE,
            packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        renderExtras(entity, partialTick, poseStack, buffer, packedLight, false);
        poseStack.popPose();
    }

    /**
     * Renders moving parts (propeller, camera pod for modular airframes) inside the oriented,
     * model-scaled pose. The ready-made plane models use this to spin their propeller.
     */
    protected void renderExtras(PlaneEntity entity, float partialTick, PoseStack poseStack,
                                MultiBufferSource buffer, int packedLight, boolean selfView) {
        PlaneProfiles.Profile profile = PlaneProfiles.of(entity);
        FrameSpec spec = profile.frame();
        if (spec == null || profile.motor() == null || profile.prop() == null) return;
        ItemStack prop = profile.propStack();
        if (prop.isEmpty()) return;
        ItemStack cached = cachedStack(prop.getItem());
        MountPoint mount = spec.motorMounts().get(0);
        float rpm = DroneRenderer.planeRpm(entity, profile.motor(), profile.battery());
        float spin = DroneRenderer.planePropSpinDegrees(entity, 0, partialTick, rpm);
        boolean pusher = mount.z() > 0f;
        renderPropeller(cached, poseStack, buffer, packedLight, mount, spin,
            DroneVisual.of(spec).propScale() * 0.8f, pusher);
    }

    /** Renders one spinning propeller model around its thrust axis (Z in plane model space). */
    protected void renderPropeller(ItemStack prop, PoseStack poseStack, MultiBufferSource buffer,
                                   int light, MountPoint mount, float spinDeg, float scale, boolean flip) {
        if (prop.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(mount.x(), mount.y(), mount.z());
        poseStack.scale(scale, scale, scale);
        if (flip) poseStack.mulPose(Axis.YP.rotationDegrees(180f));
        if (spinDeg != 0f) poseStack.mulPose(Axis.ZP.rotationDegrees(spinDeg));
        Minecraft.getInstance().getItemRenderer().renderStatic(prop, ItemDisplayContext.NONE,
            light, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
    }

    protected ItemStack cachedStack(Item item) {
        return models.computeIfAbsent(item, ItemStack::new);
    }

    private ItemStack modelStack(PlaneEntity entity) {
        Item item = entity.getModelItem();
        if (item == null) item = ModItems.PLANE.get();
        return cachedStack(item);
    }

    @Override
    public ResourceLocation getTextureLocation(PlaneEntity entity) {
        return TEXTURE;
    }
}
