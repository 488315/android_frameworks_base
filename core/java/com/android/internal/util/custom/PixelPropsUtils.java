/*
 * Copyright (C) 2020 The Pixel Experience Project
 *               2022 StatiXOS
 *               2021-2022 crDroid Android Project
 *               2019-2024 The Evolution X Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.internal.util.custom;

import android.app.ActivityTaskManager;
import android.app.ActivityThread;
import android.app.Application;
import android.app.TaskStackListener;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Binder;
import android.os.Build;
import android.os.Process;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

import com.android.internal.R;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

/**
 * Utility class that spoofs {@link android.os.Build} properties and selectively bypasses
 * certain framework permission checks to enable Pixel-exclusive features on non-Pixel
 * devices.
 *
 * <h3>Build-prop spoofing</h3>
 * <p>{@link #setProps(Context)} is called once per process from
 * {@link android.app.Instrumentation#newApplication}. It inspects the current package name
 * and applies a per-package prop map (recent Pixel, gaming device, Meizu, etc.) by writing
 * to {@link android.os.Build} and {@link android.os.Build.VERSION} fields via reflection.
 *
 * <h3>GMS / Play Integrity spoofing</h3>
 * <p>{@link #spoofBuildGms()} reads per-key values from {@code persist.sys.pihooks_<KEY>}
 * system properties and applies them to the GMS unstable process, allowing Play Integrity
 * to report a certified device fingerprint.  Key attestation blocking for DroidGuard is
 * handled separately by {@link #onEngineGetCertificateChain()}.
 *
 * <h3>Permission bypass helpers</h3>
 * <p>Several {@code shouldBypass*()} methods are called from framework security check sites
 * to grant system launchers and Google-signed callers elevated access without requiring
 * them to hold privileged permissions that are unavailable outside the vendor partition.
 *
 * <p>Toggle system properties:
 * <ul>
 *   <li>{@code persist.sys.pp} — master pixel-props toggle (default {@code true})</li>
 *   <li>{@code persist.sys.pp.gms} — GMS unstable spoof toggle (default {@code true})</li>
 *   <li>{@code persist.sys.pp.games} — gaming-device spoof toggle (default {@code true})</li>
 *   <li>{@code persist.sys.disguise_props_for_music_app} — Meizu music spoof (default {@code false})</li>
 * </ul>
 *
 * @hide
 */
public final class PixelPropsUtils {

    private static final String DISGUISE_PROPS_FOR_MUSIC_APP =
            "persist.sys.disguise_props_for_music_app";
    private static final String PACKAGE_ARCORE = "com.google.ar.core";
    private static final String PACKAGE_GMS = "com.google.android.gms";
    private static final String PROCESS_GMS_UNSTABLE = PACKAGE_GMS + ".unstable";
    private static final String PACKAGE_GOOGLE = "com.google";
    private static final String PACKAGE_NEXUS_LAUNCHER = "com.google.android.apps.nexuslauncher";
    private static final String PACKAGE_SI = "com.google.android.settings.intelligence";

    private static final String PROP_HOOKS = "persist.sys.pihooks_";
    private static final String SPOOF_PP = "persist.sys.pp";
    private static final String SPOOF_GAMES = "persist.sys.pp.games";
    public static final String SPOOF_GMS = "persist.sys.pp.gms";

    private static final String TAG = PixelPropsUtils.class.getSimpleName();
    private static final boolean DEBUG = false;

    private static final String sDeviceModel =
            SystemProperties.get("ro.product.model", "");
    private static final String sDeviceFingerprint =
            SystemProperties.get("ro.product.fingerprint", "");

    private static final Map<String, Object> propsToChangeGeneric;
    private static final Map<String, Object> propsToChangeRecentPixel;
    private static final Map<String, Object> propsToChangePixelTablet;
    private static final Map<String, Object> propsToChangeROG6;
    private static final Map<String, Object> propsToChangeROG6D;
    private static final Map<String, Object> propsToChangeLenovoY700;
    private static final Map<String, Object> propsToChangeOP8P;
    private static final Map<String, Object> propsToChangeOP9P;
    private static final Map<String, Object> propsToChangeMI11TP;
    private static final Map<String, Object> propsToChangeMI13P;
    private static final Map<String, Object> propsToChangeF5;
    private static final Map<String, Object> propsToChangeBS4;
    private static final Map<String, Object> propsToChangeS24U;
    private static final Map<String, Object> propsToChangeMeizu;
    private static final Map<String, ArrayList<String>> propsToKeep;

