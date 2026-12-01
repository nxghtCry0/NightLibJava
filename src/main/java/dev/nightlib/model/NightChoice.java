// src/main/java/dev/nightlib/model/NightChoice.java
package dev.nightlib.model;

import dev.nightlib.asset.NightIcon;

import java.util.Objects;

public final class NightChoice {
    private final String id;
    private final String label;
    private final NightIcon icon;
    private final String description;

    public float animSelected;
    public float animHover;
    public float animPress;

    public NightChoice(String id, String label, NightIcon icon, String description) {
        this.id = Objects.requireNonNull(id, "id");
        this.label = Objects.requireNonNull(label, "label");
        this.icon = Objects.requireNonNull(icon, "icon");
        this.description = description != null ? description : "";
    }

    public String id() { return id; }
    public String label() { return label; }
    public NightIcon icon() { return icon; }
    public String description() { return description; }
}
