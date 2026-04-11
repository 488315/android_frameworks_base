package com.samsung.android.aod;

import com.samsung.android.aod.AODToast;

interface IAODManager {
    // Transaction IDs must stay in this order (1-21)
    boolean isAODState();                                                                   // 1
    void updateAODTspRect(int left, int top, int right, int bottom, String packageName);    // 2
    void updateAODNotiTspRect(int left, int top, int right, int bottom, String packageName);// 3
    void writeAODCommand(String a, String b, String c, String d, String e);                 // 4
    void addLogText(in List<String> lines);                                                 // 5
    int setLiveClockInfo(int type, long a, long b, long c, long d,
            long e, long f, long g, long h);                                                // 6
    void setLiveClockNeedle(in byte[] data);                                                // 7
    String getActiveImageInfo();                                                            // 8
    void readyToScreenTurningOn();                                                          // 9
    void registerAODListener(IBinder listener);                                             // 10
    void unregisterAODListener(IBinder listener);                                           // 11
    void registerAODDozeCallback(IBinder callback);                                         // 12
    void unregisterAODDozeCallback(IBinder callback);                                       // 13
    void acquireDoze(IBinder token, String tag, String packageName);                        // 14
    void releaseDoze(IBinder token);                                                        // 15
    void requestAODToast(String packageName, in AODToast toast);                            // 16
    boolean isSViewCoverBrightnessHigh();                                                   // 17
    int setLiveClockImage(int type, int size, in byte[] data, String tag);                  // 18
    int setLiveClockCommand(int a, int b, int c, in int[] args);                            // 19
    String getAodActiveArea(boolean flag);                                                  // 20
    void setGripData(String data);                                                          // 21
}