    private static Set<String> mLauncherPkgs;
    private static Set<String> mExemptedUidPkgs;

    // Packages to Spoof as the most recent Pixel device
    private static final String[] packagesToChangeRecentPixel = {
            "com.amazon.avod.thirdpartyclient",
            "com.android.chrome",
            "com.breel.wallpapers20",
            "com.disney.disneyplus",
            "com.google.android.aicore",
            "com.google.android.apps.accessibility.magnifier",
            "com.google.android.apps.aiwallpapers",
            "com.google.android.apps.bard",
            "com.google.android.apps.customization.pixel",
            "com.google.android.apps.emojiwallpaper",
            "com.google.android.apps.pixel.agent",
            "com.google.android.apps.pixel.creativeassistant",
            "com.google.android.apps.pixel.nowplaying",
            "com.google.android.apps.pixel.psi",
            "com.google.android.apps.pixel.subzero",
            "com.google.android.apps.pixel.support",
            "com.google.android.apps.privacy.wildlife",
            "com.google.android.apps.subscriptions.red",
            "com.google.android.apps.wallpaper",
            "com.google.android.apps.wallpaper.pixel",
            "com.google.android.apps.weather",
            "com.google.android.googlequicksearchbox",
            "com.google.android.pcs",
            "com.google.android.wallpaper.effects",
            "com.google.pixel.livewallpaper",
            "com.microsoft.android.smsorganizer",
            "com.nhs.online.nhsonline",
            "com.nothing.smartcenter",
            "com.realme.link",
            "in.startv.hotstar",
            "jp.id_credit_sp2.android"
    };

    private static final String[] customGoogleCameraPackages = {
            "com.google.android.MTCL83",
            "com.google.android.UltraCVM",
            "com.google.android.apps.cameralite"
    };

    private static final String[] packagesToChangeMeizu = {
        "cmccwm.mobilemusic",
        "cn.kuwo.player",
        "com.hihonor.cloudmusic",
        "com.kugou.android.lite",
        "com.kugou.android",
        "com.meizu.media.music",
        "com.netease.cloudmusic",
        "com.tencent.qqmusic",
    };

    // Packages to Spoof as ROG Phone 6
    private static final String[] packagesToChangeROG6 = {
            "com.ea.gp.fifamobile",
            "com.gameloft.android.ANMP.GloftA9HM",
            "com.madfingergames.legends",
            "com.pearlabyss.blackdesertm",
            "com.pearlabyss.blackdesertm.gl"
    };

    // Packages to Spoof as ROG Phone 6D
    private static final String[] packagesToChangeROG6D = {
            "com.proxima.dfm"
    };

    // Packages to Spoof as Lenovo Y700
    private static final String[] packagesToChangeLenovoY700 = {
            "com.activision.callofduty.shooter",
            "com.garena.game.codm",
            "com.tencent.tmgp.kr.codm",
            "com.vng.codmvn"
    };

    // Packages to Spoof as OnePlus 8 Pro
    private static final String[] packagesToChangeOP8P = {
            "com.netease.lztgglobal",
            "com.riotgames.league.wildrift",
            "com.riotgames.league.wildrifttw",
            "com.riotgames.league.wildriftvn",
            "com.riotgames.league.teamfighttactics",
            "com.riotgames.league.teamfighttacticstw",
            "com.riotgames.league.teamfighttacticsvn"
    };

    // Packages to Spoof as OnePlus 9 Pro
    private static final String[] packagesToChangeOP9P = {
            "com.epicgames.fortnite",
            "com.epicgames.portal",
            "com.tencent.lolm"
    };

    // Packages to Spoof as Mi 11T Pro
    private static final String[] packagesToChangeMI11TP = {
            "com.ea.gp.apexlegendsmobilefps",
            "com.levelinfinite.hotta.gp",
            "com.supercell.clashofclans",
            "com.vng.mlbbvn"
    };

    // Packages to Spoof as Xiaomi 13 Pro
    private static final String[] packagesToChangeMI13P = {
            "com.levelinfinite.sgameGlobal",
            "com.tencent.tmgp.sgame"
    };

    // Packages to Spoof as POCO F5
    private static final String[] packagesToChangeF5 = {
            "com.dts.freefiremax",
            "com.dts.freefireth",
            "com.mobile.legends"
    };

    // Packages to Spoof as Black Shark 4
    private static final String[] packagesToChangeBS4 = {
            "com.proximabeta.mf.uamo"
    };

