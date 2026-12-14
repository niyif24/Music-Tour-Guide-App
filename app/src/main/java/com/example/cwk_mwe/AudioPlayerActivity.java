package com.example.cwk_mwe;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Locale;

public class AudioPlayerActivity extends AppCompatActivity {
    private TextView songName,playDuration, totalDuration, playbackSpeed;
    private ImageView next, previous, playPause, bookMarkBtn, backButton;
    private SeekBar seekBar;
    private LinearLayout rootLayout;

    private int playerSpeed = 0;
    private ArrayList<MusicModel> musicList;
    private int currentIndex = 0;

    private final MusicPlayerManager musicPlayerManager = MusicPlayerManager.getInstance();
    private SharedPreferences prefs;
    private SharedPreferences settingsPrefs;
    private boolean isPlaying = false;

    private final Handler handler = new Handler();
    private Runnable updateSeekBarRunnable;

    private boolean isRecreating = false;
    int themeId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_audio_player);

        // Handling the Arguments passed from the MainActivity
        handlingArgumentsOrMusics(savedInstanceState);

        // Loading the Bookmarks and the Theme from SharedPreferences
        loadBookMarksAndTheme();

        // Initialising the Views by their ID's
        initialiseViews();

        // Set the background Colour
        setBackgroundColour();

        // Getting Speed Value and showing the updated in UI
        loadSavedMusicSpeed();

        // Loading and Updating the song info like name, slider, bookmark and seekbar
        loadSongInfo();

        // when restarting the music when rotating the device then update the music to its play position smoothly
        handlingRotateCase();

        // Handling play pause button click
        onPlayBtnClick();

        // Handling next button click
        onNextBtnClick();

        // Handling previous button click
        onPreviousBtnClick();

        // Handling back button click
        onBackButtonClick();

        // Handling bookmark button click also storing the position of music when bookmarked
        onBookMarkClick();

        // Handling music speed button click (updating it in a sequence of 0.5, 1, 1.5, 2)
        onMusicSpeedClick();

        // handling slider music playing and updating music position and duration
        setupSeekBar();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(Constants.KEY_CURRENT_INDEX, currentIndex);
        outState.putBoolean(Constants.KEY_IS_PLAYING, isPlaying);
        outState.putInt(Constants.KEY_CURRENT_POSITION, musicPlayerManager.getCurrentPosition());
    }

    private void initialiseViews() {
        songName = findViewById(R.id.track_name);
        playDuration = findViewById(R.id.playingDuration);
        totalDuration = findViewById(R.id.totalDuration);
        seekBar = findViewById(R.id.seek_bar);
        next = findViewById(R.id.btn_forward);
        previous = findViewById(R.id.btn_backword);
        playPause = findViewById(R.id.btn_play_pause);
        bookMarkBtn = findViewById(R.id.iconBookmark);
        backButton = findViewById(R.id.back_btn);
        playbackSpeed = findViewById(R.id.tv_playback_speed);
        rootLayout = findViewById(R.id.root_layout);
    }
    private void setBackgroundColour() {
        rootLayout.setBackgroundColor(ContextCompat.getColor(this, themeId));
    }

    @SuppressLint("SetTextI18n")
    private void loadSavedMusicSpeed() {
        float savedSpeed = settingsPrefs.getFloat(Constants.KEY_MUSIC_SPEED, 1.0f);

        if (savedSpeed == 0.5f) {
            playerSpeed = 0;
            playbackSpeed.setText("0.5X");
        } else if (savedSpeed == 1.0f) {
            playerSpeed = 1;
            playbackSpeed.setText("1X");
        } else if (savedSpeed == 1.5f) {
            playerSpeed = 2;
            playbackSpeed.setText("1.5X");
        } else if (savedSpeed == 2.0f) {
            playerSpeed = 3;
            playbackSpeed.setText("2X");
        }

        musicPlayerManager.setPlaybackSpeed(savedSpeed);
    }

    private void loadSongInfo() {
        if (currentIndex >= 0 && currentIndex < musicList.size()) {
            MusicModel currentSong = musicList.get(currentIndex);

            String displayTitle = currentSong.getTitle();
            if (currentSong.getArtist() != null && !currentSong.getArtist().equals("Unknown Artist")) {
                displayTitle += " - " + currentSong.getArtist();
            }

            songName.setText(displayTitle);
            totalDuration.setText(formatDuration(currentSong.getDuration()));
            seekBar.setMax(currentSong.getDuration());

            updateBookmarkIcon();
        }
    }




    private void handlingRotateCase() {
        if (musicPlayerManager.getCurrentIndex() == currentIndex && musicPlayerManager.isPlaying()) {
            isPlaying = true;
            updatePlayPauseButton();
            updateCurrentPosition();
            startSeekBarUpdate();
        } else if (!isRecreating) {
            startPlaying();
        } else {
            updatePlayPauseButton();
            updateCurrentPosition();
            if (isPlaying) {
                startSeekBarUpdate();
            }
        }
    }

    private void startPlaying() {
        if (musicPlayerManager.getCurrentIndex() == currentIndex && musicPlayerManager.isPlaying()) {
            isPlaying = true;
            playPause.setImageResource(R.drawable.pause_icon);
            startSeekBarUpdate();
            return;
        }
        musicPlayerManager.playIndex(currentIndex, this);
        isPlaying = true;
        playPause.setImageResource(R.drawable.pause_icon);

        MusicModel currentSong = musicList.get(currentIndex);
        String uniqueId = currentSong.getUniqueId();
        boolean isBookmarked = prefs.getBoolean("bm_" + uniqueId, false);

        if (isBookmarked) {
            int savedPosition = prefs.getInt("bm_pos_" + uniqueId, 0);
            if (savedPosition > 0) {
                musicPlayerManager.seekTo(savedPosition);
                seekBar.setProgress(savedPosition);
                playDuration.setText(formatDuration(savedPosition));

                Toast.makeText(this, "Resumed from bookmarked position", Toast.LENGTH_SHORT).show();
            }
        }

        startSeekBarUpdate();
    }

    private void loadBookMarksAndTheme() {
        themeId = getIntent().getIntExtra("themeId", R.color.primary);

        prefs = getSharedPreferences("bookmarks", MODE_PRIVATE);

        settingsPrefs = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);
    }
    private void handlingArgumentsOrMusics(Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            isRecreating = true;
            currentIndex = savedInstanceState.getInt(Constants.KEY_CURRENT_INDEX, 0);
            isPlaying = savedInstanceState.getBoolean(Constants.KEY_IS_PLAYING, false);
            musicList = (ArrayList<MusicModel>) musicPlayerManager.getMusicList();
        } else {
            currentIndex = getIntent().getIntExtra("index", 0);
            musicList = getIntent().getParcelableArrayListExtra("musicList");

            if (musicList == null || musicList.isEmpty()) {
                Toast.makeText(this, "No music available", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            musicPlayerManager.setMusicList(musicList);
        }
    }

    private void updateBookmarkIcon() {
        if (currentIndex >= 0 && currentIndex < musicList.size()) {
            MusicModel currentSong = musicList.get(currentIndex);
            String uniqueId = currentSong.getUniqueId();
            boolean isBookMarked = prefs.getBoolean("bm_" + uniqueId, false);
            bookMarkBtn.setImageResource(isBookMarked
                    ? R.drawable.bookmark_filled
                    : R.drawable.book_mark_icon);
        }
    }

    private void updatePlayPauseButton() {
        playPause.setImageResource(isPlaying ? R.drawable.pause_icon : R.drawable.play_icon);
    }

    private void updateCurrentPosition() {
        if (musicPlayerManager.isPlaying()) {
            int currentPosition = musicPlayerManager.getCurrentPosition();
            seekBar.setProgress(currentPosition);
            playDuration.setText(formatDuration(currentPosition));
        }
    }

    private void onPlayBtnClick() {
        playPause.setOnClickListener(v -> {
            if (isPlaying) {
                musicPlayerManager.pause();
                playPause.setImageResource(R.drawable.play_icon);
                stopSeekBarUpdate();
                MusicNotificationManager notificationManager = new MusicNotificationManager(this);
                notificationManager.cancelNotification();

            } else {
                musicPlayerManager.resume();
                playPause.setImageResource(R.drawable.pause_icon);
                startSeekBarUpdate();

                MusicNotificationManager notificationManager = new MusicNotificationManager(this);
                if (currentIndex >= 0 && currentIndex < musicList.size()) {
                    MusicModel currentSong = musicList.get(currentIndex);
                    String songTitle = currentSong.getTitle();
                    if (currentSong.getArtist() != null && !currentSong.getArtist().equals("Unknown Artist")) {
                        songTitle += " - " + currentSong.getArtist();
                    }
                    notificationManager.showPopupNotification(songTitle, true);
                }
            }
            isPlaying = !isPlaying;
            sendBroadcast(new Intent("PLAYBACK_STATE_CHANGED"));
        });
    }

    private void onNextBtnClick() {
        next.setOnClickListener(v -> playNext());
    }

    private void onPreviousBtnClick() {
        previous.setOnClickListener(v -> playPrevious());
    }

    private void playNext() {
        currentIndex++;
        if (currentIndex >= musicList.size()) {
            currentIndex = 0;
        }
        loadSongInfo();
        startPlaying();
    }

    private void playPrevious() {
        if (musicPlayerManager.isPlaying() && musicPlayerManager.getCurrentPosition() > 3000) {
            musicPlayerManager.seekTo(0);
            return;
        }

        currentIndex--;
        if (currentIndex < 0) {
            currentIndex = musicList.size() - 1;
        }
        loadSongInfo();
        startPlaying();
    }

    private void onBackButtonClick() {
        backButton.setOnClickListener(v -> {
            finish();
        });
    }

    private void onBookMarkClick() {
        bookMarkBtn.setOnClickListener(v -> {
            if (currentIndex >= 0 && currentIndex < musicList.size()) {
                MusicModel currentSong = musicList.get(currentIndex);
                String uniqueId = currentSong.getUniqueId();

                boolean isBookMarked = prefs.getBoolean("bm_" + uniqueId, false);
                boolean newState = !isBookMarked;

                SharedPreferences.Editor editor = prefs.edit();
                editor.putBoolean("bm_" + uniqueId, newState);

                if (newState) {
                    int currentPosition = musicPlayerManager.getCurrentPosition();
                    editor.putInt("bm_pos_" + uniqueId, currentPosition);

                    Toast.makeText(this,
                            "Bookmarked at " + formatDuration(currentPosition),
                            Toast.LENGTH_SHORT).show();
                } else {
                    editor.remove("bm_pos_" + uniqueId);

                    Toast.makeText(this, "Bookmark removed", Toast.LENGTH_SHORT).show();
                }

                editor.apply();

                bookMarkBtn.setImageResource(newState
                        ? R.drawable.bookmark_filled
                        : R.drawable.book_mark_icon);
            }
        });
    }

    @SuppressLint("SetTextI18n")
    private void onMusicSpeedClick() {
        playbackSpeed.setOnClickListener(v -> {
            float speed;

            if (playerSpeed == 0) {
                playerSpeed++;
                speed = 1.0f;
                playbackSpeed.setText("1X");
            } else if (playerSpeed == 1) {
                playerSpeed++;
                speed = 1.5f;
                playbackSpeed.setText("1.5X");
            } else if (playerSpeed == 2) {
                playerSpeed++;
                speed = 2.0f;
                playbackSpeed.setText("2X");
            } else if (playerSpeed == 3) {
                playerSpeed = 0;
                speed = 0.5f;
                playbackSpeed.setText("0.5X");
            } else {
                playerSpeed = 1;
                speed = 1.0f;
                playbackSpeed.setText("1X");
            }

            settingsPrefs.edit().putFloat(Constants.KEY_MUSIC_SPEED, speed).apply();
            musicPlayerManager.setPlaybackSpeed(speed);
        });
    }

    private void setupSeekBar() {
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    musicPlayerManager.seekTo(progress);
                    playDuration.setText(formatDuration(progress));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                stopSeekBarUpdate();
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (isPlaying) {
                    startSeekBarUpdate();
                }
            }
        });
    }

    private void startSeekBarUpdate() {
        updateSeekBarRunnable = new Runnable() {
            @Override
            public void run() {
                if (musicPlayerManager.isPlaying()) {
                    int currentPosition = musicPlayerManager.getCurrentPosition();
                    seekBar.setProgress(currentPosition);
                    playDuration.setText(formatDuration(currentPosition));

                    if (currentPosition >= musicList.get(currentIndex).getDuration() - 100) {
                        playNext();
                    }

                    handler.postDelayed(this, 100);
                }
            }
        };
        handler.post(updateSeekBarRunnable);
    }

    private void stopSeekBarUpdate() {
        if (updateSeekBarRunnable != null) {
            handler.removeCallbacks(updateSeekBarRunnable);
        }
    }

    private String formatTime(int milliseconds) {
        int seconds = (milliseconds / 1000) % 60;
        int minutes = (milliseconds / (1000 * 60)) % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
    }

    private String formatDuration(int durationMs) {
        if (durationMs <= 0) {
            return "0:00";
        }

        int seconds = (durationMs / 1000) % 60;
        int minutes = (durationMs / (1000 * 60)) % 60;
        int hours = durationMs / (1000 * 60 * 60);

        if (hours > 0) {
            return String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds);
        } else {
            return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds);
        }
    }

    @SuppressLint("CommitPrefEdits")
    @Override
    protected void onDestroy() {
        super.onDestroy();
        prefs.edit().putBoolean(Constants.KEY_IS_PLAYING, isPlaying);
        prefs.edit().putInt(Constants.KEY_CURRENT_INDEX, currentIndex);
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopSeekBarUpdate();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isPlaying) {
            startSeekBarUpdate();
        }
        loadSavedMusicSpeed();
    }
}