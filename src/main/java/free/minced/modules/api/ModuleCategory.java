package free.minced.modules.api;


import lombok.Getter;
import lombok.RequiredArgsConstructor;
import free.minced.framework.font.Icons;

/**
 * @author jbk
 * @since 05.10.2023
 * Client module categories. Each one gets its own dropdown panel in the ClickGUI.
 */
@Getter @RequiredArgsConstructor

public enum ModuleCategory {

    COMBAT("Combat", Icons.COMBAT_CATEGORY),
    MOVEMENT("Movement", Icons.MOVEMENT_CATEGORY),
    RENDER("Render", Icons.RENDER_CATEGORY),
    MISC("Misc", Icons.MISC_CATEGORY),
    DISPLAY("Display", Icons.DISPLAY_CATEGORY),
    THEME("Theme", Icons.THEME_CATEGORY);

    final String displayName;
    final Icons icon;
}