    // Packages to Spoof as Samsung S24 Ultra
    private static final String[] packagesToChangeS24U = {
            "com.blizzard.diablo.immortal",
            "com.pubg.imobile",
            "com.pubg.krmobile",
            "com.rekoo.pubgm",
            "com.tencent.ig",
            "com.tencent.tmgp.pubgmhd",
            "com.vng.pubgmobile"
    };

    private static final String[] GMS_SPOOF_KEYS = {
        "BRAND", "DEVICE", "DEVICE_INITIAL_SDK_INT", "FINGERPRINT", "ID",
        "MANUFACTURER", "MODEL", "PRODUCT", "RELEASE", "SECURITY_PATCH",
        "TAGS", "TYPE", "SDK_INT"
    };

    private static final ComponentName GMS_ADD_ACCOUNT_ACTIVITY = ComponentName.unflattenFromString(
            "com.google.android.gms/.auth.uiflows.minutemaid.MinuteMaidActivity");

    private static volatile boolean sIsGms, sIsExcluded;
    private static volatile String sProcessName;

    static {
        propsToKeep = new HashMap<>();
        propsToKeep.put(PACKAGE_SI, new ArrayList<>(Collections.singletonList("FINGERPRINT")));
        propsToChangeGeneric = new HashMap<>();
        propsToChangeGeneric.put("TYPE", "user");
        propsToChangeGeneric.put("TAGS", "release-keys");
        propsToChangeRecentPixel = new HashMap<>();
        propsToChangeRecentPixel.put("BRAND", "google");
        propsToChangeRecentPixel.put("BOARD", "mustang");
        propsToChangeRecentPixel.put("MANUFACTURER", "Google");
        propsToChangeRecentPixel.put("DEVICE", "mustang");
        propsToChangeRecentPixel.put("PRODUCT", "mustang");
        propsToChangeRecentPixel.put("HARDWARE", "mustang");
        propsToChangeRecentPixel.put("MODEL", "Pixel 10 Pro XL");
        propsToChangeRecentPixel.put("ID", "CP1A.260305.018");
        propsToChangeRecentPixel.put("FINGERPRINT", "google/mustang/mustang:16/CP1A.260305.018/14887507:user/release-keys");
        propsToChangePixelTablet = new HashMap<>();
        propsToChangePixelTablet.put("BRAND", "google");
        propsToChangePixelTablet.put("BOARD", "tangorpro");
        propsToChangePixelTablet.put("MANUFACTURER", "Google");
        propsToChangePixelTablet.put("DEVICE", "tangorpro");
        propsToChangePixelTablet.put("PRODUCT", "tangorpro");
        propsToChangePixelTablet.put("HARDWARE", "tangorpro");
        propsToChangePixelTablet.put("MODEL", "Pixel Tablet");
        propsToChangePixelTablet.put("ID", "CP1A.260305.018");
        propsToChangePixelTablet.put("FINGERPRINT", "google/tangorpro/tangorpro:16/CP1A.260305.018/14887507:user/release-keys");
        propsToChangeMeizu = new HashMap<>();
        propsToChangeMeizu.put("BRAND", "meizu");
        propsToChangeMeizu.put("MANUFACTURER", "Meizu");
        propsToChangeMeizu.put("DEVICE", "m1892");
        propsToChangeMeizu.put("DISPLAY", "Flyme");
        propsToChangeMeizu.put("PRODUCT", "meizu_16thPlus_CN");
        propsToChangeMeizu.put("MODEL", "meizu 16th Plus");
        propsToChangeROG6 = new HashMap<>();
        propsToChangeROG6.put("BRAND", "asus");
        propsToChangeROG6.put("MANUFACTURER", "asus");
        propsToChangeROG6.put("DEVICE", "AI2201");
        propsToChangeROG6.put("MODEL", "ASUS_AI2201");
        propsToChangeROG6D = new HashMap<>();
        propsToChangeROG6D.put("BRAND", "asus");
        propsToChangeROG6D.put("MANUFACTURER", "asus");
        propsToChangeROG6D.put("DEVICE", "AI2203_C");
        propsToChangeROG6D.put("MODEL", "ASUS_AI2203_C");
        propsToChangeLenovoY700 = new HashMap<>();
        propsToChangeLenovoY700.put("MODEL", "Lenovo TB-9707F");
        propsToChangeLenovoY700.put("MANUFACTURER", "lenovo");
        propsToChangeOP8P = new HashMap<>();
        propsToChangeOP8P.put("MODEL", "IN2020");
        propsToChangeOP8P.put("MANUFACTURER", "OnePlus");
        propsToChangeOP9P = new HashMap<>();
        propsToChangeOP9P.put("MODEL", "LE2123");
        propsToChangeOP9P.put("MANUFACTURER", "OnePlus");
        propsToChangeMI11TP = new HashMap<>();
        propsToChangeMI11TP.put("MODEL", "2107113SI");
        propsToChangeMI11TP.put("MANUFACTURER", "Xiaomi");
        propsToChangeMI13P = new HashMap<>();
        propsToChangeMI13P.put("BRAND", "Xiaomi");
        propsToChangeMI13P.put("MANUFACTURER", "Xiaomi");
        propsToChangeMI13P.put("MODEL", "2210132C");
        propsToChangeF5 = new HashMap<>();
        propsToChangeF5.put("MODEL", "23049PCD8G");
        propsToChangeF5.put("MANUFACTURER", "Xiaomi");
        propsToChangeBS4 = new HashMap<>();
        propsToChangeBS4.put("MODEL", "2SM-X706B");
        propsToChangeBS4.put("MANUFACTURER", "blackshark");
        propsToChangeS24U = new HashMap<>();
        propsToChangeS24U.put("BRAND", "SAMSUNG");
        propsToChangeS24U.put("MANUFACTURER", "samsung");
        propsToChangeS24U.put("MODEL", "SM-S928B");
    }

