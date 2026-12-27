package org.restor.fpv.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import org.restor.fpv.entity.DroneEntity;
import org.restor.fpv.entity.PlaneEntity;
import org.restor.fpv.entity.RoverEntity;

public final class PilotView {
    private static Minecraft mc() { return Minecraft.getInstance(); }

    private PilotView() {}

    // The drone this client is flying: as a passenger, or remotely via a control
    // station (server put our camera on the drone).
    public static DroneEntity currentDrone() {
        if (mc().player == null) return null;
        if (mc().player.getVehicle() instanceof DroneEntity d) return d;
        if (FpvCameraAnchor.viewEntity(mc()) instanceof DroneEntity d) return d;
        return null;
    }

    public static PlaneEntity currentPlane() {
        if (mc().player == null) return null;
        if (mc().player.getVehicle() instanceof PlaneEntity p) return p;
        return null;
    }

    public static RoverEntity currentRover() {
        if (mc().player == null) return null;
        if (mc().player.getVehicle() instanceof RoverEntity r) return r;
        if (FpvCameraAnchor.viewEntity(mc()) instanceof RoverEntity r) return r;
        return null;
    }

    public static org.restor.fpv.entity.RoverUnit currentRoverUnit() {
        if (mc().player == null) return null;
        if (mc().player.getVehicle() instanceof org.restor.fpv.entity.RoverUnit r) return r;
        if (FpvCameraAnchor.viewEntity(mc()) instanceof org.restor.fpv.entity.RoverUnit r) return r;
        return null;
    }

    public static boolean isFpvActive() {
        return (currentDrone() != null || currentPlane() != null || currentRoverUnit() != null)
            && mc().options.getCameraType() == CameraType.FIRST_PERSON;
    }
}
