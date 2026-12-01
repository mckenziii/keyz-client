package free.minced.primary.game;

import free.minced.primary.IHolder;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.GameMode;

import java.util.UUID;

/**
 * What the server tells your client about other players through the tab list:
 * their game mode, and their role/rank (the prefix servers put before the name, like "[Admin]").
 */
public final class PlayerInfo implements IHolder {
    private PlayerInfo() {
    }

    public static PlayerListEntry entry(UUID uuid) {
        return mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(uuid);
    }

    public static PlayerListEntry entry(String name) {
        return mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(name);
    }

    /** "Survival", "Creative", "Adventure", "Spectator", or "Unknown" if the server hasn't said. */
    public static String gameMode(PlayerListEntry entry) {
        GameMode mode = entry == null ? null : entry.getGameMode();
        if (mode == null) return "Unknown";
        String id = mode.getId();
        return Character.toUpperCase(id.charAt(0)) + id.substring(1);
    }

    /** Short colored tag for name tags: S / C / A / SP. */
    public static String gameModeTag(PlayerListEntry entry) {
        GameMode mode = entry == null ? null : entry.getGameMode();
        if (mode == null) return "";
        return switch (mode) {
            case SURVIVAL -> Formatting.GREEN + "S";
            case CREATIVE -> Formatting.GOLD + "C";
            case ADVENTURE -> Formatting.AQUA + "A";
            case SPECTATOR -> Formatting.GRAY + "SP";
        };
    }

    /**
     * The player's role/rank as the server shows it, colors kept: their scoreboard team prefix, or else
     * whatever the tab list puts before their name. Null if the server shows no role.
     */
    public static Text role(PlayerListEntry entry) {
        if (entry == null) return null;
        Team team = entry.getScoreboardTeam();
        if (team != null && !clean(team.getPrefix().getString()).isEmpty()) return trimmed(team.getPrefix());

        Text display = entry.getDisplayName();
        if (display != null) {
            String full = display.getString();
            String name = entry.getProfile().name();
            int at = full.indexOf(name);
            if (at > 0 && !clean(full.substring(0, at)).isEmpty()) {
                // keep the formatting of the part before the name
                MutableText before = Text.empty();
                int[] left = {at};
                display.visit((style, text) -> {
                    if (left[0] <= 0) return java.util.Optional.empty();
                    String part = text.length() > left[0] ? text.substring(0, left[0]) : text;
                    before.append(Text.literal(part).setStyle(style));
                    left[0] -= part.length();
                    return java.util.Optional.empty();
                }, net.minecraft.text.Style.EMPTY);
                return trimmed(before);
            }
        }
        return null;
    }

    /** The role with § color codes (for KeYZ's own font), e.g. "§c[Admin]"; "" if none. */
    public static String roleLegacy(PlayerListEntry entry) {
        Text role = role(entry);
        if (role == null) return "";
        StringBuilder out = new StringBuilder();
        role.visit((style, text) -> {
            if (style.getColor() != null) {
                Formatting code = Formatting.byName(style.getColor().getName());
                if (code != null && code.isColor()) out.append(code);
            }
            if (style.isBold()) out.append(Formatting.BOLD);
            out.append(text);
            return java.util.Optional.empty();
        }, net.minecraft.text.Style.EMPTY);
        return out.toString().strip();
    }

    /** The role as plain text without brackets or separators ("Admin"), or "None". */
    public static String rolePlain(PlayerListEntry entry) {
        Text role = role(entry);
        return role == null ? "None" : clean(role.getString());
    }

    private static Text trimmed(Text text) {
        String s = text.getString();
        if (s.equals(s.strip())) return text;
        return Text.literal(s.strip()).setStyle(text.getStyle());
    }

    /** Strips color codes, brackets and separators: "§c[Admin] | " -> "Admin". */
    private static String clean(String s) {
        return s.replaceAll("§.", "").replaceAll("[\\[\\]()<>|:»«•·-]", " ").trim().replaceAll("\\s+", " ");
    }
}
