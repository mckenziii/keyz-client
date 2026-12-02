package free.minced.systems.rotations;

import free.minced.primary.IHolder;
import java.util.concurrent.LinkedBlockingQueue;

public class Rotations implements IHolder {
    public static final LinkedBlockingQueue<RotationRequest> rotationQueue = new LinkedBlockingQueue<>();
    private static float preYaw;
    private static float prePitch;
    private static boolean rotated;

    /**
     * Only the newest request counts; stale ones used to pile up and get sent ticks later.
     */
    public static void rotate(double yaw, double pitch) {
        rotationQueue.clear();
        rotationQueue.add(new RotationRequest(yaw, pitch));
    }

    public static void onSendMovementPacketsPre() {
        if (mc.getCameraEntity() != mc.player) return;
        RotationRequest request = rotationQueue.poll();
        if (request != null) {
            preYaw = mc.player.getYaw();
            prePitch = mc.player.getPitch();
            rotated = true;
            mc.player.setYaw((float) request.yaw);
            mc.player.setPitch((float) request.pitch);
        }
    }

    public static void onSendMovementPacketsPost() {
        // a flag, not "preYaw != 0": looking exactly level (pitch 0) must still be restored
        if (rotated) {
            mc.player.setYaw(preYaw);
            mc.player.setPitch(prePitch);
            rotated = false;
        }
    }


    public static class RotationRequest {
        double yaw;
        double pitch;

        public RotationRequest(double yaw, double pitch) {
            this.yaw = yaw;
            this.pitch = pitch;
        }

        public double getYaw() {
            return this.yaw;
        }

        public double getPitch() {
            return this.pitch;
        }

        public void setYaw(double yaw) {
            this.yaw = yaw;
        }

        public void setPitch(double pitch) {
            this.pitch = pitch;
        }
    }
}
