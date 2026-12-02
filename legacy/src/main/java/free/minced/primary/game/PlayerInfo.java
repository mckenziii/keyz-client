package free.minced.primary.game;

import free.minced.compat.Compat;
import free.minced.primary.IHolder;
import java.util.UUID;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * What the server tells your client about other players through the tab list:
 * their game mode, and their role/rank (the prefix servers put before the name, like "[Admin]").
 * Old Minecraft keeps team prefixes and tab names as strings with § color codes.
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

    /** The game mode's enum name (SURVIVAL, CREATIVE, ADVENTURE, SPECTATOR), or null if the server hasn't said. */
    private static String modeName(PlayerListEntry entry) {
        Object mode = entry == null ? null : entry.getGameMode();
        if (!(mode instanceof Enum)) return null;
        String name = ((Enum<?>) mode).name();
        return name.equals("NOT_SET") ? null : name;
    }

    /** "Survival", "Creative", "Adventure", "Spectator", or "Unknown" if the server hasn't said. */
    public static String gameMode(PlayerListEntry entry) {
        String id = modeName(entry);
        if (id == null) return "Unknown";
        return id.charAt(0) + id.substring(1).toLowerCase();
    }

    /** Short colored tag for name tags: S / C / A / SP. */
    public static String gameModeTag(PlayerListEntry entry) {
        String id = modeName(entry);
        if (id == null) return "";
        switch (id) {
            case "SURVIVAL":
                return Formatting.GREEN + "S";
            case "CREATIVE":
                return Formatting.GOLD + "C";
            case "ADVENTURE":
                return Formatting.AQUA + "A";
            case "SPECTATOR":
                return Formatting.GRAY + "SP";
            default:
                return "";
        }
    }

    /**
     * The player's role/rank as the server shows it, colors kept: their scoreboard team prefix, or else
     * whatever the tab list puts before their name. Null if the server shows no role.
     */
    public static Text role(PlayerListEntry entry) {
        String legacy = roleLegacy(entry);
        return legacy.isEmpty() ? null : new LiteralText(legacy);
    }

    /** The role with § color codes (for KeYZ's own font), e.g. "§c[Admin]"; "" if none. */
    public static String roleLegacy(PlayerListEntry entry) {
        if (entry == null) return "";
        Team team = entry.getScoreboardTeam();
        if (team != null && !clean(team.getPrefix()).isEmpty()) return team.getPrefix().trim();

        Text display = entry.getDisplayName();
        if (display != null) {
            String full = display.asFormattedString();
            String name = Compat.profileName(entry.getProfile());
            int at = full.indexOf(name);
            if (at > 0 && !clean(full.substring(0, at)).isEmpty()) {
                return full.substring(0, at).trim();
            }
        }
        return "";
    }

    /** The role as plain text without brackets or separators ("Admin"), or "None". */
    public static String rolePlain(PlayerListEntry entry) {
        String role = roleLegacy(entry);
        return role.isEmpty() ? "None" : clean(role);
    }

    /** Strips color codes, brackets and separators: "§c[Admin] | " -> "Admin". */
    private static String clean(String s) {
        return s.replaceAll("§.", "").replaceAll("[\\[\\]()<>|:»«•·-]", " ").trim().replaceAll("\\s+", " ");
    }
}
