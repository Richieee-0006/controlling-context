package cz.ctrlcontext.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reads the KeyMapping and the "change key" button out of a Controlling key row by field type,
 * not by name, so it keeps working if Controlling renames its private fields.
 */
public final class EntryAccess {

    private record Fields(Field key, Field button) {

    }

    private static final Fields NONE = new Fields(null, null);
    private static final Map<Class<?>, Fields> CACHE = new ConcurrentHashMap<>();

    private EntryAccess() {

    }

    public static Optional<KeyMapping> keyOf(Object entry) {

        Field f = fields(entry.getClass()).key();
        if(f == null) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable((KeyMapping) f.get(entry));
        } catch(ReflectiveOperationException | RuntimeException e) {
            return Optional.empty();
        }
    }

    public static Optional<Button> changeButtonOf(Object entry) {

        Field f = fields(entry.getClass()).button();
        if(f == null) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable((Button) f.get(entry));
        } catch(ReflectiveOperationException | RuntimeException e) {
            return Optional.empty();
        }
    }

    private static Fields fields(Class<?> type) {

        return CACHE.computeIfAbsent(type, EntryAccess::scan);
    }

    private static Fields scan(Class<?> type) {

        Field key = null;
        Field button = null;
        for(Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            for(Field f : c.getDeclaredFields()) {
                if(f.getType() == KeyMapping.class && key == null) {
                    f.setAccessible(true);
                    key = f;
                } else if(Button.class.isAssignableFrom(f.getType())) {
                    // The row has a "change" and a "reset" button; prefer the one named like change.
                    boolean change = f.getName().toLowerCase().contains("change");
                    if(button == null || change) {
                        f.setAccessible(true);
                        button = f;
                    }
                }
            }
        }
        return key == null ? NONE : new Fields(key, button);
    }

}
