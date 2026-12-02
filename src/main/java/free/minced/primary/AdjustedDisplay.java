package free.minced.primary;

public class AdjustedDisplay implements IHolder {

    public Number getScaledWidth() {
        return mc.getWindow().getGuiScaledWidth();
    }

    public Number getScaledHeight() {
        return mc.getWindow().getGuiScaledHeight();
    }

    public static Number getScaleFactor() {
        return mc.getWindow().getGuiScale();
    }

}
