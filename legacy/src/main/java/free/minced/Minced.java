package free.minced;

import com.google.gson.JsonObject;
import free.minced.compat.LogUtils;
import free.minced.addition.ProfileHandler;
import free.minced.systems.SharedClass;
import free.minced.systems.WorkForceHandler;
import free.minced.framework.interfaces.InterfaceScreen;
import free.minced.framework.render.shaders.ShaderHandler;
import free.minced.framework.render2.shader.RenderCore;
import free.minced.modules.api.ModuleManager;
import free.minced.systems.FileHandler;
import free.minced.systems.command.api.CommandHandler;
import free.minced.systems.config.api.ConfigHandler;
import free.minced.systems.draggable.DraggableHandler;
import free.minced.systems.macros.MacrosHandler;
import free.minced.systems.partner.PartnerHandler;
import free.minced.systems.theme.PrimaryTheme;
import free.minced.systems.theme.Theme;
import free.minced.systems.theme.ThemeHandler;
import free.minced.selftest.SelfTest;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.URL;
import java.util.Arrays;
import java.util.Optional;

/**
 * KeYZ Client. Started by the loader entrypoint in free.minced.platform (Fabric, Forge or NeoForge).
 */
public class Minced {
    private static final Minced INSTANCE = new Minced();
    public static final String NAME = "KeYZ Client";
    public static final String BUILD = "Free";
    public static final String VERSION = "1.21.4";
    public static String BUILDED_STRING = Minced.NAME + " " + BUILD + " - " + VERSION;
    public static String SITE = "http://mincedclient.ru/";
    public static final Logger LOGGER = LogManager.getLogger(NAME.toUpperCase());
    public static long initTime;
    public static volatile boolean isOutdated;
    private final FileHandler fileHandler = new FileHandler();
    private final DraggableHandler draggableHandler = new DraggableHandler();
    private final ModuleManager moduleHandler = new ModuleManager();
    private final ConfigHandler configHandler = new ConfigHandler();
    private final MacrosHandler macrosHandler = new MacrosHandler();
    private final CommandHandler commandHandler = new CommandHandler();
    private final PartnerHandler partnerHandler = new PartnerHandler();
    private final ThemeHandler themeHandler = new ThemeHandler();
    private final InterfaceScreen interfaceScreen = new InterfaceScreen();
    private final WorkForceHandler workForceHandler = new WorkForceHandler();
    private final RenderCore renderCore = new RenderCore();
    private final SharedClass sharedClass = new SharedClass();
    boolean initializated = false;

    public void onInitialize() {
        if (!initializated) {
            Thread updateCheck = new Thread(Minced::verifyVersion, "KeYZ update check"); // off the startup thread
            updateCheck.setDaemon(true);
            updateCheck.start();
            if (isFuturePresent()) {
                System.out.println("Future detected [minced:BLACKLISTED-MODS]");
                return;
            }
            if (isLithiumPresent()) {
                // used to abort init here, which left every module unloaded and crashed the game later on
                LOGGER.warn("Lithium detected - continuing anyway. Report any issues with both mods installed.");
            }
            initTime = System.currentTimeMillis();
            fileHandler.initDirectory();
            moduleHandler.initModules();
            // on by default; the config loaded below turns it off again if you switched it off
            moduleHandler.get(free.minced.modules.impl.misc.GlobalChatModule.class).setEnabled(true);
            moduleHandler.get(free.minced.modules.impl.display.JoinMessage.class).setEnabled(true);
            commandHandler.initCommands();
            setupModlist();
            if (SelfTest.ACTIVE) SelfTest.start();
            LogUtils.getLogger().info("[KeYZ Client] Init time: {} ms.", System.currentTimeMillis() - initTime);
            initTime = System.currentTimeMillis();
            initializated = true;
        }
        Minced.getInstance().getConfigHandler().load("autocfg");
    }

    private void setupModlist() {
        File modDirectory = free.minced.platform.Platform.gameDir().resolve("mods").toFile();
        File[] files = modDirectory.listFiles();
        if (files == null) {
            debugInfo("Mods directory not found or not a directory: " + modDirectory.getAbsolutePath());
            return;
        }
        for (File modFile : files) {
            debugInfo("Attempting to load mod " + modFile.getName());
            if (modFile.isDirectory()) {
            } else 
            // Handle directory-based mod entries here
            if (modFile.getName().endsWith(".jar")) {
            }
            // Handle .jar mod entries here
        }
    }

    private static void debugInfo(String message) {
        LOGGER.info("[Modlist] {}", message);
    }

    /**
     * Public download page; the update check reads its latest release.
     */
    public static final String RELEASES = "https://github.com/mckenziii/KeYZClient/releases";

