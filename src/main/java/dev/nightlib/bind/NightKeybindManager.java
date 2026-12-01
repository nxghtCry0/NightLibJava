// src/main/java/dev/nightlib/bind/NightKeybindManager.java
package dev.nightlib.bind;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.model.NightCard;
import dev.nightlib.model.NightCatalog;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.IntPredicate;

public final class NightKeybindManager implements NightKeybindProvider {
    private static final long AUTO_HOLD_THRESHOLD_NS = 220_000_000L;

    private record AutoPressState(long pressNanos, boolean wasEnabledBeforePress) {}

    private final Map<String, NightInputBind> binds = new ConcurrentHashMap<>();
    private final Map<String, BindMode> modes = new ConcurrentHashMap<>();
    private final Set<String> activeHoldItems = ConcurrentHashMap.newKeySet();
    private final Map<String, AutoPressState> activeAutoItems = new ConcurrentHashMap<>();
    private final ConcurrentLinkedQueue<Runnable> queuedActions = new ConcurrentLinkedQueue<>();

    private NightCatalog catalog;
    private Runnable onChanged;
    private IntPredicate ignoredKeyPredicate = code -> code == InputConstants.KEY_GRAVE;

    public NightKeybindManager() {
    }

    public NightKeybindManager(NightCatalog catalog) {
        this.catalog = catalog;
    }

    public void attachCatalog(NightCatalog catalog) {
        this.catalog = catalog;
    }

    public void setOnChanged(Runnable onChanged) {
        this.onChanged = onChanged;
    }

    public void setIgnoredKeyPredicate(IntPredicate predicate) {
        this.ignoredKeyPredicate = predicate != null ? predicate : (c -> false);
    }

    private boolean canBindItem(String itemId) {
        if (itemId == null || itemId.isEmpty()) {
            return false;
        }
        if (catalog == null) {
            return true;
        }
        NightCard card = catalog.findCard(itemId);
        return card == null || card.isBindable();
    }

    private BindMode defaultModeFor(String itemId) {
        if (catalog != null && itemId != null) {
            NightCard card = catalog.findCard(itemId);
            if (card != null) {
                return card.defaultBindMode();
            }
        }
        return BindMode.TOGGLE;
    }

    @Override
    public NightInputBind getBind(String itemId) {
        if (!canBindItem(itemId)) {
            return NightInputBind.NONE;
        }
        return binds.getOrDefault(itemId, NightInputBind.NONE);
    }

    @Override
    public void setBind(String itemId, NightInputBind bind) {
        if (bind == null || !bind.isBound() || !canBindItem(itemId)) {
            binds.remove(itemId);
            activeHoldItems.remove(itemId);
            activeAutoItems.remove(itemId);
        } else {
            binds.put(itemId, bind);
        }
        if (onChanged != null) {
            onChanged.run();
        }
    }

    @Override
    public BindMode getBindMode(String itemId) {
        if (!canBindItem(itemId)) {
            return BindMode.TOGGLE;
        }
        BindMode explicit = modes.get(itemId);
        return explicit != null ? explicit : defaultModeFor(itemId);
    }

    @Override
    public void setBindMode(String itemId, BindMode mode) {
        activeHoldItems.remove(itemId);
        activeAutoItems.remove(itemId);
        if (mode == null || !canBindItem(itemId)) {
            modes.remove(itemId);
        } else if (mode == defaultModeFor(itemId)) {
            modes.remove(itemId);
        } else {
            modes.put(itemId, mode);
        }
        if (onChanged != null) {
            onChanged.run();
        }
    }

    @Override
    public int boundCount() {
        return binds.size();
    }

    public Map<String, NightInputBind> snapshotBinds() {
        return new LinkedHashMap<>(binds);
    }

    public Map<String, BindMode> snapshotModes() {
        return new LinkedHashMap<>(modes);
    }

    public void loadBinds(Map<String, NightInputBind> loadedBinds, Map<String, BindMode> loadedModes) {
        binds.clear();
        modes.clear();
        activeHoldItems.clear();
        activeAutoItems.clear();
        if (loadedBinds != null) {
            for (Map.Entry<String, NightInputBind> entry : loadedBinds.entrySet()) {
                if (entry.getValue() != null && entry.getValue().isBound() && canBindItem(entry.getKey())) {
                    binds.put(entry.getKey(), entry.getValue());
                }
            }
        }
        if (loadedModes != null) {
            for (Map.Entry<String, BindMode> entry : loadedModes.entrySet()) {
                String id = entry.getKey();
                BindMode mode = entry.getValue();
                if (mode != null && canBindItem(id) && mode != defaultModeFor(id)) {
                    modes.put(id, mode);
                }
            }
        }
    }

    public void flushQueuedActions() {
        Runnable action;
        while ((action = queuedActions.poll()) != null) {
            action.run();
        }
    }

    public void handleInGameInput(boolean isMouse, int code, int action, int modifiers) {
        if (catalog == null || code < 0) {
            return;
        }
        if (!isMouse && ignoredKeyPredicate.test(code)) {
            return;
        }
        if (isMouse && (code == InputConstants.MOUSE_BUTTON_LEFT || code == InputConstants.MOUSE_BUTTON_RIGHT)) {
            return;
        }

        if (action == InputConstants.PRESS) {
            long nowNs = System.nanoTime();
            for (Map.Entry<String, NightInputBind> entry : binds.entrySet()) {
                String id = entry.getKey();
                NightInputBind bind = entry.getValue();
                if (!bind.matches(isMouse, code, modifiers)) {
                    continue;
                }
                NightCard card = catalog.findCard(id);
                if (card != null && !card.isBindable()) {
                    continue;
                }
                if (card != null && card.onAction() != null && !card.isToggleable()) {
                    queuedActions.add(card.onAction());
                    continue;
                }
                BindMode mode = getBindMode(id);
                switch (mode) {
                    case HOLD -> {
                        if (activeHoldItems.add(id)) {
                            catalog.setEnabled(id, true);
                        }
                    }
                    case AUTO -> {
                        boolean alreadyOn = catalog.isEnabled(id);
                        activeAutoItems.put(id, new AutoPressState(nowNs, alreadyOn));
                        if (!alreadyOn) {
                            catalog.setEnabled(id, true);
                        }
                    }
                    case TOGGLE -> catalog.setEnabled(id, !catalog.isEnabled(id));
                }
            }
        } else if (action == InputConstants.RELEASE) {
            long nowNs = System.nanoTime();
            for (Map.Entry<String, NightInputBind> entry : binds.entrySet()) {
                String id = entry.getKey();
                NightInputBind bind = entry.getValue();
                if (bind.isMouse() != isMouse || bind.code() != code) {
                    continue;
                }
                BindMode mode = getBindMode(id);
                if (mode == BindMode.HOLD) {
                    if (activeHoldItems.remove(id)) {
                        catalog.setEnabled(id, false);
                    }
                } else if (mode == BindMode.AUTO) {
                    AutoPressState pressState = activeAutoItems.remove(id);
                    if (pressState != null) {
                        long heldNanos = Math.max(0L, nowNs - pressState.pressNanos());
                        if (heldNanos >= AUTO_HOLD_THRESHOLD_NS || pressState.wasEnabledBeforePress()) {
                            catalog.setEnabled(id, false);
                        }
                    }
                }
            }
        }
    }
}
