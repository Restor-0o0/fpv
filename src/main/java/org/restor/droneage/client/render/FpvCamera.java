package org.restor.droneage.client.render;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.restor.droneage.assembly.CameraViewState;
import org.restor.droneage.client.PilotView;
import org.restor.droneage.entity.DroneEntity;
import org.restor.droneage.entity.PlaneEntity;
import org.restor.droneage.entity.RoverEntity;

public final class FpvCamera {
    private FpvCamera() {}

    public static void onCameraSetup(ViewportEvent.ComputeCameraAngles event) {
        if (!PilotView.isFpvActive()) return;
        float pt = (float) event.getPartialTick();

        org.restor.droneage.entity.RoverUnit rover = PilotView.currentRoverUnit();
        if (rover != null) {
            if (rover instanceof RoverEntity re && CameraViewState.get() == CameraViewState.View.CHASE
                && net.minecraft.client.Minecraft.getInstance().player != null
                && net.minecraft.client.Minecraft.getInstance().player.getVehicle() == re) {
                Vec3 eye = re.chaseCameraPosition(pt);
                Vec3 target = re.chaseTargetPosition(pt);
                double dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
                double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (len > 1.0e-5) { dx /= len; dy /= len; dz /= len; }
                else { dx = 0; dy = 0; dz = 1; }
                event.setYaw((float) Math.toDegrees(Math.atan2(-dx, dz)));
                event.setPitch((float) -Math.toDegrees(Math.asin(Mth.clamp((float) dy, -1f, 1f))));
                event.setRoll(0f);
                return;
            }
            // Remote craft camera: drive the view with the pilot's mouse, like the leased camera.
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player != null && mc.player.getVehicle() != rover) {
                // Remote camera entity (rover/boat): vanilla feeds the craft's own rotation,
                // so drive the view from the pilot's mouse look instead.
                event.setYaw(mc.player.getYRot());
                event.setPitch(Mth.clamp(mc.player.getXRot(), -85f, 60f));
                event.setRoll(0f);
                return;
            }
            // Free mouse yaw and free look-up; only the steep look-down is limited
            // so the mast camera cannot see through the rover hull.
            event.setPitch(Mth.clamp(event.getPitch(), -85f, 60f));
            event.setRoll(0f);
            return;
        }

        DroneEntity drone = PilotView.currentDrone();
        PlaneEntity plane = PilotView.currentPlane();

        CameraViewState.View view = CameraViewState.get();
        if (view != CameraViewState.View.FPV && (drone != null || plane != null)) {
            if (view == CameraViewState.View.CHASE) {
                double cx, cy, cz;
                Vec3 eye;
                if (drone != null) {
                    eye = drone.recordingCameraPosition(pt);
                    cx = Mth.lerp(pt, drone.xOld, drone.getX());
                    cy = Mth.lerp(pt, drone.yOld, drone.getY()) + drone.getBbHeight() * 0.5;
                    cz = Mth.lerp(pt, drone.zOld, drone.getZ());
                } else {
                    eye = plane.recordingCameraPosition(pt);
                    cx = Mth.lerp(pt, plane.xOld, plane.getX());
                    cy = Mth.lerp(pt, plane.yOld, plane.getY()) + plane.getBbHeight() * 0.5;
                    cz = Mth.lerp(pt, plane.zOld, plane.getZ());
                }
                double dx = cx - eye.x, dy = cy - eye.y, dz = cz - eye.z;
                double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (len > 1.0e-5) { dx /= len; dy /= len; dz /= len; }
                else { dx = 0; dy = 0; dz = 1; }
                event.setYaw((float) Math.toDegrees(Math.atan2(-dx, dz)));
                event.setPitch((float) -Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, dy)))));
                event.setRoll(0f);
                return;
            }
            // Action-cam mounts move rigidly with the airframe.
            float yaw, pitch, roll;
            if (drone != null) {
                yaw = Mth.rotLerp(pt, drone.yRotO, drone.getYRot());
                pitch = Mth.lerp(pt, drone.xRotO, drone.getXRot());
                roll = Mth.lerp(pt, drone.getPrevRoll(), drone.getRoll());
            } else {
                yaw = Mth.rotLerp(pt, plane.yRotO, plane.getYRot());
                pitch = Mth.lerp(pt, plane.xRotO, plane.getXRot());
                roll = Mth.lerp(pt, plane.getPrevRoll(), plane.getRoll());
            }
            Quaternionf q = DroneEntity.attitudeQuat(yaw, pitch, roll);
            apply(event, DroneEntity.decomposeAttitude(q));
            return;
        }

        if (drone != null) {
            // Heavy rigs carry the camera on a stabilised belly gimbal: it follows the
            // airframe's heading only, so the horizon stays level.
            if (drone.isHeavyLift()) {
                float heading = Mth.rotLerp(pt, drone.yRotO, drone.getYRot());
                event.setYaw(heading + drone.getGimbalYaw());
                event.setPitch(-drone.getGimbalPitch());
                event.setRoll(0f);
                return;
            }
            // Slerp the whole orientation: per-axis Euler lerps jerk near pitch +-90
            // where the decomposition flips yaw/roll by 180 deg.
            Quaternionf q = new Quaternionf(
                    DroneEntity.attitudeQuat(drone.yRotO, drone.xRotO, drone.getPrevRoll()))
                .slerp(DroneEntity.attitudeQuat(drone.getYRot(), drone.getXRot(), drone.getRoll()), pt);
            q.rotateX((float) Math.toRadians(-drone.getCameraAngle()));
            apply(event, DroneEntity.decomposeAttitude(q));
            return;
        }

        if (plane == null) return;

        Quaternionf q = new Quaternionf(
                DroneEntity.attitudeQuat(plane.yRotO, plane.xRotO, plane.getPrevRoll()))
            .slerp(DroneEntity.attitudeQuat(plane.getYRot(), plane.getXRot(), plane.getRoll()), pt)
            .rotateY((float) Math.toRadians(-plane.getGimbalYaw()))
            .rotateX((float) Math.toRadians(-plane.getGimbalPitch()));
        if (plane.isStabilizedGimbalView()) {
            Vector3f fwd = q.transform(new Vector3f(0, 0, 1));
            event.setYaw((float) Math.toDegrees(Math.atan2(-fwd.x, fwd.z)));
            event.setPitch((float) -Math.toDegrees(Math.asin(Mth.clamp(fwd.y, -1f, 1f))));
            event.setRoll(0f);
        } else {
            apply(event, DroneEntity.decomposeAttitude(q));
        }
    }

    private static void apply(ViewportEvent.ComputeCameraAngles event, float[] a) {
        event.setYaw(a[0]);
        event.setPitch(a[1]);
        event.setRoll(a[2]);
    }
}