    public static String getBuildID(String fingerprint) {
        Pattern pattern = Pattern.compile("([A-Za-z0-9]+\\.\\d+\\.\\d+\\.\\w+)");
        Matcher matcher = pattern.matcher(fingerprint);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "";
    }

    public static String getDeviceName(String fingerprint) {
        String[] parts = fingerprint.split("/");
        if (parts.length >= 2) {
            return parts[1];
        }
        return "";
    }

    private static boolean isGoogleCameraPackage(String packageName) {
        return packageName.contains("GoogleCamera")
                || Arrays.asList(customGoogleCameraPackages).contains(packageName);
    }

    private static boolean shouldTryToCertifyDevice() {
        if (!sIsGms) return false;
        final String processName = Application.getProcessName();
        if (!processName.toLowerCase().contains("unstable")) {
            return false;
        }
        final boolean was = isGmsAddAccountActivityOnTop();
        final String reason = "GmsAddAccountActivityOnTop";
        if (!was) {
            return true;
        }
        dlog("Skip spoofing build for GMS, because " + reason + "!");
        TaskStackListener taskStackListener = new TaskStackListener() {
            @Override
            public void onTaskStackChanged() {
                final boolean isNow = isGmsAddAccountActivityOnTop();
                if (isNow ^ was) {
                    dlog(String.format("%s changed: isNow=%b, was=%b, killing myself!", reason, isNow, was));
                    Process.killProcess(Process.myPid());
                }
            }
        };
        try {
            ActivityTaskManager.getService().registerTaskStackListener(taskStackListener);
            return false;
        } catch (RemoteException e) {
            Log.e(TAG, "Failed to register task stack listener!", e);
            return true;
        }
    }

    /**
     * Applies GMS unstable process build-prop overrides from per-key system properties
     * ({@code persist.sys.pihooks_<KEY>}).  No-ops when {@link #SPOOF_GMS} is {@code false}.
     * Intended to be called only from {@link #setProps(Context)} after confirming the
     * current process is {@code com.google.android.gms.unstable}.
     */
    public static void spoofBuildGms() {
        if (!SystemProperties.getBoolean(SPOOF_GMS, true))
            return;
        for (String key : GMS_SPOOF_KEYS) {
            setPropValue(key, SystemProperties.get(PROP_HOOKS + key));
        }
    }

