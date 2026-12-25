package cz.ctrlcontext.client;

import net.minecraft.client.gui.screens.controls.KeyBindsList;

import java.lang.reflect.Field;

/** Reads values out of Controlling's key screen by field type, so no vanilla accessor mixin is needed. */
public final class ScreenAccess {

    private ScreenAccess() {

    }

    /** The key list currently shown by the (vanilla or Controlling) key binds screen. */
    public static KeyBindsList listOf(Object screen) {

        for(Class<?> c = screen.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for(Field f : c.getDeclaredFields()) {
                if(KeyBindsList.class.isAssignableFrom(f.getType())) {
                    try {
                        f.setAccessible(true);
                        Object v = f.get(screen);
                        if(v instanceof KeyBindsList list) {
                            return list;
                        }
                    } catch(ReflectiveOperationException | RuntimeException e) {
                        return null;
                    }
                }
            }
        }
        return null;
    }

    /** True when Controlling's search type is "by key" and there is search text. */
    public static boolean isKeySearch(Object screen) {

        boolean typeKey = false;
        String text = "";
        for(Class<?> c = screen.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for(Field f : c.getDeclaredFields()) {
                try {
                    if(f.getType().isEnum() && f.getType().getSimpleName().equals("SearchType")) {
                        f.setAccessible(true);
                        Object v = f.get(screen);
                        typeKey = v instanceof Enum<?> e && e.name().equals("KEY");
                    } else if(f.getType() == String.class && f.getName().equals("lastSearch")) {
                        f.setAccessible(true);
                        Object v = f.get(screen);
                        text = v == null ? "" : v.toString();
                    }
                } catch(ReflectiveOperationException | RuntimeException ignored) {
                    // leave defaults
                }
            }
        }
        return typeKey && !text.isEmpty();
    }

}
