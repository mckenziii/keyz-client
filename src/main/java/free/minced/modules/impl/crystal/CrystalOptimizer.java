// Ported from the Respect client (KeYZCPvP) into KeYZ Client's Crystal PvP category.
package free.minced.modules.impl.crystal;

import free.minced.compat.Effects;

import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket.Handler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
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
      if (event.packet instanceof ServerboundInteractPacket interactPacket) {
         interactPacket.dispatch(
            new Handler() {
               public void onInteraction(InteractionHand hand) {
               }

               public void onInteraction(InteractionHand hand, Vec3 pos) {
               }

               public void onAttack() {
                  if (CrystalOptimizer.this.mc.hitResult != null) {
                     if (CrystalOptimizer.this.mc.hitResult.getType() == Type.ENTITY
                        && CrystalOptimizer.this.mc.hitResult instanceof EntityHitResult hit
                        && hit.getEntity() instanceof EndCrystal) {
                        MobEffectInstance weakness = CrystalOptimizer.this.mc.player.getEffect(MobEffects.WEAKNESS);
                        MobEffectInstance strength = CrystalOptimizer.this.mc.player.getEffect(Effects.STRENGTH);
                        if (weakness != null
                           && (strength == null || strength.getAmplifier() <= weakness.getAmplifier())
                           && !WorldUtils.isTool(CrystalOptimizer.this.mc.player.getMainHandItem())) {
                           return;
                        }

                        hit.getEntity().discard();
                        hit.getEntity().setRemoved(RemovalReason.KILLED);
                        hit.getEntity().onClientRemoval();
                     }
                  }
               }
            }
         );
      }
   }
}
