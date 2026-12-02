package free.minced.modules.impl.render;

import free.minced.compat.Compat;
import free.minced.compat.Vertex;
import free.minced.events.Event;
import free.minced.events.impl.player.PacketEvent;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.color.ClientColors;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.primary.math.MathHandler;
import free.minced.systems.SharedClass;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.NumberSetting;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import static free.minced.framework.color.ColorHandler.injectAlpha;
import static free.minced.modules.impl.render.BlowParticles.interpolatePos;

/** Fireflies and stars floating in the air around you. */
@ModuleDescriptor(name = "WorldParticles", category = ModuleCategory.RENDER)
public class WorldParticles extends Module {
    private final BooleanSetting fireFliesBool = new BooleanSetting("Flies", this, true);
    private final BooleanSetting particlesBool = new BooleanSetting("Particles", this, true);

    private final BooleanSetting allowMove = new BooleanSetting("Allow Particles Move", this, false, () -> !particlesBool.isEnabled());

    public final NumberSetting fliesSize = new NumberSetting("Flies Size", this, 1, 0.1F, 6, 0.1, () -> !fireFliesBool.isEnabled());
    public final NumberSetting fliesCount = new NumberSetting("Flies Count", this, 4, 4, 800, 1, () -> !fireFliesBool.isEnabled());

    public final NumberSetting particlesSize = new NumberSetting("Particles Size", this, 1, 0.1F, 6, 0.1, () -> !particlesBool.isEnabled());
    public final NumberSetting particlesCount = new NumberSetting("Particles Count", this, 4, 4, 800, 1, () -> !particlesBool.isEnabled());

    private final ArrayList<ParticleBase> fireFlies = new ArrayList<>();
    private final ArrayList<ParticleBase> particles = new ArrayList<>();

    @Override
    public void onEvent(Event e) {
        if (e instanceof PacketEvent.Receive event) {
            if (event.getPacket() instanceof PlayerPositionLookS2CPacket) {
                // (this used to copy the flies *size* into the flies *count*, leaving 1 firefly after every teleport)
                float prevSizeValue1 = fliesSize.getValue().floatValue();
                fliesSize.setValue(prevSizeValue1 - 0.0001f);
                fliesSize.setValue(prevSizeValue1);

                float prevSizeValue2 = particlesSize.getValue().floatValue();
                particlesSize.setValue(prevSizeValue2 - 0.0001f);
                particlesSize.setValue(prevSizeValue2);
            }
        }

        if (e instanceof UpdatePlayerEvent) {
            if (mc.player == null || mc.world == null) return;
            fireFlies.removeIf(ParticleBase::tick);

            particles.removeIf(ParticleBase::tick);

            if (fireFliesBool.isEnabled()) {
                for (int i = fireFlies.size(); i < fliesCount.getValue().intValue(); i++) {
                    fireFlies.add(new FireFly(
                            (float) (mc.player.getX() + MathHandler.randomize(-25f, 25f)),
                            (float) (mc.player.getY() + MathHandler.randomize(2f, 15f)),
                            (float) (mc.player.getZ() + MathHandler.randomize(-25f, 25f)),
                            MathHandler.randomize(-0.2f, 0.2f),
                            MathHandler.randomize(-0.1f, 0.1f),
                            MathHandler.randomize(-0.2f, 0.2f)));
                }
            }
            if (particlesBool.isEnabled()) {
                for (int j = particles.size(); j < particlesCount.getValue().intValue(); j++) {
                    boolean drop = allowMove.isEnabled();

                    particles.add(new ParticleBase(
                            (float) (mc.player.getX() + MathHandler.randomize(-48f, 48f)),
                            (float) (mc.player.getY() + MathHandler.randomize(2, 48f)),
                            (float) (mc.player.getZ() + MathHandler.randomize(-48f, 48f)),
                            drop ? 0 : MathHandler.randomize(-0.4f, 0.4f),
                            drop ? MathHandler.randomize(-0.2f, -0.05f) : MathHandler.randomize(-0.1f, 0.1f),
                            drop ? 0 : MathHandler.randomize(-0.4f, 0.4f)));
                }
            }
        }
        if (e instanceof Render3DEvent) {
            if (mc.player == null) return;
            if (fireFliesBool.isEnabled() && !fireFlies.isEmpty()) {
                BufferBuilder buffer = RenderCompat.beginBillboards(SharedClass.FIRE_FLIES_LOCATION);
                fireFlies.forEach(p -> p.render(buffer));
                RenderCompat.endBillboards();
            }
            if (particlesBool.isEnabled() && !particles.isEmpty()) {
                BufferBuilder buffer = RenderCompat.beginBillboards(SharedClass.STAR_LOCATION);
                particles.forEach(p -> p.render(buffer));
                RenderCompat.endBillboards();
            }
        }
    }

    public static class Trail {
        private final Vec3d from;
        private final Vec3d to;
        private final Color color;
        private int ticks, prevTicks;