    /**
     * Main entry point, called once per process during application initialisation.
     * Determines the active package and process name, then applies the appropriate
     * {@link android.os.Build} property overrides.
     *
     * <p>The spoofing priority is:
     * <ol>
     *   <li>GMS unstable → Play Integrity fingerprint via {@link #spoofBuildGms()}</li>
     *   <li>Packages in {@code packagesToChangeRecentPixel} → recent Pixel or Pixel Tablet props</li>
     *   <li>Packages in {@code packagesToChangeMeizu} → Meizu 16th Plus props (opt-in)</li>
     *   <li>Gaming packages → device-specific props (ROG 6, OnePlus, Xiaomi, etc.)</li>
     * </ol>
     *
     * <p>Generic props ({@code TYPE=user}, {@code TAGS=release-keys}) are always applied first.
     *
     * @param context the application context for the process being initialised
     */
    public static void setProps(Context context) {
        final String packageName = context.getPackageName();
        final String processName = Application.getProcessName();
        Map<String, Object> propsToChange = new HashMap<>();
        sProcessName = processName;
        sIsGms = packageName.equals(PACKAGE_GMS) && processName.equals(PROCESS_GMS_UNSTABLE);
        sIsExcluded = isGoogleCameraPackage(packageName);
        String model = SystemProperties.get("ro.product.model", "");
        boolean isPixelDevice = SystemProperties.get("ro.soc.manufacturer", "").equalsIgnoreCase("Google");
        boolean isMainlineDevice = isPixelDevice && model.matches("Pixel (8|9|10)[a-zA-Z ]*");
        boolean isPixelGmsEnabled = SystemProperties.getBoolean(SPOOF_GMS, true);
        propsToChangeGeneric.forEach((k, v) -> setPropValue(k, v));
        if (packageName == null || processName == null || packageName.isEmpty()) {
            return;
        }
        if (sIsExcluded) {
            return;
        }
        if (sIsGms) {
            if (shouldTryToCertifyDevice()) {
                if (!isPixelGmsEnabled) {
                    return;
                } else {
                    spoofBuildGms();
                }
            }
        } else if (Arrays.asList(packagesToChangeRecentPixel).contains(packageName)) {
            if (isMainlineDevice || !SystemProperties.getBoolean(SPOOF_PP, true)) {
                return;
            } else if (SystemProperties.getBoolean(SPOOF_PP, true)) {
                if (isDeviceTablet(context.getApplicationContext())) {
                    propsToChange.putAll(propsToChangePixelTablet);
                } else {
                    propsToChange.putAll(propsToChangeRecentPixel);
                }
            }
        } else if (Arrays.asList(packagesToChangeMeizu).contains(packageName)) {
            if (SystemProperties.getBoolean(DISGUISE_PROPS_FOR_MUSIC_APP, false)) {
                propsToChange.putAll(propsToChangeMeizu);
            }
        }
        dlog("Defining props for: " + packageName);
        for (Map.Entry<String, Object> prop : propsToChange.entrySet()) {
            String key = prop.getKey();
            Object value = prop.getValue();
            if (propsToKeep.containsKey(packageName) && propsToKeep.get(packageName).contains(key)) {
                dlog("Not defining " + key + " prop for: " + packageName);
                continue;
            }
            dlog("Defining " + key + " prop for: " + packageName);
            setPropValue(key, value);
        }
        // Set proper indexing fingerprint
        if (packageName.equals(PACKAGE_SI)) {
            setPropValue("FINGERPRINT", String.valueOf(Build.TIME));
            return;
        }
        if (packageName.equals(PACKAGE_ARCORE)) {
            setPropValue("FINGERPRINT", sDeviceFingerprint);
            return;
        } else {
            if (!SystemProperties.getBoolean(SPOOF_GAMES, true))
                return;
            if (Arrays.asList(packagesToChangeROG6).contains(packageName)) {
                if (DEBUG) Log.d(TAG, "Defining props for: " + packageName);
                for (Map.Entry<String, Object> prop : propsToChangeROG6.entrySet()) {
                    setPropValue(prop.getKey(), prop.getValue());
                }
            } else if (Arrays.asList(packagesToChangeROG6D).contains(packageName)) {
                if (DEBUG) Log.d(TAG, "Defining props for: " + packageName);
                for (Map.Entry<String, Object> prop : propsToChangeROG6D.entrySet()) {
                    setPropValue(prop.getKey(), prop.getValue());
                }
            } else if (Arrays.asList(packagesToChangeLenovoY700).contains(packageName)) {
                if (DEBUG) Log.d(TAG, "Defining props for: " + packageName);
                for (Map.Entry<String, Object> prop : propsToChangeLenovoY700.entrySet()) {
                    setPropValue(prop.getKey(), prop.getValue());
                }
            } else if (Arrays.asList(packagesToChangeOP8P).contains(packageName)) {
                if (DEBUG) Log.d(TAG, "Defining props for: " + packageName);
                for (Map.Entry<String, Object> prop : propsToChangeOP8P.entrySet()) {
                    setPropValue(prop.getKey(), prop.getValue());
                }
            } else if (Arrays.asList(packagesToChangeOP9P).contains(packageName)) {
                if (DEBUG) Log.d(TAG, "Defining props for: " + packageName);
                for (Map.Entry<String, Object> prop : propsToChangeOP9P.entrySet()) {
                    setPropValue(prop.getKey(), prop.getValue());
                }
            } else if (Arrays.asList(packagesToChangeMI11TP).contains(packageName)) {
                if (DEBUG) Log.d(TAG, "Defining props for: " + packageName);
                for (Map.Entry<String, Object> prop : propsToChangeMI11TP.entrySet()) {
                    setPropValue(prop.getKey(), prop.getValue());
                }
            } else if (Arrays.asList(packagesToChangeMI13P).contains(packageName)) {
                if (DEBUG) Log.d(TAG, "Defining props for: " + packageName);
                for (Map.Entry<String, Object> prop : propsToChangeMI13P.entrySet()) {
                    setPropValue(prop.getKey(), prop.getValue());
                }
            } else if (Arrays.asList(packagesToChangeF5).contains(packageName)) {
                if (DEBUG) Log.d(TAG, "Defining props for: " + packageName);
                for (Map.Entry<String, Object> prop : propsToChangeF5.entrySet()) {
                    setPropValue(prop.getKey(), prop.getValue());
                }
            } else if (Arrays.asList(packagesToChangeBS4).contains(packageName)) {
                if (DEBUG) Log.d(TAG, "Defining props for: " + packageName);
                for (Map.Entry<String, Object> prop : propsToChangeBS4.entrySet()) {
                    setPropValue(prop.getKey(), prop.getValue());
                }
            } else if (Arrays.asList(packagesToChangeS24U).contains(packageName)) {
                if (DEBUG) Log.d(TAG, "Defining props for: " + packageName);
                for (Map.Entry<String, Object> prop : propsToChangeS24U.entrySet()) {
                    setPropValue(prop.getKey(), prop.getValue());
                }
            }
        }
    }

