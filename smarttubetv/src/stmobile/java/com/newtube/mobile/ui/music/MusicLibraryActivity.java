package com.newtube.mobile.ui.music;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * YTPro first native music-library slice.
 * Reads audio owned by the device through MediaStore; it does not scrape or stream
 * third-party services. Playback is intentionally local and scoped to this screen
 * until the shared foreground media session is integrated.
 */
public final class MusicLibraryActivity extends Activity {
    private static final int REQUEST_AUDIO = 7301;
    private final List<Track> tracks = new ArrayList<>();
    private MediaPlayer player;
    private TextView nowPlaying;
    private LinearLayout list;

    private static final class Track {
        final long id;
        final String title;
        final String artist;
        Track(long id, String title, String artist) {
            this.id = id; this.title = title; this.artist = artist;
        }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF050505);
        getWindow().setNavigationBarColor(0xFF050505);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR & 0);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF050505);
        root.setPadding(dp(20), dp(18), dp(20), dp(12));

        TextView eyebrow = text("YTPro  /  MUSIC", 12, 0xFFAAAAAA, true);
        root.addView(eyebrow);
        TextView heading = text("Your Music", 30, 0xFFFFFFFF, true);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = dp(8);
        root.addView(heading, hp);
        TextView subtitle = text("On-device library", 14, 0xFF999999, false);
        root.addView(subtitle);

        nowPlaying = text("Choose a song to play", 14, 0xFFFFFFFF, true);
        nowPlaying.setPadding(dp(14), dp(16), dp(14), dp(16));
        nowPlaying.setBackgroundColor(0xFF191919);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = dp(20);
        root.addView(nowPlaying, np);

        TextView section = text("SONGS", 11, 0xFFAAAAAA, true);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(24);
        sp.bottomMargin = dp(8);
        root.addView(section, sp);

        ScrollView scroll = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);

        if (hasAudioPermission()) loadSongs();
        else requestAudioPermission();
    }

    private boolean hasAudioPermission() {
        String permission = Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestAudioPermission() {
        String permission = Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        requestPermissions(new String[]{permission}, REQUEST_AUDIO);
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_AUDIO && results.length > 0
                && results[0] == PackageManager.PERMISSION_GRANTED) loadSongs();
        else showMessage("Allow audio access to see songs stored on this device.");
    }

    private void loadSongs() {
        tracks.clear();
        String[] projection = { MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST };
        String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0";
        try (Cursor cursor = getContentResolver().query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, projection, selection,
                null, MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC")) {
            if (cursor != null) {
                int idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                int titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
                int artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
                while (cursor.moveToNext()) tracks.add(new Track(cursor.getLong(idCol),
                        cursor.getString(titleCol), cursor.getString(artistCol)));
            }
        } catch (Exception e) {
            showMessage("Couldn't read the music library.");
        }
        list.removeAllViews();
        if (tracks.isEmpty()) {
            TextView empty = text("No music found on this device.", 15, 0xFFBBBBBB, false);
            empty.setPadding(0, dp(24), 0, dp(24));
            list.addView(empty);
            return;
        }
        for (Track track : tracks) {
            TextView row = text(track.title + "\n" + safeArtist(track.artist), 15, 0xFFFFFFFF, true);
            row.setPadding(dp(14), dp(15), dp(14), dp(15));
            row.setBackgroundColor(0xFF111111);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.bottomMargin = dp(7);
            list.addView(row, p);
            row.setOnClickListener(v -> play(track));
        }
    }

    private void play(Track track) {
        Uri uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, track.id);
        try {
            if (player != null) { player.release(); player = null; }
            player = new MediaPlayer();
            player.setDataSource(this, uri);
            player.setOnCompletionListener(mp -> nowPlaying.setText("Finished · " + track.title));
            player.prepare();
            player.start();
            nowPlaying.setText("NOW PLAYING  ·  " + track.title);
        } catch (IOException | RuntimeException e) {
            nowPlaying.setText("Couldn't play · " + track.title);
            Toast.makeText(this, "Unable to play this audio file", Toast.LENGTH_SHORT).show();
        }
    }

    private void showMessage(String message) {
        list.removeAllViews();
        TextView view = text(message, 15, 0xFFBBBBBB, false);
        view.setPadding(0, dp(24), 0, dp(24));
        list.addView(view);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        if (bold) v.setTypeface(null, android.graphics.Typeface.BOLD);
        return v;
    }
    private String safeArtist(String artist) {
        return artist == null || artist.isEmpty() || artist.equals("<unknown>") ? "Unknown artist" : artist;
    }
    private int dp(int value) { return (int) (value * getResources().getDisplayMetrics().density + 0.5f); }

    @Override protected void onDestroy() {
        if (player != null) { player.release(); player = null; }
        super.onDestroy();
    }
}
