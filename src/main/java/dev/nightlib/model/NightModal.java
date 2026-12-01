// src/main/java/dev/nightlib/model/NightModal.java
package dev.nightlib.model;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

public interface NightModal {
    void render(
        GuiGraphicsExtractor graphics,
        NightScreenActions actions,
        float panelW,
        float panelH,
        float mouseX,
        float mouseY,
        float animDt,
        float alpha
    );

    boolean onMouseClicked(NightScreenActions actions, float localX, float localY, int button);

    default boolean onMouseDragged(NightScreenActions actions, float localX, float localY, int button) {
        return false;
    }

    default boolean onMouseReleased(NightScreenActions actions, float localX, float localY, int button) {
        return false;
    }

    default boolean onMouseScrolled(NightScreenActions actions, float localX, float localY, float scrollY) {
        return false;
    }

    default boolean onKeyPressed(NightScreenActions actions, KeyEvent event) {
        return false;
    }

    default boolean onCharTyped(NightScreenActions actions, CharacterEvent event) {
        return false;
    }

    default boolean isTextInputFocused() {
        return false;
    }

    default void onClose(NightScreenActions actions) {
    }
}
