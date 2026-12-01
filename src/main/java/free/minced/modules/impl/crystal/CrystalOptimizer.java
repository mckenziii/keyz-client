// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.crystal.event.PacketSendListener;
import free.minced.crystal.Category;
import free.minced.crystal.CrystalModule;
import free.minced.crystal.util.WorldUtils;
import net.minecraft.util.Hand;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.entity.Entity.RemovalReason;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket.Handler;

@ModuleDescriptor(name = "CrystalOptimizer", category = ModuleCategory.CRYSTAL)
public final class CrystalOptimizer extends CrystalModule implements PacketSendListener {
   public CrystalOptimizer() {
      super("Crystal Optimizer", "Makes your crystals disappear faster client-side so you can place crystals faster", -1, Category.COMBAT);
   }

   @Override
   public void onEnable() {
      this.eventManager.add(PacketSendListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(PacketSendListener.class, this);
      super.onDisable();
   }

   @Override
   public void onPacketSend(PacketSendListener.PacketSendEvent event) {
      if (event.packet instanceof PlayerInteractEntityC2SPacket interactPacket) {
         interactPacket.handle(
            new Handler() {
               public void interact(Hand hand) {
               }

               public void interactAt(Hand hand, Vec3d pos) {
               }

               public void attack() {
                  if (CrystalOptimizer.this.mc.crosshairTarget != null) {
                     if (CrystalOptimizer.this.mc.crosshairTarget.getType() == Type.ENTITY
                        && CrystalOptimizer.this.mc.crosshairTarget instanceof EntityHitResult hit
                        && hit.getEntity() instanceof EndCrystalEntity) {
                        StatusEffectInstance weakness = CrystalOptimizer.this.mc.player.getStatusEffect(StatusEffects.WEAKNESS);
                        StatusEffectInstance strength = CrystalOptimizer.this.mc.player.getStatusEffect(StatusEffects.STRENGTH);
                        if (weakness != null
                           && (strength == null || strength.getAmplifier() <= weakness.getAmplifier())
                           && !WorldUtils.isTool(CrystalOptimizer.this.mc.player.getMainHandStack())) {
                           return;
                        }

                        hit.getEntity().discard();
                        hit.getEntity().setRemoved(RemovalReason.KILLED);
                        hit.getEntity().onRemoved();
                     }
                  }
               }
            }
         );
      }
   }
}
