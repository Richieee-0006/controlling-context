package cz.ctrlcontext.client;

import cz.ctrlcontext.CtrlContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;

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

    /**
     * Newer game versions return an unmodifiable view from children(). Controlling then exposes the real
     * list through the interface method controlling$getChildren (mixed into the selection list).
     */
    @SuppressWarnings("unchecked")
    private static List<KeyBindsList.Entry> mutableChildren(KeyBindsList list) {

        try {
            return (List<KeyBindsList.Entry>) list.getClass().getMethod("controlling$getChildren").invoke(list);
        } catch(ReflectiveOperationException | RuntimeException e) {
            return list.children();
        }
    }

    /**
     * Replaces the visible rows the way Controlling does it (clearEntries + addEntryInternal), so the
     * game's own bookkeeping (positions, scroll height) stays in sync; falls back to editing the list.
     */
    private static void replaceEntries(KeyBindsList list, List<KeyBindsList.Entry> children, List<KeyBindsList.Entry> result) {

        try {
            java.lang.reflect.Method add = list.getClass().getMethod("addEntryInternal", KeyBindsList.Entry.class);
            list.clearEntries();
            for(KeyBindsList.Entry entry : result) {
                add.invoke(list, entry);
            }
        } catch(ReflectiveOperationException | RuntimeException e) {
            children.clear();
            children.addAll(result);
        }
    }

    /** Drops rows that only share the key code with other binds but cannot really fire together. */
    public static void dropHarmless(KeyBindsList list) {

        List<KeyBindsList.Entry> children = mutableChildren(list);
        List<KeyBindsList.Entry> kept = new ArrayList<>(children);
        kept.removeIf(entry -> {
            Optional<KeyMapping> key = EntryAccess.keyOf(entry);
            return key.isPresent() && TooltipBuilder.analyze(key.get()).clashes().isEmpty();
        });
        if(kept.size() != children.size()) {
            replaceEntries(list, children, kept);
        }
    }

    public static void regroup(KeyBindsList list) {

        List<KeyBindsList.Entry> children = mutableChildren(list);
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
            Component title = Component.translatable("ctrlcontext.group.header", ContextInfo.label(ctx), entries.size());
            result.add(new ContextHeaderEntry(title));
            result.addAll(entries);
        }
        replaceEntries(list, children, result);
        CtrlContext.LOG.debug("Grouped {} keybinds into {} context groups", result.size(), order.size());
    }

}
