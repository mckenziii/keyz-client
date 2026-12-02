package free.minced.primary.other;


import free.minced.primary.IHolder;


public class ServerHandler implements IHolder {

    public static boolean isOnServer() {
        if (mc.player == null || mc.level == null) return false;
        if (mc.isLocalServer()) return false;
        return mc.getCurrentServer() != null;
    }

    public static String getServerIP() {
        if (mc.player == null || mc.level == null) return "mainmenu";
        String server;
        if (mc.isLocalServer()) {
            server = "local";
        } else {
            if (mc.getCurrentServer() == null) {
                server = "local";
            } else {
                server = mc.getCurrentServer().ip.toLowerCase();
            }
        }
        return server;
    }

    public static boolean serverCheck(String ip) {
        if (mc.getCurrentServer() == null)
            return false;

        ip = ip.toLowerCase();
        String server = mc.isLocalServer() ? "" : mc.getCurrentServer().ip.toLowerCase();
        return server.endsWith("." + ip) || server.equals(ip);
    }

    public static boolean isOnRW() {
        return getServerIP().contains("reallyworld") || getServerIP().contains("playrw");
    }
    public static boolean isOnPT() {
        return getServerIP().contains("mc.prostotrainer.space");
    }
    public static boolean isOnSR() {
        return getServerIP().contains("sunmc");
    }
    public static boolean isOnAM() {
        return getServerIP().contains("aresmine");
    }

    public static boolean isOnFT() {
        return getServerIP().contains("funtime");
    }
}
