// src/main/java/dev/nightlib/audio/NightSoundSink.java
package dev.nightlib.audio;

public interface NightSoundSink {
    NightSoundSink SILENT = new NightSoundSink() {};

    default void playOpen() {}

    default void playClose() {}

    default void playClick() {
        playClick(1.0f);
    }

    default void playClick(float pitchScale) {}

    default void playTab() {
        playTab(1.0f);
    }

    default void playTab(float pitchScale) {}

    default void playSliderScrub(float normalized) {}

    default void playTypeKey() {}

    default void playToggle(boolean enabled) {}

    default void playNotify() {}

    default void playError() {
        playClick(0.75f);
    }
}
