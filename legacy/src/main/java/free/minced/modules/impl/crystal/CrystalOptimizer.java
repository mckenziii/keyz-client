// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;
//? if >=1.12 {

import free.minced.compat.Effects;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import net.minecraft.entity.EndCrystalEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.BlockHitResult.Type;
import free.minced.crystal.event.PacketSendListener;
import free.minced.crystal.Category;
import free.minced.crystal.CrystalModule;
import free.minced.crystal.util.WorldUtils;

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
      if (event.packet instanceof PlayerInteractEntityC2SPacket
         && ((PlayerInteractEntityC2SPacket)event.packet).getType() == PlayerInteractEntityC2SPacket.Type.ATTACK) {
         this.onAttack();
      }
   }

   /** An attack packet is going out: if it's for the crystal under the crosshair, remove that crystal right away. */
   private void onAttack() {
      BlockHitResult hit = this.mc.result;
      if (hit != null && hit.getType() == Type.ENTITY && hit.getEntity() instanceof EndCrystalEntity) {
         StatusEffectInstance weakness = this.mc.player.getStatusEffect(Effects.WEAKNESS);
         StatusEffectInstance strength = this.mc.player.getStatusEffect(Effects.STRENGTH);
         if (weakness != null
            && (strength == null || strength.getAmplifier() <= weakness.getAmplifier())
            && !WorldUtils.isTool(this.mc.player.getMainHandStack())) {
            return;
         }

         // what the server's destroy packet would do a few ticks later: kill it and drop it from the client world
         Entity crystal = hit.getEntity();
         crystal.remove();
         this.mc.world.removeEntity(crystal.getEntityId());
      }
   }
}
//?}
