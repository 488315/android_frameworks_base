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

package com.android.server.aod;

import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

/**
 * Fixed-capacity circular log buffer. Once full, new entries overwrite the oldest.
 */
public final class AODLogger {

    private static final Object sLock = new Object();
    private static final SimpleDateFormat DATE_FORMAT =
            new SimpleDateFormat("[MM-dd HH:mm:ss.SSS]", Locale.getDefault());

    private final String mName;
    private final int mCapacity;
    private final ArrayList<String> mLogs = new ArrayList<>();

    private int mIndex = 0;
    private boolean mIsFull = false;

    public AODLogger(String name, int capacity) {
        mName = name;
        mCapacity = capacity;
    }

    /**
     * Appends an entry to the log.
     *
     * @param msg       the message to record
     * @param timestamp if {@code true}, prepends a wall-clock timestamp
     */
    public void add(String msg, boolean timestamp) {
        synchronized (sLock) {
            if (timestamp) {
                msg = DATE_FORMAT.format(Calendar.getInstance().getTime()) + " " + msg;
            }
            if (mIsFull || mLogs.size() >= mCapacity) {
                mIsFull = true;
                mLogs.set(mIndex, msg);
                if (++mIndex >= mCapacity) {
                    mIndex = 0;
                }
            } else {
                mLogs.add(msg);
            }
        }
    }

    /**
     * Writes all buffered entries to {@code pw}, numbered from 1.
     */
    public void dump(PrintWriter pw) {
        synchronized (sLock) {
            pw.println("---- " + mName + " ----");
            int i = 1;
            for (String entry : mLogs) {
                pw.println("[" + i + "] " + entry);
                i++;
            }
            pw.println();
        }
    }
}
