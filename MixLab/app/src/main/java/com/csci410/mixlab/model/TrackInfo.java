package com.csci410.mixlab.model;

import android.net.Uri;

/** One loaded song (a "deck"). Analysis fields are filled in after "Analyze both tracks". */
public class TrackInfo {
    private final Uri uri;
    private final String title;
    private final String artist;
    private final long durationMs;

    private boolean analyzed;
    private int bpm;
    private String key = "";
    private int energy;
    private float[] waveform;

    public TrackInfo(Uri uri, String title, String artist, long durationMs) {
        this.uri = uri;
        this.title = title;
        this.artist = artist;
        this.durationMs = durationMs;
    }

    public void setAnalysis(int bpm, String key, int energy, float[] waveform) {
        this.bpm = bpm;
        this.key = key;
        this.energy = energy;
        this.waveform = waveform;
        this.analyzed = true;
    }

    public Uri getUri() { return uri; }
    public String getTitle() { return title; }
    public String getArtist() { return artist; }
    public long getDurationMs() { return durationMs; }
    public boolean isAnalyzed() { return analyzed; }
    public int getBpm() { return bpm; }
    public String getKey() { return key; }
    public int getEnergy() { return energy; }
    public float[] getWaveform() { return waveform; }
}
