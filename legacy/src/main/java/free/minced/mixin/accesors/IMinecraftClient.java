package free.minced.mixin.accesors;

import net.minecraft.client.render.ClientTickTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Session;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MinecraftClient.class)
public interface IMinecraftClient {
    @Accessor("blockPlaceDelay")
    int getUseCooldown();

    @Accessor("blockPlaceDelay")
    void setUseCooldown(int val);

    @Accessor("attackCooldown")
    void setAttackCooldown(int val);

    @Invoker("doUse")
    void idoItemUse();

    @Invoker("doAttack")
    void idoAttack();

    @Mutable
    @Accessor("session")
    void setSessionT(Session session);

    @Accessor("ticker")
    ClientTickTracker getTicker();
}
