package free.minced.primary.game;

import free.minced.compat.Compat;

import free.minced.primary.IHolder;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.PlayerTeam;

/**
 * What the server tells your client about other players through the tab list:
 * their game mode, and their role/rank (the prefix servers put before the name, like "[Admin]").
 */
public final class PlayerInfo implements IHolder {
    private PlayerInfo() {
    }

    public static net.minecraft.client.multiplayer.PlayerInfo entry(UUID uuid) {
        return mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(uuid);
    }

    public static net.minecraft.client.multiplayer.PlayerInfo entry(String name) {
        return mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(name);
    }

    /** "Survival", "Creative", "Adventure", "Spectator", or "Unknown" if the server hasn't said. */
    public static String gameMode(net.minecraft.client.multiplayer.PlayerInfo entry) {
        GameType mode = entry == null ? null : entry.getGameMode();
        if (mode == null) return "Unknown";
        String id = mode.getName();
        return Character.toUpperCase(id.charAt(0)) + id.substring(1);
    }

    /** Short colored tag for name tags: S / C / A / SP. */
    public static String gameModeTag(net.minecraft.client.multiplayer.PlayerInfo entry) {
        GameType mode = entry == null ? null : entry.getGameMode();
        if (mode == null) return "";
        return switch (mode) {
            case SURVIVAL -> ChatFormatting.GREEN + "S";
            case CREATIVE -> ChatFormatting.GOLD + "C";
            case ADVENTURE -> ChatFormatting.AQUA + "A";
            case SPECTATOR -> ChatFormatting.GRAY + "SP";
        };
    }

    /**
     * The player's role/rank as the server shows it, colors kept: their scoreboard team prefix, or else
     * whatever the tab list puts before their name. Null if the server shows no role.
     */
    public static Component role(net.minecraft.client.multiplayer.PlayerInfo entry) {
        if (entry == null) return null;
        PlayerTeam team = entry.getTeam();
        if (team != null && !clean(team.getPlayerPrefix().getString()).isEmpty()) return trimmed(team.getPlayerPrefix());

        Component display = entry.getTabListDisplayName();
        if (display != null) {
            String full = display.getString();
            String name = Compat.profileName(entry.getProfile());
            int at = full.indexOf(name);
            if (at > 0 && !clean(full.substring(0, at)).isEmpty()) {
                // keep the formatting of the part before the name
                MutableComponent before = Component.empty();
                int[] left = {at};
                display.visit((style, text) -> {
                    if (left[0] <= 0) return java.util.Optional.empty();
                    String part = text.length() > left[0] ? text.substring(0, left[0]) : text;
                    before.append(Component.literal(part).setStyle(style));
                    left[0] -= part.length();
                    return java.util.Optional.empty();
                }, net.minecraft.network.chat.Style.EMPTY);
                return trimmed(before);
            }
        }
        return null;
    }

    /** The role with § color codes (for KeYZ's own font), e.g. "§c[Admin]"; "" if none. */
    public static String roleLegacy(net.minecraft.client.multiplayer.PlayerInfo entry) {
        Component role = role(entry);
        if (role == null) return "";
        StringBuilder out = new StringBuilder();
        role.visit((style, text) -> {
            if (style.getColor() != null) {
                ChatFormatting code = ChatFormatting.getByName(style.getColor().serialize());
                if (code != null && code.isColor()) out.append(code);
            }
            if (style.isBold()) out.append(ChatFormatting.BOLD);
            out.append(text);
            return java.util.Optional.empty();
        }, net.minecraft.network.chat.Style.EMPTY);
        return out.toString().strip();
    }

    /** The role as plain text without brackets or separators ("Admin"), or "None". */
    public static String rolePlain(net.minecraft.client.multiplayer.PlayerInfo entry) {
        Component role = role(entry);
        return role == null ? "None" : clean(role.getString());
    }

    private static Component trimmed(Component text) {
        String s = text.getString();
        if (s.equals(s.strip())) return text;
        return Component.literal(s.strip()).setStyle(text.getStyle());
    }

    /** Strips color codes, brackets and separators: "§c[Admin] | " -> "Admin". */
    private static String clean(String s) {
        return s.replaceAll("§.", "").replaceAll("[\\[\\]()<>|:»«•·-]", " ").trim().replaceAll("\\s+", " ");
    }
}