    private static boolean isDeviceTablet(Context context) {
        if (context == null) {
            return false;
        }
        Configuration config = context.getResources().getConfiguration();
        return (config.smallestScreenWidthDp >= 600);
    }

    private static void setPropValue(String key, Object value) {
        try {
            Field field = getBuildClassField(key);
            if (field != null) {
                field.setAccessible(true);
                if (field.getType() == int.class) {
                    if (value instanceof String) {
                        field.set(null, Integer.parseInt((String) value));
                    } else if (value instanceof Integer) {
                        field.set(null, (Integer) value);
                    }
                } else if (field.getType() == long.class) {
                    if (value instanceof String) {
                        field.set(null, Long.parseLong((String) value));
                    } else if (value instanceof Long) {
                        field.set(null, (Long) value);
                    }
                } else {
                    field.set(null, value.toString());
                }
                field.setAccessible(false);
                dlog("Set prop " + key + " to " + value);
            } else {
                Log.e(TAG, "Field " + key + " not found in Build or Build.VERSION classes");
            }
        } catch (NoSuchFieldException | IllegalAccessException | IllegalArgumentException e) {
            Log.e(TAG, "Failed to set prop " + key, e);
        }
    }

    private static void setVersionField(String key, Object value) {
        try {
            dlog("Defining version field " + key + " to " + value.toString());
            Field field = Build.VERSION.class.getDeclaredField(key);
            field.setAccessible(true);
            field.set(null, value);
            field.setAccessible(false);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            Log.e(TAG, "Failed to set version field " + key, e);
        }
    }

    private static void setVersionFieldString(String key, String value) {
        try {
            Field field = Build.VERSION.class.getDeclaredField(key);
            field.setAccessible(true);
            field.set(null, value);
            field.setAccessible(false);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            Log.e(TAG, "Failed to spoof Build." + key, e);
        }
    }

    private static void setVersionFieldInt(String key, int value) {
        try {
            dlog("Defining version field " + key + " to " + value);
            Field field = Build.VERSION.class.getDeclaredField(key);
            field.setAccessible(true);
            field.set(null, value);
            field.setAccessible(false);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            Log.e(TAG, "Failed to spoof Build." + key, e);
        }
    }

    private static Field getBuildClassField(String key) throws NoSuchFieldException {
        try {
            Field field = Build.class.getDeclaredField(key);
            dlog("Field " + key + " found in Build.class");
            return field;
        } catch (NoSuchFieldException e) {
            Field field = Build.VERSION.class.getDeclaredField(key);
            dlog("Field " + key + " found in Build.VERSION.class");
            return field;
        }
    }

