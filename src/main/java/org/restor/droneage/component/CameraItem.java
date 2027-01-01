package org.restor.droneage.component;

// Camera component: tilt angle becomes the drone's camera uptilt, FOV reserved for
// a future per-camera FOV override.
public class CameraItem extends ComponentItem {
    public CameraItem(ComponentStats stats) {
        super(stats);
    }

    public float getTilt() {
        return getStats().cameraTiltAngle();
    }

    public float getFov() {
        return getStats().cameraFov();
    }
}
