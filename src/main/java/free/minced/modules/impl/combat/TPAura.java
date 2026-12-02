package free.minced.modules.impl.combat;

import free.minced.compat.Compat;

import free.minced.Minced;
import free.minced.events.Event;
import free.minced.events.impl.input.EventKeyboardInput;
import free.minced.events.impl.mobility.ElytraFixEvent;
import free.minced.events.impl.mobility.EventFixVelocity;
import free.minced.events.impl.mobility.EventPlayerTravel;
import free.minced.events.impl.player.EventPlayerJump;
import free.minced.events.impl.player.EventSync;
import free.minced.events.impl.player.PacketEvent;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.color.ClientColors;
import free.minced.framework.color.ColorHandler;
import free.minced.framework.render.DrawHandler;
import free.minced.framework.render.RenderSystemCompat;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.modules.impl.movement.Flight;
import free.minced.modules.impl.movement.Speed;
import free.minced.primary.IHolder;
import free.minced.primary.game.KeyPresser;
import free.minced.primary.game.MobilityFix;
import free.minced.primary.game.PlayerHandler;
import free.minced.primary.math.MathHandler;
import free.minced.primary.other.Path;
import free.minced.systems.helpers.IOtherClientPlayerEntity;
import free.minced.systems.rotations.Rotations;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;
import free.minced.systems.setting.impl.MultiBoxSetting;
import free.minced.systems.setting.impl.NumberSetting;
import it.unimi.dsi.fastutil.Stack;
import lombok.Getter;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Vector3f;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.Comparator;
import java.util.stream.StreamSupport;

import static free.minced.framework.render.DrawHandler.endRender;
import static free.minced.framework.render.DrawHandler.setupRender;

@ModuleDescriptor(name = "TPAura", category = ModuleCategory.COMBAT)
public class TPAura extends Module {


    private final MultiBoxSetting targets = new MultiBoxSetting("Targets", this, "Players", "Friends", "Invisible", "Mobs", "Animals");

    public final NumberSetting attackRange = new NumberSetting("Attack Range", this, 3, 2.5F, 32, 0.1F);
    public final NumberSetting step = new NumberSetting("Step", this, 5, 1, 5, 1);

    public final BooleanSetting drawStep = new BooleanSetting("Draw Step", this, true);
    public final BooleanSetting rotate = new BooleanSetting("Rotate", this, true);
    public final BooleanSetting calculateY = new BooleanSetting("Calculate Y", this, true);
    public final BooleanSetting shieldBreaker = new BooleanSetting("Shield Breaker", this, true);
    public final BooleanSetting keySwap = new BooleanSetting("Key Swap", this, true, () -> !shieldBreaker.isEnabled());

    public Path path;


    @Getter
    public static Entity target;

    @Getter
    public static float rotationYaw, rotationPitch, pitchAcceleration = 1F;
    private Vec3 rotationPoint = Vec3.ZERO, rotationMotion = Vec3.ZERO;

    public static double cpsLimit;

    @Override
    public void onEvent(Event e) {
        if (e instanceof UpdatePlayerEvent event) {
            if (cpsLimit > 0) {
                --cpsLimit;
            }

            auraLogic();

            if (mc.player == null) return;
            if (rotate.isEnabled()) {
                Rotations.rotate(rotationYaw, rotationPitch);
            }
        } else if (e instanceof EventSync eventSync) {
            if (mc.player == null || !rotate.isEnabled()) return;

            mc.player.setYBodyRot(rotationYaw);
            mc.player.setYHeadRot(rotationYaw);
            
        } else if (e instanceof PacketEvent.@NotNull Send event) {
            if (event.getPacket() instanceof ServerboundInteractPacket pie && PlayerHandler.getInteractType(pie) != PlayerHandler.InteractType.ATTACK && target != null) {
                e.setCancel(true);
            }
        } else if (e instanceof Render3DEvent event) {
            if (path == null || !drawStep.isEnabled()) return;
            for (Vec3 entity : path.getPath()) {

                net.minecraft.client.Camera camera = mc.getEntityRenderDispatcher().camera;
                Vec3 cameraPos = free.minced.framework.render.CameraCompat.getPos(camera);
                double x = (entity.x) - cameraPos.x;
                double y = (entity.y) - cameraPos.y;
                double z = (entity.z) - cameraPos.z;

                PoseStack stack = event.getStack();
                stack.pushPose();
                setupRender();
                RenderSystemCompat.disableCull();
                RenderSystemCompat.disableDepthTest();

                MultiBufferSource.BufferSource immediate = mc.renderBuffers().bufferSource();
                VertexConsumer buffer = immediate.getBuffer(DrawHandler.linesThroughWalls());
                int color = ColorHandler.applyOpacity(ClientColors.getTheme().getAccentColor().darker(), 255).getRGB();
                float radius = target.getBbWidth() * 0.8f;
                int points = 30;
                for (int i = 0; i < points; i++) {
                    float angle = (float) (i * Math.PI * 2.0 / points);
                    float nextAngle = (float) ((i + 1) * Math.PI * 2.0 / points);
                    float x1 = (float) (x + Math.cos(angle) * radius);
                    float z1 = (float) (z + Math.sin(angle) * radius);
                    float x2 = (float) (x + Math.cos(nextAngle) * radius);
                    float z2 = (float) (z + Math.sin(nextAngle) * radius);
                    Vector3f normal = DrawHandler.getNormal(x1, (float) y, z1, x2, (float) y, z2);

                    Compat.lineWidth(buffer.addVertex(stack.last(), x1, (float) y, z1).setColor(color).setNormal(stack.last(), normal), 2.0f);
                    Compat.lineWidth(buffer.addVertex(stack.last(), x2, (float) y, z2).setColor(color).setNormal(stack.last(), normal), 2.0f);
                }
                immediate.endBatch();
                RenderSystemCompat.enableCull();
                endRender();
                RenderSystemCompat.enableDepthTest();
                stack.popPose();
            }
        }
    }




