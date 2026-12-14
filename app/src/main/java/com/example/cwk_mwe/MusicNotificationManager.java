package com.example.cwk_mwe;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import androidx.core.app.NotificationCompat;
import androidx.media.app.NotificationCompat.MediaStyle;

public class MusicNotificationManager {
    private static final String CHANNEL_ID = "music_playback_channel";
    private static final int NOTIFICATION_ID = 101;
    private static final String TAG = "MusicNotification";
    private final Context context;
    private final NotificationManager notificationManager;

    public MusicNotificationManager(Context context) {
        this.context = context.getApplicationContext();
        notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        createNotificationChannel();
        Log.d(TAG, "MusicNotificationManager initialised");
    }

    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Music Playback",
                NotificationManager.IMPORTANCE_HIGH  // Changed to HIGH for popup
        );
        channel.setDescription("Shows playback controls for background music");
        channel.setShowBadge(true);
        channel.enableLights(true);
        channel.enableVibration(false);  // No vibration for music notifications
        notificationManager.createNotificationChannel(channel);
        Log.d(TAG, "Notification channel created: " + CHANNEL_ID);
    }

    public void showNotification(String title, boolean isPlaying) {
        Log.d(TAG, "showNotification called - Title: " + title + ", isPlaying: " + isPlaying);

        try {
            Intent intent = new Intent(context, AudioPlayerActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            PendingIntent contentIntent = PendingIntent.getActivity(context, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            PendingIntent playPauseIntent = PendingIntent.getBroadcast(
                    context, 0,
                    new Intent(context, MusicNotificationReceiver.class)
                            .setAction(isPlaying ? "ACTION_PAUSE" : "ACTION_PLAY"),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            PendingIntent nextIntent = PendingIntent.getBroadcast(
                    context, 1,
                    new Intent(context, MusicNotificationReceiver.class).setAction("ACTION_NEXT"),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            PendingIntent prevIntent = PendingIntent.getBroadcast(
                    context, 2,
                    new Intent(context, MusicNotificationReceiver.class).setAction("ACTION_PREV"),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            Notification notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_media_play)
                    .setContentTitle(title)
                    .setContentText(isPlaying ? "Now Playing" : "Paused")
                    .setSubText("Tap to open player")
                    .setContentIntent(contentIntent)
                    .addAction(android.R.drawable.ic_media_previous, "Previous", prevIntent)
                    .addAction(isPlaying ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                            isPlaying ? "Pause" : "Play", playPauseIntent)
                    .addAction(android.R.drawable.ic_media_next, "Next", nextIntent)
                    .setStyle(new MediaStyle()
                            .setShowActionsInCompactView(0, 1, 2))
                    .setOngoing(isPlaying)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)  // HIGH priority for popup
                    .setCategory(NotificationCompat.CATEGORY_TRANSPORT)  // Media transport category
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setAutoCancel(false)  // Don't dismiss on tap
                    .setOnlyAlertOnce(true)  // Only alert once per session
                    // For heads-up notification (popup style)
                    .setDefaults(0)  // No sound/vibration
                    .setTimeoutAfter(5000)  // Auto-dismiss popup after 5 seconds (stays in notification tray)
                    .build();

            notificationManager.notify(NOTIFICATION_ID, notification);
            Log.d(TAG, "Notification posted successfully with ID: " + NOTIFICATION_ID);

        } catch (Exception e) {
            Log.e(TAG, "Error showing notification", e);
        }
    }

    /**
     * Show notification with full-screen intent for more prominent popup
     */
    public void showPopupNotification(String title, boolean isPlaying) {
        Log.d(TAG, "showPopupNotification called - Title: " + title + ", isPlaying: " + isPlaying);

        try {
            Intent fullScreenIntent = new Intent(context, AudioPlayerActivity.class);
            fullScreenIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent fullScreenPendingIntent = PendingIntent.getActivity(
                    context, 0, fullScreenIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            Intent intent = new Intent(context, AudioPlayerActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            PendingIntent contentIntent = PendingIntent.getActivity(context, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            PendingIntent playPauseIntent = PendingIntent.getBroadcast(
                    context, 0,
                    new Intent(context, MusicNotificationReceiver.class)
                            .setAction(isPlaying ? "ACTION_PAUSE" : "ACTION_PLAY"),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            PendingIntent nextIntent = PendingIntent.getBroadcast(
                    context, 1,
                    new Intent(context, MusicNotificationReceiver.class).setAction("ACTION_NEXT"),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            PendingIntent prevIntent = PendingIntent.getBroadcast(
                    context, 2,
                    new Intent(context, MusicNotificationReceiver.class).setAction("ACTION_PREV"),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            Notification notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_media_play)
                    .setContentTitle(title)
                    .setContentText(isPlaying ? "🎵 Now Playing" : "⏸️ Paused")
                    .setSubText("Music Player")
                    .setContentIntent(contentIntent)
                    .setFullScreenIntent(fullScreenPendingIntent, true)  // For popup effect
                    .addAction(android.R.drawable.ic_media_previous, "Previous", prevIntent)
                    .addAction(isPlaying ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                            isPlaying ? "Pause" : "Play", playPauseIntent)
                    .addAction(android.R.drawable.ic_media_next, "Next", nextIntent)
                    .setStyle(new MediaStyle()
                            .setShowActionsInCompactView(0, 1, 2))
                    .setOngoing(isPlaying)
                    .setPriority(NotificationCompat.PRIORITY_MAX)  // MAX priority
                    .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setAutoCancel(false)
                    .setDefaults(0)
                    .build();

            notificationManager.notify(NOTIFICATION_ID, notification);
            Log.d(TAG, "Popup notification posted successfully");

        } catch (Exception e) {
            Log.e(TAG, "Error showing popup notification", e);
        }
    }

    /**
     * Cancels/hides the music notification
     */
    public void cancelNotification() {
        Log.d(TAG, "Cancelling notification with ID: " + NOTIFICATION_ID);
        notificationManager.cancel(NOTIFICATION_ID);
    }
}