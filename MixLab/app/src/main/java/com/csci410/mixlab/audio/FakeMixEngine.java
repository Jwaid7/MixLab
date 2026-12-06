package com.csci410.mixlab.audio;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.csci410.mixlab.model.MixRecipe;
import com.csci410.mixlab.model.Mood;
import com.csci410.mixlab.model.StylePresets;
import com.csci410.mixlab.model.StyleOption;
import com.csci410.mixlab.model.TrackInfo;
import com.csci410.mixlab.ui.WaveformView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Placeholder engine so the whole UI can be demonstrated and tested before the real
 * audio engine exists. It fakes analysis, ranks styles from a score table (+ keyword
 * and feedback bonuses) and "renders" a short synthesized WAV so playback, save and
 * share all work end to end. Replace with Member B's implementation.
 */
public class FakeMixEngine implements MixEngine {

    // Score of [Lo-fi, Slowed, Club, Nightcore, Smooth, Echo] for each mood
    private static final Map<Mood, float[]> SCORES = new EnumMap<>(Mood.class);
    static {
        SCORES.put(Mood.CHILL,   new float[]{0.92f, 0.85f, 0.30f, 0.25f, 0.62f, 0.35f});
        SCORES.put(Mood.PARTY,   new float[]{0.25f, 0.30f, 0.93f, 0.72f, 0.60f, 0.85f});
        SCORES.put(Mood.WORKOUT, new float[]{0.20f, 0.20f, 0.88f, 0.86f, 0.50f, 0.62f});
        SCORES.put(Mood.FOCUS,   new float[]{0.90f, 0.72f, 0.22f, 0.20f, 0.76f, 0.30f});
    }

    private final Context appContext;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final float[] feedbackBias = new float[6];

    public FakeMixEngine(Context context) {
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void analyze(final TrackInfo track, final Callback<TrackInfo> callback) {
        main.postDelayed(() -> {
            long seed = track.getUri().toString().hashCode();
            int bpm = 90 + (int) (Math.abs(seed) % 50);               // 90..139
            String key = (1 + (int) (Math.abs(seed / 7) % 12)) + (seed % 2 == 0 ? "A" : "B");
            int energy = 3 + (int) (Math.abs(seed / 13) % 7);         // 3..9
            track.setAnalysis(bpm, key, energy, WaveformView.demoAmplitudes(seed, 96));
            callback.onResult(track);
        }, 900);
    }

    @Override
    public void recommend(Mood mood, String userRequest, TrackInfo a, TrackInfo b,
                          final Callback<List<StyleOption>> callback) {
        final List<StyleOption> list = StylePresets.all();
        final float[] base = SCORES.get(mood);
        final String q = userRequest == null ? "" : userRequest.toLowerCase(Locale.ROOT);

        main.postDelayed(() -> {
            for (int i = 0; i < list.size(); i++) {
                float s = base[i] + feedbackBias[i];
                if (q.contains("dream") && (i == StylePresets.LOFI || i == StylePresets.SLOWED)) s += 0.10f;
                if ((q.contains("energ") || q.contains("hype") || q.contains("fast"))
                        && (i == StylePresets.CLUB || i == StylePresets.NIGHTCORE)) s += 0.10f;
                if ((q.contains("chill") || q.contains("calm") || q.contains("soft"))
                        && (i == StylePresets.LOFI || i == StylePresets.SMOOTH)) s += 0.10f;
                list.get(i).setMatch(Math.max(0.05f, Math.min(0.99f, s)));
            }
            Collections.sort(list, (x, y) -> Float.compare(y.getMatch(), x.getMatch()));
            callback.onResult(list);
        }, 600);
    }

    @Override
    public void render(final MixRecipe recipe, TrackInfo a, TrackInfo b,
                       final Callback<File> callback) {
        worker.execute(() -> {
            try {
                File dir = new File(appContext.getCacheDir(), "remix");
                if (!dir.exists() && !dir.mkdirs()) throw new IOException("cache dir");
                File out = new File(dir, "mixlab_remix.wav");
                writeDemoWav(out, recipe);
                Thread.sleep(1000);
                main.post(() -> callback.onResult(out));
            } catch (Exception e) {
                main.post(() -> callback.onError(String.valueOf(e.getMessage())));
            }
        });
    }

    @Override
    public void sendFeedback(String styleName, boolean moreLikeThis) {
        List<StyleOption> all = StylePresets.all();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getName().equals(styleName)) {
                feedbackBias[i] += moreLikeThis ? 0.08f : -0.08f;
            }
        }
    }

    /** 12 s mono 16-bit tone that pulses at the recipe tempo and "crossfades" from A-tone to B-tone. */
    private void writeDemoWav(File file, MixRecipe r) throws IOException {
        final int sampleRate = 44100;
        final int seconds = 12;
        final int samples = sampleRate * seconds;
        final int dataBytes = samples * 2;

        ByteBuffer bb = ByteBuffer.allocate(44 + dataBytes).order(ByteOrder.LITTLE_ENDIAN);
        bb.put("RIFF".getBytes(StandardCharsets.US_ASCII));
        bb.putInt(36 + dataBytes);
        bb.put("WAVE".getBytes(StandardCharsets.US_ASCII));
        bb.put("fmt ".getBytes(StandardCharsets.US_ASCII));
        bb.putInt(16);
        bb.putShort((short) 1);          // PCM
        bb.putShort((short) 1);          // mono
        bb.putInt(sampleRate);
        bb.putInt(sampleRate * 2);
        bb.putShort((short) 2);
        bb.putShort((short) 16);
        bb.put("data".getBytes(StandardCharsets.US_ASCII));
        bb.putInt(dataBytes);

        double beatHz = Math.max(60, r.getTargetBpm()) / 60.0;
        double crossAt = seconds * (0.25 + 0.5 * (1.0 - r.getCrossfader()));
        for (int i = 0; i < samples; i++) {
            double t = i / (double) sampleRate;
            double mixB = Math.max(0, Math.min(1, (t - (crossAt - 1.5)) / 3.0));
            double tone = (1 - mixB) * Math.sin(2 * Math.PI * 220.0 * t)
                    + mixB * Math.sin(2 * Math.PI * 277.18 * t);
            double pulse = Math.pow(0.5 + 0.5 * Math.cos(2 * Math.PI * beatHz * t), 2);
            bb.putShort((short) (tone * (0.25 + 0.45 * pulse) * Short.MAX_VALUE * 0.8));
        }
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(bb.array());
        }
    }
}
