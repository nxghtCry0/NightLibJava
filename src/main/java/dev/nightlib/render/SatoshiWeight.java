// src/main/java/dev/nightlib/render/SatoshiWeight.java
package dev.nightlib.render;

public enum SatoshiWeight {
    MEDIUM("medium"),
    SEMIBOLD("semibold");

    private final String key;

    SatoshiWeight(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }
}
