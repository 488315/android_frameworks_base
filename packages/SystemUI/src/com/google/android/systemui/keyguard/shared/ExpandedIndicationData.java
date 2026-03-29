package com.google.android.systemui.keyguard.shared;

import android.app.PendingIntent;
import android.net.Uri;

import java.util.Objects;

public final class ExpandedIndicationData {
    public Uri albumArtUri;
    public PendingIntent dmpIntent;
    public String dmpPackageName;
    public Boolean isFavorite;

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ExpandedIndicationData)) {
            return false;
        }
        ExpandedIndicationData other = (ExpandedIndicationData) obj;
        return Objects.equals(dmpIntent, other.dmpIntent)
                && Objects.equals(dmpPackageName, other.dmpPackageName)
                && Objects.equals(albumArtUri, other.albumArtUri)
                && Objects.equals(isFavorite, other.isFavorite);
    }

    @Override
    public int hashCode() {
        return Objects.hash(dmpIntent, dmpPackageName, albumArtUri, isFavorite);
    }

    @Override
    public String toString() {
        return "ExpandedIndicationData(dmpIntent="
                + dmpIntent
                + ", dmpPackageName="
                + dmpPackageName
                + ", albumArtUri="
                + albumArtUri
                + ", isFavorite="
                + isFavorite
                + ")";
    }
}
