package com.dupfilecleaner.android;

import android.content.Context;
import android.media.MediaScannerConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dupfilecleaner.core.Format;
import com.dupfilecleaner.core.clean.AppTrash;
import com.dupfilecleaner.core.clean.TrashItem;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Çöp kutusu ekranı: uygulamanın çöp kutusundaki dosyaları listeler.
 * Her dosya tek tek eski yerine geri yüklenebilir ya da kalıcı olarak silinebilir.
 * Bir değişiklik olursa tarama ekranına haber verilir (RESULT_OK), o da "Geri al"ı kapatır.
 */
public class TrashActivity extends AppCompatActivity {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("d MMM yyyy HH:mm", new Locale("tr"));

    private AppTrash trash;
    private TrashAdapter adapter;
    private TextView summary;
    private TextView emptyLabel;
    private Button emptyButton;

    /** Çöp kutusu klasörü: tarama ekranı da aynı klasörü kullanır. */
    static File trashDir(Context context) {
        return new File(context.getExternalFilesDir(null), "trash");
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trash);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Çöp kutusu");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        trash = new AppTrash(trashDir(this).toPath());
        summary = findViewById(R.id.trashSummary);
        emptyLabel = findViewById(R.id.trashEmptyLabel);
        emptyButton = findViewById(R.id.trashEmptyButton);

        adapter = new TrashAdapter();
        RecyclerView list = findViewById(R.id.trashList);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        emptyButton.setOnClickListener(v -> confirmEmptyAll());
        reload();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void reload() {
        executor.execute(() -> {
            List<TrashItem> items = trash.list();
            long total = 0;
            for (TrashItem i : items) total += i.getSize();
            long finalTotal = total;
            main.post(() -> {
                adapter.setItems(items);
                boolean empty = items.isEmpty();
                summary.setText(empty ? "Çöp kutusu boş."
                        : items.size() + " dosya · " + Format.bytes(finalTotal));
                emptyLabel.setVisibility(empty ? View.VISIBLE : View.GONE);
                emptyButton.setEnabled(!empty);
            });
        });
    }

    private void restore(TrashItem item) {
        executor.execute(() -> {
            String message;
            try {
                trash.restore(item);
                MediaScannerConnection.scanFile(this, new String[]{item.getOriginalPath().toString()}, null, null);
                message = item.getFileName() + " eski yerine geri yüklendi.";
            } catch (IOException e) {
                message = "Geri yüklenemedi: " + e.getMessage();
            }
            String finalMessage = message;
            main.post(() -> {
                setResult(RESULT_OK);
                showMessage(finalMessage);
                reload();
            });
        });
    }

    private void confirmDelete(TrashItem item) {
        new AlertDialog.Builder(this)
                .setTitle("Kalıcı olarak silinsin mi?")
                .setMessage(item.getFileName() + " (" + Format.bytes(item.getSize()) + ") kalıcı olarak silinecek. "
                        + "Bu işlem geri alınamaz.")
                .setPositiveButton("Sil", (d, w) -> executor.execute(() -> {
                    String message;
                    try {
                        message = Format.bytes(trash.delete(item)) + " yer açıldı.";
                    } catch (IOException e) {
                        message = "Silinemedi: " + e.getMessage();
                    }
                    String finalMessage = message;
                    main.post(() -> {
                        setResult(RESULT_OK);
                        showMessage(finalMessage);
                        reload();
                    });
                }))
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private void confirmEmptyAll() {
        long size = trash.sizeBytes();
        new AlertDialog.Builder(this)
                .setTitle("Çöp kutusu boşaltılsın mı?")
                .setMessage("Çöp kutusundaki bütün dosyalar KALICI olarak silinecek ve " + Format.bytes(size)
                        + " yer açılacak. Bu işlem geri alınamaz.")
                .setPositiveButton("Boşalt", (d, w) -> executor.execute(() -> {
                    String message;
                    try {
                        message = "Çöp kutusu boşaltıldı, " + Format.bytes(trash.empty()) + " yer açıldı.";
                    } catch (IOException e) {
                        message = "Çöp kutusu boşaltılamadı: " + e.getMessage();
                    }
                    String finalMessage = message;
                    main.post(() -> {
                        setResult(RESULT_OK);
                        showMessage(finalMessage);
                        reload();
                    });
                }))
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private void showMessage(String message) {
        if (isFinishing()) return;
        new AlertDialog.Builder(this).setMessage(message).setPositiveButton("Tamam", null).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    // ------------------------------------------------------------------ liste

    /** ADAPTER deseni: çöpteki dosyaları RecyclerView'ın beklediği arayüze uyarlar. */
    private class TrashAdapter extends RecyclerView.Adapter<TrashAdapter.Holder> {

        private final List<TrashItem> items = new ArrayList<>();

        void setItems(List<TrashItem> newItems) {
            items.clear();
            items.addAll(newItems);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_trash, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            TrashItem item = items.get(position);
            h.name.setText(item.getFileName());
            Path original = item.getOriginalPath();
            Path folder = original != null ? original.getParent() : null;
            h.folder.setText(folder != null ? "Eski yeri: " + folder : "Eski yeri bilinmiyor (eski sürümde silinmiş)");
            String date = item.getDeletedAt() > 0 ? " · " + dateFormat.format(new Date(item.getDeletedAt())) : "";
            h.info.setText(Format.bytes(item.getSize()) + date);
            h.restore.setEnabled(item.canRestore());
            h.restore.setOnClickListener(v -> restore(item));
            h.delete.setOnClickListener(v -> confirmDelete(item));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final TextView name;
            final TextView folder;
            final TextView info;
            final Button restore;
            final Button delete;

            Holder(View v) {
                super(v);
                name = v.findViewById(R.id.trashName);
                folder = v.findViewById(R.id.trashFolder);
                info = v.findViewById(R.id.trashInfo);
                restore = v.findViewById(R.id.trashRestore);
                delete = v.findViewById(R.id.trashDelete);
            }
        }
    }
}
