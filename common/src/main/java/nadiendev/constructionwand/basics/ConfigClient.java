package nadiendev.constructionwand.basics;

import nadiendev.constructionwand.platform.IConfigBuilder;
import nadiendev.constructionwand.platform.Services;

import java.util.function.Supplier;

public class ConfigClient
{
    private static final IConfigBuilder BUILDER = Services.PLATFORM.createConfigBuilder();

    public static final Supplier<Integer> OPT_KEY;
    public static final Supplier<Boolean> SHIFTOPT_MODE;
    public static final Supplier<Boolean> SHIFTOPT_GUI;
    public static final Supplier<Integer> PREVIEW_COLOR;
    public static final Supplier<Integer> UNDO_COLOR;
    public static final Supplier<Integer> MISSING_COLOR;

    public static final Supplier<Boolean> SHOW_HUD;

    static {
        BUILDER.comment("This is the Client config for ConstructionWand.",
                "If you're not familiar with Forge's new split client/server config, let me explain:",
                "Client config is stored in the /config folder and only contains client specific settings like graphics and keybinds.",
                "Mod behavior is configured in the Server config, which is world-specific and thus located",
                "in the /saves/myworld/serverconfig folder. If you want to change the serverconfig for all",
                "new worlds, copy the config files in the /defaultconfigs folder.");

        BUILDER.push("preview");
        BUILDER.comment("Outline colour of the placement preview, as a decimal RGB number (0x000000 black = 0)");
        PREVIEW_COLOR = BUILDER.defineInRange("PreviewColor", 0x000000, 0, 0xFFFFFF);
        BUILDER.comment("Outline colour of the undo preview (0x00FF00 green = 65280)");
        UNDO_COLOR = BUILDER.defineInRange("UndoColor", 0x00FF00, 0, 0xFFFFFF);
        BUILDER.comment("Outline colour when you do not carry enough blocks (0xFF0000 red = 16711680)");
        MISSING_COLOR = BUILDER.defineInRange("MissingColor", 0xFF0000, 0, 0xFFFFFF);
        BUILDER.pop();

        BUILDER.push("hud");
        BUILDER.comment("Show the available blocks and the blocks per click while holding a wand");
        SHOW_HUD = BUILDER.define("ShowHud", true);
        BUILDER.pop();

        BUILDER.push("keys");
        BUILDER.comment("Key code of OPTKEY (Default: Left Control). Look up key codes under https://www.glfw.org/docs/3.3/group__keys.html (SDL scancodes from 26.3 on, Default: 224)");
        OPT_KEY = BUILDER.defineInRange("OptKey", 341, 0, 350);
        BUILDER.comment("Press SNEAK+OPTKEY instead of SNEAK for changing wand mode/direction lock");
        SHIFTOPT_MODE = BUILDER.define("ShiftOpt", false);
        BUILDER.comment("Press SNEAK+OPTKEY instead of SNEAK for opening wand GUI");
        SHIFTOPT_GUI = BUILDER.define("ShiftOptGUI", true);
        BUILDER.pop();
    }

    /** Loader specific spec object, registered by each loader. */
    public static final Object SPEC = BUILDER.build();
}
