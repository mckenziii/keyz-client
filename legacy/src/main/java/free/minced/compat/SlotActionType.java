package free.minced.compat;

/** Modern Minecraft's inventory click kinds; old versions take these as an enum (1.9+) or a number (1.8). */
public enum SlotActionType {
    PICKUP,
    QUICK_MOVE,
    SWAP,
    CLONE,
    THROW,
    QUICK_CRAFT,
    PICKUP_ALL
}
