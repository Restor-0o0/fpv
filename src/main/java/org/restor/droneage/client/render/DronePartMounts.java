package org.restor.droneage.client.render;

import org.restor.droneage.assembly.DroneVisual;
import org.restor.droneage.assembly.MountPoint;

/**
 * Shared layout for the electronics stack that sits on top of the frame.
 * The world renderers, the NPC renderer and the assembly-station preview all use
 * these offsets so an assembled drone looks identical everywhere.
 */
public final class DronePartMounts {
    private DronePartMounts() {}

    /** Flight controller: sits on top of the frame stack, slightly ahead of center. */
    public static final MountPoint FC = new MountPoint(0f, 0.03f, -0.01f);
    /** Video transmitter: behind the FC, under the rear of the battery. */
    public static final MountPoint VTX = new MountPoint(0f, 0.04f, 0.12f);
    /** Firmware chip: thin board layered above the avionics stack. */
    public static final MountPoint FIRMWARE = new MountPoint(0f, 0.084f, 0.02f);

    public static float fcScale(DroneVisual v) {
        return v.electronicsScale();
    }

    public static float vtxScale(DroneVisual v) {
        return v.electronicsScale() * 0.9f;
    }

    public static float firmwareScale(DroneVisual v) {
        return v.electronicsScale() * 0.45f;
    }
}
