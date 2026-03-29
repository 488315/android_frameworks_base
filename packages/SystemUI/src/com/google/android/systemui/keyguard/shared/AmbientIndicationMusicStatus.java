package com.google.android.systemui.keyguard.shared;

public final class AmbientIndicationMusicStatus {
    public final boolean isActive;
    public final boolean isEnabled;

    public AmbientIndicationMusicStatus(boolean isEnabled, boolean isActive) {
        this.isEnabled = isEnabled;
        this.isActive = isActive;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof AmbientIndicationMusicStatus)) {
            return false;
        }
        AmbientIndicationMusicStatus other = (AmbientIndicationMusicStatus) obj;
        return isEnabled == other.isEnabled && isActive == other.isActive;
    }

    @Override
    public int hashCode() {
        return (Boolean.hashCode(isEnabled) * 31) + Boolean.hashCode(isActive);
    }

    @Override
    public String toString() {
        return "AmbientIndicationMusicStatus(isEnabled="
                + isEnabled
                + ", isActive="
                + isActive
                + ")";
    }
}
