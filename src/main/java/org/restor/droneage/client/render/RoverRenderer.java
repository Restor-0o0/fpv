package org.restor.droneage.client.render;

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
import org.restor.droneage.entity.RoverUnit;
import org.restor.droneage.item.ModItems;

public class RoverRenderer<T extends net.minecraft.world.entity.Entity & RoverUnit> extends EntityRenderer<T> {
    private static final float SCALE = 1.65f;
    private static final float COURIER_LIFT = 0.13f;
    private static final float LID_HINGE_Y = 8.42f;
    private static final float LID_HINGE_Z = 3.0f;
    private static final float[][] COURIER_WHEELS = {
        {3.45f, 1.87f, 3.7f, -1f}, {12.55f, 1.87f, 3.7f, 1f},
        {3.45f, 1.87f, 7.8f, -1f}, {12.55f, 1.87f, 7.8f, 1f},
        {3.45f, 1.87f, 11.9f, -1f}, {12.55f, 1.87f, 11.9f, 1f},
    };
    private static final float[][] WHEELS = {
        { -6.2f, -3.0f, -4.0f, 1f },
        {  6.2f, -3.0f, -4.0f, 1f },
        { -6.2f, -3.0f,  4.0f, 0f },
        {  6.2f, -3.0f,  4.0f, 0f },
    };

    private final ItemStack chassisStack;
    private final ItemStack courierStack;
    private final ItemStack lidStack;
    private final ItemStack courierWheelStack;
    private final ItemStack rocketBaseStack;
    private final ItemStack rocketHeadStack;
    private static final float ROCKET_PIVOT_Y = 9.92f;
    private static final float ROCKET_PIVOT_Z = 6.0f;
    private final ItemStack mortarBaseStack;
    private final ItemStack mortarHeadStack;
    private static final float MORTAR82_PIVOT_Y = 7.30f;
    private static final float MORTAR82_PIVOT_Z = 5.70f;
    private final java.util.Map<net.minecraft.world.item.Item, ItemStack> courierModuleModels =
        new java.util.IdentityHashMap<>();
    private final java.util.Map<net.minecraft.world.item.Item, float[]> courierSharedModules =
        new java.util.IdentityHashMap<>();
    private static final float SHARED_MODULE_SCALE = 0.35f;
    private static final java.util.Map<Integer, Float> LID_OPEN = new java.util.concurrent.ConcurrentHashMap<>();
    private final ItemStack trackedHullStack;
    private final ItemStack boatHullStack;
    private final ItemStack wheelStack;
    private final ItemStack cameraStack;
    private final ItemStack mastStack;
    private final ItemStack basketStack;
    private final ItemStack moduleCombatStack;
    private final ItemStack moduleDualGunStack;
    private final ItemStack moduleGrenadeLauncherStack;
    private final ItemStack moduleMortarStack;
    private final ItemStack moduleDroneLauncherStack;
    private final ItemStack rocketMountStack;
    private final ItemStack rocketPod4Stack;
    private final ItemStack rocketRamStack;
    private final ItemStack mineRackStack;
    private final ItemStack mineAtStack;
    private final ItemStack mineApStack;
    private final ItemStack mortarShellStack;
    private final ItemStack mortarBeltLinkStack;
    private final ItemStack mortarBreechBlockStack;
    private final ItemStack mortarFeedShutterStack;
    private final ItemStack mortarRammerStack;
    private final ItemStack mortarRammerStageStack;
    private final ItemStack mortarTubeStack;

