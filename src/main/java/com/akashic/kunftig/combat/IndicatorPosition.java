package com.akashic.kunftig.combat;

/** The option "Attack Indicator" ({@code AttackIndicatorStatus}), in the order its button goes through. */
public enum IndicatorPosition {

    OFF("options.off"),
    CROSSHAIR("kunftig.options.attack.crosshair"),
    HOTBAR("kunftig.options.attack.hotbar");

    public final String key;

    IndicatorPosition(String key) {
        this.key = key;
    }

    public IndicatorPosition next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
