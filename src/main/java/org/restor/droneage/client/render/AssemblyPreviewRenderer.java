package org.restor.droneage.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.restor.droneage.assembly.DroneAssembly;
import org.restor.droneage.assembly.DroneVisual;
import org.restor.droneage.assembly.FrameRole;
import org.restor.droneage.assembly.FrameSpec;
import org.restor.droneage.assembly.MountPoint;
import org.restor.droneage.component.ComponentType;

/**
 * Draws the live assembly in the station preview. The same mount points and visual
 * scales the in-world renderers use are reused, so the preview matches the aircraft
 * that comes out of the station. The screen itself paints the 2D workbench behind it.
 */
public final class AssemblyPreviewRenderer {
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final float PLANE_MODEL_SCALE = 1.95f;
    private AssemblyPreviewRenderer() {}

    private static Layout layout(DroneAssembly assembly, FrameSpec spec, DroneVisual v, int size) {
        boolean wing = spec.isFixedWing();
        float planeScale = wing ? PLANE_MODEL_SCALE * planeModelScale(spec.role()) : 1f;
        float rootScale = wing ? planeScale : v.scale();

        float rawExtent = wing ? 0.55f : 0.5f;
        for (int i = 0; i < spec.motorCount(); i++) {
            MountPoint m = spec.motorMounts().get(i);
            float mx = wing ? m.x() : m.x() * v.armSpread();
            float mz = wing ? m.z() : m.z() * v.armSpread();
            float halfProp = 0.5f * (wing ? v.propScale() * 0.8f : v.propScale());
            rawExtent = Math.max(rawExtent, Math.max(Math.abs(mx), Math.abs(mz)) + halfProp);
        }
        if (!wing) {
            rawExtent = Math.max(rawExtent, 0.5f * v.frameScale());
        } else {
            rawExtent = Math.max(rawExtent, 0.56f);
        }
        float posedExtent = Math.max(0.12f, rawExtent * rootScale);
        float pxPerBlock = (size * 0.90f) / (2f * posedExtent);
        return new Layout(wing, spec, v, rootScale, pxPerBlock);
    }

    private static float planeModelScale(FrameRole role) {
        return switch (role) {
            case CARRIER -> 1.6f;
            case LOITER -> 1.35f;
            case SPOTTER -> 1.25f;
            default -> 1f;
        };
    }

    private record Layout(boolean wing, FrameSpec spec, DroneVisual visual, float rootScale,
                          float pxPerBlock) {
        float screenPerRawUnit() { return pxPerBlock * rootScale; }
    }

    /**
     * Orbit-camera rotation: yaw is the azimuth from the nose (0 = straight from the front,
     * 45 = from the side of a quad's front-right arm), pitch is the elevation above the table.
     * Rows of the rotation are (right, up, toward-viewer), so the nose faces the pilot and
     * the top of the airframe is visible from above.
     */
    private static Quaternionf cameraRotation(float yawDeg, float pitchDeg) {
        float yaw = (float) Math.toRadians(180f + yawDeg);
        float pitch = (float) Math.toRadians(pitchDeg);
        return new Quaternionf().rotationX(pitch).mul(new Quaternionf().rotationY(yaw));
    }

    private static Quaternionf orientation(FrameSpec spec, float yawDeg, float pitchDeg) {
        // Same upright presentation for every frame; tailsitters are not flipped onto their
        // tail in the workshop preview.
        return cameraRotation(yawDeg, pitchDeg);
    }

    /** Bench + fitted aircraft (or just the bench when the frame slot is empty). */
    public static void render(GuiGraphics g, DroneAssembly assembly, int cx, int cy, int size,
                              float yawDeg, float pitchDeg) {
        renderScene(g, assembly, ItemStack.EMPTY, cx, cy, size, yawDeg, pitchDeg);
    }

