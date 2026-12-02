package free.minced.systems;


import free.minced.Minced;
import free.minced.primary.IHolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;
import net.minecraft.client.MinecraftClient;

public class FileHandler implements IHolder {

    /** Folder name used by the client before the KeYZ Client rebrand. */
    private static final String LEGACY_NAME = "Minced";

    public static File DIRECTORY = null;

    /*
     * Runs before ConfigHandler / DraggableHandler are created (FileHandler is the first field of Minced),
     * so the old data is in place before they create the new folders and list the configs.
     * Those handlers resolve their paths against the game directory (the working directory), so do the same.
     */
    public FileHandler() {
        migrateLegacyData(new File(LEGACY_NAME).getAbsoluteFile(), new File(Minced.NAME).getAbsoluteFile());
    }

    // initializes the main client directory
    public void initDirectory() {
        File dir = MinecraftClient.getInstance() == null ? new File("WTF") : MinecraftClient.getInstance().runDirectory;
        DIRECTORY = new File(dir, Minced.NAME);

        if (!DIRECTORY.exists()) {
            DIRECTORY.mkdirs();
        }
    }

    /**
     * One-time copy of the old ".minecraft/Minced/Minced/..." data into ".minecraft/KeYZ Client/KeYZ Client/...".
     * The old folder is left untouched so nothing is lost.
     */
    private static void migrateLegacyData(File legacyRoot, File newRoot) {
        if (newRoot.exists() || !legacyRoot.isDirectory()) return;

        Path from = legacyRoot.toPath();
        Path to = newRoot.toPath();
        try (Stream<Path> paths = Files.walk(from)) {
            for (Path source : (Iterable<Path>) paths::iterator) {
                Path relative = from.relativize(source);
                // the inner data folder was also named after the client
                if (relative.getNameCount() > 0 && relative.getName(0).toString().equals(LEGACY_NAME)) {
                    relative = relative.getNameCount() == 1
                            ? java.nio.file.Paths.get(Minced.NAME)
                            : java.nio.file.Paths.get(Minced.NAME).resolve(relative.subpath(1, relative.getNameCount()));
                }
                Path target = to.resolve(relative.toString());
                if (Files.isDirectory(source)) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            Minced.LOGGER.info("Migrated client data from {} to {}", legacyRoot, newRoot);
        } catch (IOException e) {
            Minced.LOGGER.error("Failed to migrate client data from {}", legacyRoot, e);
        }
    }

}
