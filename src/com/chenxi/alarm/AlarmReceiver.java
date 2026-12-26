package com.chenxi.alarm;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;

public class AlarmReceiver extends BroadcastReceiver {
    public static final String CHANNEL_ID = "chenxi_alarm_channel";
    public static final String EXTRA_ID = "alarm_id";
    public static final String EXTRA_LABEL = "alarm_label";
    public static final String EXTRA_RINGTONE = "alarm_ringtone";

    @Override
    public void onReceive(Context context, Intent intent) {
        String id = intent.getStringExtra(EXTRA_ID);
        String label = intent.getStringExtra(EXTRA_LABEL);
        String ringtone = intent.getStringExtra(EXTRA_RINGTONE);
        if (label == null || label.isEmpty()) label = "晨曦唤醒时间到了";
        if (ringtone == null) ringtone = "ios_marimba";

        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (pm != null) {
            try {
                PowerManager.WakeLock wl = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "chenxi:alarm_wake"
                );
                wl.acquire(15_000L);
            } catch (Exception ignored) {}
        }

        Intent launch = new Intent(context, MainActivity.class);
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        launch.putExtra(EXTRA_ID, id);
        launch.putExtra(EXTRA_LABEL, label);
        launch.putExtra(EXTRA_RINGTONE, ringtone);

        int reqCode = id != null ? id.hashCode() : 1001;
        PendingIntent fullScreenPi = PendingIntent.getActivity(
            context, reqCode, launch,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "晨曦闹钟提醒", NotificationManager.IMPORTANCE_HIGH
                );
                ch.setDescription("准点唤醒与晨光模拟提醒");
                ch.enableVibration(true);
                ch.setVibrationPattern(new long[]{0, 450, 280, 450, 280, 650});
                ch.setBypassDnd(true);
                ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
                Uri alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                if (alarmSound != null) {
                    AudioAttributes aa = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                    ch.setSound(alarmSound, aa);
                }
                nm.createNotificationChannel(ch);
            }

            Notification.Builder nb = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(context, CHANNEL_ID)
                : new Notification.Builder(context);

            nb.setSmallIcon(R.mipmap.ic_launcher)
              .setContentTitle("晨曦闹钟")
              .setContentText(label)
              .setCategory(Notification.CATEGORY_ALARM)
              .setPriority(Notification.PRIORITY_MAX)
              .setVisibility(Notification.VISIBILITY_PUBLIC)
              .setAutoCancel(true)
              .setContentIntent(fullScreenPi)
              .setFullScreenIntent(fullScreenPi, true);

            nm.notify(reqCode & 0x7fffffff, nb.build());
        }

        try {
            context.startActivity(launch);
        } catch (Exception ignored) {}
    }
}
