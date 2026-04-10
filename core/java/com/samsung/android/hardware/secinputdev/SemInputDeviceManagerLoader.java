package com.samsung.android.hardware.secinputdev;

import android.content.Context;
import android.os.IBinder;
import android.util.Slog;

import dalvik.system.PathClassLoader;

import java.lang.reflect.Method;

public final class SemInputDeviceManagerLoader {
    private static final String TAG = "SemInputDeviceManagerLoader";
    private static final String SECINPUTDEV_SERVICE_CLASS =
            "com.samsung.android.hardware.secinputdev.SemInputDeviceManagerService";
    private static final String SECINPUTDEV_SERVICE_JAR_PATH =
            "/system/framework/secinputdev-service.jar";

    private static Class<?> sSecinputdevClass;

    private SemInputDeviceManagerLoader() {}

    public static void classLoadFromJar() throws Throwable {
        sSecinputdevClass = new PathClassLoader(
                SECINPUTDEV_SERVICE_JAR_PATH,
                ClassLoader.getSystemClassLoader()).loadClass(SECINPUTDEV_SERVICE_CLASS);
    }

    private static void classLoadFromServices() throws Throwable {
        sSecinputdevClass = Class.forName(SECINPUTDEV_SERVICE_CLASS);
    }

    public static IBinder getService(Context context) throws Throwable {
        if (sSecinputdevClass == null) {
            try {
                classLoadFromServices();
            } catch (Throwable t) {
                classLoadFromJar();
            }
        }
        return (IBinder) sSecinputdevClass
                .getConstructor(Context.class)
                .newInstance(context);
    }

    public static void systemReady() throws Throwable {
        if (sSecinputdevClass == null) {
            Slog.e(TAG, "systemReady: secinputdevClass is null");
            return;
        }

        Method method = sSecinputdevClass.getMethod("systemReady");
        method.invoke(null);
    }
}