        public Trail(Vec3d from, Vec3d to, Color color) {
            this.from = from;
            this.to = to;
            this.ticks = 10;
            this.color = color;
        }

        /** Camera-facing quad matrix at this point of the trail. */
        public Matrix4f interpolate(float pt) {
            return RenderCompat.billboard(from.x + ((to.x - from.x) * pt), from.y + ((to.y - from.y) * pt), from.z + ((to.z - from.z) * pt));
        }

        public double animation(float pt) {
            return (this.prevTicks + (this.ticks - this.prevTicks) * pt) / 10.;
        }

        public boolean update() {
            this.prevTicks = this.ticks;
            return this.ticks-- <= 0;
        }

        public Color color() {
            return color;
        }
    }

    public class FireFly extends ParticleBase {
        private final List<Trail> trails = new ArrayList<>();

        public FireFly(float posX, float posY, float posZ, float motionX, float motionY, float motionZ) {
            super(posX, posY, posZ, motionX, motionY, motionZ);
        }

        @Override
        public boolean tick() {

            if (BlowParticles.distanceToSqr(posX, posY, posZ) > 100) age -= 4;
            else if (!mc.world.isAir(new BlockPos((int) posX, (int) posY, (int) posZ))) age -= 8;
            else age--;

            if (age < 0)
                return true;

            trails.removeIf(Trail::update);

            prevposX = posX;
            prevposY = posY;
            prevposZ = posZ;

            posX += motionX;
            posY += motionY;
            posZ += motionZ;

            trails.add(new Trail(new Vec3d(prevposX, prevposY, prevposZ), new Vec3d(posX, posY, posZ), ClientColors.getSecondColor()));

            motionX *= 0.99f;
            motionY *= 0.99f;
            motionZ *= 0.99f;

            return false;
        }

        @Override
        public void render(BufferBuilder bufferBuilder) {
            if (trails.isEmpty()) return;
            float size = fliesSize.getValue().floatValue();
            float pt = Compat.partialTick(false);
            for (Trail ctx : trails) {
                Matrix4f matrix = ctx.interpolate(1f);
                int color = injectAlpha(ctx.color(), (int) (255 * ((float) age / (float) maxAge) * ctx.animation(pt))).getRGB();

                Vertex.addUv(bufferBuilder, matrix, 0, -size, 0, 0f, 1f, color);
                Vertex.addUv(bufferBuilder, matrix, -size, -size, 0, 1f, 1f, color);
                Vertex.addUv(bufferBuilder, matrix, -size, 0, 0, 1f, 0, color);
                Vertex.addUv(bufferBuilder, matrix, 0, 0, 0, 0, 0, color);
            }
        }
    }

    public class ParticleBase {

        protected float prevposX, prevposY, prevposZ, posX, posY, posZ, motionX, motionY, motionZ;
        protected int age;
        protected final int maxAge;

        public ParticleBase(float posX, float posY, float posZ, float motionX, float motionY, float motionZ) {
            this.posX = posX;
            this.posY = posY;
            this.posZ = posZ;
            prevposX = posX;
            prevposY = posY;
            prevposZ = posZ;
            this.motionX = motionX;
            this.motionY = motionY;
            this.motionZ = motionZ;
            age = (int) MathHandler.randomize(100, 300);
            maxAge = age;
        }

        public boolean tick() {
            if (BlowParticles.distanceToSqr(posX, posY, posZ) > 4096) age -= 8;
            else age--;

            if (age < 0)
                return true;

            prevposX = posX;
            prevposY = posY;
            prevposZ = posZ;

            posX += motionX;
            posY += motionY;
            posZ += motionZ;

            motionX *= 0.9f;
            motionY *= 0.9f;
            motionZ *= 0.9f;

            motionY -= 0.001f;

            return false;
        }

        public void render(BufferBuilder bufferBuilder) {
            Color color1 = ClientColors.getTheme().getAccentColor(0, 0);
            Color color2 = ClientColors.getTheme().getAccentColorReverse(0, 0);

            Matrix4f matrix1 = interpolatePos(prevposX, prevposY, prevposZ, posX, posY, posZ);
            float size = particlesSize.getValue().floatValue();
            int alpha = (int) (255 * ((float) age / (float) maxAge));

            Vertex.addUv(bufferBuilder, matrix1, 0, -size, 0, 0f, 1f, injectAlpha(color1, alpha).getRGB());
            Vertex.addUv(bufferBuilder, matrix1, -size, -size, 0, 1f, 1f, injectAlpha(color2, alpha).getRGB());
            Vertex.addUv(bufferBuilder, matrix1, -size, 0, 0, 1f, 0, injectAlpha(color1, alpha).getRGB());
            Vertex.addUv(bufferBuilder, matrix1, 0, 0, 0, 0, 0, injectAlpha(color2, alpha).getRGB());
        }
    }
}