    @Override
    public void onDisable() {
        target = null;
        cpsLimit = 0;
        resetRotations();
        super.onDisable();
    }

    private void resetRotations() {
        path = null;
        rotationPoint = Vec3.ZERO;
        rotationMotion = Vec3.ZERO;
        if (mc.player == null) return;
        rotationYaw = mc.player.getYRot();
        rotationPitch = mc.player.getXRot();
    }

    private void auraLogic() {
        target = findTarget();
        if (target == null) {
            resetRotations();
            return;
        }
        path = new Path(new Vec3(mc.player.getX(), mc.player.getY(), mc.player.getZ()), new Vec3(target.getX(), target.getY(), target.getZ()));
        path.calculatePath(step.getValue().intValue(), calculateY.isEnabled());

        updateRotations();
        attackTarget();
    }


    private void updateRotations() {
        if (!rotate.isEnabled()) return;

        Vec3 targetVec;

         targetVec = target.getEyePosition();
            



        if (targetVec == null)
            return;

        pitchAcceleration = mc.player.isFallFlying() ? 90 : (PlayerHandler.checkRtx(rotationYaw, rotationPitch, attackRange.getValue().floatValue(), true, false)
                ? 1F : pitchAcceleration < 8F ? pitchAcceleration * 1.65F : 8F);

        float delta_yaw = Mth.wrapDegrees((float) Mth.wrapDegrees(Math.toDegrees(Math.atan2(targetVec.z - mc.player.getZ(), (targetVec.x - mc.player.getX()))) - 90) - rotationYaw);
        float delta_pitch = ((float) (-Math.toDegrees(Math.atan2(targetVec.y - (mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose())), Math.sqrt(Math.pow((targetVec.x - mc.player.getX()), 2) + Math.pow(targetVec.z - mc.player.getZ(), 2))))) - rotationPitch);

        float yawStep =  MathHandler.random(65, 75);
        float pitchStep = pitchAcceleration + MathHandler.random(-1F, 1F);


        if (delta_yaw > 180)
            delta_yaw = delta_yaw - 180;

        float deltaYaw = Mth.clamp(Mth.abs(delta_yaw), -yawStep, yawStep);
        float deltaPitch = Mth.clamp(delta_pitch, -pitchStep, pitchStep);

        float newYaw = rotationYaw + (delta_yaw > 0 ? deltaYaw : -deltaYaw);
        float newPitch = Mth.clamp(rotationPitch + deltaPitch, -90.0F, 90.0F);

        double gcdFix = (Math.pow(mc.options.sensitivity().get() * 0.6 + 0.2, 3.0)) * 1.2;

        rotationYaw = (float) (newYaw - (newYaw - rotationYaw) % gcdFix);
        rotationPitch = (float) (newPitch - (newPitch - rotationPitch) % gcdFix);

