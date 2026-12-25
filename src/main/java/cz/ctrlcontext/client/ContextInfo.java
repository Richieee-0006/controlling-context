package cz.ctrlcontext.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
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
        try {
            for(Field f : cl.getDeclaredFields()) {
                if(Modifier.isStatic(f.getModifiers())) {
                    f.setAccessible(true);
                    if(f.get(null) == ctx) {
                        return cl.getSimpleName() + "." + f.getName();
                    }
                }
            }
        } catch(ReflectiveOperationException | RuntimeException ignored) {
            // fall through to the class name
        }
        String name = cl.getName();
        int lambda = name.indexOf("$$Lambda");
        if(lambda > 0) {
            name = name.substring(0, lambda);
        }
        return name.substring(name.lastIndexOf('.') + 1);
    }

    public static Component label(IKeyConflictContext ctx) {

        String id = id(ctx);
        return switch(id) {
            case "UNIVERSAL", "IN_GAME", "GUI" -> Component.translatable("ctrlcontext.context." + id);
            default -> Component.translatable("ctrlcontext.context.custom", id);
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
     * Relation of {@code other} to {@code key}. The clash test is the one Forge uses for the red
     * marker (context and modifier aware), so this never contradicts it.
     */
    public static Relation relation(KeyMapping key, KeyMapping other) {

        if(key == other || key.isUnbound() || other.isUnbound()) {
            return Relation.NONE;
        }
        if(key.same(other) || key.hasKeyModifierConflict(other)) {
            return Relation.CLASH;
        }
        if(key.getKey().equals(other.getKey()) && key.getKeyModifier() == other.getKeyModifier()) {
            return Relation.HARMLESS;
        }
        return Relation.NONE;
    }

}
