package free.minced.modules.impl.render;

import free.minced.compat.Compat;

import com.mojang.blaze3d.systems.RenderSystem;
import free.minced.events.Event;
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
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import org.joml.Matrix4f;

import java.awt.*;
import java.util.ArrayList;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;


@ModuleDescriptor(name = "BlowParticles", category = ModuleCategory.RENDER)
public class BlowParticles extends Module {
    public final BooleanSetting Minced = new BooleanSetting("Logo", this, true);


    public final BooleanSetting ignoreSelf = new BooleanSetting("Ignore self", this, true);

    public final NumberSetting particlesRadius = new NumberSetting("Particles Radius", this, 0.4, 0.1F, 1, 0.1);
    public final NumberSetting particlesCount = new NumberSetting("Particles Count", this, 4, 4, 200, 1);

    private final ArrayList<ParticleBase> particles = new ArrayList<>();

    @Override
    public void onEvent(Event e) {
        if (e instanceof UpdatePlayerEvent event) {
            particles.removeIf(ParticleBase::tick);
            for (Player entity : mc.level.players()) {

                if (entity == mc.player && ignoreSelf.isEnabled()) continue;

                if (entity.hurtTime > 0) {
                    for (int j = 0; j < particlesCount.getValue().intValue(); j++) {
                        float posX = (float) (entity.getX());
                        float posY = (float) (entity.getY() + 1.5F);
                        float posZ = (float) (entity.getZ());

                        float motionX = MathHandler.randomize(-particlesRadius.getValue().floatValue(), particlesRadius.getValue().floatValue());
                        float motionY = -MathHandler.randomize(0.1f, 0.3f);
                        float motionZ = MathHandler.randomize(-particlesRadius.getValue().floatValue(), particlesRadius.getValue().floatValue());

                        particles.add(new ParticleBase(posX, posY, posZ, motionX, motionY, motionZ));
                    }

                }
            }
        }
        if (e instanceof Render3DEvent event) {
            event.getStack().pushPose();
            free.minced.framework.render.RenderSystemCompat.setShaderTexture(0, Minced.isEnabled() ? SharedClass.LOGO_LOCATION : SharedClass.GLOW_LOCATION);
            free.minced.framework.render.RenderSystemCompat.enableBlend();
            free.minced.framework.render.RenderSystemCompat.blendFunc("SRC_ALPHA", "ONE");
            free.minced.framework.render.RenderSystemCompat.enableDepthTest();
            free.minced.framework.render.RenderSystemCompat.depthMask(false);
free.minced.framework.render.RenderSystemCompat.setShader(() -> null);
            BufferBuilder BUILDER = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            particles.forEach(p -> p.render(BUILDER));
            MeshData builtBuffer = BUILDER.build();
            if (builtBuffer != null) {
                free.minced.framework.render.RendererCompat.draw(builtBuffer);
            }
            free.minced.framework.render.RenderSystemCompat.depthMask(true);
            free.minced.framework.render.RenderSystemCompat.disableDepthTest();
            free.minced.framework.render.RenderSystemCompat.disableBlend();
            event.getStack().popPose();
        }
    }
    public static double distanceToSqr(double pX, double pY, double pZ) {
        double d0 = mc.player.getX() - pX;
        double d1 = mc.player.getY() - pY;
        double d2 = mc.player.getZ() - pZ;
        return d0 * d0 + d1 * d1 + d2 * d2;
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
            if (distanceToSqr(posX, posY, posZ) > 4096) age -= 8;
            else --age;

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

            motionY -= 0.005f;

            return false;
        }

        public static Vec3 interpolatePos(float prevposX, float prevposY, float prevposZ, float posX, float posY, float posZ) {
            double x = prevposX + ((posX - prevposX) * mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) - free.minced.framework.render.CameraCompat.getPos(mc.getEntityRenderDispatcher().camera).x();
            double y = prevposY + ((posY - prevposY) * mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) - free.minced.framework.render.CameraCompat.getPos(mc.getEntityRenderDispatcher().camera).y();
            double z = prevposZ + ((posZ - prevposZ) * mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) - free.minced.framework.render.CameraCompat.getPos(mc.getEntityRenderDispatcher().camera).z();
            return new Vec3(x, y, z);
        }
        public static Color injectAlpha(final Color color, final int alpha) {
            return new Color(color.getRed(), color.getGreen(), color.getBlue(), Mth.clamp(alpha, 0, 255));
        }
        public void render(BufferBuilder bufferBuilder) {
            free.minced.framework.render.RenderSystemCompat.setShaderTexture(0, Minced.isEnabled() ? SharedClass.LOGO_LOCATION : SharedClass.GLOW_LOCATION);

            Camera camera = mc.gameRenderer.getMainCamera();
            Color color1 = ClientColors.getTheme().getAccentColor(0, 0); // поменять если че
            Color color2 = ClientColors.getTheme().getAccentColorReverse(0, 0); // поменять если че

            Vec3 pos = interpolatePos(prevposX, prevposY, prevposZ, posX, posY, posZ);

            PoseStack matrices = new PoseStack();
            matrices.mulPose(Axis.XP.rotationDegrees(Compat.pitch(camera)));
            matrices.mulPose(Axis.YP.rotationDegrees(Compat.yaw(camera) + 180.0F));
            matrices.translate(pos.x, pos.y, pos.z);
            matrices.mulPose(Axis.YP.rotationDegrees(-Compat.yaw(camera)));
            matrices.mulPose(Axis.XP.rotationDegrees(Compat.pitch(camera)));

            Matrix4f matrix1 = matrices.last().pose();

            bufferBuilder.addVertex(matrix1, 0, -0.25F, 0).setUv(0f, 1f).setColor(injectAlpha(color2, (int) (255 * ((float) age / (float) maxAge))).getRGB());
            bufferBuilder.addVertex(matrix1, -0.25F, -0.25F, 0).setUv(1f, 1f).setColor(injectAlpha(color1, (int) (255 * ((float) age / (float) maxAge))).getRGB());
            bufferBuilder.addVertex(matrix1, -0.25F, 0, 0).setUv(1f, 0).setColor(injectAlpha(color2, (int) (255 * ((float) age / (float) maxAge))).getRGB());
            bufferBuilder.addVertex(matrix1, 0, 0, 0).setUv(0, 0).setColor(injectAlpha(color1, (int) (255 * ((float) age / (float) maxAge))).getRGB());
        }

    }
}