    /** Bench + one isolated component, used by the part inspection mode. */
    public static void renderSingle(GuiGraphics g, ItemStack stack, int cx, int cy, int size,
                                    float yawDeg, float pitchDeg) {
        renderScene(g, null, stack, cx, cy, size, yawDeg, pitchDeg);
    }

    private static void renderScene(GuiGraphics g, DroneAssembly assembly, ItemStack single,
                                    int cx, int cy, int size, float yawDeg, float pitchDeg) {
        boolean singleMode = single != null && !single.isEmpty();
        boolean assemblyMode = !singleMode && assembly != null && !assembly.frame.isEmpty()
            && assembly.frameSpec() != null;

        MultiBufferSource.BufferSource buffer = g.bufferSource();
        boolean depthWas = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean cullWas = GL11.glIsEnabled(GL11.GL_CULL_FACE);

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.disableCull();
        try {
            if (singleMode) {
                renderSingleItem(g, single, cx, cy, size, yawDeg, pitchDeg, buffer);
            } else if (assemblyMode) {
                renderAssemblyModel(g, assembly, cx, cy, size, yawDeg, pitchDeg, buffer);
            }
            g.flush();
        } finally {
            if (cullWas) RenderSystem.enableCull(); else RenderSystem.disableCull();
            if (!depthWas) RenderSystem.disableDepthTest();
        }
    }

