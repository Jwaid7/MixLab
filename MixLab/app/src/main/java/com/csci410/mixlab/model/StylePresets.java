package com.csci410.mixlab.model;

import java.util.ArrayList;
import java.util.List;

/**
 * The six built-in remix styles. They double as the offline fallback recipes
 * used when there is no internet connection (see the proposal, AI section).
 * Order matters: FakeMixEngine's score table uses the same order.
 */
public final class StylePresets {

    private StylePresets() { }

    public static final int LOFI = 0, SLOWED = 1, CLUB = 2, NIGHTCORE = 3, SMOOTH = 4, ECHO = 5;

    public static List<StyleOption> all() {
        List<StyleOption> list = new ArrayList<>();
        list.add(option("Lo-fi Chill", "84 BPM · warm, soft",
                84, 70, 0.60f, 0.35f, 0.10f, 4f, MixRecipe.Curve.SMOOTH));
        list.add(option("Slowed + Reverb", "-15% tempo · dreamy",
                96, 80, 0.30f, 0.65f, 0.15f, 3f, MixRecipe.Curve.SMOOTH));
        list.add(option("Club / EDM", "126 BPM · bass drop",
                126, 60, 0.00f, 0.15f, 0.10f, 8f, MixRecipe.Curve.LINEAR));
        list.add(option("Nightcore", "+25% · high energy",
                150, 45, 0.00f, 0.10f, 0.00f, 0f, MixRecipe.Curve.LINEAR));
        list.add(option("Smooth Mashup", "Matched BPM · long crossfades",
                120, 75, 0.10f, 0.15f, 0.05f, 2f, MixRecipe.Curve.SMOOTH));
        list.add(option("Echo Party", "Rhythmic echo · quick cuts",
                124, 50, 0.00f, 0.10f, 0.60f, 2f, MixRecipe.Curve.CUT));
        return list;
    }

    private static StyleOption option(String name, String desc, int bpm, int xfadeAt,
                                      float lowPass, float reverb, float echo, float bassDb,
                                      MixRecipe.Curve curve) {
        MixRecipe r = new MixRecipe();
        r.setStyle(name);
        r.setTargetBpm(bpm);
        r.setCrossfadeAtSec(xfadeAt);
        r.setLowPass(lowPass);
        r.setReverb(reverb);
        r.setEcho(echo);
        r.setBassDb(bassDb);
        r.setCurve(curve);
        return new StyleOption(name, desc, r);
    }
}
