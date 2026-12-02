package com.thecodewarrior.hooked.common;

import com.thecodewarrior.hooked.HookedConfig;

public enum HookType {

    WOOD(1, 16.0D, 0.6D, 0.3D, 1.2D, 0x8B5A2B),
    IRON(2, 32.0D, 1.2D, 0.6D, 2.4D, 0xC9CED3),
    DIAMOND(4, 64.0D, 2.4D, 1.2D, 4.8D, 0x55FFFF),
    RED(3, 16.0D, 0.4D, 0.3D, 0.8D, 0xFF3030),
    ENDER(1, 96.0D, 96.0D, 2.4D, 192.0D, 0x9D4EDD);

    private final HookStats defaultStats;
    private final int color;

    HookType(int count, double range, double projectileSpeed, double pullSpeed, double retractSpeed, int color) {
        this.defaultStats = new HookStats(count, range, projectileSpeed, pullSpeed, retractSpeed);
        this.color = color;
    }

    public int getCount() {
        return getStats().getMaxAnchors();
    }

    public double getRange() {
        return getStats().getRange();
    }

    public double getRangeSquared() {
        double range = getRange();
        return range * range;
    }

    public double getProjectileSpeed() {
        return getStats().getProjectileSpeed();
    }

    public double getPullSpeed() {
        return getStats().getPullSpeed();
    }

    public boolean usesFlight() {
        return this == RED && HookedConfig.isRedHookFlightEnabled();
    }

    /** @deprecated Since 1.1.0; use {@link #getPullSpeed()}. */
    @Deprecated
    public double getPullStrength() {
        return getPullSpeed();
    }

    public double getRetractSpeed() {
        return getStats().getRetractSpeed();
    }

    public HookStats getDefaultStats() {
        return defaultStats;
    }

    public double getHookLength() {
        return 0.15D;
    }

    public int getColor() {
        return color;
    }

    private HookStats getStats() {
        return HookedConfig.getHookStats(this);
    }

    public String getSerializedName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public static HookType byMetadata(int metadata) {
        HookType[] values = values();
        return values[Math.floorMod(metadata, values.length)];
    }

    public static HookType byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : null;
    }
}
