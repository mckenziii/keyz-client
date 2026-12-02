package free.minced.framework.particle;

import free.minced.compat.Vertex;
import free.minced.framework.animation.hue.AnimationHue;
import free.minced.framework.animation.hue.EasingHue;
import free.minced.framework.color.CustomColor;
import free.minced.modules.impl.render.RenderCompat;
import free.minced.primary.IHolder;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import java.awt.*;

public class CustomParticle implements IHolder {
    private Vec3d position;
    private Vec3d prevPosition;
    private Vec3d velocity;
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

    public CustomParticle(Vec3d position, Vec3d velocity, Identifier texture, Color color) {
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

    /**
     * Adds this particle as a camera-facing quad to a batch started with
     * {@link RenderCompat#beginBillboards(Identifier)} (bound to {@link #getTexture()}), during the Render3DEvent.
     */
    public void render(BufferBuilder builder) {
        alphaAnimation.update(isDead() ? 0 : 1);
        sizeAnimation.update(isDead() ? 0 : 1);
        float currentSize = size;
        Color renderColor = new CustomColor(color.getRGB()).withAlpha(255 * alphaAnimation.getValue());
        Matrix4f matrix = RenderCompat.billboard(RenderCompat.lerp(prevPosition.x, position.x),
                RenderCompat.lerp(prevPosition.y, position.y), RenderCompat.lerp(prevPosition.z, position.z));
        Vertex.addUv(builder, matrix, 0, -currentSize, 0, 0.0F, 1.0F, renderColor.getRGB());
        Vertex.addUv(builder, matrix, -currentSize, -currentSize, 0, 1.0F, 1.0F, renderColor.getRGB());
        Vertex.addUv(builder, matrix, -currentSize, 0, 0, 1.0F, 0, renderColor.getRGB());
        Vertex.addUv(builder, matrix, 0, 0, 0, 0, 0, renderColor.getRGB());
    }

    public void setPosition(double x, double y, double z) {
        this.position = new Vec3d(x, y, z);
    }

    public void setVelocity(double x, double y, double z) {
        this.velocity = new Vec3d(x, y, z);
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

    public Vec3d getPosition() {
        return this.position;
    }

    public Vec3d getPrevPosition() {
        return this.prevPosition;
    }

    public Vec3d getVelocity() {
        return this.velocity;
    }

    public float getSize() {
        return this.size;
    }

    public Identifier getTexture() {
        return this.texture;
    }

    public int getAge() {
        return this.age;
    }

    public int getMaxAge() {
        return this.maxAge;
    }

    public double getGravityStrength() {
        return this.gravityStrength;
    }

    public boolean isAlive() {
        return this.alive;
    }

    public boolean isCollidesWithWorld() {
        return this.collidesWithWorld;
    }

    public AnimationHue getAlphaAnimation() {
        return this.alphaAnimation;
    }

    public AnimationHue getSizeAnimation() {
        return this.sizeAnimation;
    }

    public Color getColor() {
        return this.color;
    }

    public void setPosition(Vec3d position) {
        this.position = position;
    }

    public void setPrevPosition(Vec3d prevPosition) {
        this.prevPosition = prevPosition;
    }

    public void setVelocity(Vec3d velocity) {
        this.velocity = velocity;
    }

    public void setSize(float size) {
        this.size = size;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public void setMaxAge(int maxAge) {
        this.maxAge = maxAge;
    }

    public void setGravityStrength(double gravityStrength) {
        this.gravityStrength = gravityStrength;
    }

    public void setAlive(boolean alive) {
        this.alive = alive;
    }

    public void setCollidesWithWorld(boolean collidesWithWorld) {
        this.collidesWithWorld = collidesWithWorld;
    }
}
