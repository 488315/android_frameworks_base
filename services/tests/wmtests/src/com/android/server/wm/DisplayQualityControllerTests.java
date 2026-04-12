/*
 * Copyright (C) 2026 The Android Open Source Project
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

package com.android.server.wm;

import static com.google.common.truth.Truth.assertThat;

import android.content.Context;
import android.content.ContextWrapper;
import android.os.test.TestLooper;
import android.platform.test.annotations.Presubmit;
import android.provider.Settings;

import androidx.test.InstrumentationRegistry;
import androidx.test.filters.SmallTest;

import com.android.internal.util.test.FakeSettingsProvider;
import com.android.internal.util.test.FakeSettingsProviderRule;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Tests for {@link DisplayQualityController}.
 *
 * <p>Build/Install/Run: atest WmTests:DisplayQualityControllerTests
 */
@SmallTest
@Presubmit
public class DisplayQualityControllerTests {
    private static final String AFC_NODE = "/sys/class/mdnie/mdnie/afc";

    @Rule
    public final FakeSettingsProviderRule mSettingsProviderRule = FakeSettingsProvider.rule();

    private final TestLooper mTestLooper = new TestLooper();

    private Context mContext;
    private RecordingNodeWriter mNodeWriter;

    @Before
    public void setUp() {
        FakeSettingsProvider.clearSettingsProvider();
        mContext = new ContextWrapper(InstrumentationRegistry.getContext());
        mNodeWriter = new RecordingNodeWriter();
    }

    @Test
    public void initWithAfcDisabled_doesNotWriteAfcNode() {
        Settings.System.putInt(mContext.getContentResolver(),
                DisplayQualityController.KEY_ANTI_FLICKER, 0);

        new DisplayQualityController(mContext, mTestLooper.getLooper(), mNodeWriter, true);
        mTestLooper.dispatchAll();

        assertThat(mNodeWriter.getWritesForPath(AFC_NODE)).isEmpty();
    }

    @Test
    public void enablingAfcAfterInit_writesAfcNode() {
        Settings.System.putInt(mContext.getContentResolver(),
                DisplayQualityController.KEY_ANTI_FLICKER, 0);

        new DisplayQualityController(mContext, mTestLooper.getLooper(), mNodeWriter, true);
        mTestLooper.dispatchAll();
        mNodeWriter.clear();

        Settings.System.putInt(mContext.getContentResolver(),
                DisplayQualityController.KEY_ANTI_FLICKER, 1);
        mTestLooper.dispatchAll();

        assertThat(mNodeWriter.getWritesForPath(AFC_NODE))
                .containsExactly("1 128 128 128 128 128 128 128 128 128 128 128 128");
    }

    @Test
    public void afcUnsupported_neverWritesAfcNode() {
        Settings.System.putInt(mContext.getContentResolver(),
                DisplayQualityController.KEY_ANTI_FLICKER, 1);

        new DisplayQualityController(mContext, mTestLooper.getLooper(), mNodeWriter, false);
        mTestLooper.dispatchAll();

        assertThat(mNodeWriter.getWritesForPath(AFC_NODE)).isEmpty();
    }

    private static final class RecordingNodeWriter implements DisplayQualityController.NodeWriter {
        private final List<Write> mWrites = new ArrayList<>();

        @Override
        public void write(String path, String value) throws IOException {
            mWrites.add(new Write(path, value));
        }

        List<String> getWritesForPath(String path) {
            final List<String> writes = new ArrayList<>();
            for (Write write : mWrites) {
                if (path.equals(write.path)) {
                    writes.add(write.value);
                }
            }
            return writes;
        }

        void clear() {
            mWrites.clear();
        }
    }

    private static final class Write {
        final String path;
        final String value;

        Write(String path, String value) {
            this.path = path;
            this.value = value;
        }
    }
}
