/*
 * This is the source code of Telegram for Android v. 1.3.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.messenger;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.text.TextUtils;

import androidx.core.app.NotificationCompat;

import org.telegram.ui.LaunchActivity;
import org.telegram.utils.settings.SharedSettings;

public class NotificationsService extends Service {
    private static final String CHANNEL = "nimbo_background";
    private static final int NOTIFICATION_ID = 7710;

    @Override
    public void onCreate() {
        super.onCreate();
        showForeground();
        ApplicationLoader.postInitApplication();
    }

    /** Android stops a plain service soon after the app is swiped away, one with a notification keeps running. */
    private void showForeground() {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                final NotificationChannel channel = new NotificationChannel(CHANNEL, LocaleController.getString(R.string.NimboBackground), NotificationManager.IMPORTANCE_LOW);
                channel.setShowBadge(false);
                getSystemService(NotificationManager.class).createNotificationChannel(channel);
            }
            final String text = SharedSettings.nimboBackgroundText.get();
            final Intent open = new Intent(this, LaunchActivity.class).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            final Notification notification = new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.notification)
                .setContentTitle(TextUtils.isEmpty(text) ? LocaleController.getString(R.string.NimboBackgroundOn) : text)
                .setContentIntent(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setShowWhen(false)
                .setOngoing(true)
                .build();
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING);
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
        } catch (Exception e) {
            FileLog.e(e);
            stopSelf();
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        showForeground();
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    public void onDestroy() {
        super.onDestroy();
        SharedPreferences preferences = MessagesController.getGlobalNotificationsSettings();
        if (preferences.getBoolean("pushService", true)) {
            Intent intent = new Intent("org.telegram.start");
            intent.setPackage(getPackageName());
            sendBroadcast(intent);
        }
    }
}
