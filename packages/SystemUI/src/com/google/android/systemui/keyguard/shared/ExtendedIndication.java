package com.google.android.systemui.keyguard.shared;

import android.app.PendingIntent;

import java.util.Objects;

public final class ExtendedIndication {
    public final CharSequence artistName;
    public final PendingIntent expandIntent;
    public final ExpandedIndicationData expandedIndicationData;
    public final Boolean isRecognitionResult;
    public final Boolean isSongSearching;
    public final CharSequence songTitle;

    public ExtendedIndication(
            CharSequence songTitle,
            CharSequence artistName,
            PendingIntent expandIntent,
            Boolean isRecognitionResult,
            Boolean isSongSearching,
            ExpandedIndicationData expandedIndicationData) {
        this.songTitle = songTitle;
        this.artistName = artistName;
        this.expandIntent = expandIntent;
        this.isRecognitionResult = isRecognitionResult;
        this.isSongSearching = isSongSearching;
        this.expandedIndicationData = expandedIndicationData;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ExtendedIndication)) {
            return false;
        }
        ExtendedIndication other = (ExtendedIndication) obj;
        return Objects.equals(songTitle, other.songTitle)
                && Objects.equals(artistName, other.artistName)
                && Objects.equals(expandIntent, other.expandIntent)
                && Objects.equals(isRecognitionResult, other.isRecognitionResult)
                && Objects.equals(isSongSearching, other.isSongSearching)
                && Objects.equals(expandedIndicationData, other.expandedIndicationData);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                songTitle,
                artistName,
                expandIntent,
                isRecognitionResult,
                isSongSearching,
                expandedIndicationData);
    }

    @Override
    public String toString() {
        return "ExtendedIndication(songTitle="
                + songTitle
                + ", artistName="
                + artistName
                + ", expandIntent="
                + expandIntent
                + ", isRecognitionResult="
                + isRecognitionResult
                + ", isSongSearching="
                + isSongSearching
                + ", expandedIndicationData="
                + expandedIndicationData
                + ")";
    }
}
