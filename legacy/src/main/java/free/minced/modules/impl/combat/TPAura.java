package free.minced.modules.impl.combat;

import free.minced.compat.DrawMode;
import free.minced.compat.Effects;
import free.minced.compat.Vertex;
import free.minced.compat.Compat;
import free.minced.Minced;
import free.minced.events.Event;
import free.minced.events.impl.player.EventSync;
import free.minced.events.impl.player.PacketEvent;
import free.minced.events.impl.player.UpdatePlayerEvent;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.color.ClientColors;
import free.minced.framework.color.ColorHandler;
import free.minced.framework.render.RenderSystemCompat;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.modules.impl.movement.Flight;
import free.minced.primary.IHolder;
import free.minced.primary.game.KeyPresser;
import free.minced.primary.game.MobilityFix;
import free.minced.primary.game.PlayerHandler;
import free.minced.primary.math.MathHandler;
import free.minced.primary.other.Path;
import free.minced.systems.rotations.Rotations;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.MultiBoxSetting;
import free.minced.systems.setting.impl.NumberSetting;
import net.minecraft.block.Blocks;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.VertexFormats;
import free.minced.compat.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;
import java.util.Collections;
import java.util.Comparator;
import java.util.stream.StreamSupport;

@ModuleDescriptor(name = "TPAura", category = ModuleCategory.COMBAT)
public class TPAura extends Module {
    private final MultiBoxSetting targets = new MultiBoxSetting("Targets", this, "Players", "Friends", "Invisible", "Mobs", "Animals");
    public final NumberSetting attackRange = new NumberSetting("Attack Range", this, 3, 2.5F, 32, 0.1F);
    public final NumberSetting step = new NumberSetting("Step", this, 5, 1, 5, 1);
    public final BooleanSetting drawStep = new BooleanSetting("Draw Step", this, true);
    public final BooleanSetting rotate = new BooleanSetting("Rotate", this, true);
    public final BooleanSetting calculateY = new BooleanSetting("Calculate Y", this, true);
    // shields are 1.9+
    //? if >=1.12 {
    public final BooleanSetting shieldBreaker = new BooleanSetting("Shield Breaker", this, true);
    public final BooleanSetting keySwap = new BooleanSetting("Key Swap", this, true, () -> !shieldBreaker.isEnabled());
    //?}
    public Path path;
    public static Entity target;
    public static float rotationYaw;
    public static float rotationPitch;
    public static float pitchAcceleration = 1.0F;
    private Vec3d rotationPoint = CombatCompat.ZERO;
    private Vec3d rotationMotion = CombatCompat.ZERO;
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
            mc.player.setBodyYaw(rotationYaw);
            mc.player.setHeadYaw(rotationYaw);
        } else if (e instanceof PacketEvent.@NotNull Send event) {
            if (event.getPacket() instanceof PlayerInteractEntityC2SPacket pie && PlayerHandler.getInteractType(pie) != PlayerHandler.InteractType.ATTACK && target != null) {
                e.setCancel(true);
            }
        } else if (e instanceof Render3DEvent event) {
            Path drawn = path;
            Entity drawnTarget = target;
            if (drawn == null || drawnTarget == null || !drawStep.isEnabled()) return;
            // a ring around every step of the path, drawn through walls (world drawing is relative to the camera)
            Vec3d cameraPos = Compat.cameraPos();
            MatrixStack stack = event.getStack();
            int color = ColorHandler.applyOpacity(ClientColors.getTheme().getAccentColor().darker(), 255).getRGB();
            float radius = drawnTarget.getWidth() * 0.8F;
            int points = 30;
            stack.push();
            RenderSystemCompat.disableCull();
            RenderSystemCompat.disableDepthTest();
            Vertex.lineWidth(2.0F);
            BufferBuilder buffer = Vertex.begin(DrawMode.LINES, VertexFormats.POSITION_COLOR);
            for (Vec3d point : drawn.getPath()) {
                double x = point.x - cameraPos.x;
                double y = point.y - cameraPos.y;
                double z = point.z - cameraPos.z;
                for (int i = 0; i < points; i++) {
                    float angle = (float) (i * Math.PI * 2.0 / points);
                    float nextAngle = (float) ((i + 1) * Math.PI * 2.0 / points);
                    float x1 = (float) (x + Math.cos(angle) * radius);
                    float z1 = (float) (z + Math.sin(angle) * radius);
                    float x2 = (float) (x + Math.cos(nextAngle) * radius);
                    float z2 = (float) (z + Math.sin(nextAngle) * radius);
                    Vertex.add(buffer, stack.peek(), x1, (float) y, z1, color);
                    Vertex.add(buffer, stack.peek(), x2, (float) y, z2, color);
                }
            }
            Vertex.draw();
            Vertex.lineWidth(1.0F);
            RenderSystemCompat.enableDepthTest();
            RenderSystemCompat.enableCull();
            stack.pop();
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
        rotationPoint = CombatCompat.ZERO;
        rotationMotion = CombatCompat.ZERO;
        if (mc.player == null) return;
        rotationYaw = mc.player.getYaw();
        rotationPitch = mc.player.getPitch();
    }

    private void auraLogic() {
        target = findTarget();
        if (target == null) {
            resetRotations();
            return;
        }
        path = new Path(new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ()), new Vec3d(target.getX(), target.getY(), target.getZ()));
        path.calculatePath(step.getValue().intValue(), calculateY.isEnabled());
        updateRotations();
        attackTarget();
    }

    private void updateRotations() {
        if (!rotate.isEnabled()) return;
        Vec3d targetVec;
        targetVec = target.getEyePos();
        if (targetVec == null) return;
        pitchAcceleration = mc.player.isFallFlying() ? 90 : (PlayerHandler.checkRtx(rotationYaw, rotationPitch, attackRange.getValue().floatValue(), true, false) ? 1.0F : pitchAcceleration < 8.0F ? pitchAcceleration * 1.65F : 8.0F);
        float delta_yaw = MathHelper.wrapDegrees((float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(targetVec.z - mc.player.getZ(), (targetVec.x - mc.player.getX()))) - 90) - rotationYaw);
        float delta_pitch = ((float) (-Math.toDegrees(Math.atan2(targetVec.y - (mc.player.getY() + mc.player.getEyeHeight()), Math.sqrt(Math.pow((targetVec.x - mc.player.getX()), 2) + Math.pow(targetVec.z - mc.player.getZ(), 2))))) - rotationPitch);
        float yawStep = MathHandler.random(65, 75);
        float pitchStep = pitchAcceleration + MathHandler.random(-1.0F, 1.0F);
        if (delta_yaw > 180) delta_yaw = delta_yaw - 180;
        float deltaYaw = MathHelper.clamp(MathHelper.abs(delta_yaw), -yawStep, yawStep);
        float deltaPitch = MathHelper.clamp(delta_pitch, -pitchStep, pitchStep);
        float newYaw = rotationYaw + (delta_yaw > 0 ? deltaYaw : -deltaYaw);
        float newPitch = MathHelper.clamp(rotationPitch + deltaPitch, -90.0F, 90.0F);
        double gcdFix = (Math.pow(mc.options.getMouseSensitivity().getValue() * 0.6 + 0.2, 3.0)) * 1.2;
        rotationYaw = (float) (newYaw - (newYaw - rotationYaw) % gcdFix);
        rotationPitch = (float) (newPitch - (newPitch - rotationPitch) % gcdFix);
        MobilityFix.rotationYaw = rotationYaw;
        MobilityFix.rotationPitch = rotationPitch;
    }

    private LivingEntity findTarget() {
        return (LivingEntity) StreamSupport.stream(mc.world.getEntities().spliterator(), false).filter(entity -> entity instanceof LivingEntity && entity != mc.player && isValid((LivingEntity) entity)).min(Comparator.comparing(entity -> entity.squaredDistanceTo(mc.player))).orElse(null);
    }

    private float getDistance(Entity targetEntity) {
        return PlayerHandler.squaredDistanceFromEyes(new Vec3d(targetEntity.getX(), targetEntity.getY(), targetEntity.getZ()).add(0, targetEntity.getEyeHeight() / 2.0F, 0));
    }

    private boolean isValid(LivingEntity targetEntity) {
        if (targetEntity == null || targetEntity instanceof ArmorStandEntity || !targetEntity.isAlive() || getDistance(targetEntity) >= MathHandler.getPow2Value((attackRange.getValue().floatValue() + 0))) {
            return false;
        }
        if (Minced.getInstance().getModuleHandler().get(AntiBot.class).isEnabled() && AntiBot.isBot(targetEntity)) return false;
        if (Minced.getInstance().getPartnerHandler().isFriend(targetEntity) && !targets.get("Friends").isEnabled()) return false;
        return (targetEntity instanceof PlayerEntity && targets.get("Players").isEnabled()) || (targetEntity instanceof MobEntity && targets.get("Mobs").isEnabled()) || (targetEntity.isInvisible() && targets.get("Invisible").isEnabled()) || (targetEntity instanceof AnimalEntity && targets.get("Animals").isEnabled());
    }

    private boolean shouldCancelCrit() {
        return mc.player.getAbilities().flying || CombatCompat.hasEffect(mc.player, Effects.LEVITATION) || (mc.player.isFallFlying() || Minced.getInstance().getModuleHandler().get(Flight.class).isEnabled()) || CombatCompat.hasEffect(mc.player, Effects.BLINDNESS) || PlayerHandler.isPlayerInWeb() || mc.world.getBlockState(mc.player.getBlockPos()).getBlock() == Blocks.LADDER;
    }

    private boolean canCrit() {
        if (mc.player.getAttackCooldownProgress(0.5F) < 0.9F) return false;
        return true;
    }

    /** Shield Breaker: a target holding up a shield is hit with a hotbar axe (shields are 1.9+). */
    private boolean shieldBreaker() {
        //? if >=1.12 {
        int axe = -1;
        for (int i = 0; i < 9; ++i) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (!Compat.isEmpty(stack) && stack.getItem() instanceof AxeItem) {
                axe = i;
            }
        }
        if (axe == -1) return false;
        if (!shieldBreaker.isEnabled()) return false;
        if (!(target instanceof PlayerEntity)) return false;
        if (!((PlayerEntity) target).isUsingItem()) return false;
        if (!CombatCompat.isShield(Compat.offHand((PlayerEntity) target)) && !CombatCompat.isShield(Compat.mainHand((PlayerEntity) target))) return false;
        if (keySwap.isEnabled() && KeyPresser.canPress()) {
            if (KeyPresser.isBusy()) return true;
            int hotbarSlot = axe;
            int prevSlot = Compat.selectedSlot(mc.player.getInventory());
            Entity shieldTarget = target;
            // press the axe's hotbar key; once the game has switched to it, hit and press the old slot's key
            KeyPresser.sequence(() -> KeyPresser.selectHotbar(hotbarSlot), () -> {
                if (shieldTarget.isAlive() && Compat.selectedSlot(mc.player.getInventory()) == hotbarSlot) {
                    mc.interactionManager.attackEntity(mc.player, shieldTarget);
                    CombatCompat.swingMainHand(mc.player);
                }
                KeyPresser.selectHotbar(prevSlot);
            });
            cpsLimit = 10;
            return true;
        }
        IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(axe));
        mc.interactionManager.attackEntity(mc.player, target);
        CombatCompat.swingMainHand(mc.player);
        IHolder.sendPacket(new UpdateSelectedSlotC2SPacket(Compat.selectedSlot(mc.player.getInventory())));
        cpsLimit = 10;
        return true;
        //?} else
        /*return false;*/
    }

    private void attackTarget() {
        if (getDistance(target) >= MathHandler.getPow2Value(attackRange.getValue().floatValue())) return;
        if (!canCrit() || cpsLimit != 0) return;
        if (shieldBreaker()) return;
        cpsLimit = 10;
        IHolder.sendPacket(Compat.movePos(mc.player.getX(), mc.player.getY() + 0.01, mc.player.getZ(), false, false));
        for (Vec3d vec : path.getPath()) {
            IHolder.sendPacket(Compat.movePosRot(vec.x, vec.y, vec.z, mc.player.getYaw(), mc.player.getPitch(), false, false));
        }
        mc.interactionManager.attackEntity(mc.player, target);
        CombatCompat.swingMainHand(mc.player);
        Collections.reverse(path.getPath());
        for (Vec3d vec : path.getPath()) {
            IHolder.sendPacket(Compat.movePosRot(vec.x, vec.y, vec.z, mc.player.getYaw(), mc.player.getPitch(), false, false));
        }
    }

    public static Entity getTarget() {
        return TPAura.target;
    }

    public static float getRotationYaw() {
        return TPAura.rotationYaw;
    }

    public static float getRotationPitch() {
        return TPAura.rotationPitch;
    }

    public static float getPitchAcceleration() {
        return TPAura.pitchAcceleration;
    }
}
