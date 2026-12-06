# MixLab

Your pocket AI DJ: pick any two songs, choose your mood, and MixLab remixes them in a style that fits.
CSCI410 Mobile Application, Project 1. Android (Java, XML layouts), min SDK 26.

## App flow (one Activity, four panels)

| Step | Panel | What the user does |
|------|-------|--------------------|
| 1 | Load decks | Pick Song A and Song B, see waveform, BPM, key, energy |
| 2 | Choose vibe | Mood chips, AI-ranked style cards (radio buttons), transition dropdown, free-text AI request |
| 3 | Mixer console | Jog wheels, crossfader, tempo / bass / reverb / echo sliders, curve radio buttons, live preview |
| 4 | Your remix | Play, seek, +/-10 s, More / Less like this, Save WAV (bottom sheet), Share |

No database is used. Songs and settings live in memory while the app is open.

## Project structure

```
app/src/main/
  java/com/csci410/mixlab/
    ui/      MainActivity, DeckCardView, WaveformView, JogWheelView,
             ParamSliderView, StyleAdapter                      (Member A)
    model/   MixRecipe (shared contract), StyleOption, StylePresets, TrackInfo, Mood
    audio/   MixEngine (interface), FakeMixEngine (demo stub)   (Member B replaces the stub)
    util/    ExportHelper (save / share), TimeUtil
  res/       layout/ (activity_main, panel_load, panel_vibe, panel_mixer, panel_result,
             view_deck_card, view_param_slider, item_style_card, dialog_save_share),
             drawable/, values/ (colors, themes, strings, attrs)
```

## Team split

* **Member A (Mohamad Siblani, 12430473): GUI and UX**: all XML layouts and theme, deck cards,
  mood selection, radio buttons and dropdowns, mixer console, result screen, save / share interface,
  README and repository management.
* **Member B (Mohamad Jwaid, 12132625): audio engine and AI**: file decoding, BPM / energy analysis,
  mix engine and effects, Gemini client, offline presets.

The UI only talks to the audio side through `MixEngine` and `MixRecipe`.
To plug in the real engine, implement `MixEngine` and replace `new FakeMixEngine(this)` in
`MainActivity.onCreate()`.

## Build and run

1. Open the folder in Android Studio (Hedgehog or newer). Let Gradle sync.
2. Run on a phone or emulator with Android 8.0 (API 26) or newer.
3. Tap **+ Pick songs from device**, choose two audio files and follow the four steps.

`local.properties` (SDK path and the future AI API key) is listed in `.gitignore` and is never pushed.

## Git workflow

* Branches: `main` (stable), `dev` (integration), `feature/*` (one per task).
* Every change goes through a pull request reviewed by the other member.

## Design

Dark DJ-booth theme. Background `#0B0B14`, surface `#161624`, Deck A / actions `#FF2E88`,
Deck B / info `#22D3EE`, text `#F5F5FA`. Touch targets are at least 48 dp, decks are labelled
"A" and "B" in text (not colour only), icon buttons have content descriptions for TalkBack,
portrait orientation.
