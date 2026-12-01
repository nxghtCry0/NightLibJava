// src/main/java/dev/nightlib/model/NightSection.java
package dev.nightlib.model;

import dev.nightlib.render.SmoothScroller;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

public interface NightSection {
    record MeasureContext(float areaW, NightTheme theme) {}

    record RenderContext(
        GuiGraphicsExtractor graphics,
        SmoothScroller scroller,
        float areaX,
        float areaW,
        float startY,
        float viewTop,
        float viewBottom,
        float mouseX,
        float mouseY,
        float animDt,
        float alpha,
        boolean interactive,
        NightScreenActions actions
    ) {
        public NightTheme theme() {
            return actions.theme();
        }

        public float elapsedSeconds() {
            return actions.elapsedSeconds();
        }
    }

    float measureHeight(MeasureContext context);

    void render(RenderContext context);

    default boolean onMouseClicked(NightScreenActions actions, float localX, float localY, int button) {
        return false;
    }

    default boolean onMouseDragged(NightScreenActions actions, float localX, float localY, int button) {
        return false;
    }

    default boolean onMouseReleased(NightScreenActions actions, float localX, float localY, int button) {
        return false;
    }

    default boolean onMouseScrolled(NightScreenActions actions, float localX, float localY, float scrollDelta) {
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

    default void clearFocus(NightScreenActions actions) {
    }

    default void clearHitboxes() {
    }
}
