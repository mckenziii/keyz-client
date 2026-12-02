package free.minced.systems.theme;

/**
 * @author jbk
 * @since 18.10.2023
 */
public class ThemeHandler {
    private Theme theme = Theme.PIZELEX;
    private PrimaryTheme primaryTheme = PrimaryTheme.DARK;

    public Theme getTheme() {
        return this.theme;
    }

    public PrimaryTheme getPrimaryTheme() {
        return this.primaryTheme;
    }

    public void setTheme(Theme theme) {
        this.theme = theme;
    }

    public void setPrimaryTheme(PrimaryTheme primaryTheme) {
        this.primaryTheme = primaryTheme;
    }
}
