package com.google.android.systemui.ambientmusic;

import android.app.PendingIntent;
import android.graphics.drawable.Drawable;
import android.net.Uri;

import com.android.systemui.monet.ColorScheme;

import java.util.Objects;

public abstract class AmbientIndicationArtworkHelper {
    public static volatile ArtworkResult lastArtworkResult;

    public static final class ArtworkResult {
        public Uri albumArtUri;
        public Drawable artwork;
        public ColorScheme colorScheme;
        public Drawable smallIcon;

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof ArtworkResult)) {
                return false;
            }
            ArtworkResult other = (ArtworkResult) obj;
            return Objects.equals(albumArtUri, other.albumArtUri)
                    && Objects.equals(artwork, other.artwork)
                    && Objects.equals(colorScheme, other.colorScheme)
                    && Objects.equals(smallIcon, other.smallIcon);
        }

        @Override
        public int hashCode() {
            return Objects.hash(albumArtUri, artwork, colorScheme, smallIcon);
        }

        @Override
        public String toString() {
            return "ArtworkResult(albumArtUri="
                    + albumArtUri
                    + ", artwork="
                    + artwork
                    + ", colorScheme="
                    + colorScheme
                    + ", smallIcon="
                    + smallIcon
                    + ")";
        }
    }
}
