/*
 * Copyright (C) 2024 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.samsung.android.aod;

import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.Parcelable;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

public class AODToast implements Parcelable {

    public static final int LENGTH_SHORT = 0;
    public static final int LENGTH_LONG  = 1;

    @Retention(RetentionPolicy.SOURCE)
    public @interface Duration {}

    private final IBinder mToken;
    private final String mText;
    private final int mDuration;
    private final long mDurationMillis;
    private final int mGravity;
    private final int mX;
    private final int mY;
    private final float mHorizontalMargin;
    private final float mVerticalMargin;

    private AODToast(Builder builder) {
        mToken = new Binder();
        mText = builder.mText;
        mDuration = builder.mDuration;
        mDurationMillis = builder.mDurationMillis;
        mGravity = builder.mGravity;
        mX = builder.mX;
        mY = builder.mY;
        mHorizontalMargin = builder.mHorizontalMargin;
        mVerticalMargin = builder.mVerticalMargin;
    }

    private AODToast(Parcel parcel) {
        mToken = parcel.readStrongBinder();
        mText = parcel.readString();
        mDuration = parcel.readInt();
        mDurationMillis = parcel.readLong();
        mGravity = parcel.readInt();
        mX = parcel.readInt();
        mY = parcel.readInt();
        mHorizontalMargin = parcel.readFloat();
        mVerticalMargin = parcel.readFloat();
    }

    public IBinder getToken() { return mToken; }
    public String getText() { return mText; }
    public int getDuration() { return mDuration; }
    public long getDuratioinMillis() { return mDurationMillis; }
    public int getGravity() { return mGravity; }
    public int getXOffset() { return mX; }
    public int getYOffset() { return mY; }
    public float getHorizontalMargin() { return mHorizontalMargin; }
    public float getVerticalMargin() { return mVerticalMargin; }

    @Override
    public String toString() {
        return "[AODToast: text:(" + mText
                + ") duration:(" + mDuration
                + ") durationMillis:(" + mDurationMillis
                + ") gravity:(" + mGravity
                + ") xOffset:(" + mX
                + ") yOffset:(" + mY
                + ") hMargin:(" + mHorizontalMargin
                + ") vMargin:(" + mVerticalMargin + ")]";
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flags) {
        parcel.writeStrongBinder(mToken);
        parcel.writeString(mText);
        parcel.writeInt(mDuration);
        parcel.writeLong(mDurationMillis);
        parcel.writeInt(mGravity);
        parcel.writeInt(mX);
        parcel.writeInt(mY);
        parcel.writeFloat(mHorizontalMargin);
        parcel.writeFloat(mVerticalMargin);
    }

    public static final Parcelable.Creator<AODToast> CREATOR = new Parcelable.Creator<AODToast>() {
        @Override
        public AODToast createFromParcel(Parcel parcel) {
            return new AODToast(parcel);
        }

        @Override
        public AODToast[] newArray(int size) {
            return new AODToast[size];
        }
    };

    // -------------------------------------------------------------------------
    // Builder
    // -------------------------------------------------------------------------

    public static class Builder {
        private final String mText;
        private int mDuration;
        private long mDurationMillis;
        private int mGravity;
        private int mX;
        private int mY;
        private float mHorizontalMargin;
        private float mVerticalMargin;

        public Builder(String text) {
            mText = text;
        }

        public Builder setDuration(int duration) {
            mDuration = duration;
            return this;
        }

        public Builder setDurationInMillis(long millis) {
            mDurationMillis = millis;
            return this;
        }

        public Builder setGravity(int gravity, int xOffset, int yOffset) {
            mGravity = gravity;
            mX = xOffset;
            mY = yOffset;
            return this;
        }

        public void setMargin(float horizontalMargin, float verticalMargin) {
            mHorizontalMargin = horizontalMargin;
            mVerticalMargin = verticalMargin;
        }

        public AODToast build() {
            return new AODToast(this);
        }
    }
}
