// src/main/java/dev/nightlib/audio/StudioSoundSink.java
package dev.nightlib.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.concurrent.ThreadLocalRandom;

public final class StudioSoundSink implements NightSoundSink {
    public enum Profile {
        GLASS,
        THOCK,
        MINIMAL,
        VANILLA,
        MUTED;

        public static Profile fromIndex(int index) {
            Profile[] values = values();
            return (index >= 0 && index < values.length) ? values[index] : GLASS;
        }
    }

    private volatile boolean enabled = true;
    private volatile float volume = 1.0f;
    private volatile boolean toggleChimes = true;
    private volatile Profile profile = Profile.GLASS;

    private long lastTypeSoundMs;
    private long lastSliderTickMs;

    public StudioSoundSink() {
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public float getVolume() {
        return volume;
    }

    public void setVolume(float volume) {
        this.volume = Math.clamp(volume, 0.0f, 1.5f);
    }

    public boolean isToggleChimes() {
        return toggleChimes;
    }

    public void setToggleChimes(boolean toggleChimes) {
        this.toggleChimes = toggleChimes;
    }

    public Profile getProfile() {
        return profile;
    }

    public void setProfile(Profile profile) {
        this.profile = profile != null ? profile : Profile.GLASS;
    }

    private float masterGain() {
        if (!enabled || profile == Profile.MUTED) {
            return 0.0f;
        }
        return volume;
    }

    private void playUi(SoundEvent event, float pitch, float baseVolume) {
        float gain = masterGain();
        if (gain <= 0.01f) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getSoundManager() == null) {
            return;
        }
        float vol = Math.clamp(baseVolume * gain, 0.02f, 2.0f);
        mc.getSoundManager().play(SimpleSoundInstance.forUI(event, Math.clamp(pitch, 0.5f, 2.0f), vol));
    }

    @Override
    public void playOpen() {
        switch (profile) {
            case MINIMAL -> playUi(NightSounds.UI_TICK, 1.15f, 0.52f);
            case VANILLA, MUTED -> {}
            default -> playUi(NightSounds.GUI_OPEN, 1.0f, 0.62f);
        }
    }

    @Override
    public void playClose() {
        switch (profile) {
            case MINIMAL -> playUi(NightSounds.UI_TICK, 0.88f, 0.48f);
            case VANILLA -> playUi(SoundEvents.UI_BUTTON_CLICK.value(), 0.92f, 0.20f);
            case MUTED -> {}
            default -> playUi(NightSounds.GUI_CLOSE, 1.0f, 0.58f);
        }
    }

    @Override
    public void playClick(float pitchScale) {
        switch (profile) {
            case THOCK -> playUi(NightSounds.UI_TYPE, 0.96f * pitchScale, 0.72f);
            case MINIMAL -> playUi(NightSounds.UI_TICK, 1.02f * pitchScale, 0.55f);
            case VANILLA -> playUi(SoundEvents.UI_BUTTON_CLICK.value(), pitchScale, 0.25f);
            case MUTED -> {}
            case GLASS -> playUi(NightSounds.UI_CLICK, pitchScale, 0.78f);
        }
    }

    @Override
    public void playTab(float pitchScale) {
        switch (profile) {
            case VANILLA -> playUi(SoundEvents.UI_BUTTON_CLICK.value(), 1.12f * pitchScale, 0.20f);
            case MUTED -> {}
            default -> playUi(NightSounds.UI_TICK, pitchScale, 0.68f);
        }
    }

    @Override
    public void playSliderScrub(float normalized) {
        long now = System.currentTimeMillis();
        if (now - lastSliderTickMs < 40L) {
            return;
        }
        lastSliderTickMs = now;
        float pitch = 0.86f + Math.clamp(normalized, 0.0f, 1.0f) * 0.36f;
        playUi(NightSounds.UI_TICK, pitch, 0.38f);
    }

    @Override
    public void playTypeKey() {
        long now = System.currentTimeMillis();
        if (now - lastTypeSoundMs < 24L) {
            return;
        }
        lastTypeSoundMs = now;
        float jitter = (ThreadLocalRandom.current().nextFloat() - 0.5f) * 0.12f;
        switch (profile) {
            case MINIMAL -> playUi(NightSounds.UI_TICK, 1.08f + jitter, 0.42f);
            case VANILLA -> playUi(SoundEvents.UI_BUTTON_CLICK.value(), 1.35f + jitter, 0.14f);
            case MUTED -> {}
            default -> playUi(NightSounds.UI_TYPE, 1.0f + jitter, 0.62f);
        }
    }

    @Override
    public void playToggle(boolean on) {
        if (!toggleChimes) {
            playClick(on ? 1.12f : 0.92f);
            return;
        }
        switch (profile) {
            case THOCK -> playUi(on ? NightSounds.MODULE_ON : NightSounds.MODULE_OFF, on ? 0.88f : 0.86f, 0.68f);
            case MINIMAL -> playUi(NightSounds.UI_TICK, on ? 1.24f : 0.84f, 0.64f);
            case VANILLA -> playUi(SoundEvents.UI_BUTTON_CLICK.value(), on ? 1.20f : 0.90f, 0.26f);
            case MUTED -> {}
            case GLASS -> playUi(on ? NightSounds.MODULE_ON : NightSounds.MODULE_OFF, 1.0f, 0.76f);
        }
    }

    @Override
    public void playNotify() {
        switch (profile) {
            case MINIMAL -> playUi(NightSounds.UI_TICK, 1.28f, 0.62f);
            case VANILLA -> playUi(SoundEvents.UI_BUTTON_CLICK.value(), 1.25f, 0.25f);
            case MUTED -> {}
            default -> playUi(NightSounds.NOTIFY_POP, 1.0f, 0.72f);
        }
    }

    @Override
    public void playError() {
        switch (profile) {
            case MUTED -> {}
            case VANILLA -> playUi(SoundEvents.UI_BUTTON_CLICK.value(), 0.65f, 0.30f);
            default -> playUi(NightSounds.MODULE_OFF, 0.78f, 0.68f);
        }
    }
}
