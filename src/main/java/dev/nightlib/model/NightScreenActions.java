// src/main/java/dev/nightlib/model/NightScreenActions.java
package dev.nightlib.model;

import dev.nightlib.audio.NightSoundSink;
import dev.nightlib.theme.NightTheme;

public interface NightScreenActions {
    NightTheme theme();

    NightSoundSink sounds();

    float elapsedSeconds();

    float panelWidth();

    float panelHeight();

    void showToast(String message);

    void pushTooltip(String title, String body, float anchorX, float anchorY);

    default void spawnRipple(float x, float y) {
        spawnRipple(x, y, 20.0f, theme().accentColor());
    }

    void spawnRipple(float x, float y, float maxRadius, int color);

    void openModal(NightModal modal);

    void closeModal();

    void requestClose();

    void closeOverlays();

    void openCardDetail(String cardId, float localX, float localY);

    void openCardDetailAndHighlight(String cardId, String controlId, float localX, float localY);

    void openHudEditor();

    void refreshDashboardAnimation();

    void syncTextInput();

    void triggerAutoSave();
}
