package com.csci410.mixlab.audio;

import com.csci410.mixlab.model.MixRecipe;
import com.csci410.mixlab.model.Mood;
import com.csci410.mixlab.model.StyleOption;
import com.csci410.mixlab.model.TrackInfo;

import java.io.File;
import java.util.List;

/**
 * Boundary between the UI (Member A) and the audio engine + AI advisor (Member B).
 * The UI only talks to this interface. All callbacks are delivered on the main thread.
 *
 * Member B: implement this interface (decoder, BPM analysis, Gemini client, mixer)
 * and swap it in MainActivity.onCreate(). FakeMixEngine shows the expected behaviour.
 */
public interface MixEngine {

    interface Callback<T> {
        void onResult(T result);
        void onError(String message);
    }

    /** Detect BPM, key and energy and compute waveform amplitudes (0..1) for the deck card. */
    void analyze(TrackInfo track, Callback<TrackInfo> callback);

    /** Rank the six styles for the chosen mood (+ optional free-text request from the user). */
    void recommend(Mood mood, String userRequest, TrackInfo a, TrackInfo b,
                   Callback<List<StyleOption>> callback);

    /** Render the remix described by the recipe to a WAV file in the app cache. */
    void render(MixRecipe recipe, TrackInfo a, TrackInfo b, Callback<File> callback);

    /** "More / Less like this" button: influences the next recommend() call. */
    void sendFeedback(String styleName, boolean moreLikeThis);
}
