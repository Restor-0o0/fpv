package org.restor.fpv.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.restor.fpv.entity.RoverUnit;
import org.restor.fpv.item.ModItems;

public class RoverRenderer<T extends net.minecraft.world.entity.Entity & RoverUnit>
    extends EntityRenderer<T, RoverRenderer.State> {
    public static class State extends net.minecraft.client.renderer.entity.state.EntityRenderState {
        RoverUnit entity;
    }

    private static final float SCALE = 1.65f;
    private static final float[][] WHEELS = {
        { -6.2f, -3.0f, -4.0f, 1f },   // front-left
        {  6.2f, -3.0f, -4.0f, 1f },   // front-right
        { -6.2f, -3.0f,  4.0f, 0f },   // rear-left
        {  6.2f, -3.0f,  4.0f, 0f },   // rear-right
    };

    private ItemStack chassisStack;
    private ItemStack trackedHullStack;
    private ItemStack boatHullStack;
    private ItemStack wheelStack;
    private ItemStack cameraStack;
    private ItemStack mastStack;
    private ItemStack basketStack;
    private ItemStack mountStack;

    public RoverRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    private static final java.util.Map<Integer, net.minecraft.world.phys.Vec3> MUZZLE_WORLD =
        new java.util.concurrent.ConcurrentHashMap<>();

    /** Client-computed world-space muzzle point (from the rendered gun pose) for the given rover id. */
    public static net.minecraft.world.phys.Vec3 muzzleWorld(int entityId) {
        return MUZZLE_WORLD.get(entityId);
    }
    private static String lastMuzzleLog;

    @Override
    public void extractRenderState(T entity, State state, float partialTick) {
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


    // Vanilla item models (chest, trapped/ender chest, barrel, shulker, backpacks) scaled
    // down to fit on the platform or inside the cargo basket.
    private void renderCargoItem(ItemStack stack, PoseStack poseStack, SubmitBuffers buffer,
                                 int packedLight, float cx, float baseY, float cz) {
        if (stack.isEmpty() || !org.restor.fpv.entity.RoverEntity.isOpenable(stack)) return;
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

    private void ensureStacks() {
        if (chassisStack == null || trackedHullStack == null || boatHullStack == null || wheelStack == null || cameraStack == null || mastStack == null || basketStack == null || mountStack == null) {
            chassisStack = new ItemStack(ModItems.ROVER_CHASSIS.get());
            trackedHullStack = new ItemStack(ModItems.ROVER_TRACKED.get());
            boatHullStack = new ItemStack(ModItems.DRONE_BOAT.get());
            wheelStack = new ItemStack(ModItems.ROVER_WHEEL.get());
            cameraStack = new ItemStack(ModItems.ROVER_CAMERA.get());
            mastStack = new ItemStack(ModItems.ROVER_MAST.get());
            basketStack = new ItemStack(ModItems.ROVER_CARGO_BASKET.get());
            mountStack = new ItemStack(ModItems.ROVER_WEAPON_MOUNT.get());
        }
    }

    private void render(RoverUnit rover, float partialTick, PoseStack poseStack,
                        SubmitBuffers buffer, int packedLight) {
        ensureStacks();
        net.minecraft.world.entity.Entity entity = (net.minecraft.world.entity.Entity) rover;
        Minecraft mc = Minecraft.getInstance();
        boolean localRider = mc.player != null && (mc.player.getVehicle() == entity
            || org.restor.fpv.client.FpvCameraAnchor.isViewing(entity));
        boolean showMastAssembly = !localRider || org.restor.fpv.assembly.CameraViewState.isExternal();
        boolean playerAim = mc.player != null && (mc.player.getVehicle() == entity
            || org.restor.fpv.client.LineOfSightSession.rover() == entity
            || org.restor.fpv.client.LineOfSightSession.boat() == entity);
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        // Camera-relative position the dispatcher placed the entity at (before our model transforms).
        org.joml.Vector4f entryBase = new org.joml.Vector4f(0.0f, 0.0f, 0.0f, 1.0f);
        poseStack.last().pose().transform(entryBase);
        poseStack.pushPose();
        poseStack.translate(0, entity.getBbHeight() / 2.0 + (rover.isBoat() ? 0.25 : 0.0), 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(180f - yaw));
        float scale = rover.modelScale();
        poseStack.scale(scale, scale, scale);

        poseStack.pushPose();
        float pitch = rover.getBodyPitch(partialTick);
        float roll = rover.getBodyRoll(partialTick);
        if (Math.abs(pitch) > 0.01f) poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        if (Math.abs(roll) > 0.01f) poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
        buffer.item(rover.isBoat() ? boatHullStack : rover.isTracked() ? trackedHullStack : chassisStack,
            poseStack, packedLight);
        boolean hasModule = rover.hasCargoModule();
        if (hasModule) {
            buffer.item(basketStack, poseStack, packedLight);
            renderCargoItem(rover.getSlotItem(RoverUnit.SLOT_CARGO_0), poseStack, buffer, packedLight, 8f, rover.isBoat() ? 6.0f : 7.58f, 8.25f);
            renderCargoItem(rover.getSlotItem(RoverUnit.SLOT_CARGO_1), poseStack, buffer, packedLight, 8f, rover.isBoat() ? 6.0f : 7.58f, 11.65f);
        } else {
            renderCargoItem(rover.getSlotItem(0), poseStack, buffer, packedLight, 8f, rover.isBoat() ? 6.0f : 7.62f, 9.8f);
        }
        if (showMastAssembly) {
            buffer.item(mastStack, poseStack, packedLight);
        }
        if (showMastAssembly) {
            float camYaw = rover.getCamYaw();
            float camPitch = rover.getCamPitch();
            if (org.restor.fpv.assembly.CameraViewState.isExternal()) {
                camYaw = 0f;
                camPitch = 0f;
            } else if (playerAim) {
                camYaw = Mth.wrapDegrees(Mth.rotLerp(partialTick, mc.player.yRotO, mc.player.getYRot()) - yaw);
                camPitch = Mth.clamp(Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot()), -85f, 60f);
            }
            poseStack.pushPose();
            poseStack.translate(4.3f / 16.0f, 9.15f / 16.0f, 5.3f / 16.0f);
            if (Math.abs(camYaw) > 0.01f) poseStack.mulPose(Axis.YP.rotationDegrees(-camYaw));
            if (Math.abs(camPitch) > 0.01f) poseStack.mulPose(Axis.XP.rotationDegrees(-camPitch));
            buffer.item(cameraStack, poseStack, packedLight);
            poseStack.popPose();
        }
        if (rover.hasCombatModule()) {
            buffer.item(mountStack, poseStack, packedLight);
            ItemStack wp = rover.getSlotItem(RoverUnit.SLOT_WEAPON);
            if (!wp.isEmpty()) {
                float camYaw = rover.getCamYaw();
                float camPitch = rover.getCamPitch();
                if (org.restor.fpv.assembly.CameraViewState.isExternal()) {
                    camYaw = 0f; camPitch = 0f;
                } else if (playerAim) {
                    camYaw = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(partialTick, mc.player.yRotO, mc.player.getYRot()) - yaw),
                        -RoverUnit.MAX_AIM_YAW, RoverUnit.MAX_AIM_YAW);
                    camPitch = Mth.clamp(Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot()),
                        -RoverUnit.MAX_AIM_UP, RoverUnit.MAX_AIM_DOWN);
                }
                net.minecraft.world.phys.Vec3 probe = org.restor.fpv.client.WeaponMuzzleProbe.probe(wp);
                boolean pointBlank = wp.getItem().getClass().getName().startsWith("com.vicmatskiv.pointblank.");
                if (probe == null || pointBlank) MUZZLE_WORLD.remove(entity.getId());
                poseStack.pushPose();
                poseStack.translate((5.4f - 8f) / 16f, (11.55f - 8f) / 16f, (10.15f - 8f) / 16f);
                poseStack.mulPose(Axis.YP.rotationDegrees(-camYaw));
                poseStack.mulPose(Axis.XP.rotationDegrees(-camPitch));
                float gunScale = isAvaGun(wp) ? 0.75f : 0.42f;
                poseStack.scale(gunScale, gunScale, gunScale);
                if (isModernArsenalGun(wp)) {
                    // Modern Arsenal models are authored along +X with the muzzle at +X.
                    poseStack.mulPose(Axis.YP.rotationDegrees(90f));
                } else if (isAvaGun(wp)) {
                    float[] d = avaDisplay(wp);
                    if (d != null) {
                        poseStack.mulPose(new org.joml.Quaternionf().rotationXYZ(
                            (float) Math.toRadians(d[0]), (float) Math.toRadians(d[1]),
                            (float) Math.toRadians(d[2])));
                        poseStack.scale(d[3], d[4], d[5]);
                    }
                }
                if (probe != null && !pointBlank) {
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
                        org.slf4j.LoggerFactory.getLogger("fpv-weapons").info(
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
                            entity.getYRot(), rover.modelScale());
                    }
                }
                Object taczPrev = beginTaczThirdPerson(wp, mc);
                buffer.item(wp, pointBlank ? net.minecraft.world.item.ItemDisplayContext.GROUND
                    : net.minecraft.world.item.ItemDisplayContext.NONE, poseStack, packedLight, null);
                endTaczThirdPerson(taczPrev);
                poseStack.popPose();
            }
        }
        poseStack.popPose();

        if (!rover.isTracked() && !rover.isBoat()) {
            for (float[] w : WHEELS) {
                float spin = w[0] < 0f ? rover.getLeftWheelSpinDegrees(partialTick)
                                       : rover.getRightWheelSpinDegrees(partialTick);
                poseStack.pushPose();
                poseStack.translate(w[0] / 16f, w[1] / 16f, w[2] / 16f);
                if (Math.abs(spin) > 0.01f) poseStack.mulPose(Axis.XP.rotationDegrees(-spin));
                buffer.item(wheelStack, poseStack, packedLight);
                poseStack.popPose();
            }
        }
        poseStack.popPose();
    }

    private static boolean isModernArsenalGun(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        Class<?> c = stack.getItem().getClass();
        while (c != null) {
            if (c.getName().equals("com.levls.modernarsenal.GunItem")) return true;
            c = c.getSuperclass();
        }
        return false;
    }

    private static final java.util.Map<net.minecraft.world.item.Item, float[]> AVA_DISPLAY =
        new java.util.concurrent.ConcurrentHashMap<>();

    private static boolean isAvaGun(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        Class<?> c = stack.getItem().getClass();
        while (c != null) {
            if (c.getName().equals("dice.ava.item.gun.AVAGunItem")) return true;
            c = c.getSuperclass();
        }
        return false;
    }

    /** A.V.A authors every gun at its own model scale/orientation and normalizes it with the
     *  first-person item display transform. Rover mounts use the raw context, so apply the
     *  rotation/scale part of that transform without the first-person hand translation. */
    private static float[] avaDisplay(ItemStack stack) {
        net.minecraft.world.item.Item item = stack.getItem();
        float[] cached = AVA_DISPLAY.get(item);
        if (cached != null) return cached.length == 0 ? null : cached;
        float[] result = null;
        try {
            Class<?> models = Class.forName("dice.ava.client.renderer.AVAItemModels");
            Object inst = models.getField("INSTANCE").get(null);
            Object getter = ((java.util.Map<?, ?>) models.getMethod("getModelGetters").invoke(inst)).get(item);
            if (getter != null) {
                Class<?> getterCls = Class.forName("api.dice.game.client.model.ModelGetter");
                Object model = getterCls.getMethod("getModel",
                        Class.forName("net.minecraft.client.renderer.item.ItemModel"), ItemStack.class,
                        net.minecraft.client.multiplayer.ClientLevel.class,
                        Class.forName("net.minecraft.world.entity.ItemOwner"))
                    .invoke(getter, null, stack, Minecraft.getInstance().level, null);
                if (model != null) {
                    java.lang.reflect.Field pf = null;
                    for (Class<?> c = model.getClass(); c != null; c = c.getSuperclass()) {
                        try { pf = c.getDeclaredField("properties"); break; } catch (Throwable ignored) {}
                    }
                    if (pf != null) {
                        pf.setAccessible(true);
                        Object props = pf.get(model);
                        Object display = props.getClass().getField("display").get(props);
                        if (display instanceof java.util.Map<?, ?> dm) {
                            Object persp = dm.get(net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_RIGHT_HAND);
                            if (persp != null) {
                                Object rot = persp.getClass().getField("rotation").get(persp);
                                Object sc = persp.getClass().getField("scale").get(persp);
                                result = new float[]{
                                    ((org.joml.Vector3f) rot).x, ((org.joml.Vector3f) rot).y, ((org.joml.Vector3f) rot).z,
                                    ((org.joml.Vector3f) sc).x, ((org.joml.Vector3f) sc).y, ((org.joml.Vector3f) sc).z
                                };
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
        if (result == null) result = avaDisplayFromJson(item);
        AVA_DISPLAY.put(item, result == null ? new float[0] : result);
        return result;
    }

    private static float[] avaDisplayFromJson(net.minecraft.world.item.Item item) {
        try {
            String key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
            int colon = key.indexOf(':');
            String ns = colon > 0 ? key.substring(0, colon) : "ava";
            String path = colon > 0 ? key.substring(colon + 1) : key;
            String res = "assets/" + ns + "/models/item/" + path + ".json";
            java.io.InputStream in = item.getClass().getClassLoader().getResourceAsStream(res);
            if (in == null) in = RoverRenderer.class.getClassLoader().getResourceAsStream(res);
            if (in == null) in = Thread.currentThread().getContextClassLoader().getResourceAsStream(res);
            if (in == null) return null;
            com.google.gson.JsonObject root;
            try (java.io.InputStream stream = in) {
                root = com.google.gson.JsonParser.parseReader(
                    new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            }
            com.google.gson.JsonObject display = root.getAsJsonObject("display");
            if (display == null) return null;
            com.google.gson.JsonObject fp = display.getAsJsonObject("firstperson_righthand");
            if (fp == null) return null;
            float rx = 0f, ry = 0f, rz = 0f, sx = 1f, sy = 1f, sz = 1f;
            if (fp.has("rotation") && fp.get("rotation").isJsonArray()) {
                com.google.gson.JsonArray a = fp.getAsJsonArray("rotation");
                if (a.size() >= 3) { rx = a.get(0).getAsFloat(); ry = a.get(1).getAsFloat(); rz = a.get(2).getAsFloat(); }
            }
            if (fp.has("scale") && fp.get("scale").isJsonArray()) {
                com.google.gson.JsonArray a = fp.getAsJsonArray("scale");
                if (a.size() >= 3) { sx = a.get(0).getAsFloat(); sy = a.get(1).getAsFloat(); sz = a.get(2).getAsFloat(); }
            }
            return new float[]{rx, ry, rz, sx, sy, sz};
        } catch (Throwable ignored) {
            return null;
        }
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
