package com.boomys.jarvis;

import android.app.Notification;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class JarvisNotificationListener extends NotificationListenerService {

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (JarvisService.instance == null || sbn == null) return;
        if ((sbn.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;

        String pkg = sbn.getPackageName();
        if (!(pkg.contains("whatsapp") || pkg.contains("telegram")
                || pkg.contains("messaging") || pkg.contains("google.android.gm"))) return;

        CharSequence title = sbn.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE);
        if (title != null && title.length() > 0) {
            JarvisService.instance.speak("Efendim, " + title + " size mesaj gönderdi.");
        }
    }
}
