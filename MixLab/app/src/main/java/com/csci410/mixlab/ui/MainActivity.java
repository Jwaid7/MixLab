package com.csci410.mixlab.ui;

import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.csci410.mixlab.R;
import com.csci410.mixlab.audio.FakeMixEngine;
import com.csci410.mixlab.audio.MixEngine;
import com.csci410.mixlab.model.MixRecipe;
import com.csci410.mixlab.model.Mood;
import com.csci410.mixlab.model.StyleOption;
import com.csci410.mixlab.model.TrackInfo;
import com.csci410.mixlab.util.ExportHelper;
import com.csci410.mixlab.util.TimeUtil;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.slider.Slider;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The only screen of MixLab. A step bar on top and four panels that switch in place:
 * 1 Load decks, 2 Choose vibe, 3 Mixer console, 4 Your remix.
 * Songs and settings live in memory only (no database).
 */
public class MainActivity extends AppCompatActivity {

    private static final int PANEL_LOAD = 0;
    private static final int PANEL_VIBE = 1;
    private static final int PANEL_MIXER = 2;
    private static final int PANEL_RESULT = 3;
    private static final int PANEL_COUNT = 4;
    private static final int[] TRANSITION_SECONDS = {0, 8, 16, 32};

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final View[] panels = new View[PANEL_COUNT];

    private MixEngine engine;          // Member B swaps in the real engine here
    private int currentPanel = PANEL_LOAD;
    private boolean busy;

    // ---- shell ----
    private ImageButton btnBack;
    private TextView txtStep;
    private LinearProgressIndicator stepProgress;
    private MaterialButton btnPrimary;
    private View root;

    // ---- panel 1 ----
    private DeckCardView deckA;
    private DeckCardView deckB;
    private TrackInfo trackA;
    private TrackInfo trackB;
    private boolean analyzed;
    private boolean pickingDeckA = true;
    private boolean chainPick;
    private ActivityResultLauncher<String[]> picker;

    // ---- panel 2 ----
    private ChipGroup chipMood;
    private StyleAdapter styleAdapter;
    private AutoCompleteTextView dropTransition;
    private TextInputLayout tilPrompt;
    private TextInputEditText etPrompt;
    private Mood mood = Mood.CHILL;
    private String lastRequest = "";

    // ---- panel 3 ----
    private TextView txtBanner;
    private JogWheelView jogA;
    private JogWheelView jogB;
    private Slider crossfader;
    private ParamSliderView sliderTempo;
    private ParamSliderView sliderBass;
    private ParamSliderView sliderReverb;
    private ParamSliderView sliderEcho;
    private RadioGroup rgCurve;
    private MaterialButton btnPreview;
    private boolean previewing;
    private MixRecipe recipe;

