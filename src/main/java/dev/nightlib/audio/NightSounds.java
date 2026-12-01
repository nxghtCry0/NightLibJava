// src/main/java/dev/nightlib/audio/NightSounds.java
package dev.nightlib.audio;

import dev.nightlib.asset.NightAssets;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.util.concurrent.atomic.AtomicBoolean;

public final class NightSounds {
    private static final AtomicBoolean INITIALIZED = new AtomicBoolean(false);

    public static final SoundEvent UI_CLICK = register("ui_click");
    public static final SoundEvent UI_TICK = register("ui_tick");
    public static final SoundEvent UI_TYPE = register("ui_type");
    public static final SoundEvent MODULE_ON = register("module_on");
    public static final SoundEvent MODULE_OFF = register("module_off");
    public static final SoundEvent NOTIFY_POP = register("notify_pop");
    public static final SoundEvent GUI_OPEN = register("gui_open");
    public static final SoundEvent GUI_CLOSE = register("gui_close");

    private NightSounds() {
    }

    public static void init() {
        INITIALIZED.set(true);
    }

    private static SoundEvent register(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(NightAssets.DEFAULT_NAMESPACE, name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }
}
