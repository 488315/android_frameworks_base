package com.google.android.systemui.keyguard.shared;

import android.app.PendingIntent;

import java.util.Objects;

public final class AmbientIndicationMusic {
    public ExtendedIndication extendedIndication;
    public PendingIntent favoritingIntent;
    public String iconDescription;
    public Integer iconOverride;
    public PendingIntent openIntent;
    public Boolean skipUnlock;
    public CharSequence text;

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof AmbientIndicationMusic)) {
            return false;
        }
        AmbientIndicationMusic other = (AmbientIndicationMusic) obj;
        return Objects.equals(text, other.text)
                && Objects.equals(openIntent, other.openIntent)
                && Objects.equals(favoritingIntent, other.favoritingIntent)
                && Objects.equals(iconOverride, other.iconOverride)
                && Objects.equals(skipUnlock, other.skipUnlock)
                && Objects.equals(iconDescription, other.iconDescription)
                && Objects.equals(extendedIndication, other.extendedIndication);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                text, openIntent, favoritingIntent, iconOverride, skipUnlock, iconDescription,
                extendedIndication);
    }

    @Override
    public String toString() {
        return "AmbientIndicationMusic(text="
                + text
                + ", openIntent="
                + openIntent
                + ", favoritingIntent="
                + favoritingIntent
                + ", iconOverride="
                + iconOverride
                + ", skipUnlock="
                + skipUnlock
                + ", iconDescription="
                + iconDescription
                + ", extendedIndication="
                + extendedIndication
                + ")";
    }
}
