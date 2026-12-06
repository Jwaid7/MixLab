package com.csci410.mixlab.ui;

import android.content.Context;
import android.content.res.TypedArray;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.csci410.mixlab.R;
import com.csci410.mixlab.model.TrackInfo;
import com.csci410.mixlab.util.TimeUtil;

/**
 * Compound view for one deck: tag (DECK A / DECK B), Change button, title, artist,
 * waveform and analysis stats. Used twice on panel 1 (pink = A, cyan = B).
 * Decks are labelled with text, not only with colour (accessibility).
 */
public class DeckCardView extends LinearLayout {

    private final TextView txtTag;
    private final TextView txtTitle;
    private final TextView txtArtist;
    private final TextView txtStats;
    private final View btnChange;
    private final WaveformView wave;

    public DeckCardView(Context context) { this(context, null); }

    public DeckCardView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        int pad = (int) (16 * context.getResources().getDisplayMetrics().density);
        setPadding(pad, pad / 2, pad, pad);
        LayoutInflater.from(context).inflate(R.layout.view_deck_card, this, true);

        txtTag = findViewById(R.id.txtDeckTag);
        txtTitle = findViewById(R.id.txtTrackTitle);
        txtArtist = findViewById(R.id.txtTrackArtist);
        txtStats = findViewById(R.id.txtTrackStats);
        btnChange = findViewById(R.id.btnChange);
        wave = findViewById(R.id.waveDeck);

        String label = "A";
        int accent = ContextCompat.getColor(context, R.color.deck_a);
        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.DeckCardView);
            String l = a.getString(R.styleable.DeckCardView_deckLabel);
            if (l != null) label = l;
            accent = a.getColor(R.styleable.DeckCardView_deckAccent, accent);
            a.recycle();
        }
        txtTag.setText(context.getString(R.string.deck_tag_format, label));
        txtTag.setTextColor(accent);
        wave.setColors(accent, accent);
        btnChange.setContentDescription(context.getString(R.string.change) + " " + txtTag.getText());
        showEmpty();
    }

    public void setOnChangeClickListener(OnClickListener l) {
        btnChange.setOnClickListener(l);
    }

    public void showEmpty() {
        txtTitle.setText(R.string.no_song);
        txtArtist.setText(R.string.no_song_hint);
        txtStats.setText("");
        wave.setAmplitudes(null);
    }

    /** Shows the song; if it has been analyzed also shows BPM / key / energy and the waveform. */
    public void setTrack(TrackInfo t) {
        txtTitle.setText(t.getTitle());
        txtArtist.setText(getContext().getString(R.string.artist_duration_format,
                t.getArtist(), TimeUtil.format(t.getDurationMs())));
        if (t.isAnalyzed()) {
            txtStats.setText(getContext().getString(R.string.stats_format,
                    t.getBpm(), t.getKey(), t.getEnergy()));
            wave.setAmplitudes(t.getWaveform());
        } else {
            txtStats.setText(R.string.ready_to_analyze);
            wave.setAmplitudes(null);
        }
    }

    public WaveformView getWaveform() { return wave; }

    // Several instances share the same child ids, so only save this view's own state.
    @Override
    protected void dispatchSaveInstanceState(SparseArray<Parcelable> container) {
        dispatchFreezeSelfOnly(container);
    }

    @Override
    protected void dispatchRestoreInstanceState(SparseArray<Parcelable> container) {
        dispatchThawSelfOnly(container);
    }
}
