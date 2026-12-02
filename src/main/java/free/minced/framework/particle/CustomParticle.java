package free.minced.framework.particle;

import free.minced.compat.Compat;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import free.minced.framework.animation.hue.AnimationHue;
import free.minced.framework.animation.hue.EasingHue;
import free.minced.framework.color.CustomColor;
import free.minced.framework.render.CameraCompat;
import free.minced.primary.IHolder;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.Camera;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.*;

@Getter
@Setter
public class CustomParticle implements IHolder {

    private Vec3 position, prevPosition;
    private Vec3 velocity;
    private float size = 3.0F;
    private final Identifier texture;
    private int age;
    private int maxAge = 100;
    private double gravityStrength = 0.04;
    private boolean alive;
    private boolean collidesWithWorld;
    private final AnimationHue alphaAnimation;
    private final AnimationHue sizeAnimation;
    private final Color color;

    public CustomParticle(Vec3 position, Vec3 velocity, Identifier texture, Color color) {
        this.position = position;
        this.prevPosition = position;
        this.velocity = velocity;
        this.texture = texture;
        this.color = color;
        this.age = 0;
        long animationDuration = maxAge * 5;
        this.alphaAnimation = new AnimationHue(EasingHue.CUBIC_IN_OUT, animationDuration);
        this.sizeAnimation = new AnimationHue(EasingHue.LINEAR, animationDuration);
        this.alive = true;
    }

    public void tick() {
        // Increase age and check if the particle should die
        this.age++;
        if (this.age >= this.maxAge) {
            this.markDead();
        }

        this.prevPosition = position;

        // Update position based on velocity
        this.position = this.position.add(this.velocity);

        // Apply gravity
//        this.velocity = this.velocity.add(0, -gravityStrength, 0);
    }

    public void render(BufferBuilder builder, Camera camera) {
        alphaAnimation.update(isDead() ? 0 : 1);
        sizeAnimation.update(isDead() ? 0 : 1);

        float currentSize = size;
        Color renderColor = new CustomColor(color.getRGB()).withAlpha(255 * alphaAnimation.getValue());

        free.minced.framework.render.RenderSystemCompat.setShaderTexture(0, texture);

        PoseStack matrices = new PoseStack();
        Matrix4f matrix = matrices.last().pose();

        matrices.mulPose(Axis.XP.rotationDegrees(Compat.pitch(camera)));
        matrices.mulPose(Axis.YP.rotationDegrees(Compat.yaw(camera) + 180.0F));

        Vec3 renderPos = getRenderPos(prevPosition, position);
        matrices.translate(renderPos.x(), renderPos.y(), renderPos.z());

        matrices.mulPose(Axis.YP.rotationDegrees(-Compat.yaw(camera)));
        matrices.mulPose(Axis.XP.rotationDegrees(Compat.pitch(camera)));

        builder.addVertex(matrix, 0, -currentSize, 0).setUv(0.0F, 1.0F).setColor(renderColor.getRGB());
        builder.addVertex(matrix, -currentSize, -currentSize, 0).setUv(1.0F, 1.0F).setColor(renderColor.getRGB());
        builder.addVertex(matrix, -currentSize, 0, 0).setUv(1.0F, 0).setColor(renderColor.getRGB());
        builder.addVertex(matrix, 0, 0, 0).setUv(0, 0).setColor(renderColor.getRGB());
    }

    public void setPosition(double x, double y, double z) {
        this.position = new Vec3(x, y, z);
    }

    public void setVelocity(double x, double y, double z) {
        this.velocity = new Vec3(x, y, z);
    }

    private void markDead() {
        this.alive = false;
    }

    public boolean isDead() {
        return !alive;
    }

    public boolean shouldRemove() {
        return isDead() && alphaAnimation.getValue() == 0;
    }

    private Vec3 getRenderPos(Vec3 prevPosition, Vec3 position) {
        double x = prevPosition.x() + ((position.x() - prevPosition.x()) * mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) - CameraCompat.getPos(mc.getEntityRenderDispatcher().camera).x();
        double y = prevPosition.y() + ((position.y() - prevPosition.y()) * mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) - CameraCompat.getPos(mc.getEntityRenderDispatcher().camera).y();
        double z = prevPosition.z() + ((position.z() - prevPosition.z()) * mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) - CameraCompat.getPos(mc.getEntityRenderDispatcher().camera).z();
        return new Vec3(x, y, z);
    }
}
