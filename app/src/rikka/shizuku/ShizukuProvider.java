package rikka.shizuku;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;

import moe.shizuku.api.BinderContainer;

/**
 * Receives the Shizuku server binder when the app launches (ADB UID 2000 or Root UID 0).
 */
public class ShizukuProvider extends ContentProvider {
    private static final String METHOD_SEND_BINDER = "sendBinder";
    private static final String METHOD_GET_BINDER = "getBinder";
    private static final String EXTRA_BINDER = "moe.shizuku.privileged.api.intent.extra.BINDER";

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public Bundle call(String method, String arg, Bundle extras) {
        Bundle reply = new Bundle();
        if (METHOD_SEND_BINDER.equals(method) && extras != null) {
            extras.setClassLoader(BinderContainer.class.getClassLoader());
            BinderContainer container;
            if (Build.VERSION.SDK_INT >= 33) {
                container = extras.getParcelable(EXTRA_BINDER, BinderContainer.class);
            } else {
                container = extras.getParcelable(EXTRA_BINDER);
            }
            if (container != null && container.binder != null && getContext() != null) {
                ShizukuBridge.onBinderReceived(container.binder, getContext().getPackageName());
            }
            return reply;
        }
        if (METHOD_GET_BINDER.equals(method)) {
            IBinder binder = ShizukuBridge.getBinder();
            if (binder == null || !binder.pingBinder()) {
                return null;
            }
            reply.putParcelable(EXTRA_BINDER, new BinderContainer(binder));
            return reply;
        }
        return reply;
    }

    @Override public Cursor query(Uri u, String[] p, String s, String[] sa, String so) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] sa) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] sa) { return 0; }
}
