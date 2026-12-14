package com.example.cwk_mwe;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;
import java.util.Locale;

public class MusicAdapter extends RecyclerView.Adapter<MusicAdapter.VH> {

    public interface OnItemClick { void onItemClick(int position); }

    private final List<MusicModel> list;
    private final OnItemClick listener;
    private final SharedPreferences prefs;
    private final Context ctx;
    private final MusicNotificationManager notificationManager;

    public MusicAdapter(Context ctx, List<MusicModel> list, OnItemClick listener) {
        this.list = list;
        this.ctx = ctx;
        this.listener = listener;
        this.prefs = ctx.getSharedPreferences("bookmarks", Context.MODE_PRIVATE);
        this.notificationManager = new MusicNotificationManager(ctx);
    }

    @SuppressLint("NotifyDataSetChanged")
    public void updatePlaybackState() {
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.audio_music_card, parent, false);
        return new VH(v);
    }

    @SuppressLint("NotifyDataSetChanged")
    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        MusicModel m = list.get(position);

        String displayTitle = m.getTitle();
        if (m.getArtist() != null && !m.getArtist().equals("Unknown Artist")) {
            displayTitle += " - " + m.getArtist();
        }
        holder.title.setText(displayTitle);
        holder.title.setLines(2);
        holder.title.setTextSize(15);
        holder.duration.setText(formatMs(m.getDuration()));

        String uniqueId = m.getUniqueId();
        boolean bookmarked = prefs.getBoolean("bm_" + uniqueId, false);
        holder.bookmark.setImageResource(bookmarked
                ? R.drawable.bookmark_filled
                : R.drawable.book_mark_icon);

        holder.bookmark.setOnClickListener(v -> {
            MusicPlayerManager mgr = MusicPlayerManager.getInstance();
            boolean now = !prefs.getBoolean("bm_" + uniqueId, false);
            SharedPreferences.Editor editor = prefs.edit();
            editor.putBoolean("bm_" + uniqueId, now);

            if (now) {
                int currentPosition = 0;

                if (mgr.getCurrentIndex() == position && mgr.isPlaying()) {
                    currentPosition = mgr.getCurrentPosition();
                }

                editor.putInt("bm_pos_" + uniqueId, currentPosition);

                Toast.makeText(ctx,
                        "Bookmarked at " + formatTime(currentPosition),
                        Toast.LENGTH_SHORT).show();
            } else {
                editor.remove("bm_pos_" + uniqueId);
                Toast.makeText(ctx, "Bookmark removed", Toast.LENGTH_SHORT).show();
            }

            editor.apply();

            holder.bookmark.setImageResource(now
                    ? R.drawable.bookmark_filled
                    : R.drawable.book_mark_icon);
        });

        MusicPlayerManager mgr = MusicPlayerManager.getInstance();
        mgr.setMusicList(list);

        if (mgr.getCurrentIndex() == position && mgr.isPlaying()) {
            holder.playPause.setImageResource(R.drawable.pause_icon);
        } else {
            holder.playPause.setImageResource(R.drawable.play_icon);
        }

        holder.playPause.setOnClickListener(v -> {
            if (mgr.getCurrentIndex() == position && mgr.isPlaying()) {
                mgr.pause();

                notificationManager.cancelNotification();

            } else {
                if (mgr.getCurrentIndex() != position) {
                    mgr.playIndex(position, holder.itemView.getContext());
                } else {
                    mgr.resume();
                }

                boolean isBookmarked = prefs.getBoolean("bm_" + uniqueId, false);

                if (isBookmarked && mgr.getCurrentIndex() != position) {
                    int savedPosition = prefs.getInt("bm_pos_" + uniqueId, 0);
                    if (savedPosition > 0) {
                        holder.itemView.postDelayed(() -> {
                            mgr.seekTo(savedPosition);
                            Toast.makeText(ctx,
                                    "Resumed from " + formatTime(savedPosition),
                                    Toast.LENGTH_SHORT).show();
                        }, 100);
                    }
                }

                String songTitle = m.getTitle();
                if (m.getArtist() != null && !m.getArtist().equals("Unknown Artist")) {
                    songTitle += " - " + m.getArtist();
                }
                notificationManager.showPopupNotification(songTitle, true);
            }

            notifyDataSetChanged();

            ctx.sendBroadcast(new Intent("PLAYBACK_STATE_CHANGED"));
        });

        holder.itemView.setOnClickListener(v -> listener.onItemClick(position));
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView title, duration;
        ImageView playPause, bookmark, thumbnail;

        VH(@NonNull View v) {
            super(v);
            title = v.findViewById(R.id.textTitle);
            duration = v.findViewById(R.id.textDuration);
            playPause = v.findViewById(R.id.iconPlay);
            bookmark = v.findViewById(R.id.iconBookmark);
            thumbnail = v.findViewById(R.id.image_thumbnail);
        }
    }

    @SuppressLint("DefaultLocale")
    private String formatMs(int ms) {
        int s = ms / 1000;
        int min = s / 60;
        int sec = s % 60;
        return String.format("Duration: %02d:%02d", min, sec);
    }

    private String formatTime(int milliseconds) {
        int seconds = (milliseconds / 1000) % 60;
        int minutes = (milliseconds / (1000 * 60)) % 60;
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
    }
}