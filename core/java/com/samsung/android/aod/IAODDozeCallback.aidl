package com.samsung.android.aod;

import com.samsung.android.aod.AODToast;

oneway interface IAODDozeCallback {
    void onDozeAcquired();
    void onDozeReleased();
    void onAODToastRequested(in AODToast aodToast);
}
