/*
 * Служба чтения «сейчас играет» из системных медиасессий. Работает, только если человек сам
 * выдал доступ к уведомлениям. Разработчик: @yfeeeee
 */
package org.telegram.messenger;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class YfeeNowPlayingService extends NotificationListenerService {
    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        YfeeNowPlaying.attach(this);
    }

    @Override
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        YfeeNowPlaying.detach();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
    }
}
