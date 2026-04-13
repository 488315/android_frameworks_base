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

package org.lineageos.internal.util;

import android.annotation.NonNull;
import android.util.JsonReader;

import com.android.internal.os.BackgroundThread;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.concurrent.Executor;

import javax.net.ssl.HttpsURLConnection;

/**
 * Helper for asynchronously uploading plain-text content to the Lineage paste service.
 *
 * @hide
 */
public final class PastyUtils {
    private static final String RESPONSE_KEY = "key";
    private static final int CONNECT_TIMEOUT_MILLIS = 10_000;
    private static final int READ_TIMEOUT_MILLIS = 15_000;

    private PastyUtils() {}

    public static void upload(@NonNull String content, @NonNull String baseUrl,
            @NonNull Executor callbackExecutor, @NonNull UploadResultCallback callback) {
        Objects.requireNonNull(content);
        Objects.requireNonNull(baseUrl);
        Objects.requireNonNull(callbackExecutor);
        Objects.requireNonNull(callback);

        BackgroundThread.getExecutor().execute(() -> {
            try {
                final String url = uploadBlocking(content, baseUrl);
                callbackExecutor.execute(() -> callback.onSuccess(url));
            } catch (Exception e) {
                callbackExecutor.execute(() -> callback.onError(e));
            }
        });
    }

    private static @NonNull String uploadBlocking(@NonNull String content, @NonNull String baseUrl)
            throws IOException {
        final String apiUrl = buildApiUrl(baseUrl);
        final HttpsURLConnection connection =
                (HttpsURLConnection) new URL(apiUrl).openConnection();
        connection.setRequestMethod("POST");
        connection.setConnectTimeout(CONNECT_TIMEOUT_MILLIS);
        connection.setReadTimeout(READ_TIMEOUT_MILLIS);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("Content-Type", "text/plain; charset=UTF-8");
        connection.setDoOutput(true);

        try {
            try (OutputStream outputStream = connection.getOutputStream()) {
                outputStream.write(content.getBytes(StandardCharsets.UTF_8));
            }

            final int responseCode = connection.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK
                    && responseCode != HttpURLConnection.HTTP_CREATED) {
                throw new IOException("Unexpected response code: " + responseCode
                        + buildResponseMessage(connection));
            }

            try (InputStream inputStream = connection.getInputStream();
                    JsonReader reader = new JsonReader(new InputStreamReader(
                            inputStream, StandardCharsets.UTF_8))) {
                final String key = parseResponseKey(reader);
                if (key == null || key.isEmpty()) {
                    throw new IOException("Missing paste key in response");
                }
                return baseUrl + "/" + key;
            }
        } finally {
            connection.disconnect();
        }
    }

    private static @NonNull String buildApiUrl(@NonNull String baseUrl) {
        return baseUrl.endsWith("/") ? baseUrl + "documents" : baseUrl + "/documents";
    }

    private static @NonNull String buildResponseMessage(@NonNull HttpURLConnection connection)
            throws IOException {
        final InputStream errorStream = connection.getErrorStream();
        if (errorStream == null) {
            return "";
        }

        try (InputStream stream = errorStream) {
            final ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            final byte[] buffer = new byte[1024];
            int count;
            while ((count = stream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, count);
            }
            final byte[] body = outputStream.toByteArray();
            if (body.length == 0) {
                return "";
            }
            return ": " + new String(body, StandardCharsets.UTF_8);
        }
    }

    private static String parseResponseKey(@NonNull JsonReader reader) throws IOException {
        String key = null;
        reader.beginObject();
        while (reader.hasNext()) {
            final String name = reader.nextName();
            if (RESPONSE_KEY.equals(name)) {
                key = reader.nextString();
            } else {
                reader.skipValue();
            }
        }
        reader.endObject();
        return key;
    }

    public interface UploadResultCallback {
        void onSuccess(@NonNull String url);

        void onError(@NonNull Throwable throwable);
    }
}
