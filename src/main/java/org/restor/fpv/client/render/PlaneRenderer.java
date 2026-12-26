package org.restor.fpv.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.restor.fpv.Config;
import org.restor.fpv.Fpv;
import org.restor.fpv.assembly.DroneVisual;
import org.restor.fpv.assembly.FrameSpec;
import org.restor.fpv.assembly.MountPoint;
import org.restor.fpv.assembly.PlaneProfiles;
import org.restor.fpv.entity.PlaneEntity;
import org.restor.fpv.item.ModItems;

public class PlaneRenderer extends EntityRenderer<PlaneEntity, PlaneRenderer.State> {
    public static class State extends net.minecraft.client.renderer.entity.state.EntityRenderState {
        PlaneEntity entity;
    }

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Fpv.MODID, "textures/entity/plane.png");
    private static final double FAR_RENDER_DISTANCE_SQR = 2048.0 * 2048.0;
    public static final float MODEL_SCALE = 1.95f;

    private final java.util.Map<Item, ItemStack> models = new java.util.IdentityHashMap<>();

    public PlaneRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public boolean shouldRender(PlaneEntity entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double camX, double camY, double camZ, float partialTicks) {
        if (entity instanceof org.restor.fpv.entity.KamikazeWingEntity) {
            double dx = entity.getX() - camX;
            double dy = entity.getY() - camY;
            double dz = entity.getZ() - camZ;
            if (dx * dx + dy * dy + dz * dz < FAR_RENDER_DISTANCE_SQR) return true;
        }
        return super.shouldRender(entity, frustum, camX, camY, camZ, partialTicks);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PlaneEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.entity = entity;
    }

    @Override
    public void submit(State state, PoseStack poseStack, net.minecraft.client.renderer.SubmitNodeCollector collector,
                       net.minecraft.client.renderer.state.level.CameraRenderState camera) {
        SubmitBuffers buffer = new SubmitBuffers(collector);
        render(state.entity, state.partialTick, poseStack, buffer, state.lightCoords);
        buffer.flush();
        super.submit(state, poseStack, collector, camera);
    }

    private void render(PlaneEntity entity, float partialTick, PoseStack poseStack,
                        SubmitBuffers buffer, int packedLight) {
        Minecraft mc = Minecraft.getInstance();
        boolean fpvSelf = mc.getCameraEntity() != null
            && (mc.getCameraEntity() == entity || mc.getCameraEntity().getVehicle() == entity)
            && mc.options.getCameraType() == CameraType.FIRST_PERSON;
        if (fpvSelf && !Config.FPV_PROPS_IN_VIEW.get() && !org.restor.fpv.assembly.CameraViewState.isExternal()) return;
        PlaneProfiles.Profile profile = PlaneProfiles.of(entity);
        FrameSpec spec = profile.frame();
        if (spec == null) return;
        Quaternionf q = DroneRenderer.planeOrientation(entity, partialTick);

        if (fpvSelf) {
            float modelScale = MODEL_SCALE * entity.getModelScale()
                * Config.FPV_PROPS_SCALE.get().floatValue();
            MountPoint viewMount = org.restor.fpv.assembly.CameraViewState.isExternal()
                ? DroneRenderer.externalViewMount(entity, true, modelScale)
                : DroneRenderer.fpvViewMount(spec);
            poseStack.pushPose();
            DroneRenderer.applyFpvModelViewPose(poseStack, entity, partialTick, q, modelScale, viewMount);
            buffer.item(modelStack(entity), poseStack, packedLight);
            renderExtras(entity, partialTick, poseStack, buffer, packedLight, true);
            poseStack.popPose();
            return;
        }

        poseStack.pushPose();
        poseStack.translate(0, entity.getBbHeight() / 2, 0);
        poseStack.rotate(q);
        float scale = MODEL_SCALE * entity.getModelScale();
        poseStack.scale(scale, scale, scale);
        buffer.item(modelStack(entity), poseStack, packedLight);
        renderExtras(entity, partialTick, poseStack, buffer, packedLight, false);
        poseStack.popPose();
    }

    /**
     * Renders moving parts (propeller, camera pod for modular airframes) inside the oriented,
     * model-scaled pose. The ready-made plane models use this to spin their propeller.
     */
    protected void renderExtras(PlaneEntity entity, float partialTick, PoseStack poseStack,
                                SubmitBuffers buffer, int packedLight, boolean selfView) {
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
    protected void renderPropeller(ItemStack prop, PoseStack poseStack, SubmitBuffers buffer,
                                   int light, MountPoint mount, float spinDeg, float scale, boolean flip) {
        if (prop.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(mount.x(), mount.y(), mount.z());
        poseStack.scale(scale, scale, scale);
        if (flip) poseStack.rotate(Axis.YP.rotationDegrees(180f));
        if (spinDeg != 0f) poseStack.rotate(Axis.ZP.rotationDegrees(spinDeg));
        buffer.item(prop, poseStack, light);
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
}