        MobilityFix.rotationYaw = rotationYaw;
        MobilityFix.rotationPitch = rotationPitch;


    }

    private LivingEntity findTarget() {
        return (LivingEntity) StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                .filter(entity -> entity instanceof LivingEntity && entity != mc.player && isValid((LivingEntity) entity))
                .min(Comparator.comparing(entity -> entity.distanceToSqr(mc.player))).orElse(null);

    }

    private float getDistance(Entity targetEntity) {
        return PlayerHandler.squaredDistanceFromEyes(new Vec3(targetEntity.getX(), targetEntity.getY(), targetEntity.getZ()).add(0, targetEntity.getEyeHeight(targetEntity.getPose()) / 2f, 0));
    }


    private boolean isValid(LivingEntity targetEntity) {

        if (targetEntity == null ||
                targetEntity instanceof ArmorStand ||
                !targetEntity.isAlive() ||
                getDistance(targetEntity) >= MathHandler.getPow2Value((attackRange.getValue().floatValue() + 0))) {
            return false;
        }
        if (Minced.getInstance().getModuleHandler().get(AntiBot.class).isEnabled() && AntiBot.isBot(targetEntity)) return false;
        if (Minced.getInstance().getPartnerHandler().isFriend(targetEntity) && !targets.get("Friends").isEnabled()) return false;

        return (targetEntity instanceof Player && targets.get("Players").isEnabled()) ||
                (targetEntity instanceof Mob && targets.get("Mobs").isEnabled()) ||
                (targetEntity.isInvisible() && targets.get("Invisible").isEnabled()) ||
                (targetEntity instanceof Animal && targets.get("Animals").isEnabled());
    }
    private boolean shouldCancelCrit() {
        return mc.player.getAbilities().flying
                || mc.player.hasEffect(MobEffects.LEVITATION)
                || (mc.player.isFallFlying() || Minced.getInstance().getModuleHandler().get(Flight.class).isEnabled())
                || mc.player.hasEffect(MobEffects.BLINDNESS)
                || PlayerHandler.isPlayerInWeb()
                || mc.level.getBlockState(mc.player.blockPosition()).getBlock() == Blocks.LADDER;
    }
    private boolean canCrit() {


        if (mc.player.getAttackStrengthScale(0.5f) < 0.9F) return false;


        return true;
    }

    private boolean shieldBreaker() {
        int axe = -1;
        for (int i = 0; i < 9; ++i) {
            if (mc.player.getInventory().getItem(i).getItem() instanceof AxeItem) {
                axe = i;
            }
        }
        if (axe == -1) return false;
        if (!shieldBreaker.isEnabled()) return false;

        if (!(target instanceof Player)) return false;
        if (!((Player) target).isUsingItem()) return false;
        if (((Player) target).getOffhandItem().getItem() != Items.SHIELD && ((Player) target).getMainHandItem().getItem() != Items.SHIELD)
            return false;

        if (keySwap.isEnabled() && KeyPresser.canPress()) {
            if (KeyPresser.isBusy()) return true;
            int hotbarSlot = axe;
            int prevSlot = Compat.selectedSlot(mc.player.getInventory());
            Entity shieldTarget = target;
            // press the axe's hotbar key; once the game has switched to it, hit and press the old slot's key
            KeyPresser.sequence(
                    () -> KeyPresser.selectHotbar(hotbarSlot),
                    () -> {
                        if (shieldTarget.isAlive() && Compat.selectedSlot(mc.player.getInventory()) == hotbarSlot) {
                            mc.gameMode.attack(mc.player, shieldTarget);
                            mc.player.swing(InteractionHand.MAIN_HAND);
                        }
                        KeyPresser.selectHotbar(prevSlot);
                    });
            cpsLimit = 10;
            return true;
        }

        IHolder.sendPacket(new ServerboundSetCarriedItemPacket(axe));
        mc.gameMode.attack(mc.player, target);
        mc.player.swing(InteractionHand.MAIN_HAND);
        IHolder.sendPacket(new ServerboundSetCarriedItemPacket(Compat.selectedSlot(mc.player.getInventory())));

        cpsLimit = 10;

        return true;
    }

    private void attackTarget() {
        if (getDistance(target) >= MathHandler.getPow2Value(attackRange.getValue().floatValue())) return;
        
        if (!canCrit() || cpsLimit != 0) return;

        if (shieldBreaker())
            return;

        cpsLimit = 10;

        IHolder.sendPacket(new ServerboundMovePlayerPacket.Pos(mc.player.getX(), mc.player.getY() + 0.01, mc.player.getZ(), false, false));


        for (Vec3 vec : path.getPath()) {
            IHolder.sendPacket(new ServerboundMovePlayerPacket.PosRot(vec.x, vec.y, vec.z, mc.player.getYRot(), mc.player.getXRot(), false, false));
        }
        mc.gameMode.attack(mc.player, target);
        mc.player.swing(InteractionHand.MAIN_HAND);

        Collections.reverse(path.getPath());
        for (Vec3 vec : path.getPath()) {
            IHolder.sendPacket(new ServerboundMovePlayerPacket.PosRot(vec.x, vec.y, vec.z, mc.player.getYRot(), mc.player.getXRot(), false, false));
        }


    }

}
