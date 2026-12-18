package com.personaljournal;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Opens a screen. The method that does this has been renamed between Minecraft releases
 * (setScreen / setScreenAndShow, and it has lived on Minecraft and on Minecraft.gui), so it is
 * located by name at runtime. Game classes are unobfuscated in 26.x, so the names are stable.
 */
public final class ScreenOpener {
    private ScreenOpener() { }

    public static void open(Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        if (invoke(mc, "setScreenAndShow", screen)) return;
        if (invoke(mc, "setScreen", screen)) return;
        try {
            Field f = Minecraft.class.getField("gui");
            Object gui = f.get(mc);
            if (gui != null && (invoke(gui, "setScreenAndShow", screen) || invoke(gui, "setScreen", screen))) return;
        } catch (ReflectiveOperationException ignored) { }
        throw new IllegalStateException("Personal Journal: could not find the method that opens a screen");
    }

    private static boolean invoke(Object target, String name, Screen screen) {
        for (Method m : target.getClass().getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == 1
                    && m.getParameterTypes()[0].isAssignableFrom(Screen.class)) {
                try {
                    m.invoke(target, screen);
                    return true;
                } catch (ReflectiveOperationException ignored) { }
            }
        }
        return false;
    }
}
