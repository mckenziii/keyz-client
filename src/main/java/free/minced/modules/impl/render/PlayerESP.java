package free.minced.modules.impl.render;

import com.google.common.collect.Ordering;
import free.minced.Minced;
import free.minced.events.Event;
import free.minced.events.impl.render.Render2DEvent;
import free.minced.events.impl.render.Render3DEvent;
import free.minced.framework.color.CustomColor;
import free.minced.framework.font.CFontRenderer;
import free.minced.framework.font.Fonts;
import free.minced.framework.render.DrawHandler;
import free.minced.modules.Module;
import free.minced.modules.api.ModuleCategory;
import free.minced.modules.api.ModuleDescriptor;
import free.minced.modules.impl.display.hud.impl.PotionHUD;
import free.minced.modules.impl.misc.NameProtect;
import free.minced.primary.other.ServerHandler;
import free.minced.systems.setting.impl.BooleanSetting;
import free.minced.systems.setting.impl.ModeSetting;
import free.minced.systems.setting.impl.MultiBoxSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;

import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;

/**
 * Outlines other players (through walls), with optional name tags showing health, armor and effects.
 * "Glow" is Minecraft's glowing-effect outline around the player's shape; "Box" is a 3D box.
 */
@ModuleDescriptor(name = "PlayerESP", category = ModuleCategory.RENDER)
public class PlayerESP extends Module {

    public final ModeSetting outline = new ModeSetting("Outline", this, "Glow", "Glow", "Box", "Both", "None");
    public final MultiBoxSetting elements = new MultiBoxSetting("Elements", this, "NameTags", "Role", "Game Mode", "Armor", "Effects");
    public final BooleanSetting friends = new BooleanSetting("Show Friends", this, true);

    public PlayerESP() {
        elements.get("NameTags").setEnabled(true);
        elements.get("Role").setEnabled(true);
        elements.get("Game Mode").setEnabled(true);
    }

    /** Players this module draws: everyone but you (friends only if "Show Friends" is on). */
    private boolean shows(Entity e) {
        if (!(e instanceof PlayerEntity player) || player == mc.player) return false;
        return friends.isEnabled() || !Minced.getInstance().getPartnerHandler().isFriend(player);
    }

    private Color colorOf(PlayerEntity player) {
        return Minced.getInstance().getPartnerHandler().isFriend(player) ? new Color(80, 255, 120) : getTheme().getAccentColor();
    }

    /** RGB for the glow outline, or -1 if this player shouldn't glow. Used by the outline mixins. */
    public int glowColor(Entity e) {
        if (!(outline.is("Glow") || outline.is("Both")) || !shows(e)) return -1;
        return colorOf((PlayerEntity) e).getRGB() & 0xFFFFFF;
    }

    @Override
    public void onEvent(Event event) {
        if (mc.player == null || mc.world == null) return;

        if (event instanceof Render3DEvent && (outline.is("Box") || outline.is("Both"))) {
            for (PlayerEntity player : mc.world.getPlayers()) {
                if (!shows(player)) continue;
                DrawHandler.OUTLINE_QUEUE.add(new DrawHandler.OutlineAction(
                        DrawHandler.interpolatedBox(player).expand(0.05), colorOf(player), 2f));
            }
        }

        if (event instanceof Render2DEvent e && elements.get("NameTags").isEnabled()) {
            if (mc.getEntityRenderDispatcher().camera == null) return;
            for (PlayerEntity player : mc.world.getPlayers()) {
                if (shows(player)) renderNameTag(e, player);
            }
        }
    }

