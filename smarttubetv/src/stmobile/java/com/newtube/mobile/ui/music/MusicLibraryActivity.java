package com.newtube.mobile.ui.music;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * YTPro local music library. Native Android UI, styled with Convx-inspired
 * calm dark surfaces, soft gradients and rounded floating controls.
 * Playback is local to this Activity until the shared foreground media session lands.
 */
public final class MusicLibraryActivity extends Activity {
    private static final int REQUEST_AUDIO = 7301;
    private static final int BG = 0xFF090A0D;
    private static final int SURFACE = 0xFF17191F;
    private static final int MUTED = 0xFF9A9EAA;
    private final List<Track> tracks = new ArrayList<>();
    private final List<View> trackRows = new ArrayList<>();
    private MediaPlayer player;
    private TextView nowTitle;
    private TextView nowArtist;
    private TextView playButton;
    private TextView countLabel;
    private LinearLayout list;
    private EditText search;
    private Track currentTrack;
    private boolean playing;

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
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(20), dp(14), dp(20), dp(10));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = text("convx  /  YTPRO", 12, 0xFFB7B9C4, true);
        brand.setLetterSpacing(.12f);
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = text("✕", 20, Color.WHITE, false);
        close.setGravity(Gravity.CENTER);
        close.setBackground(background(0xFF20232B, 0xFF343844, 100));
        top.addView(close, new LinearLayout.LayoutParams(dp(42), dp(42)));
        close.setOnClickListener(v -> finish());
        root.addView(top);

        TextView heading = text("Your Music", 32, Color.WHITE, true);
        LinearLayout.LayoutParams headingP = new LinearLayout.LayoutParams(-1, -2);
        headingP.topMargin = dp(22);
        root.addView(heading, headingP);
        TextView subtitle = text("Your collection, all in one place.", 14, MUTED, false);
        LinearLayout.LayoutParams subP = new LinearLayout.LayoutParams(-1, -2);
        subP.topMargin = dp(4);
        root.addView(subtitle, subP);

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(18), dp(18), dp(18), dp(18));
        hero.setBackground(gradient(new int[]{0xFF34394A, 0xFF1B202B, 0xFF17191F}, 26));
        LinearLayout.LayoutParams heroP = new LinearLayout.LayoutParams(-1, -2);
        heroP.topMargin = dp(22);
        root.addView(hero, heroP);

        LinearLayout heroTop = new LinearLayout(this);
        heroTop.setGravity(Gravity.CENTER_VERTICAL);
        TextView disc = text("♫", 30, Color.WHITE, true);
        disc.setGravity(Gravity.CENTER);
        disc.setBackground(gradient(new int[]{0xFF777E9B, 0xFF34394A}, 18));
        heroTop.addView(disc, new LinearLayout.LayoutParams(dp(58), dp(58)));
        LinearLayout heroInfo = new LinearLayout(this);
        heroInfo.setOrientation(LinearLayout.VERTICAL);
        heroInfo.setPadding(dp(14), 0, 0, 0);
        TextView heroTitle = text("Your library", 18, Color.WHITE, true);
        heroInfo.addView(heroTitle);
        countLabel = text("Scanning your songs…", 13, 0xFFC2C5D0, false);
        LinearLayout.LayoutParams countP = new LinearLayout.LayoutParams(-1, -2);
        countP.topMargin = dp(4);
        heroInfo.addView(countLabel, countP);
        heroTop.addView(heroInfo, new LinearLayout.LayoutParams(0, -2, 1));
        hero.addView(heroTop);

        LinearLayout now = new LinearLayout(this);
        now.setOrientation(LinearLayout.VERTICAL);
        now.setPadding(dp(16), dp(14), dp(14), dp(14));
        now.setBackground(background(0xFF20232B, 0xFF353A46, 20));
        LinearLayout.LayoutParams nowP = new LinearLayout.LayoutParams(-1, -2);
        nowP.topMargin = dp(14);
        hero.addView(now, nowP);
        TextView overline = text("NOW PLAYING", 10, 0xFFB8BDCC, true);
        overline.setLetterSpacing(.14f);
        now.addView(overline);
        LinearLayout playbackRow = new LinearLayout(this);
        playbackRow.setGravity(Gravity.CENTER_VERTICAL);
        playbackRow.setPadding(0, dp(7), 0, 0);
        LinearLayout metadata = new LinearLayout(this);
        metadata.setOrientation(LinearLayout.VERTICAL);
        nowTitle = text("Choose a song", 15, Color.WHITE, true);
        nowArtist = text("Nothing playing yet", 12, MUTED, false);
        metadata.addView(nowTitle);
        LinearLayout.LayoutParams artistP = new LinearLayout.LayoutParams(-1, -2);
        artistP.topMargin = dp(3);
        metadata.addView(nowArtist, artistP);
        playbackRow.addView(metadata, new LinearLayout.LayoutParams(0, -2, 1));
        playButton = text("▶", 18, Color.WHITE, true);
        playButton.setGravity(Gravity.CENTER);
        playButton.setBackground(gradient(new int[]{0xFF777E9B, 0xFF555D79}, 100));
        playbackRow.addView(playButton, new LinearLayout.LayoutParams(dp(48), dp(48)));
        playButton.setOnClickListener(v -> togglePlayback());
        now.addView(playbackRow);
        TextView section = text("ALL SONGS", 11, 0xFFB4B8C4, true);
        section.setLetterSpacing(.15f);
        LinearLayout.LayoutParams sectionP = new LinearLayout.LayoutParams(-1, -2);
        sectionP.topMargin = dp(24);
        sectionP.bottomMargin = dp(10);
        root.addView(section, sectionP);

        search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setTextColor(Color.WHITE);
        search.setHintTextColor(0xFF858A98);
        search.setHint("Search songs or artists");
        search.setPadding(dp(16), 0, dp(16), 0);
        search.setBackground(background(SURFACE, 0xFF2B2F39, 18));
        root.addView(search, new LinearLayout.LayoutParams(-1, dp(50)));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int before, int count) { renderSongs(s.toString()); }
            @Override public void afterTextChanged(Editable e) {}
        });

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams listP = new LinearLayout.LayoutParams(-1, -2);
        listP.topMargin = dp(12);
        list.setLayoutParams(listP);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);

        if (hasAudioPermission()) loadSongs();
        else requestAudioPermission();
    }

    private boolean hasAudioPermission() {
        String permission = Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }
    private void requestAudioPermission() {
        String permission = Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        requestPermissions(new String[]{permission}, REQUEST_AUDIO);
    }
    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_AUDIO && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) loadSongs();
        else showEmpty("Allow audio access to see songs stored on this device.");
    }

    private void loadSongs() {
        tracks.clear();
        String[] projection = {MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST};
        String selection = MediaStore.Audio.Media.IS_MUSIC + " != 0";
        try (Cursor cursor = getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection, selection, null, MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC")) {
            if (cursor != null) {
                int idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                int titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
                int artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
                while (cursor.moveToNext()) tracks.add(new Track(cursor.getLong(idCol),
                        cursor.getString(titleCol), cursor.getString(artistCol)));
            }
        } catch (Exception e) { showEmpty("Couldn't read the music library."); return; }
        countLabel.setText(tracks.size() + (tracks.size() == 1 ? " song on this device" : " songs on this device"));
        renderSongs("");
    }

    private void renderSongs(String query) {
        if (list == null) return;
        list.removeAllViews();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        for (Track track : tracks) {
            if (!track.title.toLowerCase(Locale.ROOT).contains(q)
                    && !safeArtist(track.artist).toLowerCase(Locale.ROOT).contains(q)) continue;
            list.addView(songRow(track, shown++));
        }
        if (shown == 0) showEmpty(tracks.isEmpty() ? "No music found on this device." : "No songs match your search.");
    }

    private View songRow(Track track, int index) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(9), dp(12), dp(9));
        row.setBackground(background(index % 2 == 0 ? 0xFF15171D : BG, 0x0015171D, 16));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.bottomMargin = dp(5);
        row.setLayoutParams(rp);
        TextView art = text("♫", 19, 0xFFE5E7EF, true);
        art.setGravity(Gravity.CENTER);
        art.setBackground(gradient(new int[]{0xFF42485B, 0xFF252A36}, 13));
        row.addView(art, new LinearLayout.LayoutParams(dp(46), dp(46)));
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(12), 0, dp(8), 0);
        TextView title = text(track.title, 14, Color.WHITE, true);
        title.setMaxLines(1);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextView artist = text(safeArtist(track.artist), 12, MUTED, false);
        artist.setMaxLines(1);
        info.addView(title);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, -2);
        ap.topMargin = dp(3);
        info.addView(artist, ap);
        row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        TextView more = text("•••", 16, MUTED, true);
        row.addView(more);
        row.setOnClickListener(v -> play(track));
        return row;
    }

    private void play(Track track) {
        Uri uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, track.id);
        try {
            if (player != null) { player.release(); player = null; }
            player = new MediaPlayer();
            player.setDataSource(this, uri);
            player.setOnCompletionListener(mp -> {
                playing = false;
                playButton.setText("▶");
                nowTitle.setText("Finished · " + track.title);
            });
            player.prepare();
            player.start();
            currentTrack = track;
            playing = true;
            nowTitle.setText(track.title);
            nowArtist.setText(safeArtist(track.artist));
            playButton.setText("Ⅱ");
        } catch (IOException | RuntimeException e) {
            nowTitle.setText("Couldn't play this song");
            Toast.makeText(this, "Unable to play this audio file", Toast.LENGTH_SHORT).show();
        }
    }
    private void togglePlayback() {
        if (player == null) { if (!tracks.isEmpty()) play(tracks.get(0)); return; }
        if (playing) { player.pause(); playing = false; playButton.setText("▶"); }
        else { player.start(); playing = true; playButton.setText("Ⅱ"); }
    }
    private void showEmpty(String message) {
        list.removeAllViews();
        TextView empty = text(message, 14, MUTED, false);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(10), dp(28), dp(10), dp(28));
        list.addView(empty, new LinearLayout.LayoutParams(-1, -2));
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value); v.setTextSize(size); v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return v;
    }
    private GradientDrawable background(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        if ((stroke >>> 24) != 0) d.setStroke(dp(1), stroke);
        return d;
    }
    private GradientDrawable gradient(int[] colors, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        d.setCornerRadius(dp(radius));
        return d;
    }
    private String safeArtist(String artist) {
        return artist == null || artist.isEmpty() || artist.equals("<unknown>") ? "Unknown artist" : artist;
    }
    private int dp(int value) { return (int) (value * getResources().getDisplayMetrics().density + .5f); }
    @Override protected void onDestroy() {
        if (player != null) { player.release(); player = null; }
        super.onDestroy();
    }
}
