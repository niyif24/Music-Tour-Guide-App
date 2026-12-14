package com.example.cwk_mwe;
import android.Manifest;
import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class MainActivity extends AppCompatActivity {

    private MusicPlayerManager musicPlayerManager;
    private MusicNotificationManager musicNotificationManager;
    int themeId;
    private RecyclerView recyclerView;
    private MusicAdapter adapter;
    private List<MusicModel> musicList, filteredMusicList;
    private RelativeLayout rootLayout;
    private ImageView settingsIcon;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        if (savedInstanceState != null) {
            boolean wasPlaying = savedInstanceState.getBoolean(Constants.KEY_IS_PLAYING, false);
            if (wasPlaying && adapter != null) {
                adapter.updatePlaybackState();
            }
        }

        // Created the objects and instances
        creatingObjects();

        // Initialising Views FIRST
        InitialiseViews();

        // Getting the theme Colour from the Share Preferences
        gettingBackGroundColour();

        // Changing the background colour of the activity
        changeBackgroundColour();

        // Handling the Setting icon Click Functionality
        onSettingsIconClick();

        // Start permission flow - first music, then notification
        checkAndRequestMusicPermission();

        // Registering the Notification Receiver
        registerPlaybackStateReceiver();
    }

    private void checkAndRequestMusicPermission() {
        String permission;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permission = Manifest.permission.READ_MEDIA_AUDIO;
        } else {
            permission = Manifest.permission.READ_EXTERNAL_STORAGE;
        }

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            loadMusicFromDevice();
            checkAndRequestNotificationPermission();
        } else {
            requestMusicPermissionLauncher.launch(permission);
        }
    }


    private void checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            String permission = Manifest.permission.POST_NOTIFICATIONS;

            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                requestNotificationPermissionLauncher.launch(permission);
            }
        }
    }

    private void loadMusicFromDevice() {
        musicList.clear();

        runOnUiThread(() -> {
            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }
            Toast.makeText(this, "Loading music files...", Toast.LENGTH_SHORT).show();
        });

        new Thread(() -> {
            File musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC);
            String musicPath = musicDir.getAbsolutePath();

            android.util.Log.d("MusicLoader", "Music directory path: " + musicPath);
            android.util.Log.d("MusicLoader", "Music directory exists: " + musicDir.exists());


            if (musicList.isEmpty() && musicDir.exists()) {
                android.util.Log.d("MusicLoader", "MediaStore empty, scanning directory directly...");
                loadFromDirectory(musicDir);
            }

            android.util.Log.d("MusicLoader", "Final music list size: " + musicList.size());

            runOnUiThread(() -> {
                if (musicList.isEmpty()) {
                    Toast.makeText(this, "No audio files found in Music folder", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, "Loaded " + musicList.size() + " songs from Music folder", Toast.LENGTH_SHORT).show();
                }

                filteredMusicList.clear();
                filteredMusicList.addAll(musicList);

                setupRecyclerView();
            });
        }).start();
    }

    private int loadFromMediaStore(String musicPath) {
        ContentResolver contentResolver = getContentResolver();
        Uri musicUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;

        String[] projection = {
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM_ID
        };

        String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0 AND (" +
                MediaStore.Audio.Media.DATA + " LIKE ? OR " +
                MediaStore.Audio.Media.DATA + " LIKE ? OR " +
                MediaStore.Audio.Media.DATA + " LIKE ?)";

        String[] selectionArgs = {
                musicPath + "/%",
                "%/storage/emulated/0/Music/%",
                "%/storage/self/primary/Music/%"
        };

        String sortOrder = MediaStore.Audio.Media.TITLE + " ASC";

        int count = 0;

        try (Cursor cursor = contentResolver.query(musicUri, projection, selection, selectionArgs, sortOrder)) {
            if (cursor != null && cursor.moveToFirst()) {
                int titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
                int dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA);
                int durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION);
                int artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
                int albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID);

                do {
                    String title = cursor.getString(titleColumn);
                    String filePath = cursor.getString(dataColumn);
                    int duration = cursor.getInt(durationColumn);
                    String artist = cursor.getString(artistColumn);
                    long albumId = cursor.getLong(albumIdColumn);

                    if (filePath != null && isAudioFile(filePath)) {
                        MusicModel music = new MusicModel(title, filePath, duration, artist, albumId);
                        musicList.add(music);
                        count++;

                        if (count <= 3) {
                            android.util.Log.d("MusicLoader", "MediaStore found: " + filePath);
                        }
                    }
                } while (cursor.moveToNext());
            }
        } catch (Exception e) {
            android.util.Log.e("MusicLoader", "MediaStore error: ", e);
        }

        android.util.Log.d("MusicLoader", "MediaStore loaded: " + count + " files");
        return count;
    }

    private void loadFromDirectory(File directory) {
        if (!directory.exists() || !directory.isDirectory()) {
            return;
        }

        File[] files = directory.listFiles();
        if (files == null) {
            android.util.Log.d("MusicLoader", "No files in directory");
            return;
        }

        android.util.Log.d("MusicLoader", "Scanning " + files.length + " items in directory");

        for (File file : files) {
            if (file.isDirectory()) {
                loadFromDirectory(file);
            } else if (file.isFile() && isAudioFile(file.getAbsolutePath())) {
                String filePath = file.getAbsolutePath();
                String title = file.getName().replaceFirst("[.][^.]+$", "");

                int duration = 0;
                String artist = "Unknown Artist";
                long albumId = 0;

                try {
                    ContentResolver contentResolver = getContentResolver();
                    Uri musicUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
                    String[] projection = {
                            MediaStore.Audio.Media.DURATION,
                            MediaStore.Audio.Media.ARTIST,
                            MediaStore.Audio.Media.ALBUM_ID
                    };
                    String selection = MediaStore.Audio.Media.DATA + " = ?";
                    String[] selectionArgs = {filePath};

                    try (Cursor cursor = contentResolver.query(musicUri, projection, selection, selectionArgs, null)) {
                        if (cursor != null && cursor.moveToFirst()) {
                            duration = cursor.getInt(0);
                            artist = cursor.getString(1);
                            albumId = cursor.getLong(2);
                        }
                    }
                } catch (Exception e) {
                    android.util.Log.e("MusicLoader", "Error getting metadata for: " + filePath, e);
                }

                if (duration == 0) {
                    try {
                        android.media.MediaPlayer mp = new android.media.MediaPlayer();
                        mp.setDataSource(filePath);
                        mp.prepare();
                        duration = mp.getDuration();
                        mp.release();
                    } catch (Exception e) {
                        android.util.Log.e("MusicLoader", "Could not get duration with MediaPlayer: " + filePath, e);
                    }
                }

                MusicModel music = new MusicModel(title, filePath, duration, artist, albumId);
                musicList.add(music);

                if (musicList.size() <= 5) {
                    android.util.Log.d("MusicLoader", "Direct scan found: " + title + " - Duration: " + formatDuration(duration));
                }
            }
        }

        android.util.Log.d("MusicLoader", "Directory scan complete. Total files: " + musicList.size());
    }

    private String formatDuration(int durationMs) {
        if (durationMs <= 0) {
            return "0:00";
        }

        int seconds = (durationMs / 1000) % 60;
        int minutes = (durationMs / (1000 * 60)) % 60;
        int hours = durationMs / (1000 * 60 * 60);

        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        } else {
            return String.format("%d:%02d", minutes, seconds);
        }
    }

    private boolean isAudioFile(String filePath) {
        if (filePath == null) return false;

        String lowerPath = filePath.toLowerCase();
        return lowerPath.endsWith(".mp3") ||
                lowerPath.endsWith(".m4a") ||
                lowerPath.endsWith(".wav") ||
                lowerPath.endsWith(".flac") ||
                lowerPath.endsWith(".ogg") ||
                lowerPath.endsWith(".aac") ||
                lowerPath.endsWith(".wma") ||
                lowerPath.endsWith(".opus") ||
                lowerPath.endsWith(".ape") ||
                lowerPath.endsWith(".alac");
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new MusicAdapter(this, filteredMusicList, position -> {
            MusicPlayerManager musicManager = MusicPlayerManager.getInstance();

            MusicModel selectedMusic = filteredMusicList.get(position);
            musicNotificationManager.showPopupNotification(
                    selectedMusic.getTitle(),
                    true);
            int originalIndex = musicList.indexOf(selectedMusic);

            if (musicManager.getMusicList() == null) {
                musicManager.setMusicList(musicList);
            }

            Intent intent = new Intent(MainActivity.this, AudioPlayerActivity.class);
            intent.putExtra("index", originalIndex);
            intent.putExtra("themeId", themeId);
            intent.putParcelableArrayListExtra("musicList", new ArrayList<>(musicList));
            startActivity(intent);
        });

        recyclerView.setAdapter(adapter);
    }

    private void onSettingsIconClick() {
        settingsIcon.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
            startActivity(intent);
        });
    }

    private void creatingObjects() {
        musicList = new ArrayList<>();
        filteredMusicList = new ArrayList<>();
        musicNotificationManager = new MusicNotificationManager(this);
        musicPlayerManager = MusicPlayerManager.getInstance();
    }

    private void changeBackgroundColour() {
        rootLayout.setBackgroundColor(ContextCompat.getColor(this, themeId));
    }

    private void updateNotification() {
        String currentSong = musicPlayerManager.getCurrentSongTitle();
        if (musicPlayerManager.isPlaying() && currentSong != null && !currentSong.isEmpty()) {
            musicNotificationManager.showPopupNotification(currentSong, true);
        } else {
            musicNotificationManager.cancelNotification();
        }
    }



    private void gettingBackGroundColour() {
        SharedPreferences prefs = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);
        String selectedTheme = prefs.getString(Constants.KEY_THEME, "Primary");
        switch (Objects.requireNonNull(selectedTheme)) {
            case "Red": themeId = R.color.primary2; break;
            case "Blue": themeId = R.color.primary3; break;
            case "Pink": themeId = R.color.primary4; break;
            default: themeId = R.color.white; break;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        gettingBackGroundColour();
        rootLayout.setBackgroundColor(ContextCompat.getColor(this, themeId));
        updateNotification();
        if (adapter != null) {
            adapter.updatePlaybackState();
        }
    }

    private void InitialiseViews() {
        rootLayout = findViewById(R.id.baseRootLayout);
        recyclerView = findViewById(R.id.recyclerView);
        settingsIcon = findViewById(R.id.settingsIcon);
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private void registerPlaybackStateReceiver() {
        IntentFilter filter = new IntentFilter("PLAYBACK_STATE_CHANGED");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(playbackStateReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(playbackStateReceiver, filter);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(playbackStateReceiver);
        } catch (Exception ignored) {}
    }

    private final ActivityResultLauncher<String> requestMusicPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    Toast.makeText(this, "Your Music Permission is been Granted", Toast.LENGTH_SHORT).show();
                    loadMusicFromDevice();
                } else {
                    Toast.makeText(this, "Your Music Permission is not Granted", Toast.LENGTH_LONG).show();
                }
                checkAndRequestNotificationPermission();
            });

    private final ActivityResultLauncher<String> requestNotificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    Toast.makeText(this, "Your Notification Permission is been Granted", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Your Notification Permission is not Granted", Toast.LENGTH_LONG).show();
                }
            });

    private final BroadcastReceiver playbackStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if ("PLAYBACK_STATE_CHANGED".equals(intent.getAction())) {
                updateNotification();
            }
        }
    };
}