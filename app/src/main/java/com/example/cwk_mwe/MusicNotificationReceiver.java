package com.example.cwk_mwe;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class MusicNotificationReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        MusicPlayerManager manager = MusicPlayerManager.getInstance();
        String action = intent.getAction();

        if (action == null) return;

        switch (action) {
            case "ACTION_PLAY":
                manager.resume();
                new MusicNotificationManager(context).showNotification(manager.getCurrentSongTitle(), true);
                break;
            case "ACTION_PAUSE":
                manager.pause();
                new MusicNotificationManager(context).showNotification(manager.getCurrentSongTitle(), false);
                break;
            case "ACTION_NEXT":
                manager.playNext(context);
                new MusicNotificationManager(context).showNotification(manager.getCurrentSongTitle(), true);
                break;
            case "ACTION_PREV":
                manager.playPrevious(context);
                new MusicNotificationManager(context).showNotification(manager.getCurrentSongTitle(), true);
                break;
        }
    }
}