    /**
     * Flags the client outdated if KeYZClient's latest GitHub release is newer than this jar. Fails quietly offline.
     */
    public static void verifyVersion() {
        try {
            var connection = new URL("https://api.github.com/repos/mckenziii/KeYZClient/releases/latest").openConnection();
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            try (var reader = new InputStreamReader(connection.getInputStream())) {
                String tag = new com.google.gson.JsonParser().parse(reader).getAsJsonObject().get("tag_name").getAsString();
                String latest = tag.startsWith("v") ? tag.substring(1) : tag;
                LOGGER.info("Latest KeYZ Client release: {} (this jar: {})", latest, ProfileHandler.getVersion());
                if (isNewer(latest, ProfileHandler.getVersion())) isOutdated = true;
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * Is version {@code a} (like "1.2") newer than {@code b}? The "+1.12.2" Minecraft part of a jar's version is ignored.
     */
    private static boolean isNewer(String a, String b) {
        String[] x = a.split("\\+")[0].split("\\.");
        String[] y = b.split("\\+")[0].split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? parseOr0(x[i]) : 0;
            int q = i < y.length ? parseOr0(y[i]) : 0;
            if (p != q) return p > q;
        }
        return false;
    }

    private static int parseOr0(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static JsonObject saveData() {
        JsonObject json = new JsonObject();
        try {
            // сохраняем автора конфига
            json.addProperty("theme", getInstance().themeHandler.getTheme().name());
            json.addProperty("primaryTheme", getInstance().themeHandler.getPrimaryTheme().name());
            // сохраняем модули
            json.add("modules", getInstance().moduleHandler.save());
            // сохраняем друзей
            json.add("friends", getInstance().partnerHandler.save());
            // сохраняем макросы
            json.add("macros", getInstance().macrosHandler.save());
            // сохраняем драгабл
            getInstance().draggableHandler.save();
        } catch (Exception e) {
            LOGGER.error("[{}] Иди нахуй", "SAVING-DATA");
            e.printStackTrace();
        }
        return json;
    }

    public static void loadData(JsonObject object) {
        try {
            Optional<Theme> theme = Arrays.stream(Theme.values()).filter(themes -> themes.name().equalsIgnoreCase(object.get("theme").getAsString())).findFirst();
            theme.ifPresent(clientTheme -> getInstance().themeHandler.setTheme(clientTheme));
            // загружаем темы
            Optional<PrimaryTheme> primaryTheme = Arrays.stream(PrimaryTheme.values()).filter(themes -> themes.name().equalsIgnoreCase(object.get("primaryTheme").getAsString())).findFirst();
            primaryTheme.ifPresent(primary -> getInstance().themeHandler.setPrimaryTheme(primary));
            // загружаем модули
            getInstance().moduleHandler.load(object.getAsJsonObject("modules"));
            // загружаем друзей
            getInstance().partnerHandler.load(object.getAsJsonObject("friends"));
            // загружаем драгбл
            getInstance().draggableHandler.load();
            // загружаем макросы
            getInstance().macrosHandler.load(object.getAsJsonObject("macros"));
        } catch (Exception e) {
            LOGGER.error("[{}] Иди нахуй", "LOADING-DATA");
            e.printStackTrace();
        }
    }

    public static boolean isLithiumPresent() {
        return free.minced.platform.Platform.isModLoaded("lithium");
    }

    public static boolean isFuturePresent() {
        return free.minced.platform.Platform.isModLoaded("future");
    }

    public static Minced getInstance() {
        return INSTANCE;
    }

    public FileHandler getFileHandler() {
        return this.fileHandler;
    }

    public DraggableHandler getDraggableHandler() {
        return this.draggableHandler;
    }

    public ModuleManager getModuleHandler() {
        return this.moduleHandler;
    }

    public ConfigHandler getConfigHandler() {
        return this.configHandler;
    }

    public MacrosHandler getMacrosHandler() {
        return this.macrosHandler;
    }

    public CommandHandler getCommandHandler() {
        return this.commandHandler;
    }

    public PartnerHandler getPartnerHandler() {
        return this.partnerHandler;
    }

    public ThemeHandler getThemeHandler() {
        return this.themeHandler;
    }

    public InterfaceScreen getInterfaceScreen() {
        return this.interfaceScreen;
    }

    public WorkForceHandler getWorkForceHandler() {
        return this.workForceHandler;
    }

    public RenderCore getRenderCore() {
        return this.renderCore;
    }

    public SharedClass getSharedClass() {
        return this.sharedClass;
    }

    public boolean isInitializated() {
        return this.initializated;
    }
}
