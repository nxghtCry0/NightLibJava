// src/main/java/dev/nightlib/bind/NightKeybindProvider.java
package dev.nightlib.bind;

public interface NightKeybindProvider {
    NightInputBind getBind(String itemId);

    void setBind(String itemId, NightInputBind bind);

    default BindMode getBindMode(String itemId) {
        return BindMode.TOGGLE;
    }

    default void setBindMode(String itemId, BindMode mode) {
    }

    default int boundCount() {
        return 0;
    }
}