    private static boolean isGmsAddAccountActivityOnTop() {
        try {
            final ActivityTaskManager.RootTaskInfo focusedTask =
                    ActivityTaskManager.getService().getFocusedRootTaskInfo();
            return focusedTask != null && focusedTask.topActivity != null
                    && focusedTask.topActivity.equals(GMS_ADD_ACCOUNT_ACTIVITY);
        } catch (RemoteException e) {
            Log.e(TAG, "Unable to get top activity!", e);
        }
        return false;
    }

    private static String[] getStringArrayResSafely(int resId) {
        String[] strArr = Resources.getSystem().getStringArray(resId);
        if (strArr == null) strArr = new String[0];
        return strArr;
    }

    /**
     * Returns {@code true} if {@code pkg} is non-null and its lowercase form contains
     * {@code "google"}, used as a heuristic to identify Google-signed callers for
     * permission bypass decisions.
     *
     * @param pkg the package name to test, may be {@code null}
     */
    public static boolean isPackageGoogle(String pkg) {
        return pkg != null && pkg.toLowerCase().contains("google");
    }

    private static Set<String> getLauncherPkgs() {
        if (mLauncherPkgs == null || mLauncherPkgs.isEmpty()) {
            mLauncherPkgs =
                    new HashSet<>(
                            Arrays.asList(
                                    getStringArrayResSafely(R.array.config_launcherPackages)));
        }
        return mLauncherPkgs;
    }

    private static Set<String> getExemptedUidPkgs() {
        if (mExemptedUidPkgs == null || mExemptedUidPkgs.isEmpty()) {
            mExemptedUidPkgs = new HashSet<>();
            mExemptedUidPkgs.add(PACKAGE_GMS);
            mExemptedUidPkgs.addAll(getLauncherPkgs());
        }
        return mExemptedUidPkgs;
    }

    /**
     * Returns {@code true} if the calling UID belongs to the Nexus/Pixel Launcher package
     * ({@code com.google.android.apps.nexuslauncher}).
     *
     * @param context used to resolve the calling UID to a package name
     */
    public static boolean isNexusLauncher(Context context) {
        try {
            return PACKAGE_NEXUS_LAUNCHER.equals(
                    context.getPackageManager().getNameForUid(Binder.getCallingUid()));
        } catch (RuntimeException e) {
            Log.w(TAG, "isNexusLauncher: failed to get package name for uid", e);
            return false;
        }
    }

    /**
     * Returns {@code true} if the calling UID belongs to a package listed in
     * {@code config_launcherPackages}.
     *
     * @param context used to resolve the calling UID to a package name
     */
    public static boolean isSystemLauncher(Context context) {
        try {
            return isSystemLauncherInternal(
                    context.getPackageManager().getNameForUid(Binder.getCallingUid()));
        } catch (RuntimeException e) {
            Log.w(TAG, "isSystemLauncher: failed to get package name for uid", e);
            return false;
        }
    }

    /**
     * Returns {@code true} if {@code callingUid} belongs to a package listed in
     * {@code config_launcherPackages}.  Intended for use from contexts where a
     * {@link android.content.Context} is not readily available.
     *
     * @param callingUid the UID of the caller as returned by {@link android.os.Binder#getCallingUid()}
     */
    public static boolean isSystemLauncher(int callingUid) {
        try {
            return isSystemLauncherInternal(
                    ActivityThread.getPackageManager().getNameForUid(callingUid));
        } catch (RemoteException e) {
            Log.w(TAG, "isSystemLauncher: failed to get package name for uid " + callingUid, e);
            return false;
        }
    }

    public static boolean isSystemLauncherInternal(String callerPackage) {
        return getLauncherPkgs().contains(callerPackage);
    }

    /**
     * Returns {@code true} when {@code callingUid} should be exempt from
     * {@code MANAGE_ACTIVITY_TASKS} enforcement.  Exempted UIDs are GMS and any
     * package listed in {@code config_launcherPackages}.
     *
     * @param callingUid the UID of the caller
     */
    public static boolean shouldBypassTaskPermission(int callingUid) {
        for (String pkg : getExemptedUidPkgs()) {
            try {
                ApplicationInfo appInfo =
                        ActivityThread.getPackageManager()
                                .getApplicationInfo(pkg, 0, UserHandle.getUserId(callingUid));
                if (appInfo != null && appInfo.uid == callingUid) {
                    return true;
                }
            } catch (RemoteException e) {
                Log.w(TAG, "shouldBypassTaskPermission: failed to get app info for " + pkg, e);
            }
        }
        return false;
    }

