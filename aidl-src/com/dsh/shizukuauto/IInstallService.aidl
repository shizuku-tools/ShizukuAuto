package com.dsh.shizukuauto;

import android.os.ParcelFileDescriptor;

interface IInstallService {
    int install(String apkPath, boolean replace, String requester);
    int installFd(in ParcelFileDescriptor apk, boolean replace, String requester);
    int uninstall(String packageName, String requester);
    boolean isReady();
    String getVersion();
    String getLastResult();
}
