package com.dupfilecleaner.android;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.dupfilecleaner.core.Format;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adaptörü: sonuç listesini ekrana basar.
 * (ADAPTER deseni: veri listesini RecyclerView'ın beklediği arayüze uyarlar.)
 */
public class FileAdapter extends RecyclerView.Adapter<FileAdapter.Holder> {

    /** Seçim değişince ekrandaki "X dosyayı temizle" yazısını güncellemek için */
    public interface OnSelectionChanged {
        void onChanged();
    }

    private final List<FileItem> items = new ArrayList<>();
    private final OnSelectionChanged listener;

    public FileAdapter(OnSelectionChanged listener) {
        this.listener = listener;
    }

    public void setItems(List<FileItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    public List<FileItem> getItems() {
        return items;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_file, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        FileItem item = items.get(position);
        boolean firstOfGroup = position == 0 || items.get(position - 1).groupNo != item.groupNo;

        if (firstOfGroup) {
            h.groupHeader.setVisibility(View.VISIBLE);
            h.groupHeader.setText("GRUP " + item.groupNo + " · " + item.groupSize + " aynı dosya · "
                    + Format.bytes(item.entry.getSize()) + " her biri");
        } else {
            h.groupHeader.setVisibility(View.GONE);
        }

        h.name.setText(item.entry.getFileName());
        File parent = item.entry.toPath().toFile().getParentFile();
        h.path.setText(parent == null ? "" : parent.getAbsolutePath());

        if (item.trashed) {
            h.badge.setText("Çöp kutusunda");
            h.badge.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.muted));
            h.name.setPaintFlags(h.name.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            h.badge.setText(item.keep ? "Kalacak" : "Kopya");
            h.badge.setTextColor(ContextCompat.getColor(h.itemView.getContext(),
                    item.keep ? R.color.accent_dark : R.color.copy));
            h.name.setPaintFlags(h.name.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        }

        // Önce dinleyiciyi kaldır: geri dönüştürülen (recycled) satırda yanlış tetiklenmesin
        h.check.setOnCheckedChangeListener(null);
        h.check.setChecked(item.checked);
        h.check.setEnabled(!item.trashed);
        h.check.setOnCheckedChangeListener((button, isChecked) -> {
            item.checked = isChecked;
            listener.onChanged();
        });
        h.rowBody.setOnClickListener(v -> {
            if (!item.trashed) h.check.toggle();
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView groupHeader;
        final View rowBody;
        final CheckBox check;
        final TextView name;
        final TextView path;
        final TextView badge;

        Holder(View v) {
            super(v);
            groupHeader = v.findViewById(R.id.groupHeader);
            rowBody = v.findViewById(R.id.rowBody);
            check = v.findViewById(R.id.check);
            name = v.findViewById(R.id.name);
            path = v.findViewById(R.id.path);
            badge = v.findViewById(R.id.badge);
        }
    }
}
