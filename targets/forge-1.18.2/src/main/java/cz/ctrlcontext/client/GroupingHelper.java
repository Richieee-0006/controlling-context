package cz.ctrlcontext.client;

import cz.ctrlcontext.CtrlContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.controls.KeyBindsList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraftforge.client.settings.IKeyConflictContext;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/** Regroups the filtered key list by conflict context when the search contains a {@code key:} filter. */
public final class GroupingHelper {

    /** Matches {@code key:A}, {@code key:"A"} and {@code -key:...} as a whole term (not {@code monkey:}). */
    private static final Pattern KEY_FILTER = Pattern.compile("(?i)(^|[\\s(\\-!])key\\s*:");

    private GroupingHelper() {

    }

    public static boolean isKeyFilter(String filter) {

        return filter != null && KEY_FILTER.matcher(filter).find();
    }

    /** True when Controlling's "Show Conflicts" display mode is on (found by enum type, not by field name). */
    public static boolean isConflictMode(Object screen) {

        for(Class<?> c = screen.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for(java.lang.reflect.Field f : c.getDeclaredFields()) {
                if(f.getType().isEnum() && f.getType().getSimpleName().equals("DisplayMode")) {
                    try {
                        f.setAccessible(true);
                        Object v = f.get(screen);
                        return v instanceof Enum<?> e && e.name().equals("CONFLICTING");
                    } catch(ReflectiveOperationException | RuntimeException e) {
                        return false;
                    }
                }
            }
        }
        return false;
    }

    /** Drops rows that only share the key code with other binds but cannot really fire together. */
    public static void dropHarmless(KeyBindsList list) {

        list.children().removeIf(entry -> {
            Optional<KeyMapping> key = EntryAccess.keyOf(entry);
            return key.isPresent() && TooltipBuilder.analyze(key.get()).clashes().isEmpty();
        });
    }

    public static void regroup(KeyBindsList list) {

        List<KeyBindsList.Entry> children = list.children();
        List<KeyBindsList.Entry> others = new ArrayList<>();
        Map<IKeyConflictContext, List<KeyBindsList.Entry>> groups = new IdentityHashMap<>();
        for(KeyBindsList.Entry entry : children) {
            if(entry instanceof ContextHeaderEntry) {
                continue;
            }
            Optional<KeyMapping> key = EntryAccess.keyOf(entry);
            if(key.isPresent()) {
                groups.computeIfAbsent(ContextInfo.contextOf(key.get()), k -> new ArrayList<>()).add(entry);
            } else {
                others.add(entry);
            }
        }
        if(groups.isEmpty()) {
            return;
        }

        List<IKeyConflictContext> order = new ArrayList<>(groups.keySet());
        order.sort(ContextInfo::compare);

        List<KeyBindsList.Entry> result = new ArrayList<>(others);
        for(IKeyConflictContext ctx : order) {
            List<KeyBindsList.Entry> entries = groups.get(ctx);
            Component title = new TranslatableComponent("ctrlcontext.group.header", ContextInfo.label(ctx), entries.size());
            result.add(new ContextHeaderEntry(title));
            result.addAll(entries);
        }
        children.clear();
        children.addAll(result);
        CtrlContext.LOG.debug("Grouped {} keybinds into {} context groups", result.size(), order.size());
    }

}
