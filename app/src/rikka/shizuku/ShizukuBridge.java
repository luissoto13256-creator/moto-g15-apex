package rikka.shizuku;

import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import moe.shizuku.server.IRemoteProcess;
import moe.shizuku.server.IShizukuApplication;
import moe.shizuku.server.IShizukuService;

/**
 * Minimal zero-dependency Shizuku v13 IPC bridge (protocol compatible with RikkaApps/Shizuku-API).
 */
public final class ShizukuBridge {
    private static final int SERVER_API_VERSION = 13;
    private static final String ATTACH_PACKAGE_NAME = "shizuku:attach-package-name";
    private static final String ATTACH_API_VERSION = "shizuku:attach-api-version";
    private static final String REPLY_VERSION = "shizuku:attach-reply-version";
    private static final String REPLY_UID = "shizuku:attach-reply-uid";
    private static final String REPLY_PERMISSION_GRANTED = "shizuku:attach-reply-permission-granted";
    private static final String REQUEST_REPLY_ALLOWED = "shizuku:request-permission-reply-allowed";

    public interface StatusListener {
        void onStatusChanged();
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final List<StatusListener> LISTENERS = new CopyOnWriteArrayList<>();

    private static volatile IBinder sBinder;
    private static volatile IShizukuService sService;
    private static volatile int sServerVersion = -1;
    private static volatile int sServerUid = -1;
    private static volatile boolean sPermissionGranted = false;

    private static final IShizukuApplication sApp = new IShizukuApplication.Stub() {
        @Override
        public void bindApplication(Bundle data) {
            if (data != null) {
                sServerVersion = data.getInt(REPLY_VERSION, -1);
                sServerUid = data.getInt(REPLY_UID, -1);
                sPermissionGranted = data.getBoolean(REPLY_PERMISSION_GRANTED, false);
            }
            notifyListeners();
        }

        @Override
        public void dispatchRequestPermissionResult(int requestCode, Bundle data) {
            if (data != null) {
                sPermissionGranted = data.getBoolean(REQUEST_REPLY_ALLOWED, false);
            }
            notifyListeners();
        }

        @Override
        public void showPermissionConfirmation(int requestUid, int requestPid, String requestPackageName, int requestCode) {
            // Unused for standard Shizuku clients
        }
    };

    private static final IBinder.DeathRecipient DEATH = () -> {
        sBinder = null;
        sService = null;
        sServerVersion = -1;
        sServerUid = -1;
        sPermissionGranted = false;
        notifyListeners();
    };

    private ShizukuBridge() {}

    public static void addListener(StatusListener listener) {
        if (listener != null) LISTENERS.add(listener);
    }

    public static void removeListener(StatusListener listener) {
        LISTENERS.remove(listener);
    }

    private static void notifyListeners() {
        MAIN.post(() -> {
            for (StatusListener l : LISTENERS) {
                try {
                    l.onStatusChanged();
                } catch (Throwable ignored) {}
            }
        });
    }

    public static void onBinderReceived(IBinder binder, String packageName) {
        if (binder == null) return;
        try {
            binder.linkToDeath(DEATH, 0);
        } catch (RemoteException ignored) {}

        sBinder = binder;
        sService = IShizukuService.Stub.asInterface(binder);
        try {
            Bundle args = new Bundle();
            args.putInt(ATTACH_API_VERSION, SERVER_API_VERSION);
            args.putString(ATTACH_PACKAGE_NAME, packageName);
            sService.attachApplication(sApp, args);
            try {
                sServerVersion = sService.getVersion();
                sServerUid = sService.getUid();
                sPermissionGranted = sService.checkSelfPermission();
            } catch (Throwable ignored) {}
        } catch (Throwable ignored) {}
        notifyListeners();
    }

    public static IBinder getBinder() {
        return sBinder;
    }

    public static boolean isBinderAlive() {
        IBinder b = sBinder;
        return b != null && b.pingBinder() && sService != null;
    }

    public static boolean hasPermission() {
        if (!isBinderAlive()) return false;
        try {
            sPermissionGranted = sService.checkSelfPermission();
            return sPermissionGranted;
        } catch (Throwable ignored) {
            return sPermissionGranted;
        }
    }

    public static int getServerUid() {
        return sServerUid;
    }

    public static int getServerVersion() {
        return sServerVersion;
    }

    public static boolean requestPermission(int requestCode) {
        if (!isBinderAlive()) return false;
        try {
            sService.requestPermission(requestCode);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static IRemoteProcess newProcess(String[] cmd) throws RemoteException {
        IShizukuService svc = sService;
        if (svc == null || !isBinderAlive()) {
            throw new RemoteException("Shizuku binder not alive");
        }
        return svc.newProcess(cmd, null, null);
    }
}
