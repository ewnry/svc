package dev.mobilevpn.preview;

import android.app.Instrumentation;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.service.notification.StatusBarNotification;

/** Black-box check: framework APIs only, independent of the app's R8 mapping. */
public final class PackagedReleaseRunner extends Instrumentation {
    @Override public void onCreate(Bundle arguments) { super.onCreate(arguments); start(); }
    private Notification find(Context context) {
        for (StatusBarNotification item : context.getSystemService(NotificationManager.class).getActiveNotifications()) {
            if (item.getId() == 1) return item.getNotification();
        }
        return null;
    }
    @Override public void onStart() {
        Context context = getTargetContext();
        Bundle result = new Bundle();
        try {
            if ((context.getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0)
                throw new IllegalStateException("APK is debuggable");
            context.startForegroundService(new Intent().setClassName(context.getPackageName(), "dev.mobilevpn.preview.SvcVpnService").setAction("dev.mobilevpn.preview.START"));
            long deadline = SystemClock.elapsedRealtime() + 60000;
            Notification notification = null;
            while (SystemClock.elapsedRealtime() < deadline) {
                notification = find(context);
                if (notification != null && notification.actions != null && notification.actions.length == 2) break;
                SystemClock.sleep(200);
            }
            if (notification == null || notification.actions == null || notification.actions.length != 2)
                throw new IllegalStateException("VPN did not connect");
            long healthDeadline = SystemClock.elapsedRealtime() + 30000;
            while (SystemClock.elapsedRealtime() < healthDeadline) {
                notification = find(context);
                CharSequence text = notification.extras.getCharSequence(Notification.EXTRA_TEXT);
                if (text != null && text.toString().contains("мс")) break;
                SystemClock.sleep(200);
            }
            if (!notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains("мс"))
                throw new IllegalStateException("No HTTPS health response");
            notification.actions[1].actionIntent.send();
            notification.actions[0].actionIntent.send();
            long stopDeadline = SystemClock.elapsedRealtime() + 10000;
            while (SystemClock.elapsedRealtime() < stopDeadline) {
                Notification current = find(context);
                if (current == null || current.actions == null || current.actions.length < 2) break;
                SystemClock.sleep(100);
            }
            Notification current = find(context);
            if (current != null && current.actions != null && current.actions.length == 2)
                throw new IllegalStateException("Disconnect failed");
            result.putString("stream", "PASS optimized non-debuggable APK: native core connected, HTTPS health delay, notification check and disconnect");
        } catch (Throwable error) {
            result.putString("stream", "FAIL " + error.getClass().getSimpleName());
        }
        context.getSharedPreferences("vpn-diagnostics", 0).edit().putString("packaged-release-test", result.getString("stream")).commit();
        finish(-1, result);
    }
}
