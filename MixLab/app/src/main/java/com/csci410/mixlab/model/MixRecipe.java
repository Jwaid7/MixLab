package com.csci410.mixlab.model;

/**
 * Shared contract between the UI (Member A) and the audio engine / AI (Member B).
 * The AI returns these values as JSON; the mixer console sliders edit them;
 * the mix engine reads them to render the remix.
 */
public class MixRecipe {

    public enum Curve { LINEAR, SMOOTH, CUT }

    private String style = "Lo-fi Chill";
    private float match = 0.9f;
    private int targetBpm = 84;
    private int crossfadeAtSec = 70;
    private int transitionSec = 0;      // 0 = automatic
    private float lowPass = 0.6f;       // 0..1
    private float reverb = 0.35f;       // 0..1
    private float echo = 0.2f;          // 0..1
    private float bassDb = 4f;          // -6..+12 dB
    private float crossfader = 0.5f;    // 0 = only deck A, 1 = only deck B
    private Curve curve = Curve.SMOOTH;
    private int sampleRate = 44100;

    public MixRecipe copy() {
        MixRecipe r = new MixRecipe();
        r.style = style;
        r.match = match;
        r.targetBpm = targetBpm;
        r.crossfadeAtSec = crossfadeAtSec;
        r.transitionSec = transitionSec;
        r.lowPass = lowPass;
        r.reverb = reverb;
        r.echo = echo;
        r.bassDb = bassDb;
        r.crossfader = crossfader;
        r.curve = curve;
        r.sampleRate = sampleRate;
        return r;
    }

    public String getStyle() { return style; }
    public void setStyle(String style) { this.style = style; }
    public float getMatch() { return match; }
    public void setMatch(float match) { this.match = match; }
    public int getTargetBpm() { return targetBpm; }
    public void setTargetBpm(int targetBpm) { this.targetBpm = targetBpm; }
    public int getCrossfadeAtSec() { return crossfadeAtSec; }
    public void setCrossfadeAtSec(int crossfadeAtSec) { this.crossfadeAtSec = crossfadeAtSec; }
    public int getTransitionSec() { return transitionSec; }
    public void setTransitionSec(int transitionSec) { this.transitionSec = transitionSec; }
    public float getLowPass() { return lowPass; }
    public void setLowPass(float lowPass) { this.lowPass = lowPass; }
    public float getReverb() { return reverb; }
    public void setReverb(float reverb) { this.reverb = reverb; }
    public float getEcho() { return echo; }
    public void setEcho(float echo) { this.echo = echo; }
    public float getBassDb() { return bassDb; }
    public void setBassDb(float bassDb) { this.bassDb = bassDb; }
    public float getCrossfader() { return crossfader; }
    public void setCrossfader(float crossfader) { this.crossfader = crossfader; }
    public Curve getCurve() { return curve; }
    public void setCurve(Curve curve) { this.curve = curve; }
    public int getSampleRate() { return sampleRate; }
    public void setSampleRate(int sampleRate) { this.sampleRate = sampleRate; }
}