    private void renderNameTag(Render2DEvent e, PlayerEntity player) {
        float delta = mc.getRenderTickCounter().getTickProgress(false);
        double x = player.lastRenderX + (player.getX() - player.lastRenderX) * delta;
        double y = player.lastRenderY + (player.getY() - player.lastRenderY) * delta;
        double z = player.lastRenderZ + (player.getZ() - player.lastRenderZ) * delta;

        Vec3d projectedPos = DrawHandler.projectCoordinates(new Vec3d(x, y + getPlayerHeight(player), z));
        if (projectedPos.z <= 0 || projectedPos.z >= 1) return;

        NameProtect nameProtect = Minced.getInstance().getModuleHandler().get(NameProtect.class);
        boolean showRole = elements.get("Role").isEnabled();
        boolean hidden = nameProtect.isEnabled() && nameProtect.hideFriends.isEnabled() && Minced.getInstance().getPartnerHandler().isFriend(player);
        // with Role on, the rank comes from the tab list below, so use the bare name (the display name already has the team prefix)
        String playerName = hidden ? NameProtect.getCustomName(player) : showRole ? player.getGameProfile().name() : player.getDisplayName().getString();
        net.minecraft.client.network.PlayerListEntry info = free.minced.primary.game.PlayerInfo.entry(player.getUuid());
        String role = showRole && !hidden ? free.minced.primary.game.PlayerInfo.roleLegacy(info) : "";
        String mode = elements.get("Game Mode").isEnabled() ? free.minced.primary.game.PlayerInfo.gameModeTag(info) : "";

        String text = (role.isEmpty() ? "" : role + Formatting.RESET + " ") + playerName + " "
                + getHealthColor(getHealth(player)) + round2(getHealth(player)) + " " + (mode.isEmpty() ? "" : mode + Formatting.RESET + " ");

        CFontRenderer font = Fonts.SEMI_14;
        float textWidth = font.getStringWidth(text) + 6;
        float posX = (float) projectedPos.x - textWidth / 2;
        float posY = ((float) projectedPos.y - getPlayerHeight(player));

        e.getStack().pushMatrix();
        e.getStack().translate(posX + textWidth / 2, posY + 6.5f);
        e.getStack().scale(0.9f, 0.9f);
        e.getStack().translate(-posX - textWidth / 2, -posY - 6.5f);

        Color colorRect = Minced.getInstance().getPartnerHandler().isFriend(player) ? new Color(0, 255, 0, 99).darker() : new CustomColor(22, 22, 22).withAlpha(155);
        DrawHandler.drawRect(e.getStack(), posX - 2, posY, textWidth, 11, colorRect);
        font.drawString(e.getStack(), text, posX + 1, posY + 4, new CustomColor(255, 255, 255).getRGB());

        double maxEnchantY = 0;
        float itemOffset = 0;

        if (elements.get("Armor").isEnabled()) {
            ArrayList<ItemStack> stacks = new ArrayList<>();
            stacks.add(player.getEquippedStack(EquipmentSlot.HEAD));
            stacks.add(player.getEquippedStack(EquipmentSlot.CHEST));
            stacks.add(player.getEquippedStack(EquipmentSlot.LEGS));
            stacks.add(player.getEquippedStack(EquipmentSlot.FEET));
            stacks.add(player.getMainHandStack());
            stacks.add(player.getOffHandStack());

            for (ItemStack stack : stacks) {
                if (!stack.isEmpty()) {
                    e.getContext().getMatrices().pushMatrix();
                    e.getContext().getMatrices().translate(posX + itemOffset, posY - 20);
                    e.getContext().getMatrices().scale(0.9f, 0.9f);
                    e.getContext().drawItem(stack, 0, 0);
                    e.getContext().drawStackOverlay(mc.textRenderer, stack, 0, 0);
                    e.getContext().getMatrices().popMatrix();

                    float enchantmentY = 0;
                    for (var enchantment : stack.getEnchantments().getEnchantmentEntries()) {
                        String id = enchantment.getKey().getKey().map(key -> key.getValue().toString()).orElse("");
                        int level = enchantment.getIntValue();
                        String encName;
                        switch (id) {
                            case "minecraft:blast_protection", "blast_protection" -> encName = "B" + level;
                            case "minecraft:protection", "protection" -> encName = "P" + level;
                            case "minecraft:thorns", "thorns" -> encName = "T" + level;
                            case "minecraft:sharpness", "sharpness" -> encName = "S" + level;
                            case "minecraft:efficiency", "efficiency" -> encName = "E" + level;
                            case "minecraft:unbreaking", "unbreaking" -> encName = "U" + level;
                            case "minecraft:power", "power" -> encName = "PO" + level;
                            default -> {
                                continue;
                            }
                        }
                        Fonts.SEMI_12.drawString(e.getStack(), encName, posX + 3 + itemOffset, posY - 28 + enchantmentY, -1);
                        enchantmentY -= 8;
                        if (maxEnchantY > enchantmentY) maxEnchantY = enchantmentY;
                    }
                }
                itemOffset += 18f;
            }
        }
        if (elements.get("Effects").isEnabled()) {
            renderStatusEffectOverlay(e.getContext(), posX, (float) (posY + maxEnchantY - 60), player);
        }

        e.getStack().popMatrix();
    }

    private void renderStatusEffectOverlay(DrawContext context, float x, float y, PlayerEntity player) {
        ArrayList<StatusEffectInstance> effects = new ArrayList<>(player.getStatusEffects());
        if (effects.isEmpty()) return;
        x += effects.size() * 12.5f;
        free.minced.framework.render.RenderSystemCompat.enableBlend();
        free.minced.framework.render.RenderSystemCompat.defaultBlendFunc();
        for (StatusEffectInstance effect : Ordering.natural().reverse().sortedCopy(effects)) {
            x -= 25;
            String power = switch (effect.getAmplifier()) {
                case 0 -> "I";
                case 1 -> "II";
                case 2 -> "III";
                case 3 -> "IV";
                case 4 -> "V";
                default -> "";
            };
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(x, y);
            context.drawGuiTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED,
                    net.minecraft.client.gui.hud.InGameHud.getEffectTexture(effect.getEffectType()), 0, 0, 18, 18);
            Fonts.SEMI_12.drawCenteredString(context.getMatrices(), PotionHUD.getDuration(effect), 9, -8, -1);
            Fonts.SEMI_12.drawCenteredString(context.getMatrices(), power, 9, -16, -1);
            context.getMatrices().popMatrix();
        }
        free.minced.framework.render.RenderSystemCompat.disableBlend();
    }

    private float getPlayerHeight(PlayerEntity player) {
        return player.getPose() == EntityPose.CROUCHING ? 1.5f : 2.0f;
    }

    public static float round2(float value) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return 1f;
        return new BigDecimal(value).setScale(1, RoundingMode.HALF_UP).floatValue();
    }

    public float getHealth(PlayerEntity ent) {
        // FunTime hides health; read it from the below-name scoreboard there
        if (mc.getNetworkHandler() != null && mc.getNetworkHandler().getServerInfo() != null && ServerHandler.isOnFT()) {
            try {
                var sb = mc.world.getScoreboard();
                var obj = sb.getObjectiveForSlot(ScoreboardDisplaySlot.BELOW_NAME);
                if (obj != null) return sb.getScore(ent, obj).getScore();
            } catch (Throwable ignored) {
            }
            return 0;
        }
        return ent.getHealth() + ent.getAbsorptionAmount();
    }

    private @NotNull String getHealthColor(float health) {
        if (health <= 15 && health > 7) return Formatting.YELLOW + "";
        if (health > 15) return Formatting.GREEN + "";
        return Formatting.RED + "";
    }
}
