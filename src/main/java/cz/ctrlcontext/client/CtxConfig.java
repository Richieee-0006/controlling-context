package cz.ctrlcontext.client;

import net.minecraftforge.common.ForgeConfigSpec;

/** Client config. Reads are guarded because the GUI can be built before the config is loaded. */
public final class CtxConfig {

    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.BooleanValue GROUP_ON_KEY_FILTER;
    private static final ForgeConfigSpec.BooleanValue SHOW_CONTEXT_IN_TOOLTIP;
    private static final ForgeConfigSpec.BooleanValue SHOW_HARMLESS;
    private static final ForgeConfigSpec.IntValue MAX_LINES;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        GROUP_ON_KEY_FILTER = b.comment("Group the key list by conflict context when the search contains a key: filter (e.g. key:\"A\").")
                .define("groupOnKeyFilter", true);
        SHOW_CONTEXT_IN_TOOLTIP = b.comment("Show the conflict context of a keybind and of every clashing keybind in the tooltip.")
                .define("showContextInTooltip", true);
        SHOW_HARMLESS = b.comment("List keybinds that share the key but can never be active at the same time (not a real conflict).")
                .define("showHarmless", true);
        MAX_LINES = b.comment("Maximum number of lines per tooltip section before '+N more' is shown.")
                .defineInRange("maxTooltipLines", 8, 1, 64);
        SPEC = b.build();
    }

    private CtxConfig() {

    }

    public static boolean groupOnKeyFilter() {

        return safe(GROUP_ON_KEY_FILTER, true);
    }

    public static boolean showContextInTooltip() {

        return safe(SHOW_CONTEXT_IN_TOOLTIP, true);
    }

    public static boolean showHarmless() {

        return safe(SHOW_HARMLESS, true);
    }

    public static int maxLines() {

        try {
            return MAX_LINES.get();
        } catch(RuntimeException e) {
            return 8;
        }
    }

    private static boolean safe(ForgeConfigSpec.BooleanValue value, boolean fallback) {

        try {
            return value.get();
        } catch(RuntimeException e) {
            return fallback;
        }
    }

}
