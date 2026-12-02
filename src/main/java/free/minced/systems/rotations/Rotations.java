package free.minced.systems.rotations;

import free.minced.primary.IHolder;

import lombok.Getter;
import lombok.Setter;

import java.util.concurrent.LinkedBlockingQueue;

@Getter
@Setter
public class Rotations implements IHolder {

    public static final LinkedBlockingQueue<RotationRequest> rotationQueue = new LinkedBlockingQueue<>();

    private static float preYaw, prePitch;
    private static boolean rotated;

    /** Only the newest request counts; stale ones used to pile up and get sent ticks later. */
    public static void rotate(double yaw, double pitch) {
        rotationQueue.clear();
        rotationQueue.add(new RotationRequest(yaw, pitch));
    }

    public static void onSendMovementPacketsPre() {
        if (mc.getCameraEntity() != mc.player) return;

        RotationRequest request = rotationQueue.poll();
        if (request != null) {
            preYaw = mc.player.getYRot();
            prePitch = mc.player.getXRot();
            rotated = true;

            mc.player.setYRot((float) request.yaw);
            mc.player.setXRot((float) request.pitch);
        }
    }

    public static void onSendMovementPacketsPost() {
        // a flag, not "preYaw != 0": looking exactly level (pitch 0) must still be restored
        if (rotated) {
            mc.player.setYRot(preYaw);
            mc.player.setXRot(prePitch);
            rotated = false;
        }
    }

    @Getter
    @Setter
    public static class RotationRequest {
        double yaw;
        double pitch;

        public RotationRequest(double yaw, double pitch) {
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }
}