    /**
     * Returns {@code true} when the caller should be exempt from
     * {@code MANAGE_ACTIVITY_TASKS} enforcement — either because it is a system
     * launcher or because its package name identifies it as a Google app.
     *
     * @param context used to resolve the calling UID to a package name
     */
    public static boolean shouldBypassManageActivityTaskPermission(Context context) {
        final int callingUid = Binder.getCallingUid();
        return isSystemLauncher(callingUid)
                || isPackageGoogle(context.getPackageManager().getNameForUid(callingUid));
    }

    /**
     * Returns {@code true} when the caller should be exempt from
     * {@code MONITOR_INPUT} enforcement — either because it is a known-exempt UID
     * (system launcher / GMS) or because it is a Google app.
     *
     * @param context used to resolve the calling UID to a package name
     */
    public static boolean shouldBypassMonitorInputPermission(Context context) {
        final int callingUid = Binder.getCallingUid();
        return shouldBypassTaskPermission(callingUid)
                || isPackageGoogle(context.getPackageManager().getNameForUid(callingUid));
    }

    /**
     * Returns {@code true} when {@code packageName} is listed in the
     * {@code config_fgsTypeValidationBypassPackages} overlay array and should therefore
     * skip foreground service type validation.
     *
     * @param packageName the package being validated
     */
    public static boolean shouldBypassFGSValidation(String packageName) {
        if (Arrays.asList(getStringArrayResSafely(R.array.config_fgsTypeValidationBypassPackages))
                .contains(packageName)) {
            dlog("shouldBypassFGSValidation: bypassing FGS type validation for: " + packageName);
            return true;
        }
        return false;
    }

    /**
     * Returns {@code true} when {@code packageName} is listed in the
     * {@code config_alarmManagerValidationBypassPackages} overlay array and should
     * therefore skip alarm manager validation.
     *
     * @param packageName the package being validated
     */
    public static boolean shouldBypassAlarmManagerValidation(String packageName) {
        if (Arrays.asList(
                        getStringArrayResSafely(
                                R.array.config_alarmManagerValidationBypassPackages))
                .contains(packageName)) {
            dlog("shouldBypassAlarmManagerValidation: bypassing for: " + packageName);
            return true;
        }
        return false;
    }

    /**
     * Returns {@code true} when {@code packageName} is listed in the
     * {@code config_broadcaseReceiverValidationBypassPackages} overlay array and should
     * therefore skip broadcast receiver export-flag validation.
     *
     * @param packageName the package being validated
     */
    public static boolean shouldBypassBroadcastReceiverValidation(String packageName) {
        if (Arrays.asList(
                        getStringArrayResSafely(
                                R.array.config_broadcaseReceiverValidationBypassPackages))
                .contains(packageName)) {
            dlog("shouldBypassBroadcastReceiverValidation: bypassing for: " + packageName);
            return true;
        }
        return false;
    }

    private static boolean isCallerSafetyNet() {
        return Arrays.stream(Thread.currentThread().getStackTrace())
                        .anyMatch(elem -> elem.getClassName().toLowerCase()
                            .contains("droidguard"));
    }

    /**
     * Called from {@link android.security.keystore2.AndroidKeyStoreSpi} before returning
     * the certificate chain to the caller.  If the call originates from a DroidGuard
     * (Play Integrity) stack frame, throws {@link UnsupportedOperationException} to make
     * the device appear to not support hardware key attestation, causing Play Integrity to
     * fall back to software-only attestation which can be satisfied by spoofed build props.
     *
     * <p>No-ops when {@link #SPOOF_GMS} is {@code false}.
     *
     * @throws UnsupportedOperationException if the caller is identified as DroidGuard
     */
    public static void onEngineGetCertificateChain() {
        boolean isPixelGmsEnabled = SystemProperties.getBoolean(SPOOF_GMS, true);
        if (!isPixelGmsEnabled) {
            dlog("onEngineGetCertificateChain disabled by setting");
            return;
        }

        // Check stack for Play Integrity
        if (isCallerSafetyNet()) {
            dlog("Blocked key attestation");
            throw new UnsupportedOperationException();
        }
    }

    /**
     * Logs {@code msg} at DEBUG level when {@link #DEBUG} is {@code true}.
     * The current process name is prepended to the message for easier filtering.
     *
     * @param msg the message to log
     */
    public static void dlog(String msg) {
        if (DEBUG) Log.d(TAG, "[" + sProcessName + "] " + msg);
    }
}
