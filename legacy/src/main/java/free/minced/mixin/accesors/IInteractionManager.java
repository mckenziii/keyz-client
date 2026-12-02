package free.minced.mixin.accesors;

import net.minecraft.client.network.ClientPlayerInteractionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ClientPlayerInteractionManager.class)
public interface IInteractionManager {
    @Accessor("currentBreakingProgress")
    float getCurBlockDamageMP();

    @Accessor("currentBreakingProgress")
    void setCurBlockDamageMP(float a);

    @Accessor("blockBreakingCooldown")
    int getBlockBreakingCooldown();

    @Accessor("blockBreakingCooldown")
    void setBlockBreakingCooldown(int cooldown);

    @Invoker("syncSelectedSlot")
    void syncSlot();
}
