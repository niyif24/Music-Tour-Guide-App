package com.example.cwk_mwe;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.annotation.NonNull;
import com.google.android.material.slider.Slider;

import java.util.Objects;

public class SettingsActivity extends AppCompatActivity {

    private FrameLayout redFrame, blueFrame, pinkFrame, whiteFrame;

    private LinearLayout rootLayout;
    private ImageView backButton;
    private Slider musicSpeedSlider;

    int themeId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        applySavedTheme();

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.settings_activity);

        initialisingViews();

        int colour  = ContextCompat.getColor(this, themeId);

        rootLayout.setBackgroundTintList(ColorStateList.valueOf(colour));



        SharedPreferences prefs = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);

        // Get the saved music speed from SharedPreferences
        getMusicSpeedFromPrefs(prefs);


        // Setup music speed slider listener
        musicSliderListener(prefs);

        // Storing Colours by on Click
        coloursFrameClickListeners();

        // Highlight the selected theme by giving border from the Drawable
        // And Storing in the SharedPreferences the Selected Colour
        highlightSelectedTheme();

        // Back Button going to previous by finish the current activity
        onBackButtonClick();
    }


    private void onBackButtonClick() {
        backButton.setOnClickListener(v -> {
            finish();
        });
    }
    private void getMusicSpeedFromPrefs(SharedPreferences prefs) {
        float savedSpeed = prefs.getFloat(Constants.KEY_MUSIC_SPEED, 1.0f);
        musicSpeedSlider.setValue(savedSpeed);
    }
    private void musicSliderListener(SharedPreferences prefs) {
        musicSpeedSlider.addOnChangeListener(new Slider.OnChangeListener() {
            @Override
            public void onValueChange(@NonNull Slider slider, float value, boolean fromUser) {
                if (fromUser) {
                    // Save the speed to SharedPreferences
                    prefs.edit().putFloat(Constants.KEY_MUSIC_SPEED, value).apply();

                    // Apply speed to music player if it's playing
                    MusicPlayerManager musicPlayerManager = MusicPlayerManager.getInstance();
                    if (musicPlayerManager.isPlaying()) {
                        musicPlayerManager.setPlaybackSpeed(value);
                    }
                }
            }
        });
    }

    private void coloursFrameClickListeners() {
        redFrame.setOnClickListener(v -> changeTheme("Red"));
        blueFrame.setOnClickListener(v -> changeTheme("Blue"));
        pinkFrame.setOnClickListener(v -> changeTheme("Pink"));
        whiteFrame.setOnClickListener(v -> changeTheme("Primary"));
    }
    private void initialisingViews() {
        rootLayout = findViewById(R.id.settingsRootLayout);
        redFrame = findViewById(R.id.redColorBox);
        blueFrame = findViewById(R.id.blueColorBox);
        pinkFrame = findViewById(R.id.pinkColorBox);
        whiteFrame = findViewById(R.id.whiteBox);
        backButton = findViewById(R.id.back_btn);
        musicSpeedSlider = findViewById(R.id.sliderMusicSpeed);
    }

    private void applySavedTheme() {
        SharedPreferences prefs = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);
        String selectedTheme = prefs.getString(Constants.KEY_THEME, "Primary");
        switch (Objects.requireNonNull(selectedTheme)) {
            case "Red":
                themeId = R.color.primary2;
                break;
            case "Blue":
                themeId = R.color.primary3;
                break;
            case "Pink":
                themeId = R.color.primary4;
                break;
            default:
                themeId = R.color.white;
                break;
        }
    }

    private void changeTheme(String themeName) {
        SharedPreferences prefs = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(Constants.KEY_THEME, themeName).apply();
        recreate();
    }

    private void highlightSelectedTheme() {
        SharedPreferences prefs = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);
        String selectedTheme = prefs.getString(Constants.KEY_THEME, "Primary");

        removeHighlight(redFrame);
        removeHighlight(blueFrame);
        removeHighlight(pinkFrame);
        removeHighlight(whiteFrame);

        switch (Objects.requireNonNull(selectedTheme)) {
            case "Red":
                addHighlight(redFrame);
                break;
            case "Blue":
                addHighlight(blueFrame);
                break;
            case "Pink":
                addHighlight(pinkFrame);
                break;
            default:
                addHighlight(whiteFrame);
                break;
        }
    }

    private void addHighlight(FrameLayout colourBox) {
        colourBox.setForeground(ContextCompat.getDrawable(this, R.drawable.border_selected));
    }

    private void removeHighlight(FrameLayout colourBox) {
        colourBox.setForeground(null);
    }

}