    public RoverRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.chassisStack = new ItemStack(ModItems.ROVER_CHASSIS.get());
        this.courierStack = new ItemStack(ModItems.ROVER_COURIER_BODY.get());
        this.lidStack = new ItemStack(ModItems.ROVER_LID.get());
        this.courierWheelStack = new ItemStack(ModItems.ROVER_COURIER_WHEEL.get());
        this.rocketBaseStack = new ItemStack(ModItems.ROVER_MOD_ROCKET_POD.get());
        this.rocketHeadStack = new ItemStack(ModItems.ROVER_MOD_ROCKET_HEAD.get());
        this.mortarBaseStack = new ItemStack(ModItems.ROVER_MOD_MORTAR.get());
        this.mortarHeadStack = new ItemStack(ModItems.ROVER_MOD_MORTAR_HEAD.get());
        courierModuleModels.put(ModItems.MODULE_COMBAT.get(), new ItemStack(ModItems.ROVER_MOD_COMBAT.get()));
        courierModuleModels.put(ModItems.MODULE_DUAL_GUN.get(), new ItemStack(ModItems.ROVER_MOD_DUAL_GUN.get()));
        courierModuleModels.put(ModItems.MODULE_GRENADE_LAUNCHER.get(), new ItemStack(ModItems.ROVER_MOD_GRENADE_LAUNCHER.get()));
        courierModuleModels.put(ModItems.MODULE_MINE_LAYER.get(), new ItemStack(ModItems.ROVER_MOD_MINE_LAYER.get()));
        courierModuleModels.put(ModItems.MODULE_DRONE_LAUNCHER.get(), new ItemStack(ModItems.ROVER_MOD_DRONE_LAUNCHER.get()));
        courierModuleModels.put(org.restor.droneage.component.ModComponents.MODULE_WARHEAD.get(),
            new ItemStack(ModItems.ROVER_MOD_WARHEAD.get()));
        courierModuleModels.put(org.restor.droneage.component.ModComponents.MODULE_PAYLOAD_BAY.get(),
            new ItemStack(ModItems.ROVER_MOD_PAYLOAD_BAY.get()));
        courierModuleModels.put(org.restor.droneage.component.ModComponents.MODULE_TARGETING.get(),
            new ItemStack(ModItems.ROVER_MOD_TARGETING.get()));
        courierModuleModels.put(org.restor.droneage.component.ModComponents.MODULE_STORAGE.get(),
            new ItemStack(ModItems.ROVER_MOD_STORAGE.get()));
        courierSharedModules.put(org.restor.droneage.component.ModComponents.MODULE_SIGNAL_RELAY.get(), new float[]{9.85f, 5.70f});
        courierSharedModules.put(org.restor.droneage.component.ModComponents.MODULE_EW_JAMMER.get(), new float[]{9.85f, 5.84f});
        courierSharedModules.put(org.restor.droneage.component.ModComponents.MODULE_LIQUID_TANK.get(), new float[]{9.85f, 5.92f});
        courierSharedModules.put(org.restor.droneage.component.ModComponents.MODULE_DRILL.get(), new float[]{9.85f, 5.20f});
        courierSharedModules.put(org.restor.droneage.component.ModComponents.MODULE_MANIPULATOR.get(), new float[]{9.85f, 5.21f});
        courierSharedModules.put(org.restor.droneage.component.ModComponents.MODULE_SPRAYER.get(), new float[]{9.85f, 5.96f});
        courierSharedModules.put(org.restor.droneage.component.ModComponents.MODULE_SEEDER.get(), new float[]{9.85f, 5.65f});
        courierSharedModules.put(org.restor.droneage.component.ModComponents.MODULE_HARVESTER.get(), new float[]{9.85f, 5.33f});
        courierSharedModules.put(org.restor.droneage.component.ModComponents.MODULE_WEEDER.get(), new float[]{9.86f, 5.71f});
        courierSharedModules.put(org.restor.droneage.component.ModComponents.MODULE_LUMBERJACK.get(), new float[]{10.08f, 5.26f});
        courierSharedModules.put(org.restor.droneage.component.ModComponents.MODULE_AQUATIC_COLLECTOR.get(), new float[]{9.85f, 5.95f});
        courierSharedModules.put(org.restor.droneage.component.ModComponents.MODULE_ORE_SCANNER.get(), new float[]{9.85f, 5.90f});
        this.trackedHullStack = new ItemStack(ModItems.ROVER_TRACKED.get());
        this.boatHullStack = new ItemStack(ModItems.DRONE_BOAT.get());
        this.wheelStack = new ItemStack(ModItems.ROVER_WHEEL.get());
        this.cameraStack = new ItemStack(ModItems.ROVER_CAMERA.get());
        this.mastStack = new ItemStack(ModItems.ROVER_MAST.get());
        this.basketStack = new ItemStack(ModItems.ROVER_CARGO_BASKET.get());
        this.moduleCombatStack = new ItemStack(ModItems.MODULE_COMBAT.get());
        this.moduleDualGunStack = new ItemStack(ModItems.MODULE_DUAL_GUN.get());
        this.moduleGrenadeLauncherStack = new ItemStack(ModItems.MODULE_GRENADE_LAUNCHER.get());
        this.moduleMortarStack = new ItemStack(ModItems.MODULE_MORTAR.get());
        this.moduleDroneLauncherStack = new ItemStack(ModItems.MODULE_DRONE_LAUNCHER.get());
        this.rocketMountStack = new ItemStack(ModItems.ROVER_ROCKET_MOUNT.get());
        this.rocketPod4Stack = new ItemStack(ModItems.ROVER_ROCKET_POD_4.get());
        this.rocketRamStack = new ItemStack(ModItems.ROVER_ROCKET_RAM.get());
        this.mineRackStack = new ItemStack(ModItems.ROVER_MINE_LAYER_RACK.get());
        this.mineAtStack = new ItemStack(ModItems.MINE_AT.get());
        this.mineApStack = new ItemStack(ModItems.MINE_AP.get());
        this.mortarShellStack = new ItemStack(ModItems.MORTAR_SHELL.get());
        this.mortarBeltLinkStack = new ItemStack(ModItems.MORTAR_BELT_LINK.get());
        this.mortarBreechBlockStack = new ItemStack(ModItems.MORTAR_BREECH_BLOCK.get());
        this.mortarFeedShutterStack = new ItemStack(ModItems.MORTAR_FEED_SHUTTER.get());
        this.mortarRammerStack = new ItemStack(ModItems.MORTAR_RAMMER.get());
        this.mortarRammerStageStack = new ItemStack(ModItems.MORTAR_RAMMER_STAGE.get());
        this.mortarTubeStack = new ItemStack(ModItems.MORTAR_TUBE.get());
    }

    @Override
    public net.minecraft.resources.ResourceLocation getTextureLocation(T entity) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
            org.restor.droneage.DroneAge.MODID, "textures/entity/drone.png");
    }


    private void renderCargoItem(ItemStack stack, PoseStack poseStack, MultiBufferSource buffer,
                                 int packedLight, float cx, float baseY, float cz) {
        if (stack.isEmpty() || !org.restor.droneage.entity.RoverEntity.isOpenable(stack)) return;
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

    private static final java.util.Map<Integer, net.minecraft.world.phys.Vec3> MUZZLE_WORLD =
        new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<Integer, net.minecraft.world.phys.Vec3> MUZZLE_WORLD_2 =
        new java.util.concurrent.ConcurrentHashMap<>();

    /** Client-computed world-space muzzle point (from the rendered gun pose) for the given rover id. */
    public static net.minecraft.world.phys.Vec3 muzzleWorld(int entityId) {
        return MUZZLE_WORLD.get(entityId);
    }

    /** Secondary (right-hand) muzzle for the dual-gun module. */
    public static net.minecraft.world.phys.Vec3 muzzleWorld(int entityId, boolean secondary) {
        return secondary ? MUZZLE_WORLD_2.get(entityId) : MUZZLE_WORLD.get(entityId);
    }
    private static String lastMuzzleLog;

    private void renderCourierModule(ItemStack stack, PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                     T entity, float partialTick, float yaw, boolean playerAim) {
        if (stack.isEmpty()) return;
        if (stack.is(org.restor.droneage.component.ModComponents.MODULE_ROCKET_POD.get())) {
            Minecraft.getInstance().getItemRenderer().renderStatic(rocketBaseStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
            float aimYaw = entity.getCamYaw();
            float aimPitch = entity.getCamPitch();
            Minecraft mc = Minecraft.getInstance();
            if (playerAim && mc.player != null) {
                aimYaw = Mth.wrapDegrees(Mth.rotLerp(partialTick, mc.player.yRotO, mc.player.getYRot()) - yaw);
                aimPitch = Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot());
            }
            float podYaw = Mth.clamp(Mth.wrapDegrees(Math.round(Mth.wrapDegrees(aimYaw) / 5f) * 5f), -5f, 5f);
            float podElev = Math.round(Mth.clamp(-aimPitch, 0f, 45f) / 5f) * 5f;
            poseStack.pushPose();
            poseStack.translate(0f, (ROCKET_PIVOT_Y - 8f) / 16f, (ROCKET_PIVOT_Z - 8f) / 16f);
            poseStack.mulPose(Axis.YP.rotationDegrees(-podYaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(podElev));
            poseStack.translate(0f, -(ROCKET_PIVOT_Y - 8f) / 16f, -(ROCKET_PIVOT_Z - 8f) / 16f);
            Minecraft.getInstance().getItemRenderer().renderStatic(rocketHeadStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
            poseStack.popPose();
            return;
        }
        if (stack.is(ModItems.MODULE_MORTAR_82.get())) {
            Minecraft.getInstance().getItemRenderer().renderStatic(mortarBaseStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
            Minecraft mc = Minecraft.getInstance();
            float aimPitch = entity.getCamPitch();
            if (playerAim && mc.player != null) {
                aimPitch = Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot());
            }
            float elevDeg = entity.hasMortarCannonMode()
                ? Mth.clamp(-aimPitch, 0f, 60f)
                : RoverUnit.mortarElevationDegrees(entity.getMortarRange());
            float tilt = 90f - elevDeg;
            poseStack.pushPose();
            poseStack.translate(0f, (MORTAR82_PIVOT_Y - 8f) / 16f, (MORTAR82_PIVOT_Z - 8f) / 16f);
            poseStack.mulPose(Axis.XP.rotationDegrees(tilt));
            poseStack.translate(0f, -(MORTAR82_PIVOT_Y - 8f) / 16f, -(MORTAR82_PIVOT_Z - 8f) / 16f);
            Minecraft.getInstance().getItemRenderer().renderStatic(mortarHeadStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
            poseStack.popPose();
            return;
        }
        ItemStack model = courierModuleModels.get(stack.getItem());
        if (model != null) {
            Minecraft.getInstance().getItemRenderer().renderStatic(model, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
            return;
        }
        float[] yz = courierSharedModules.get(stack.getItem());
        if (yz != null) {
            poseStack.pushPose();
            poseStack.translate(0f, (yz[0] - 8f) / 16f, (yz[1] - 8f) / 16f);
            poseStack.scale(SHARED_MODULE_SCALE, SHARED_MODULE_SCALE, SHARED_MODULE_SCALE);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
            poseStack.popPose();
        }
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        Minecraft mc = Minecraft.getInstance();
        boolean localRider = mc.player != null && (mc.player.getVehicle() == entity
            || org.restor.droneage.client.FpvCameraAnchor.isViewing(entity));
        boolean showMastAssembly = !localRider || org.restor.droneage.assembly.CameraViewState.isExternal();
                boolean playerAim = mc.player != null && (mc.player.getVehicle() == entity
            || org.restor.droneage.client.LineOfSightSession.rover() == entity
            || org.restor.droneage.client.LineOfSightSession.boat() == entity);
        float y = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        // Camera-relative position the dispatcher placed the entity at (before our model transforms).
        org.joml.Vector4f entryBase = new org.joml.Vector4f(0.0f, 0.0f, 0.0f, 1.0f);
        poseStack.last().pose().transform(entryBase);
        boolean courierBody = !entity.isBoat() && !entity.isTracked();
        poseStack.pushPose();
        poseStack.translate(0, entity.getBbHeight() / 2.0 + (entity.isBoat() ? 0.25 : 0.0), 0);
        // Blockbench courier model is authored facing +Z (south); other hulls follow vanilla -Z.
        poseStack.mulPose(Axis.YP.rotationDegrees(courierBody ? -y : 180f - y));
        float scale = entity.modelScale();
        poseStack.scale(scale, scale, scale);

        poseStack.pushPose();
        float pitch = entity.getBodyPitch();
        float roll = entity.getBodyRoll();
        if (Math.abs(pitch) > 0.01f) poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        if (Math.abs(roll) > 0.01f) poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
        if (courierBody) {
            ItemStack mod0 = entity.getSlotItem(0);
            ItemStack mod1 = entity.getSlotItem(1);
            boolean hasModules = org.restor.droneage.entity.RoverEntity.isInstalledModule(mod0)
                || org.restor.droneage.entity.RoverEntity.isInstalledModule(mod1);
            float lidTarget = (mc.player != null && !hasModules
                && mc.player.containerMenu instanceof org.restor.droneage.menu.RoverCargoMenu menu
                && menu.rover() == entity) ? 1f : 0f;
            float lid = LID_OPEN.getOrDefault(entity.getId(), 0f);
            lid += (lidTarget - lid) * 0.30f;
            if (Math.abs(lidTarget - lid) < 0.002f) lid = lidTarget;
            LID_OPEN.put(entity.getId(), lid);
            poseStack.pushPose();
            poseStack.translate(0f, COURIER_LIFT, 0f);
            // The cargo box always stays; a module takes the lid's place on its roof.
            Minecraft.getInstance().getItemRenderer().renderStatic(courierStack,
                ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
            if (hasModules) {
                ItemStack shown = org.restor.droneage.entity.RoverEntity.isInstalledModule(mod0) ? mod0 : mod1;
                renderCourierModule(shown, poseStack, buffer, packedLight, entity, partialTick, y, playerAim);
            }
            float spinL = entity.getLeftWheelSpinDegrees(partialTick);
            float spinR = entity.getRightWheelSpinDegrees(partialTick);
            for (float[] w : COURIER_WHEELS) {
                float spin = w[3] < 0f ? spinL : spinR;
                poseStack.pushPose();
                poseStack.translate((w[0] - 8f) / 16f, (w[1] - 8f) / 16f, (w[2] - 8f) / 16f);
                if (Math.abs(spin) > 0.01f) poseStack.mulPose(Axis.XP.rotationDegrees(spin));
                Minecraft.getInstance().getItemRenderer().renderStatic(courierWheelStack,
                    ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                poseStack.popPose();
            }
            if (!hasModules) {
                poseStack.pushPose();
                poseStack.translate(0f, (LID_HINGE_Y - 8f) / 16f, (LID_HINGE_Z - 8f) / 16f);
                poseStack.mulPose(Axis.XP.rotationDegrees(-82f * lid));
                Minecraft.getInstance().getItemRenderer().renderStatic(lidStack,
                    ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                poseStack.popPose();
            } else {
                // Lid is unhooked and strapped upright to the rear face instead of being deleted.
                poseStack.pushPose();
                poseStack.translate(0f, (3.4f - 8f) / 16f, (2.70f - 8f) / 16f);
                poseStack.mulPose(Axis.XP.rotationDegrees(-90f));
                Minecraft.getInstance().getItemRenderer().renderStatic(lidStack,
                    ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                poseStack.popPose();
            }
            poseStack.popPose();
        } else {
            Minecraft.getInstance().getItemRenderer().renderStatic(
                entity.isBoat() ? boatHullStack : trackedHullStack,
                ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        }
        poseStack.pushPose();
        boolean hasModule = !courierBody && entity.hasCargoModule();
        if (hasModule) {
            Minecraft.getInstance().getItemRenderer().renderStatic(basketStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
            renderCargoItem(entity.getSlotItem(RoverUnit.SLOT_CARGO_0), poseStack, buffer, packedLight, 8f, entity.isBoat() ? 6.0f : 7.58f, 8.25f);
            renderCargoItem(entity.getSlotItem(RoverUnit.SLOT_CARGO_1), poseStack, buffer, packedLight, 8f, entity.isBoat() ? 6.0f : 7.58f, 11.65f);
        } else {
            renderCargoItem(entity.getSlotItem(0), poseStack, buffer, packedLight, 8f, entity.isBoat() ? 6.0f : 7.62f, 9.8f);
        }
        // Extra equipment modules: the mine ramp lies along the hull centreline pitched 15 degrees
        // nose-up, the long MLRS pack turns on its fixed deck stand, warheads keep their rack.
        // OBJ module vertices are centred on the model origin, while ItemRenderer shifts every
        // item by -0.5 block (block-model convention): add +0.5 in item space after scaling.
        if (!courierBody) {
            boolean boat = entity.isBoat();
            boolean tracked = entity.isTracked();
            float hullDeck = boat ? -0.08125f : tracked ? 0.034f : -0.02375f;
            float hullRear = boat ? 0.5625f : tracked ? 0.556f : 0.414f;
            float legacyDeckBase = ((boat ? 8.8f : tracked ? 8.9f : 7.8f) - 8f) / 16f;
            float aimYaw = entity.getCamYaw();
            float aimPitch = entity.getCamPitch();
            if (playerAim && mc.player != null) {
                aimYaw = Mth.wrapDegrees(Mth.rotLerp(partialTick, mc.player.yRotO, mc.player.getYRot()) - yaw);
                aimPitch = Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot());
            }
            float podYaw = Mth.wrapDegrees(Math.round(Mth.wrapDegrees(aimYaw) / 5f) * 5f);
            float podElev = Math.round(Mth.clamp(-aimPitch, 0f, 45f) / 5f) * 5f;
            int mineCount = 0;
            int rocketCount = 0;
            for (int mi = 0; mi < 2; mi++) {
                ItemStack modStack = entity.getSlotItem(mi);
                if (modStack.isEmpty()) continue;
                if (modStack.is(ModItems.MODULE_MINE_LAYER.get())) mineCount++;
                else if (modStack.is(org.restor.droneage.component.ModComponents.MODULE_ROCKET_POD.get())) rocketCount++;
            }
            int mineRackIndex = 0, rocketIndex = 0, warheadIndex = 0, droneLauncherIndex = 0;
            int droneLauncherTotal = 0;
            for (int mi = 0; mi < 2; mi++) {
                if (entity.getSlotItem(mi).is(ModItems.MODULE_DRONE_LAUNCHER.get())) droneLauncherTotal++;
            }
            int mineLeftAt = entity.getMineAtAmmo();
            int mineLeftAp = entity.getMineApAmmo();
            int mineRackTotal = mineCount * (tracked ? 2 : 1);
            for (int mi = 0; mi < 2; mi++) {
                ItemStack modStack = entity.getSlotItem(mi);
                if (modStack.isEmpty()) continue;
                if (modStack.is(ModItems.MODULE_MINE_LAYER.get())) {
                    int racksPerModule = tracked ? 2 : 1;
                    for (int rack = 0; rack < racksPerModule; rack++) {
                        float ms;
                        float mx;
                        float mz;
                        if (tracked) {
                            if (mineRackTotal <= 2) {
                                ms = 0.60f;
                                mx = mineRackIndex == 0 ? -0.14f : 0.14f;
                                mz = 0.195f;
                            } else {
                                ms = 0.30f;
                                mx = (mineRackIndex & 1) == 0 ? -0.145f : 0.145f;
                                mz = mineRackIndex < 2 ? 0.08f : 0.33f;
                            }
                        } else {
                            if (mineRackTotal > 1) {
                                ms = boat ? 0.56f : 0.52f;
                                mx = mineRackIndex == 0 ? (boat ? -0.13f : -0.16f) : (boat ? 0.13f : 0.16f);
                            } else {
                                ms = boat ? 0.72f : 0.68f;
                                mx = 0.0f;
                            }
                            mz = hullRear - 0.552f * ms - (boat ? 0.10f : 0.015f);
                        }
                        poseStack.pushPose();
                        poseStack.translate(mx, hullDeck + 0.2137f * ms - 0.006f, mz);
                        poseStack.mulPose(Axis.XP.rotationDegrees(15f));   // rear low, nose 15 degrees up
                        poseStack.scale(ms, ms, ms);
                        poseStack.translate(0.5f, 0.5f, 0.5f);   // cancel ItemRenderer's block-centre shift for OBJ
                        Minecraft.getInstance().getItemRenderer().renderStatic(mineRackStack, ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                        int showAt = Math.min(mineLeftAt, 6);
                        int showAp = Math.min(mineLeftAp, (6 - showAt) * 4);
                        mineLeftAt -= showAt;
                        mineLeftAp -= showAp;
                        int apUsed = 0;
                        for (int row = 0; row < 6; row++) {
                            boolean lower = row < 3;
                            float deckRaw = lower ? 7.60f : 10.03f;
                            float zRaw = 3.0f + (row % 3) * 5.1f;
                            if (row < showAt) {
                                poseStack.pushPose();
                                poseStack.translate(0.0f, (deckRaw + 0.52f - 8.38f) / 16f, (zRaw - 8.15f) / 16f);
                                Minecraft.getInstance().getItemRenderer().renderStatic(mineAtStack, ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                                poseStack.popPose();
                            } else {
                                int n = Math.min(4, showAp - apUsed);
                                for (int c = 0; c < n; c++) {
                                    float xRaw = 8.0f + ((c & 1) == 0 ? -0.65f : 0.65f);
                                    float zOff = (c & 2) == 0 ? -0.65f : 0.65f;
                                    poseStack.pushPose();
                                    poseStack.translate((xRaw - 8.0f) / 16f, (deckRaw + 0.13f - 8.38f) / 16f, (zRaw + zOff - 8.15f) / 16f);
                                    Minecraft.getInstance().getItemRenderer().renderStatic(mineApStack, ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                                    poseStack.popPose();
                                }
                                apUsed += n;
                            }
                        }
                        poseStack.popPose();
                        mineRackIndex++;
                    }
                    continue;
                }
                if (modStack.is(org.restor.droneage.component.ModComponents.MODULE_ROCKET_POD.get())) {
                    float rs = rocketCount > 1 ? 0.68f : 0.80f;
                    float rx = rocketCount > 1 ? (rocketIndex == 0 ? -0.16f : 0.16f) : 0.0f;
                    float rz = tracked ? 0.29f : boat ? 0.03f : 0.20f;
                    float wf = tracked ? 1.0f : 0.64f;
                    float baseY = hullDeck - 0.005f;
                    if (entity.hasCargoModule()) {
                        if (boat) rz -= 0.16f;
                        else baseY += 0.22f;
                    }
                    ItemStack podStack = tracked ? modStack : rocketPod4Stack;
                    // fixed deck stand (skid + U cradle + trunnion pins)
                    poseStack.pushPose();
                    poseStack.translate(rx, baseY, rz);
                    poseStack.mulPose(Axis.YP.rotationDegrees(-podYaw));
                    poseStack.scale(rs * wf, rs, rs);
                    poseStack.translate(0.5f, 0.5f, 0.5f);
                    Minecraft.getInstance().getItemRenderer().renderStatic(rocketMountStack, ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                    poseStack.popPose();
                    // tilting tube pack, pivoting on the yoke trunnions
                    poseStack.pushPose();
                    poseStack.translate(rx, baseY + 0.275f * rs, rz);
                    poseStack.mulPose(Axis.YP.rotationDegrees(-podYaw));
                    poseStack.mulPose(Axis.XP.rotationDegrees(podElev));
                    poseStack.scale(rs, rs, rs);
                    poseStack.translate(0.5f, 0.5f, 0.5f);
                    Minecraft.getInstance().getItemRenderer().renderStatic(podStack, ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                    poseStack.popPose();
                    // twin hydraulic rams from the cradle base to the forward underside of the pack
                    for (int side = -1; side <= 1; side += 2) {
                        org.joml.Vector3f aoff = new org.joml.Vector3f(side * 0.15f * wf * rs, 0.06875f * rs, -0.1375f * rs)
                            .rotateY((float) Math.toRadians(-podYaw));
                        org.joml.Vector3f boff = new org.joml.Vector3f(side * 0.16f * wf * rs, -0.18875f * rs, -0.352704f * rs)
                            .rotateX((float) Math.toRadians(podElev))
                            .rotateY((float) Math.toRadians(-podYaw));
                        float ax = rx + aoff.x, ay = baseY + aoff.y, az = rz + aoff.z;
                        float bx = rx + boff.x, by = baseY + 0.275f * rs + boff.y, bz = rz + boff.z;
                        float vx = bx - ax, vy = by - ay, vz = bz - az;
                        float len = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
                        if (len < 0.001f) continue;
                        float ramYaw = (float) Math.toDegrees(Math.atan2(vx, vz));
                        float ramPitch = (float) -Math.toDegrees(Math.asin(Math.max(-1f, Math.min(1f, vy / len))));
                        poseStack.pushPose();
                        poseStack.translate(ax, ay, az);
                        poseStack.mulPose(Axis.YP.rotationDegrees(ramYaw));
                        poseStack.mulPose(Axis.XP.rotationDegrees(ramPitch));
                        poseStack.scale(0.50f, 0.50f, len);
                        poseStack.translate(0.5f, 0.5f, 0.5f);
                        Minecraft.getInstance().getItemRenderer().renderStatic(rocketRamStack, ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                        poseStack.popPose();
                    }
                    rocketIndex++;
                    continue;
                }
                if (modStack.is(org.restor.droneage.component.ModComponents.MODULE_WARHEAD.get())) {
                    float px = warheadIndex == 0 ? 4.8f : 11.2f;
                    poseStack.pushPose();
                    poseStack.translate((px - 8f) / 16f, legacyDeckBase + 0.225f, (5.0f - 8f) / 16f + 0.03f);
                    poseStack.scale(0.62f, 0.62f, 0.62f);
                    Minecraft.getInstance().getItemRenderer().renderStatic(modStack, ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                    poseStack.popPose();
                    warheadIndex++;
                    continue;
                }
                if (modStack.is(ModItems.MODULE_DRONE_LAUNCHER.get())) {
                    float ds = droneLauncherTotal > 1 ? 0.64f : 0.78f;
                    float dx = droneLauncherTotal > 1 ? (droneLauncherIndex == 0 ? -0.15f : 0.15f) : 0.0f;
                    float dz = boat ? 0.06f : 0.10f;
                    poseStack.pushPose();
                    poseStack.translate(dx, hullDeck + 0.21f, dz);
                    poseStack.scale(ds, ds, ds);
                    poseStack.translate(0.5f, 0.5f, 0.5f);
                    Minecraft.getInstance().getItemRenderer().renderStatic(moduleDroneLauncherStack, ItemDisplayContext.NONE,
                        packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                    poseStack.popPose();
                    droneLauncherIndex++;
                }
            }
        }
        if (showMastAssembly && !courierBody) {
            Minecraft.getInstance().getItemRenderer().renderStatic(mastStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        }
        if (showMastAssembly && !courierBody) {
            float camYaw = entity.getCamYaw();
            float camPitch = entity.getCamPitch();
            if (org.restor.droneage.assembly.CameraViewState.isExternal()) {
                camYaw = 0f;
                camPitch = 0f;
            } else if (playerAim) {
                camYaw = Mth.wrapDegrees(Mth.rotLerp(partialTick, mc.player.yRotO, mc.player.getYRot()) - y);
                camPitch = Mth.clamp(Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot()), -85f, 60f);
            }
            poseStack.pushPose();
            poseStack.translate(4.3f / 16.0f, 9.15f / 16.0f, 6.1f / 16.0f);
            if (Math.abs(camYaw) > 0.01f) poseStack.mulPose(Axis.YP.rotationDegrees(-camYaw));
            if (Math.abs(camPitch) > 0.01f) poseStack.mulPose(Axis.XP.rotationDegrees(-camPitch));
            Minecraft.getInstance().getItemRenderer().renderStatic(cameraStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
            poseStack.popPose();
        }
        if (!courierBody && entity.hasCombatModule()) {
            boolean dualModule = entity.hasDualGunModule();
            boolean heavyMortarSlot = entity.getSlotItem(0).is(ModItems.MODULE_MORTAR.get())
                || entity.getSlotItem(1).is(ModItems.MODULE_MORTAR.get());
            float moduleScale = heavyMortarSlot ? 0.82f : 0.75f;
            float combatDeck = entity.isBoat() ? -0.08125f : entity.isTracked() ? 0.034f : -0.02375f;
            float moduleY = combatDeck + (dualModule ? 0.253125f : 0.2375f) * moduleScale;
            float moduleZ = -0.03f;
            float baseYaw = entity.getCamYaw();
            if (org.restor.droneage.assembly.CameraViewState.isExternal()) {
                baseYaw = 0f;
            } else if (playerAim) {
                baseYaw = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(partialTick, mc.player.yRotO, mc.player.getYRot()) - yaw),
                    -RoverUnit.MAX_AIM_YAW, RoverUnit.MAX_AIM_YAW);
            }
            ItemStack combatModuleStack = dualModule ? moduleDualGunStack : moduleCombatStack;
            for (int mi = 0; mi < 2; mi++) {
                ItemStack ms = entity.getSlotItem(mi);
                if (ms.is(ModItems.MODULE_GRENADE_LAUNCHER.get())) { combatModuleStack = moduleGrenadeLauncherStack; break; }
                if (ms.is(ModItems.MODULE_MORTAR.get())) { combatModuleStack = moduleMortarStack; break; }
                if (ms.is(ModItems.MODULE_DUAL_GUN.get())) { combatModuleStack = moduleDualGunStack; break; }
            }
            float moduleX = combatModuleStack == moduleMortarStack ? MORTAR_MODULE_X : 0.0f;
            poseStack.pushPose();
            poseStack.translate(moduleX, moduleY, moduleZ);
            poseStack.mulPose(Axis.YP.rotationDegrees(-baseYaw));
            poseStack.scale(moduleScale, moduleScale, moduleScale);
            poseStack.translate(0.5f, 0.5f, 0.5f);
            Minecraft.getInstance().getItemRenderer().renderStatic(combatModuleStack,
                ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
            poseStack.popPose();
            if (combatModuleStack == moduleMortarStack) {
                poseStack.pushPose();
                poseStack.translate(MORTAR_MODULE_X, moduleY, moduleZ);
                poseStack.mulPose(Axis.YP.rotationDegrees(-baseYaw));
                poseStack.scale(moduleScale, moduleScale, moduleScale);
                float elev;
                if (entity.hasMortarCannonMode()) {
                    float aimPitch;
                    if (org.restor.droneage.assembly.CameraViewState.isExternal()) aimPitch = 0f;
                    else if (playerAim) aimPitch = Mth.clamp(Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot()), -85f, 60f);
                    else aimPitch = entity.getCamPitch();
                    elev = Mth.clamp(-aimPitch, 0f, 60f);
                } else {
                    elev = RoverUnit.mortarElevationDegrees(entity.getMortarRange());
                }
                float tilt = mortarVisibleElevation(entity.getWeaponReloadTicks(), elev) - BASE_MORTAR_ELEVATION;
                float[] pivot = modelToLocal(MORTAR_B[0], MORTAR_B[1], MORTAR_B[2]);
                poseStack.pushPose();
                poseStack.translate(pivot[0], pivot[1], pivot[2]);
                poseStack.mulPose(Axis.XP.rotationDegrees(tilt));
                poseStack.translate(-pivot[0], -pivot[1], -pivot[2]);
                poseStack.translate(0.5f, 0.5f, 0.5f);
                Minecraft.getInstance().getItemRenderer().renderStatic(mortarTubeStack,
                    ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                poseStack.popPose();
                renderMortarLoader(poseStack, buffer, packedLight, entity.getWeaponReloadTicks(), elev);
                poseStack.popPose();
            }
            ItemStack wp = entity.getSlotItem(RoverUnit.SLOT_WEAPON);
            if (!wp.isEmpty()) {
                float camYaw = entity.getCamYaw();
                float camPitch = entity.getCamPitch();
                if (org.restor.droneage.assembly.CameraViewState.isExternal()) {
                    camYaw = 0f; camPitch = 0f;
                } else if (playerAim) {
                    camYaw = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(partialTick, mc.player.yRotO, mc.player.getYRot()) - yaw),
                        -RoverUnit.MAX_AIM_YAW, RoverUnit.MAX_AIM_YAW);
                    camPitch = Mth.clamp(Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot()),
                        -RoverUnit.MAX_AIM_UP, RoverUnit.MAX_AIM_DOWN);
                }
                // PointBlank layers (muzzle flash, attachments) only render in third-person item
                // contexts. Render its BEWLR as THIRD_PERSON_RIGHT_HAND while keeping the same
                // ground-model transform that seats the gun on the mount, and expose the local
                // player as PointBlank's current living entity for the renderer.
                boolean pointBlank = wp.getItem().getClass().getName().startsWith("com.vicmatskiv.pointblank.");
                poseStack.pushPose();
                poseStack.translate(0.0f, moduleY, moduleZ);
                poseStack.mulPose(Axis.YP.rotationDegrees(-camYaw));
                poseStack.scale(moduleScale, moduleScale, moduleScale);
                poseStack.translate(dualModule ? -0.203125f : 0.0f, dualModule ? -0.00625f : 0.021875f,
                    dualModule ? -0.109375f : -0.134375f);
                poseStack.mulPose(Axis.XP.rotationDegrees(-camPitch));
                poseStack.scale(0.42f / moduleScale, 0.42f / moduleScale, 0.42f / moduleScale);
                if (pointBlank) {
                    MUZZLE_WORLD.remove(entity.getId());
                    renderPointBlankWeapon(wp, poseStack, buffer, packedLight, mc);
                } else {
                    net.minecraft.world.phys.Vec3 probe = org.restor.droneage.client.WeaponMuzzleProbe.probe(wp);
                    if (probe != null) {
                    // Transform the gun-local muzzle point through the exact pose used to render the
                    // weapon (entity root, model scale, hull pitch/roll, aim and the 0.42 gun scale).
                    org.joml.Matrix4f m = poseStack.last().pose();
                    org.joml.Vector4f pt = new org.joml.Vector4f((float) probe.x, (float) probe.y, (float) probe.z, 1.0f);
                    m.transform(pt);
                    // Per-mod vertical calibration: TaCZ's imported model sits slightly lower than
                    // its probed muzzle point; Superb is already exact at 0.
                    double yBias = wp.getItem().getClass().getName().startsWith("com.tacz.guns.") ? 0.12 : 0.0;
                    net.minecraft.world.phys.Vec3 world = new net.minecraft.world.phys.Vec3(
                        entity.getX() + (pt.x - entryBase.x), entity.getY() + (pt.y - entryBase.y) + yBias,
                        entity.getZ() + (pt.z - entryBase.z));
                    MUZZLE_WORLD.put(entity.getId(), world);
                    String mk = wp.getItem() + ":" + String.format(java.util.Locale.ROOT, "%.2f,%.2f,%.2f", world.x, world.y, world.z);
                    if (!mk.equals(lastMuzzleLog)) {
                        lastMuzzleLog = mk;
                        org.slf4j.LoggerFactory.getLogger("droneage-weapons").info(
                            "[FPV-MUZZLE] world=({},{},{}) probe=({},{},{}) base=({},{},{}) yaw={} scale={}",
                            String.format(java.util.Locale.ROOT, "%.2f", world.x),
                            String.format(java.util.Locale.ROOT, "%.2f", world.y),
                            String.format(java.util.Locale.ROOT, "%.2f", world.z),
                            String.format(java.util.Locale.ROOT, "%.2f", probe.x),
                            String.format(java.util.Locale.ROOT, "%.2f", probe.y),
                            String.format(java.util.Locale.ROOT, "%.2f", probe.z),
                            String.format(java.util.Locale.ROOT, "%.2f", entity.getX()),
                            String.format(java.util.Locale.ROOT, "%.2f", entity.getY()),
                            String.format(java.util.Locale.ROOT, "%.2f", entity.getZ()),
                            entity.getYRot(), entity.modelScale());
                    }
                    } else {
                        MUZZLE_WORLD.remove(entity.getId());
                    }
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
                        org.restor.droneage.client.RoverNativeEffects.taCzCaptureResult(captured, captureError);
                    }
                    endTaczThirdPerson(taczPrev);
                }
                poseStack.popPose();
            }
            if (entity.hasDualGunModule()) {
                ItemStack wp2 = entity.getSlotItem(RoverUnit.SLOT_WEAPON_2);
                if (!wp2.isEmpty()) {
                    float camYaw2 = entity.getCamYaw();
                    float camPitch2 = entity.getCamPitch();
                    if (org.restor.droneage.assembly.CameraViewState.isExternal()) {
                        camYaw2 = 0f; camPitch2 = 0f;
                    } else if (playerAim) {
                        camYaw2 = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(partialTick, mc.player.yRotO, mc.player.getYRot()) - yaw),
                            -RoverUnit.MAX_AIM_YAW, RoverUnit.MAX_AIM_YAW);
                        camPitch2 = Mth.clamp(Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot()),
                            -RoverUnit.MAX_AIM_UP, RoverUnit.MAX_AIM_DOWN);
                    }
                    poseStack.pushPose();
                    poseStack.translate(0.0f, moduleY, moduleZ);
                    poseStack.mulPose(Axis.YP.rotationDegrees(-camYaw2));
                    poseStack.scale(moduleScale, moduleScale, moduleScale);
                    poseStack.translate(0.203125f, -0.00625f, -0.109375f);
                    poseStack.mulPose(Axis.XP.rotationDegrees(-camPitch2));
                    poseStack.scale(0.42f / moduleScale, 0.42f / moduleScale, 0.42f / moduleScale);
                    boolean pointBlank2 = wp2.getItem().getClass().getName().startsWith("com.vicmatskiv.pointblank.");
                    if (pointBlank2) {
                        MUZZLE_WORLD_2.remove(entity.getId());
                        renderPointBlankWeapon(wp2, poseStack, buffer, packedLight, mc);
                    } else {
                        net.minecraft.world.phys.Vec3 probe2 = org.restor.droneage.client.WeaponMuzzleProbe.probe(wp2);
                        if (probe2 != null) {
                            org.joml.Matrix4f m2 = poseStack.last().pose();
                            org.joml.Vector4f pt2 = new org.joml.Vector4f(
                                (float) probe2.x, (float) probe2.y, (float) probe2.z, 1.0f);
                            m2.transform(pt2);
                            double yBias2 = wp2.getItem().getClass().getName().startsWith("com.tacz.guns.") ? 0.12 : 0.0;
                            MUZZLE_WORLD_2.put(entity.getId(), new net.minecraft.world.phys.Vec3(
                                entity.getX() + (pt2.x - entryBase.x),
                                entity.getY() + (pt2.y - entryBase.y) + yBias2,
                                entity.getZ() + (pt2.z - entryBase.z)));
                        } else {
                            MUZZLE_WORLD_2.remove(entity.getId());
                        }
                        boolean tacz2 = wp2.getItem().getClass().getName().startsWith("com.tacz.guns.");
                        Object taczPrev2 = beginTaczThirdPerson(wp2, mc);
                        Minecraft.getInstance().getItemRenderer().renderStatic(wp2, ItemDisplayContext.NONE,
                            packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                        endTaczThirdPerson(taczPrev2);
                    }
                    poseStack.popPose();
                }
            }
        }
        poseStack.popPose();
        poseStack.popPose();

        if (!courierBody && !entity.isTracked() && !entity.isBoat()) {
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
        }
        poseStack.popPose();
    }

    private static final float BASE_MORTAR_ELEVATION = 54.0715f;
    private static final float MORTAR_MODULE_X = -0.06f;
    private static final float MORTAR_MODULE_Z = -0.155f;   // mortar assembly shifted forward on the hull
    private static final float MORTAR_TUBE_LENGTH = 8.80f;
    private static final float[] MORTAR_B = {8.0f, 7.40f, 8.20f};
    private static final float MORTAR_X_LOAD = 8.0f;
    private static final float MORTAR_Y_LINE = 7.40f;
    private static final float MORTAR_Z_LOAD = 12.62f;
    private static final float MORTAR_BELT_PITCH = 1.08f;
    private static final int MORTAR_BELT_SLOTS = 13;
    private static final float MORTAR_X_L = 5.69f;
    private static final float MORTAR_RV = 0.600f;
    private static final float MORTAR_Y_BOT = MORTAR_Y_LINE;                                   // 7.40 loading / lower tier
    private static final float MORTAR_Y_TOP = MORTAR_Y_LINE + 2.0f * MORTAR_RV;                // 8.60 upper tier
    private static final float MORTAR_Y_MID = MORTAR_Y_LINE + MORTAR_RV;                       // 8.00
    private static final float MORTAR_PI_RV = (float) Math.PI * MORTAR_RV;                     // 1.88496
    private static final float MORTAR_LOOP_LEN = MORTAR_BELT_SLOTS * MORTAR_BELT_PITCH;        // 11.88
    private static final float MORTAR_D_LEN = (MORTAR_LOOP_LEN - 2.0f * MORTAR_PI_RV) / 2.0f;  // 4.05504
    private static final float MORTAR_X_R = MORTAR_X_L + MORTAR_D_LEN;                          // 11.29504
    private static final float MORTAR_SHUTTER_Y = 7.39f;
    private static final float MORTAR_SHUTTER_Z = 10.464f;
    private static final float MORTAR_SHUTTER_SLIDE = 1.45f;
    private static final float MORTAR_A0 = MORTAR_X_LOAD - MORTAR_X_L;                          // 2.31
    private static final float MORTAR_Z_LINK = 14.30f;
    private static final float SLOT_NEW_OFF = -0.35f;
    private static final float MORTAR_ROUND_LOADED_V = 1.93f;
    private static final float MORTAR_Z_LOADED = MORTAR_B[2] - MORTAR_ROUND_LOADED_V;          // 6.97
    private static final float MORTAR_Z_HEAD_END = MORTAR_B[2] - 0.106f;                       // 8.794
    private static final float MORTAR_Z_HEAD_REST = MORTAR_Z_LOAD + 1.824f + 0.08f;            // 14.524
    private static final float MORTAR_SHELL_SCALE = 0.28f;
    private static final float MORTAR_SHELL_HALF = 1.824f;
    private static final float MORTAR_BLOCK_CENTER_V = -0.605f;
    private static final float MORTAR_OPEN_SLIDE = 1.55f;
    private static final float STAGE_LEN = 2.45f;
    private static final float STAGE_A_BASE_Z = 14.55f + STAGE_LEN * 0.5f;                     // 15.775
    private static final float STAGE_B_BASE_Z = 14.60f + STAGE_LEN * 0.5f;                     // 15.825
    private static final float STAGE_A_FRAC = 0.33f, STAGE_B_FRAC = 0.66f;
    private static final float STAGE_A_R = 0.40f, STAGE_B_R = 0.31f;
    private static final float T_LOWER = 0.12f;
    private static final float T_BLOCK_OPEN0 = 0.12f, T_BLOCK_OPEN1 = 0.22f;
    private static final float T_RAM0 = 0.22f, T_RAM1 = 0.46f;
    private static final float T_RETRACT1 = 0.54f;
    private static final float T_BLOCK_CLOSE0 = 0.54f, T_BLOCK_CLOSE1 = 0.66f;
    private static final float T_BELT0 = 0.54f, T_BELT1 = 0.76f;
    private static final float T_RAISE = 0.76f;

    private static float mortarSmooth(float k) {
        k = Mth.clamp(k, 0f, 1f);
        return k * k * (3f - 2f * k);
    }

    private static float mortarSmoother(float k) {
        k = Mth.clamp(k, 0f, 1f);
        return k * k * k * (k * (k * 6f - 15f) + 10f);
    }

    private static float[] modelToLocal(float x, float y, float z) {
        return new float[]{(x - 8.0f) / 16.0f, (y - 8.0f) / 16.0f, (z - 8.0f) / 16.0f};
    }

    private static float[] modelToLocal(float[] p) {
        return modelToLocal(p[0], p[1], p[2]);
    }

    /** Barrel elevation shown on screen: lowers to 0 deg for reloading, then raises again. */
    private static float mortarVisibleElevation(int reloadTicks, float firingElevDeg) {
        if (reloadTicks <= 0) return firingElevDeg;
        float t = 1f - Mth.clamp(reloadTicks / (float) RoverUnit.MORTAR_RELOAD_TICKS, 0f, 1f);
        if (t < T_LOWER) return firingElevDeg * (1f - mortarSmoother(t / T_LOWER));
        if (t < T_RAISE) return 0f;
        return firingElevDeg * mortarSmoother((t - T_RAISE) / (1f - T_RAISE));
    }

    /** Point in barrel coordinates (u sideways, v along the bore, w bore normal) mapped to model space. */
    private static float[] mortarBarrelPoint(float elevDeg, float u, float v, float w) {
        float a = (float) Math.toRadians(elevDeg - 90.0);
        float c = Mth.cos(a), s = Mth.sin(a);
        return new float[]{MORTAR_B[0] + u, MORTAR_B[1] + c * v - s * w, MORTAR_B[2] + s * v + c * w};
    }

    /** Belt loop (racetrack in the X-Y plane): point at arc length a from (X_L, Y_BOT). */
    private static float[] mortarLoopPoint(float a) {
        a = a % MORTAR_LOOP_LEN;
        if (a < 0f) a += MORTAR_LOOP_LEN;
        if (a <= MORTAR_D_LEN) return new float[]{MORTAR_X_L + a, MORTAR_Y_BOT};
        float a1 = a - MORTAR_D_LEN;
        if (a1 <= MORTAR_PI_RV) {
            float phi = (float) (-Math.PI * 0.5 + a1 / MORTAR_RV);
            return new float[]{MORTAR_X_R + MORTAR_RV * Mth.cos(phi), MORTAR_Y_MID + MORTAR_RV * Mth.sin(phi)};
        }
        float a2 = a1 - MORTAR_PI_RV;
        if (a2 <= MORTAR_D_LEN) return new float[]{MORTAR_X_R - a2, MORTAR_Y_TOP};
        float a3 = a2 - MORTAR_D_LEN;
        float phi = (float) (Math.PI * 0.5 + a3 / MORTAR_RV);
        return new float[]{MORTAR_X_L + MORTAR_RV * Mth.cos(phi), MORTAR_Y_MID + MORTAR_RV * Mth.sin(phi)};
    }

    /** Direction of increasing arc length on the belt loop (deg in the X-Y plane). */
    private static float mortarLoopTangentDeg(float a) {
        a = a % MORTAR_LOOP_LEN;
        if (a < 0f) a += MORTAR_LOOP_LEN;
        if (a <= MORTAR_D_LEN) return 0f;
        float a1 = a - MORTAR_D_LEN;
        if (a1 <= MORTAR_PI_RV) {
            float phi = (float) (-Math.PI * 0.5 + a1 / MORTAR_RV);
            return (float) Math.toDegrees(Math.atan2(Mth.cos(phi), -Mth.sin(phi)));
        }
        float a2 = a1 - MORTAR_PI_RV;
        if (a2 <= MORTAR_D_LEN) return 180f;
        float a3 = a2 - MORTAR_D_LEN;
        float phi = (float) (Math.PI * 0.5 + a3 / MORTAR_RV);
        return (float) Math.toDegrees(Math.atan2(Mth.cos(phi), -Mth.sin(phi)));
    }

    private void renderMortarShellAt(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                     float[] modelPos, float rotXDeg) {
        float[] loc = modelToLocal(modelPos);
        poseStack.pushPose();
        poseStack.translate(loc[0], loc[1], loc[2]);
        if (rotXDeg != 0f) poseStack.mulPose(Axis.XP.rotationDegrees(rotXDeg));
        poseStack.scale(MORTAR_SHELL_SCALE, MORTAR_SHELL_SCALE, MORTAR_SHELL_SCALE);
        poseStack.translate(0.5f, 0.5f, 0.5f);
        Minecraft.getInstance().getItemRenderer().renderStatic(mortarShellStack,
            ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
    }

    private void renderMortarPart(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                  ItemStack stack, float x, float y, float z,
                                  float rotXDeg, float rotZDeg, float scaleXZ) {
        float[] loc = modelToLocal(x, y, z);
        poseStack.pushPose();
        poseStack.translate(loc[0], loc[1], loc[2]);
        if (rotXDeg != 0f) poseStack.mulPose(Axis.XP.rotationDegrees(rotXDeg));
        if (rotZDeg != 0f) poseStack.mulPose(Axis.ZP.rotationDegrees(rotZDeg));
        if (scaleXZ != 1f) poseStack.scale(scaleXZ, 1f, scaleXZ);
        poseStack.translate(0.5f, 0.5f, 0.5f);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack,
            ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
    }

    /**
     * Loading cycle (the barrel is lowered to 0 deg for reloading):
     *  1. barrel lowers from firing elevation to horizontal;
     *  2. the sliding breech block moves sideways out of the breech in its rails;
     *  3. the telescopic rammer (two nested stages out of the fixed housing) pushes the round
     *     at the loading position through the open breech into the barrel, then retracts;
     *  4. the breech block slides back and closes the breech;
     *  5. the belt in the closed ammo box indexes one pitch so the next round arrives at the
     *     loading position;
     *  6. barrel raises back to the firing elevation.
     */
    private void renderMortarLoader(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                                    int reloadTicks, float elevDeg) {
        float beltOff = 0f, blockOpen = 0f, headZ = MORTAR_Z_HEAD_REST, ramExt = 0f, roundZ = Float.NaN;
        boolean slot0 = true, slotNew = false;
        float elevVis = elevDeg;
        if (reloadTicks > 0) {
            float t = 1f - Mth.clamp(reloadTicks / (float) RoverUnit.MORTAR_RELOAD_TICKS, 0f, 1f);
            elevVis = mortarVisibleElevation(reloadTicks, elevDeg);
            if (t < T_BLOCK_OPEN0) blockOpen = 0f;
            else if (t < T_BLOCK_OPEN1) blockOpen = mortarSmoother((t - T_BLOCK_OPEN0) / (T_BLOCK_OPEN1 - T_BLOCK_OPEN0));
            else if (t < T_BLOCK_CLOSE0) blockOpen = 1f;
            else if (t < T_BLOCK_CLOSE1) blockOpen = 1f - mortarSmooth((t - T_BLOCK_CLOSE0) / (T_BLOCK_CLOSE1 - T_BLOCK_CLOSE0));
            else blockOpen = 0f;
            if (t >= T_RAM0 && t < T_RAM1) {
                float k = mortarSmoother((t - T_RAM0) / (T_RAM1 - T_RAM0));
                roundZ = Mth.lerp(k, MORTAR_Z_LOAD, MORTAR_Z_LOADED);
                headZ = roundZ + MORTAR_SHELL_HALF;
                ramExt = MORTAR_Z_HEAD_REST - headZ;
            } else if (t >= T_RAM1 && t < T_RETRACT1) {
                float k = mortarSmooth((t - T_RAM1) / (T_RETRACT1 - T_RAM1));
                headZ = Mth.lerp(k, MORTAR_Z_HEAD_END, MORTAR_Z_HEAD_REST);
                ramExt = MORTAR_Z_HEAD_REST - headZ;
            }
            if (t >= T_BELT1) beltOff = -MORTAR_BELT_PITCH;
            else if (t > T_BELT0) beltOff = -MORTAR_BELT_PITCH * mortarSmoother((t - T_BELT0) / (T_BELT1 - T_BELT0));
            slotNew = beltOff <= SLOT_NEW_OFF;
            slot0 = t < T_RAM0;
        }
        // belt rounds and their rotating interlocking link rings inside the ammo box
        for (int slot = 0; slot < MORTAR_BELT_SLOTS; slot++) {
            if (slot == 0 && !(slot0 || slotNew)) continue;
            float a = MORTAR_A0 + slot * MORTAR_BELT_PITCH + beltOff;
            float[] p = mortarLoopPoint(a);
            float ang = mortarLoopTangentDeg(a);
            renderMortarShellAt(poseStack, buffer, packedLight, new float[]{p[0], p[1], MORTAR_Z_LOAD}, 0f);
            renderMortarPart(poseStack, buffer, packedLight, mortarBeltLinkStack,
                p[0], p[1], MORTAR_Z_LINK, 0f, ang, 1f);
        }
        // sliding breech block (barrel frame: +u sideways, +v along the bore)
        float[] blockPos = mortarBarrelPoint(elevVis, MORTAR_OPEN_SLIDE * blockOpen, MORTAR_BLOCK_CENTER_V, 0f);
        renderMortarPart(poseStack, buffer, packedLight, mortarBreechBlockStack,
            blockPos[0], blockPos[1], blockPos[2], elevVis - 90f, 0f, 1f);
        // sliding armour shutter over the box loading port (opens together with the breech block)
        renderMortarPart(poseStack, buffer, packedLight, mortarFeedShutterStack,
            MORTAR_X_LOAD + MORTAR_SHUTTER_SLIDE * blockOpen, MORTAR_SHUTTER_Y, MORTAR_SHUTTER_Z, 0f, 0f, 1f);
        // round being rammed through the open breech
        if (roundZ == roundZ) {
            renderMortarShellAt(poseStack, buffer, packedLight,
                new float[]{MORTAR_X_LOAD, MORTAR_Y_LINE, roundZ}, 0f);
        }
        // telescopic rammer: head + rod, two nested tube stages (fixed housing belongs to the module)
        renderMortarPart(poseStack, buffer, packedLight, mortarRammerStack,
            MORTAR_X_LOAD, MORTAR_Y_LINE, headZ, -90f, 0f, 1f);
        float stageAZ = STAGE_A_BASE_Z - STAGE_A_FRAC * ramExt;
        float stageBZ = STAGE_B_BASE_Z - STAGE_B_FRAC * ramExt;
        renderMortarPart(poseStack, buffer, packedLight, mortarRammerStageStack,
            MORTAR_X_LOAD, MORTAR_Y_LINE, stageAZ, -90f, 0f, STAGE_A_R);
        renderMortarPart(poseStack, buffer, packedLight, mortarRammerStageStack,
            MORTAR_X_LOAD, MORTAR_Y_LINE, stageBZ, -90f, 0f, STAGE_B_R);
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
