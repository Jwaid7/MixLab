package com.csci410.mixlab.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.csci410.mixlab.R;
import com.csci410.mixlab.model.StyleOption;

import java.util.ArrayList;
import java.util.List;

/** Single-choice list of AI-ranked remix styles (radio buttons inside tappable cards). */
public class StyleAdapter extends RecyclerView.Adapter<StyleAdapter.Holder> {

    public interface OnStyleSelectedListener {
        void onStyleSelected(StyleOption option);
    }

    private final List<StyleOption> items = new ArrayList<>();
    private int selected = 0;
    private OnStyleSelectedListener listener;

    public void setOnStyleSelectedListener(OnStyleSelectedListener l) { listener = l; }

    /** Replaces the list and selects the best match (the first item). */
    public void submit(List<StyleOption> options) {
        items.clear();
        items.addAll(options);
        selected = items.isEmpty() ? RecyclerView.NO_POSITION : 0;
        notifyDataSetChanged();
        if (listener != null && selected != RecyclerView.NO_POSITION) {
            listener.onStyleSelected(items.get(selected));
        }
    }

    @Nullable
    public StyleOption getSelected() {
        return (selected >= 0 && selected < items.size()) ? items.get(selected) : null;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_style_card, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        StyleOption o = items.get(position);
        boolean isSelected = position == selected;
        h.name.setText(o.getName());
        h.desc.setText(o.getDescription());
        h.match.setText(h.itemView.getContext().getString(R.string.style_match_format, o.getMatchPercent()));
        h.radio.setChecked(isSelected);
        h.itemView.setSelected(isSelected);
        h.itemView.setContentDescription(h.itemView.getContext().getString(
                R.string.style_card_desc_format, o.getName(), o.getDescription(), o.getMatchPercent()));

        h.itemView.setOnClickListener(v -> {
            int pos = h.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION || pos == selected) return;
            int old = selected;
            selected = pos;
            notifyItemChanged(old);
            notifyItemChanged(selected);
            if (listener != null) listener.onStyleSelected(items.get(selected));
        });
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class Holder extends RecyclerView.ViewHolder {
        final RadioButton radio;
        final TextView name;
        final TextView desc;
        final TextView match;

        Holder(@NonNull View v) {
            super(v);
            radio = v.findViewById(R.id.radioStyle);
            name = v.findViewById(R.id.txtStyleName);
            desc = v.findViewById(R.id.txtStyleDesc);
            match = v.findViewById(R.id.txtStyleMatch);
        }
    }
}
