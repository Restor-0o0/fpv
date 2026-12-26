package org.restor.fpv.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.restor.fpv.assembly.DroneAssembly;
import org.restor.fpv.assembly.DroneVisual;
import org.restor.fpv.assembly.FrameRole;
import org.restor.fpv.assembly.FrameSpec;
import org.restor.fpv.assembly.MountPoint;
import org.restor.fpv.component.ComponentType;
import org.restor.fpv.entity.ModEntities;

/**
 * Draws the live assembly in the station preview. The same mount points and visual
 * scales the in-world renderers use are reused, so the preview matches the aircraft
 * that comes out of the station. The screen itself paints the 2D workbench behind it.
 */
public final class AssemblyPreviewRenderer {
    private static final int FULL_BRIGHT = 15728880;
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

    /**
     * The picture-in-picture GUI target uses GUI y-down coordinates, so world/models have
     * to be flipped 180 degrees around X before being submitted; this yields the same
     * orientation as {@link #project} (screen x right, screen y down).
     */
    private static Quaternionf pipelineRotation(float yawDeg, float pitchDeg) {
        return new Quaternionf().rotationX((float) Math.PI).mul(cameraRotation(yawDeg, pitchDeg));
    }

    /** Assembly preview, submitted as a picture-in-picture entity render state. */
    public static void render(GuiGraphicsExtractor g, DroneAssembly assembly, int cx, int cy, int size,
                              float yawDeg, float pitchDeg) {
        if (assembly == null || assembly.frame.isEmpty()) return;
        FrameSpec spec = assembly.frameSpec();
        if (spec == null) return;
        DroneVisual v = DroneVisual.of(spec);
        Layout layout = layout(assembly, spec, v, size);
        ModularDroneRenderer.State state = new ModularDroneRenderer.State();
        state.entityType = ModEntities.MODULAR.get();
        state.previewAssembly = assembly;
        state.lightCoords = FULL_BRIGHT;
        submit(g, state, layout.screenPerRawUnit(), pipelineRotation(yawDeg, pitchDeg), cx, cy, size);
    }

    /** One isolated component, used by the part inspection mode. */
    public static void renderSingle(GuiGraphicsExtractor g, ItemStack stack, int cx, int cy, int size,
                                    float yawDeg, float pitchDeg) {
        if (stack == null || stack.isEmpty()) return;
        ModularDroneRenderer.State state = new ModularDroneRenderer.State();
        state.entityType = ModEntities.MODULAR.get();
        state.previewItem = stack;
        state.lightCoords = FULL_BRIGHT;
        submit(g, state, size * 1.02f, pipelineRotation(yawDeg, pitchDeg), cx, cy, size);
    }

    private static void submit(GuiGraphicsExtractor g, ModularDroneRenderer.State state, float scale,
                               Quaternionf rotation, int cx, int cy, int size) {
        g.entity(state, scale, new Vector3f(0f, 0f, 0f), rotation, null,
            cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2);
    }

    /** Draws the fitted model in raw model space (the PIP scale already carries the size). */
    static void renderModel(DroneAssembly a, PoseStack ps, SubmitBuffers buffer, int light) {
        FrameSpec spec = a.frameSpec();
        if (spec == null) return;
        DroneVisual v = DroneVisual.of(spec);
        if (spec.isFixedWing()) {
            renderPlane(a, spec, v, ps, buffer, light);
        } else {
            renderMultirotor(a, spec, v, ps, buffer, light);
        }
    }

