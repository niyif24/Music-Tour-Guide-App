package com.example.cwk_mwe;
import android.content.Context;
import android.content.Intent;
import android.media.MediaPlayer;
import android.util.Log;
import java.io.IOException;
import java.util.List;

public class MusicPlayerManager {
    private static MusicPlayerManager instance;
    private MediaPlayer player;
    private List<MusicModel> musicList;
    private int currentIndex = -1;
    private Context appContext;

    private static final String TAG = "MusicPlayerManager";

    private MusicPlayerManager() {}

    public static synchronized MusicPlayerManager getInstance() {
        if (instance == null) {
            instance = new MusicPlayerManager();
        }
        return instance;
    }

    public void setMusicList(List<MusicModel> list) {
        this.musicList = list;
    }

    public List<MusicModel> getMusicList() {
        return this.musicList;
    }

    public void playIndex(int index, Context ctx) {
        if (musicList == null || musicList.isEmpty()) return;
        if (index < 0 || index >= musicList.size()) return;

        stop();

        appContext = ctx.getApplicationContext();
        MusicModel model = musicList.get(index);

        try {
            player = new MediaPlayer();

            if (model.isFileBased()) {
                player.setDataSource(model.getFilePath());
                player.prepare();
            } else {
                player = MediaPlayer.create(appContext, model.getResourceId());
            }
        } catch (IOException e) {
            Log.e(TAG, "Error loading audio file: " + model.getFilePath(), e);
            return;
        } catch (Exception e) {
            Log.e(TAG, "Error creating MediaPlayer", e);
            return;
        }

        if (player == null) return;

        currentIndex = index;

        player.setOnCompletionListener(mp -> playNext(appContext));

        player.start();

        broadcastPlaybackState(appContext);

        Log.d(TAG, "Playing: " + model.getTitle());
    }

    public void pause() {
        if (player != null && player.isPlaying()) {
            player.pause();
            if (appContext != null) {
                broadcastPlaybackState(appContext);
            }
            Log.d(TAG, "Paused playback");
        }
    }

    public void resume() {
        if (player != null && !player.isPlaying()) {
            player.start();
            if (appContext != null) {
                broadcastPlaybackState(appContext);
            }
            Log.d(TAG, "Resumed playback");
        }
    }

    public void stop() {
        if (player != null) {
            try {
                if (player.isPlaying()) player.stop();
            } catch (IllegalStateException ignored) {}
            player.release();
            player = null;
        }
        currentIndex = -1;
        Log.d(TAG, "Stopped playback");
    }

    public boolean isPlaying() {
        return player != null && player.isPlaying();
    }

    public int getCurrentIndex() {
        return currentIndex;
    }

    public int getCurrentPosition() {
        if (player != null) {
            try {
                return player.getCurrentPosition();
            } catch (IllegalStateException e) {
                return 0;
            }
        }
        return 0;
    }

    public void seekTo(int position) {
        if (player != null) {
            try {
                player.seekTo(position);
            } catch (IllegalStateException ignored) {}
        }
    }

    public void setPlaybackSpeed(float speed) {
        if (player != null) {
            try {
                player.setPlaybackParams(player.getPlaybackParams().setSpeed(speed));
            } catch (IllegalStateException ignored) {}
        }
    }

    public void playNext(Context ctx) {
        if (musicList == null || musicList.isEmpty()) return;
        int nextIndex = currentIndex + 1;
        if (nextIndex >= musicList.size()) {
            nextIndex = 0;
        }
        playIndex(nextIndex, ctx);

        new MusicNotificationManager(ctx).showNotification(getCurrentSongTitle(), true);
    }

    public void playPrevious(Context ctx) {
        if (musicList == null || musicList.isEmpty()) return;
        int prevIndex = currentIndex - 1;
        if (prevIndex < 0) {
            prevIndex = musicList.size() - 1;
        }
        playIndex(prevIndex, ctx);

        new MusicNotificationManager(ctx).showNotification(getCurrentSongTitle(), true);
    }

    public String getCurrentSongTitle() {
        if (musicList != null && currentIndex >= 0 && currentIndex < musicList.size()) {
            return musicList.get(currentIndex).getTitle();
        }
        return "Unknown";
    }

    public void playTrack(Context ctx, int index) {
        if (musicList == null || musicList.isEmpty()) return;
        if (index < 0 || index >= musicList.size()) return;

        playIndex(index, ctx);

        new MusicNotificationManager(ctx).showNotification(getCurrentSongTitle(), true);

        Log.d(TAG, "playTrack called for index " + index + ": " + getCurrentSongTitle());
    }

    private void broadcastPlaybackState(Context context) {
        if (context != null) {
            Intent intent = new Intent("PLAYBACK_STATE_CHANGED");
            context.sendBroadcast(intent);
        }
    }
}