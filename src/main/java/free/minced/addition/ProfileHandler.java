package free.minced.addition;


import free.minced.primary.IHolder;
import lombok.Getter;


public class ProfileHandler implements IHolder {

    @Getter
    private static final String username = "User";

    @Getter
    private static final String subscribe = "Never";

    @Getter
    private static final String build = "Free";

    /** The jar's own version (mod_version in gradle.properties), e.g. "1.0". */
    @Getter
    private static final String version = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("keyz-client")
            .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("1.0");


}