    // ---- panel 4 ----
    private TextView txtResultTracks;
    private TextView txtResultSub;
    private WaveformView resultWave;
    private SeekBar seekResult;
    private TextView txtPosition;
    private TextView txtDuration;
    private ImageButton btnPlayPause;
    private MediaPlayer player;
    private File remixFile;
    private int durationMs;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (player != null && player.isPlaying()) {
                updatePlaybackUi(player.getCurrentPosition());
                ui.postDelayed(this, 200);
            }
        }
    };

    // =====================================================================================
    // Lifecycle
    // =====================================================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        engine = new FakeMixEngine(this);

        bindShell();
        bindLoadPanel();
        bindVibePanel();
        bindMixerPanel();
        bindResultPanel();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                goBack();
            }
        });
        showPanel(PANEL_LOAD, false);
    }

    @Override
    protected void onStop() {
        super.onStop();
        pausePlayback();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ui.removeCallbacksAndMessages(null);
        releasePlayer();
        io.shutdownNow();
    }

    // =====================================================================================
    // Shell: step bar, back, big primary button
    // =====================================================================================

    private void bindShell() {
        root = findViewById(R.id.panelLoad).getRootView();
        btnBack = findViewById(R.id.btnBack);
        txtStep = findViewById(R.id.txtStep);
        stepProgress = findViewById(R.id.stepProgress);
        btnPrimary = findViewById(R.id.btnPrimary);
        panels[PANEL_LOAD] = findViewById(R.id.panelLoad);
        panels[PANEL_VIBE] = findViewById(R.id.panelVibe);
        panels[PANEL_MIXER] = findViewById(R.id.panelMixer);
        panels[PANEL_RESULT] = findViewById(R.id.panelResult);

        btnBack.setOnClickListener(v -> goBack());
        btnPrimary.setOnClickListener(v -> onPrimaryClick());
    }

    private void goBack() {
        if (busy) return;
        if (currentPanel > PANEL_LOAD) {
            showPanel(currentPanel - 1, true);
        } else {
            finish();
        }
    }

    private void showPanel(int target, boolean animate) {
        if (currentPanel == PANEL_RESULT && target != PANEL_RESULT) pausePlayback();
        if (currentPanel == PANEL_MIXER && target != PANEL_MIXER) setPreviewing(false);
        hideKeyboard();

        currentPanel = target;
        for (int i = 0; i < PANEL_COUNT; i++) {
            panels[i].setVisibility(i == target ? View.VISIBLE : View.GONE);
        }
        if (animate) {
            panels[target].setAlpha(0f);
            panels[target].animate().alpha(1f).setDuration(220).start();
        }
        txtStep.setText(getString(R.string.step_format, target + 1));
        stepProgress.setProgressCompat(target + 1, animate);
        btnBack.setVisibility(target == PANEL_LOAD ? View.INVISIBLE : View.VISIBLE);
        updatePrimaryButton();
    }

    private void updatePrimaryButton() {
        switch (currentPanel) {
            case PANEL_LOAD:
                btnPrimary.setVisibility(View.VISIBLE);
                btnPrimary.setEnabled(trackA != null && trackB != null && !busy);
                btnPrimary.setText(busy ? R.string.analyzing
                        : analyzed ? R.string.go_vibe : R.string.analyze_both);
                break;
            case PANEL_VIBE:
                btnPrimary.setVisibility(View.VISIBLE);
                btnPrimary.setEnabled(styleAdapter.getSelected() != null && !busy);
                btnPrimary.setText(R.string.remix_it);
                break;
            case PANEL_MIXER:
                btnPrimary.setVisibility(View.VISIBLE);
                btnPrimary.setEnabled(!busy);
                btnPrimary.setText(busy ? R.string.rendering : R.string.create_remix);
                break;
            default:
                btnPrimary.setVisibility(View.GONE);
        }
    }

    private void onPrimaryClick() {
        switch (currentPanel) {
            case PANEL_LOAD:
                if (analyzed) {
                    showPanel(PANEL_VIBE, true);
                    refreshRecommendations();
                } else {
                    analyzeTracks();
                }
                break;
            case PANEL_VIBE:
                buildRecipeFromSelection();
                showPanel(PANEL_MIXER, true);
                break;
            case PANEL_MIXER:
                renderRemix();
                break;
            default:
                break;
        }
    }

    // =====================================================================================
    // Panel 1 : Load decks
    // =====================================================================================

    private void bindLoadPanel() {
        deckA = findViewById(R.id.deckA);
        deckB = findViewById(R.id.deckB);
        MaterialButton btnPickSongs = findViewById(R.id.btnPickSongs);

        picker = registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::onSongPicked);

        deckA.setOnChangeClickListener(v -> launchPicker(true, false));
        deckB.setOnChangeClickListener(v -> launchPicker(false, false));
        btnPickSongs.setOnClickListener(v -> launchPicker(true, true));
    }

    private void launchPicker(boolean forDeckA, boolean chain) {
        pickingDeckA = forDeckA;
        chainPick = chain;
        picker.launch(new String[]{"audio/*"});
    }

    private void onSongPicked(Uri uri) {
        if (uri == null) {          // user cancelled the picker
            chainPick = false;
            return;
        }
        TrackInfo info = readTrackInfo(uri);
        if (info == null) {
            chainPick = false;
            snack(R.string.error_pick);
            return;
        }
        if (pickingDeckA) {
            trackA = info;
            deckA.setTrack(info);
        } else {
            trackB = info;
            deckB.setTrack(info);
        }
        analyzed = false;           // a new song needs a new analysis
        updatePrimaryButton();

        if (chainPick && pickingDeckA) {        // "Pick songs from device" continues with deck B
            launchPicker(false, false);
        } else {
            chainPick = false;
        }
    }

    /** Reads file name, artist and length from the picked file. Returns null if it cannot be opened. */
    private TrackInfo readTrackInfo(Uri uri) {
        String name = null;
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) name = c.getString(idx);
            }
        } catch (RuntimeException ignored) {
            // fall through: we still try to read the metadata below
        }

        String title = name;
        String artist = null;
        long duration = 0;
        MediaMetadataRetriever mmr = new MediaMetadataRetriever();
        try {
            mmr.setDataSource(this, uri);
            artist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
            String d = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (d != null) duration = Long.parseLong(d);
            if (title == null) title = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
        } catch (RuntimeException e) {
            return null;
        } finally {
            mmr.release();
        }
        if (title == null) title = "Untitled";
        if (artist == null) artist = getString(R.string.unknown_artist);
        return new TrackInfo(uri, title, artist, duration);
    }

    private void analyzeTracks() {
        busy = true;
        updatePrimaryButton();
        final int[] pending = {2};
        final boolean[] failed = {false};

        MixEngine.Callback<TrackInfo> cb = new MixEngine.Callback<TrackInfo>() {
            @Override
            public void onResult(TrackInfo result) {
                if (result == trackA) deckA.setTrack(result);
                if (result == trackB) deckB.setTrack(result);
                finishOne();
            }

            @Override
            public void onError(String message) {
                failed[0] = true;
                finishOne();
            }

            private void finishOne() {
                if (--pending[0] > 0) return;
                busy = false;
                analyzed = !failed[0];
                if (failed[0]) snack(R.string.error_analyze);
                updatePrimaryButton();
            }
        };
        engine.analyze(trackA, cb);
        engine.analyze(trackB, cb);
    }

    // =====================================================================================
    // Panel 2 : Choose vibe
    // =====================================================================================

    private void bindVibePanel() {
        chipMood = findViewById(R.id.chipMood);
        RecyclerView rvStyles = findViewById(R.id.rvStyles);
        dropTransition = findViewById(R.id.dropTransition);
        tilPrompt = findViewById(R.id.tilPrompt);
        etPrompt = findViewById(R.id.etPrompt);

        // mood chips
        chipMood.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipParty) mood = Mood.PARTY;
            else if (id == R.id.chipWorkout) mood = Mood.WORKOUT;
            else if (id == R.id.chipFocus) mood = Mood.FOCUS;
            else mood = Mood.CHILL;
            refreshRecommendations();
        });

        // AI style list (radio-button cards)
        styleAdapter = new StyleAdapter();
        rvStyles.setLayoutManager(new LinearLayoutManager(this));
        rvStyles.setAdapter(styleAdapter);
        styleAdapter.setOnStyleSelectedListener(o -> updatePrimaryButton());

        // dropdown: transition length
        String[] options = getResources().getStringArray(R.array.transition_options);
        dropTransition.setAdapter(new ArrayAdapter<>(this, R.layout.item_dropdown, options));
        dropTransition.setText(options[0], false);

        // free-text request to the AI
        tilPrompt.setEndIconOnClickListener(v -> sendPrompt());
        etPrompt.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendPrompt();
                return true;
            }
            return false;
        });
    }

    private void sendPrompt() {
        String text = etPrompt.getText() == null ? "" : etPrompt.getText().toString().trim();
        if (text.isEmpty()) return;
        lastRequest = text;
        hideKeyboard();
        refreshRecommendations();
        snack(R.string.ai_adjusted);
    }

    private void refreshRecommendations() {
        if (trackA == null || trackB == null) return;
        busy = true;
        updatePrimaryButton();
        engine.recommend(mood, lastRequest, trackA, trackB, new MixEngine.Callback<List<StyleOption>>() {
            @Override
            public void onResult(List<StyleOption> result) {
                busy = false;
                styleAdapter.submit(result);
                updatePrimaryButton();
            }

            @Override
            public void onError(String message) {
                busy = false;
                updatePrimaryButton();
                snack(R.string.error_analyze);
            }
        });
    }

    private void buildRecipeFromSelection() {
        StyleOption selected = styleAdapter.getSelected();
        if (selected == null) return;
        recipe = selected.getRecipe().copy();
        recipe.setMatch(selected.getMatch());

        String[] options = getResources().getStringArray(R.array.transition_options);
        int idx = Math.max(0, Arrays.asList(options).indexOf(dropTransition.getText().toString()));
        recipe.setTransitionSec(TRANSITION_SECONDS[idx]);

        // push the AI values into the mixer console
        txtBanner.setText(getString(R.string.banner_format, recipe.getStyle()));
        sliderTempo.setValue(recipe.getTargetBpm());
        sliderBass.setValue(recipe.getBassDb());
        sliderReverb.setValue(recipe.getReverb() * 100f);
        sliderEcho.setValue(recipe.getEcho() * 100f);
        crossfader.setValue(recipe.getCrossfader());
        switch (recipe.getCurve()) {
            case LINEAR: rgCurve.check(R.id.rbLinear); break;
            case CUT: rgCurve.check(R.id.rbCut); break;
            default: rgCurve.check(R.id.rbSmooth); break;
        }
    }

    // =====================================================================================
    // Panel 3 : Mixer console
    // =====================================================================================

    private void bindMixerPanel() {
        txtBanner = findViewById(R.id.txtBanner);
        jogA = findViewById(R.id.jogA);
        jogB = findViewById(R.id.jogB);
        crossfader = findViewById(R.id.crossfader);
        sliderTempo = findViewById(R.id.sliderTempo);
        sliderBass = findViewById(R.id.sliderBass);
        sliderReverb = findViewById(R.id.sliderReverb);
        sliderEcho = findViewById(R.id.sliderEcho);
        rgCurve = findViewById(R.id.rgCurve);
        btnPreview = findViewById(R.id.btnPreview);

        jogA.setLabel("A");
        jogA.setAccent(getColor(R.color.deck_a));
        jogB.setLabel("B");
        jogB.setAccent(getColor(R.color.deck_b));
        btnPreview.setOnClickListener(v -> setPreviewing(!previewing));
    }

    /** Toggles the live preview: jog wheels spin while it plays. (Audio hook: Member B.) */
    private void setPreviewing(boolean on) {
        previewing = on;
        jogA.setSpinning(on);
        jogB.setSpinning(on);
        btnPreview.setText(on ? R.string.stop_preview : R.string.live_preview);
        btnPreview.setIconResource(on ? R.drawable.ic_pause : R.drawable.ic_play);
    }

    private void readMixerIntoRecipe() {
        recipe.setTargetBpm(Math.round(sliderTempo.getValue()));
        recipe.setBassDb(sliderBass.getValue());
        recipe.setReverb(sliderReverb.getValue() / 100f);
        recipe.setEcho(sliderEcho.getValue() / 100f);
        recipe.setCrossfader(crossfader.getValue());
        int checked = rgCurve.getCheckedRadioButtonId();
        recipe.setCurve(checked == R.id.rbLinear ? MixRecipe.Curve.LINEAR
                : checked == R.id.rbCut ? MixRecipe.Curve.CUT : MixRecipe.Curve.SMOOTH);
    }

    private void renderRemix() {
        if (recipe == null) return;
        setPreviewing(false);
        readMixerIntoRecipe();
        busy = true;
        updatePrimaryButton();
        engine.render(recipe, trackA, trackB, new MixEngine.Callback<File>() {
            @Override
            public void onResult(File file) {
                busy = false;
                remixFile = file;
                showResult();
            }

            @Override
            public void onError(String message) {
                busy = false;
                updatePrimaryButton();
                snack(R.string.error_render);
            }
        });
    }

    // =====================================================================================
    // Panel 4 : Your remix
    // =====================================================================================

    private void bindResultPanel() {
        txtResultTracks = findViewById(R.id.txtResultTracks);
        txtResultSub = findViewById(R.id.txtResultSub);
        resultWave = findViewById(R.id.resultWave);
        seekResult = findViewById(R.id.seekResult);
        txtPosition = findViewById(R.id.txtPosition);
        txtDuration = findViewById(R.id.txtDuration);
        btnPlayPause = findViewById(R.id.btnPlayPause);

        btnPlayPause.setOnClickListener(v -> togglePlayback());
        findViewById(R.id.btnRewind).setOnClickListener(v -> skipBy(-10_000));
        findViewById(R.id.btnForward).setOnClickListener(v -> skipBy(10_000));
        seekResult.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser && player != null) {
                    player.seekTo(progress);
                    updatePlaybackUi(progress);
                }
            }

            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });

        findViewById(R.id.btnMore).setOnClickListener(v -> sendFeedback(true));
        findViewById(R.id.btnLess).setOnClickListener(v -> sendFeedback(false));
        findViewById(R.id.btnSave).setOnClickListener(v -> showSaveSheet());
        findViewById(R.id.btnShare).setOnClickListener(v -> {
            if (remixFile != null) ExportHelper.share(this, remixFile, getString(R.string.share_chooser));
        });
        findViewById(R.id.btnTryAnother).setOnClickListener(v -> {
            showPanel(PANEL_VIBE, true);          // songs stay loaded
            refreshRecommendations();
        });
    }

    private void showResult() {
        preparePlayer();
        txtResultTracks.setText(getString(R.string.result_tracks_format,
                trackA.getTitle(), trackB.getTitle()));
        txtResultSub.setText(getString(R.string.result_sub_format,
                recipe.getStyle(), TimeUtil.format(durationMs)));
        resultWave.setAmplitudes(WaveformView.demoAmplitudes(
                (trackA.getUri().toString() + trackB.getUri()).hashCode(), 120));
        resultWave.setSplit(0.25f + 0.5f * (1f - recipe.getCrossfader()));   // where A hands over to B
        resultWave.setProgress(0f);
        showPanel(PANEL_RESULT, true);
    }

    private void preparePlayer() {
        releasePlayer();
        try {
            player = new MediaPlayer();
            player.setDataSource(remixFile.getAbsolutePath());
            player.prepare();
            durationMs = player.getDuration();
            player.setOnCompletionListener(mp -> {
                setPlayingIcon(false);
                mp.seekTo(0);
                updatePlaybackUi(0);
            });
        } catch (Exception e) {
            releasePlayer();
            durationMs = 0;
            snack(R.string.error_render);
        }
        seekResult.setMax(Math.max(1, durationMs));
        txtDuration.setText(TimeUtil.format(durationMs));
        updatePlaybackUi(0);
        setPlayingIcon(false);
    }

    private void togglePlayback() {
        if (player == null) return;
        if (player.isPlaying()) {
            pausePlayback();
        } else {
            player.start();
            setPlayingIcon(true);
            ui.post(ticker);
        }
    }

    private void pausePlayback() {
        if (player != null && player.isPlaying()) player.pause();
        ui.removeCallbacks(ticker);
        setPlayingIcon(false);
    }

    private void skipBy(int deltaMs) {
        if (player == null) return;
        int target = Math.max(0, Math.min(durationMs, player.getCurrentPosition() + deltaMs));
        player.seekTo(target);
        updatePlaybackUi(target);
    }

    private void updatePlaybackUi(int positionMs) {
        seekResult.setProgress(positionMs);
        txtPosition.setText(TimeUtil.format(positionMs));
        resultWave.setProgress(durationMs > 0 ? positionMs / (float) durationMs : 0f);
    }

    private void setPlayingIcon(boolean playing) {
        btnPlayPause.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
        btnPlayPause.setContentDescription(getString(playing ? R.string.pause : R.string.play));
    }

    private void releasePlayer() {
        ui.removeCallbacks(ticker);
        if (player != null) {
            player.release();
            player = null;
        }
    }

    private void sendFeedback(boolean more) {
        if (recipe == null) return;
        engine.sendFeedback(recipe.getStyle(), more);
        snack(more ? R.string.feedback_more : R.string.feedback_less);
    }

    // =====================================================================================
    // Save sheet
    // =====================================================================================

    private void showSaveSheet() {
        if (remixFile == null || recipe == null) return;
        final BottomSheetDialog sheet = new BottomSheetDialog(this);
        View content = getLayoutInflater().inflate(R.layout.dialog_save_share, null);
        sheet.setContentView(content);

        final TextInputLayout tilName = content.findViewById(R.id.tilFileName);
        final TextInputEditText etName = content.findViewById(R.id.etFileName);
        final AutoCompleteTextView dropRate = content.findViewById(R.id.dropSampleRate);
        final RadioGroup rgLocation = content.findViewById(R.id.rgLocation);

        etName.setText(trackA.getTitle() + " x " + trackB.getTitle() + " - " + recipe.getStyle());
        final String[] rates = {getString(R.string.sample_rate_44), getString(R.string.sample_rate_48)};
        dropRate.setAdapter(new ArrayAdapter<>(this, R.layout.item_dropdown, rates));
        dropRate.setText(rates[recipe.getSampleRate() == 48000 ? 1 : 0], false);

        content.findViewById(R.id.btnSheetCancel).setOnClickListener(v -> sheet.dismiss());
        content.findViewById(R.id.btnSheetSave).setOnClickListener(v -> {
            String name = etName.getText() == null ? "" : etName.getText().toString().trim();
            if (name.isEmpty()) {
                tilName.setError(getString(R.string.file_name_required));
                return;
            }
            tilName.setError(null);
            // Chosen rate is stored in the recipe; the real engine can re-render at this rate.
            recipe.setSampleRate(rates[1].contentEquals(dropRate.getText()) ? 48000 : 44100);
            boolean downloads = rgLocation.getCheckedRadioButtonId() == R.id.rbDownloads;
            sheet.dismiss();
            saveRemix(name, downloads);
        });
        sheet.show();
    }

    private void saveRemix(final String name, final boolean downloads) {
        final File source = remixFile;
        io.execute(() -> {
            try {
                ExportHelper.saveToDevice(getApplicationContext(), source, name, downloads);
                ui.post(() -> snack(getString(R.string.saved_format,
                        getString(downloads ? R.string.saved_downloads : R.string.saved_music))));
            } catch (Exception e) {
                ui.post(() -> snack(R.string.error_save));
            }
        });
    }

    // =====================================================================================
    // Helpers
    // =====================================================================================

    private void snack(int resId) {
        snack(getString(resId));
    }

    private void snack(@NonNull String message) {
        Snackbar.make(root, message, Snackbar.LENGTH_SHORT)
                .setAnchorView(btnPrimary.getVisibility() == View.VISIBLE ? btnPrimary : null)
                .show();
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            focus.clearFocus();
        }
    }
}
