package cz.ctrlcontext.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Locale;

/** Describes {@link IKeyConflictContext}s and decides how two keybinds relate. */
public final class ContextInfo {

    public enum Relation {
        /** Not on the same key and modifier, or unbound. */
        NONE,
        /** Same key but the contexts can never be active together. */
        HARMLESS,
        /** Same key and the contexts can be active together: a real conflict. */
        CLASH
    }

    /** Where a context can be active: only with no screen open, only with one open, or either/unknown. */
    public enum Domain {
        GAME,
        GUI,
        ANY
    }

    private ContextInfo() {

    }

    public static IKeyConflictContext contextOf(KeyMapping mapping) {

        IKeyConflictContext ctx = mapping.getKeyConflictContext();
        return ctx == null ? KeyConflictContext.UNIVERSAL : ctx;
    }

    /** Short, stable id of a context, e.g. {@code IN_GAME} or {@code JeiKeyConflictContext.JEI_GUI_HOVER}. */
    public static String id(IKeyConflictContext ctx) {

        if(ctx instanceof KeyConflictContext vanilla) {
            return vanilla.name();
        }
        if(ctx instanceof Enum<?> e) {
            return e.getDeclaringClass().getSimpleName() + "." + e.name();
        }
        Class<?> cl = ctx.getClass();
        String name = cl.getName();
        int lambda = name.indexOf("$$Lambda");
        Class<?> host = cl;
        if(lambda > 0) {
            try {
                host = Class.forName(name.substring(0, lambda), false, cl.getClassLoader());
            } catch(ReflectiveOperationException | LinkageError e) {
                host = null;
            }
        }
        for(Class<?> holder : new Class<?>[] {cl, host, cl.getEnclosingClass()}) {
            String field = staticFieldHolding(holder, ctx);
            if(field != null) {
                return holder.getSimpleName() + "." + field;
            }
        }
        if(lambda > 0) {
            name = name.substring(0, lambda);
        }
        return name.substring(name.lastIndexOf('.') + 1);
    }

    private static String staticFieldHolding(Class<?> holder, IKeyConflictContext ctx) {

        if(holder == null) {
            return null;
        }
        try {
            for(Field f : holder.getDeclaredFields()) {
                if(Modifier.isStatic(f.getModifiers())) {
                    f.setAccessible(true);
                    if(f.get(null) == ctx) {
                        return f.getName();
                    }
                }
            }
        } catch(ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // not resolvable, caller falls back to the class name
        }
        return null;
    }

    /**
     * Where a context can be active. Vanilla contexts are known; custom ones come from the config
     * overrides first, then from their name (JEI_GUI_HOVER, BLUEPRINT_WINDOW, ...). Unknown means
     * {@link Domain#ANY}, which keeps Forge's own verdict.
     */
    public static Domain domain(IKeyConflictContext ctx) {

        if(ctx == KeyConflictContext.IN_GAME) {
            return Domain.GAME;
        }
        if(ctx == KeyConflictContext.GUI) {
            return Domain.GUI;
        }
        if(ctx == KeyConflictContext.UNIVERSAL) {
            return Domain.ANY;
        }
        String id = id(ctx);
        List<String> overrides = CtxConfig.domainOverrides();
        for(String entry : overrides) {
            int eq = entry.lastIndexOf('=');
            if(eq > 0 && entry.substring(0, eq).trim().equals(id)) {
                try {
                    return Domain.valueOf(entry.substring(eq + 1).trim().toUpperCase(Locale.ROOT));
                } catch(IllegalArgumentException ignored) {
                    // malformed entry: keep looking
                }
            }
        }
        String up = id.toUpperCase(Locale.ROOT);
        if(up.contains("IN_GAME") || up.contains("INGAME")) {
            return Domain.GAME;
        }
        if(up.contains("GUI") || up.contains("SCREEN") || up.contains("MENU") || up.contains("WINDOW")) {
            return Domain.GUI;
        }
        return Domain.ANY;
    }

    public static boolean disjoint(IKeyConflictContext a, IKeyConflictContext b) {

        Domain da = domain(a);
        Domain db = domain(b);
        return da != Domain.ANY && db != Domain.ANY && da != db;
    }

    public static Component label(IKeyConflictContext ctx) {

        String id = id(ctx);
        return switch(id) {
            case "UNIVERSAL", "IN_GAME", "GUI" -> new TranslatableComponent("ctrlcontext.context." + id);
            default -> new TranslatableComponent("ctrlcontext.context.custom", id);
        };
    }

    /** Order of groups: in game, GUI, custom contexts alphabetically, then universal. */
    public static int rank(IKeyConflictContext ctx) {

        if(ctx == KeyConflictContext.IN_GAME) {
            return 0;
        }
        if(ctx == KeyConflictContext.GUI) {
            return 1;
        }
        if(ctx == KeyConflictContext.UNIVERSAL) {
            return 3;
        }
        return 2;
    }

    public static int compare(IKeyConflictContext a, IKeyConflictContext b) {

        int r = Integer.compare(rank(a), rank(b));
        return r != 0 ? r : id(a).toLowerCase(Locale.ROOT).compareTo(id(b).toLowerCase(Locale.ROOT));
    }

    /**
     * Relation of {@code other} to {@code key}. Starts from Forge's own clash test (context and
     * modifier aware) and demotes it to harmless when the two contexts can never be active together.
     */
    public static Relation relation(KeyMapping key, KeyMapping other) {

        if(key == other || key.isUnbound() || other.isUnbound()) {
            return Relation.NONE;
        }
        if(key.same(other) || key.hasKeyModifierConflict(other)) {
            // Forge says the contexts "conflict"; custom ones (JEI, ...) claim that against everything.
            boolean never = CtxConfig.hideHarmless() && disjoint(contextOf(key), contextOf(other));
            return never ? Relation.HARMLESS : Relation.CLASH;
        }
        if(key.getKey().equals(other.getKey()) && key.getKeyModifier() == other.getKeyModifier()) {
            return Relation.HARMLESS;
        }
        return Relation.NONE;
    }

}