    private static void renderSingleItem(GuiGraphics g, ItemStack stack, int cx, int cy, int size,
                                         float yawDeg, float pitchDeg, MultiBufferSource buffer) {
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy, 0);
        float px = size * 1.02f;
        ps.scale(px, -px, px);
        ps.mulPose(cameraRotation(yawDeg, pitchDeg));
        renderItem(stack, ps, buffer);
        ps.popPose();
    }

    private static void renderAssemblyModel(GuiGraphics g, DroneAssembly assembly, int cx, int cy, int size,
                                            float yawDeg, float pitchDeg, MultiBufferSource buffer) {
        FrameSpec spec = assembly.frameSpec();
        if (spec == null) return;
        DroneVisual v = DroneVisual.of(spec);
        Layout layout = layout(assembly, spec, v, size);
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy, 0);
        // GUI y grows down: flip the model's up axis AFTER camera rotation (T * S * R * S).
        ps.scale(layout.pxPerBlock(), -layout.pxPerBlock(), layout.pxPerBlock());
        ps.mulPose(orientation(spec, yawDeg, pitchDeg));
        ps.scale(layout.rootScale(), layout.rootScale(), layout.rootScale());
        try {
            if (layout.wing()) {
                renderPlane(assembly, spec, v, ps, buffer);
            } else {
                renderMultirotor(assembly, spec, v, ps, buffer);
            }
        } finally {
            ps.popPose();
        }
    }

    private static void renderMultirotor(DroneAssembly a, FrameSpec spec, DroneVisual v,
                                         PoseStack ps, MultiBufferSource buffer) {
        if (!a.frame.isEmpty()) {
            ps.pushPose();
            ps.scale(v.frameScale(), v.frameScale(), v.frameScale());
            renderItem(a.frame, ps, buffer);
            ps.popPose();
        }
        if (!a.battery.isEmpty()) {
            MountPoint m = spec.batteryMount();
            renderItemAt(a.battery, ps, buffer, m.x(), m.y(), m.z(), 0, v.batteryScale());
        }
        if (!a.camera.isEmpty()) {
            MountPoint m = spec.cameraMount();
            ps.pushPose();
            ps.translate(m.x(), m.y(), m.z());
            ps.mulPose(Axis.XP.rotationDegrees(22.5f));
            ps.scale(v.cameraScale(), v.cameraScale(), v.cameraScale());
            renderItem(a.camera, ps, buffer);
            ps.popPose();
        }
        if (!a.module.isEmpty()) {
            MountPoint m = spec.moduleMount();
            renderItemAt(a.module, ps, buffer, m.x(), m.y(), m.z(), 0, v.moduleScale());
        }
        if (!a.fc.isEmpty()) {
            MountPoint m = DronePartMounts.FC;
            renderItemAt(a.fc, ps, buffer, m.x(), m.y(), m.z(), 0, DronePartMounts.fcScale(v));
        }
        if (!a.vtx.isEmpty()) {
            MountPoint m = DronePartMounts.VTX;
            renderItemAt(a.vtx, ps, buffer, m.x(), m.y(), m.z(), 0, DronePartMounts.vtxScale(v));
        }
        if (!a.firmware.isEmpty()) {
            MountPoint m = DronePartMounts.FIRMWARE;
            renderItemAt(a.firmware, ps, buffer, m.x(), m.y(), m.z(), 0,
                DronePartMounts.firmwareScale(v));
        }

        boolean axial = spec.role() == FrameRole.INTERCEPTOR;
        for (int i = 0; i < spec.motorCount(); i++) {
            MountPoint m = spec.motorMounts().get(i);
            float x = m.x() * v.armSpread();
            float z = m.z() * v.armSpread();
            if (axial) {
                float y = m.y() * v.armSpread();
                renderRotorAt(a.motors[i], ps, buffer, x, y, z, 0, v.motorScale());
                renderRotorAt(a.props[i], ps, buffer, x, y, z - v.propLift(), 0, v.propScale());
            } else {
                renderItemAt(a.motors[i], ps, buffer, x, m.y(), z, 0, v.motorScale());
                renderItemAt(a.props[i], ps, buffer, x, m.y() + v.propLift(), z, 0, v.propScale());
            }
        }
    }

    private static void renderPlane(DroneAssembly a, FrameSpec spec, DroneVisual v,
                                    PoseStack ps, MultiBufferSource buffer) {
        if (!a.frame.isEmpty()) {
            renderItem(a.frame, ps, buffer);
        }
        if (a.camera != null && !a.camera.isEmpty()) {
            MountPoint m = spec.cameraMount();
            // Fixed-wing cameras are mounted straight along the nose, like the world renderer.
            renderItemAt(a.camera, ps, buffer, m.x(), m.y(), m.z(), 0, v.cameraScale());
        }
        for (int i = 0; i < spec.motorCount(); i++) {
            MountPoint m = spec.motorMounts().get(i);
            boolean pusher = m.z() > 0f;
            renderItemAt(a.motors[i], ps, buffer, m.x(), m.y(), m.z(), 0, v.motorScale(), pusher, false);
            renderItemAt(a.props[i], ps, buffer, m.x(), m.y(), m.z(), 0, v.propScale() * 0.8f, pusher, true);
        }
    }

    private static void renderItemAt(ItemStack stack, PoseStack ps, MultiBufferSource buffer,
                                     float x, float y, float z, float spinDeg, float scale) {
        renderItemAt(stack, ps, buffer, x, y, z, spinDeg, scale, false, false);
    }

    private static void renderItemAt(ItemStack stack, PoseStack ps, MultiBufferSource buffer,
                                     float x, float y, float z, float spinDeg, float scale,
                                     boolean flip, boolean zSpin) {
        if (stack.isEmpty()) return;
        ps.pushPose();
        boolean rocketPod = stack.is(org.restor.droneage.component.ModComponents.MODULE_ROCKET_POD.get());
        if (rocketPod) {
            scale *= 0.5f;
            y -= 0.34f * scale;
        }
        ps.translate(x, y, z);
        ps.scale(scale, scale, scale);
        if (flip) ps.mulPose(Axis.YP.rotationDegrees(180f));
        if (zSpin) ps.mulPose(Axis.ZP.rotationDegrees(spinDeg));
        else if (spinDeg != 0f) ps.mulPose(Axis.YP.rotationDegrees(spinDeg));
        if (stack.is(org.restor.droneage.component.ModComponents.MODULE_ROCKET_POD.get())) ps.translate(0.5f, 0.5f, 0.5f);
        renderItem(stack, ps, buffer);
        ps.popPose();
    }

    private static void renderRotorAt(ItemStack stack, PoseStack ps, MultiBufferSource buffer,
                                      float x, float y, float z, float spinDeg, float scale) {
        if (stack.isEmpty()) return;
        ps.pushPose();
        ps.translate(x, y, z);
        ps.mulPose(Axis.XP.rotationDegrees(-90f));
        ps.scale(scale, scale, scale);
        if (spinDeg != 0f) ps.mulPose(Axis.YP.rotationDegrees(spinDeg));
        renderItem(stack, ps, buffer);
        ps.popPose();
    }

    private static void renderItem(ItemStack stack, PoseStack ps, MultiBufferSource buffer) {
        if (stack.isEmpty()) return;
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
            FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ps, buffer, null, 0);
    }

    /**
     * Projects a model-local attachment point to screen coordinates, matching the pose
     * used by {@link #render}. Used by the station UI to draw wires from slots to mounts.
     */
    public static float[] project(DroneAssembly assembly, MountPoint point, int cx, int cy, int size,
                                  float yawDeg, float pitchDeg) {
        if (assembly.frame.isEmpty()) return new float[]{cx, cy};
        FrameSpec spec = assembly.frameSpec();
        if (spec == null) return new float[]{cx, cy};
        DroneVisual v = DroneVisual.of(spec);
        Layout layout = layout(assembly, spec, v, size);
        return project(layout, spec, point, cx, cy, yawDeg, pitchDeg);
    }

    private static float[] project(Layout layout, FrameSpec spec, MountPoint point, int cx, int cy,
                                   float yawDeg, float pitchDeg) {
        // Match the render pose exactly (T * S(px,-px,px) * R_cam * S(root)): rotate the
        // point first, then map camera x to screen x and camera y to screen up.
        float s = layout.screenPerRawUnit();
        Vector3f p = new Vector3f(point.x() * s, point.y() * s, point.z() * s);
        orientation(spec, yawDeg, pitchDeg).transform(p);
        return new float[]{cx + p.x, cy - p.y};
    }

    /** Attachment point in model-root coordinates for a component type. */
    public static MountPoint attachmentPoint(DroneAssembly assembly, FrameSpec spec, ComponentType type,
                                             int motorIndex) {
        DroneVisual v = DroneVisual.of(spec);
        boolean wing = spec.isFixedWing();
        boolean axial = spec.role() == FrameRole.INTERCEPTOR;
        if (type == ComponentType.MOTOR) {
            MountPoint m = spec.motorMounts().get(Math.max(0, Math.min(motorIndex, spec.motorCount() - 1)));
            if (wing) return m;
            return new MountPoint(m.x() * v.armSpread(), axial ? m.y() * v.armSpread() : m.y(),
                m.z() * v.armSpread());
        }
        if (type == ComponentType.PROPELLER) {
            MountPoint m = spec.motorMounts().get(Math.max(0, Math.min(motorIndex, spec.motorCount() - 1)));
            if (wing) return m;
            float px = m.x() * v.armSpread();
            float py = axial ? m.y() * v.armSpread() : m.y();
            float pz = m.z() * v.armSpread();
            if (axial) return new MountPoint(px, py, pz - v.propLift());
            return new MountPoint(px, py + v.propLift(), pz);
        }
        return switch (type) {
            case BATTERY -> spec.batteryMount();
            case CAMERA -> spec.cameraMount();
            case MODULE -> spec.moduleMount();
            case FLIGHT_CONTROLLER -> DronePartMounts.FC;
            case VTX -> DronePartMounts.VTX;
            case FIRMWARE -> DronePartMounts.FIRMWARE;
            default -> new MountPoint(0f, 0f, 0f);
        };
    }
}