    private static void renderMultirotor(DroneAssembly a, FrameSpec spec, DroneVisual v,
                                         PoseStack ps, SubmitBuffers buffer, int light) {
        if (!a.frame.isEmpty()) {
            ps.pushPose();
            ps.scale(v.frameScale(), v.frameScale(), v.frameScale());
            buffer.item(a.frame, ps, light);
            ps.popPose();
        }
        if (!a.battery.isEmpty()) {
            MountPoint m = spec.batteryMount();
            renderItemAt(a.battery, ps, buffer, light, m.x(), m.y(), m.z(), v.batteryScale());
        }
        if (!a.camera.isEmpty()) {
            MountPoint m = spec.cameraMount();
            ps.pushPose();
            ps.translate(m.x(), m.y(), m.z());
            ps.mulPose(Axis.XP.rotationDegrees(22.5f));
            ps.scale(v.cameraScale(), v.cameraScale(), v.cameraScale());
            buffer.item(a.camera, ps, light);
            ps.popPose();
        }
        if (!a.module.isEmpty()) {
            MountPoint m = spec.moduleMount();
            renderItemAt(a.module, ps, buffer, light, m.x(), m.y(), m.z(), v.moduleScale());
        }
        if (!a.fc.isEmpty()) {
            MountPoint m = DronePartMounts.FC;
            renderItemAt(a.fc, ps, buffer, light, m.x(), m.y(), m.z(), DronePartMounts.fcScale(v));
        }
        if (!a.vtx.isEmpty()) {
            MountPoint m = DronePartMounts.VTX;
            renderItemAt(a.vtx, ps, buffer, light, m.x(), m.y(), m.z(), DronePartMounts.vtxScale(v));
        }
        if (!a.firmware.isEmpty()) {
            MountPoint m = DronePartMounts.FIRMWARE;
            renderItemAt(a.firmware, ps, buffer, light, m.x(), m.y(), m.z(),
                DronePartMounts.firmwareScale(v));
        }

        boolean axial = spec.role() == FrameRole.INTERCEPTOR;
        for (int i = 0; i < spec.motorCount(); i++) {
            MountPoint m = spec.motorMounts().get(i);
            float x = m.x() * v.armSpread();
            float z = m.z() * v.armSpread();
            if (axial) {
                float y = m.y() * v.armSpread();
                renderRotorAt(a.motors[i], ps, buffer, light, x, y, z, v.motorScale());
                renderRotorAt(a.props[i], ps, buffer, light, x, y, z - v.propLift(), v.propScale());
            } else {
                renderItemAt(a.motors[i], ps, buffer, light, x, m.y(), z, v.motorScale());
                renderItemAt(a.props[i], ps, buffer, light, x, m.y() + v.propLift(), z, v.propScale());
            }
        }
    }

    private static void renderPlane(DroneAssembly a, FrameSpec spec, DroneVisual v,
                                    PoseStack ps, SubmitBuffers buffer, int light) {
        if (!a.frame.isEmpty()) {
            buffer.item(a.frame, ps, light);
        }
        if (a.camera != null && !a.camera.isEmpty()) {
            MountPoint m = spec.cameraMount();
            // Fixed-wing cameras are mounted straight along the nose, like the world renderer.
            renderItemAt(a.camera, ps, buffer, light, m.x(), m.y(), m.z(), v.cameraScale());
        }
        for (int i = 0; i < spec.motorCount(); i++) {
            MountPoint m = spec.motorMounts().get(i);
            boolean pusher = m.z() > 0f;
            renderPlanePart(a.motors[i], ps, buffer, light, m, v.motorScale(), pusher, false);
            renderPlanePart(a.props[i], ps, buffer, light, m, v.propScale() * 0.8f, pusher, true);
        }
    }

    private static void renderItemAt(ItemStack stack, PoseStack ps, SubmitBuffers buffer,
                                     int light, float x, float y, float z, float scale) {
        if (stack.isEmpty()) return;
        ps.pushPose();
        ps.translate(x, y, z);
        ps.scale(scale, scale, scale);
        buffer.item(stack, ps, light);
        ps.popPose();
    }

    private static void renderPlanePart(ItemStack stack, PoseStack ps, SubmitBuffers buffer,
                                        int light, MountPoint at, float scale, boolean flip, boolean zSpin) {
        if (stack.isEmpty()) return;
        ps.pushPose();
        ps.translate(at.x(), at.y(), at.z());
        ps.scale(scale, scale, scale);
        if (flip) ps.mulPose(Axis.YP.rotationDegrees(180f));
        if (zSpin) ps.mulPose(Axis.ZP.rotationDegrees(0f));
        buffer.item(stack, ps, light);
        ps.popPose();
    }

    private static void renderRotorAt(ItemStack stack, PoseStack ps, SubmitBuffers buffer,
                                      int light, float x, float y, float z, float scale) {
        if (stack.isEmpty()) return;
        ps.pushPose();
        ps.translate(x, y, z);
        ps.mulPose(Axis.XP.rotationDegrees(-90f));
        ps.scale(scale, scale, scale);
        buffer.item(stack, ps, light);
        ps.popPose();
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
        // Match the render pose exactly: rotate the point, then map camera x to screen x
        // and camera y to screen up.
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
