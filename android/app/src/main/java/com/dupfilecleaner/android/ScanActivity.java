package com.dupfilecleaner.android;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dupfilecleaner.core.DupFileCleaner;
import com.dupfilecleaner.core.Format;
import com.dupfilecleaner.core.api.ApiClient;
import com.dupfilecleaner.core.api.ApiException;
import com.dupfilecleaner.core.api.ScanReport;
import com.dupfilecleaner.core.api.Session;
import com.dupfilecleaner.core.clean.AppTrash;
import com.dupfilecleaner.core.clean.CleanResult;
import com.dupfilecleaner.core.clean.DeleteListener;
import com.dupfilecleaner.core.hash.HashStrategyFactory;
import com.dupfilecleaner.core.keep.KeepStrategyFactory;
import com.dupfilecleaner.core.model.DuplicateGroup;
import com.dupfilecleaner.core.model.FileEntry;
import com.dupfilecleaner.core.model.ScanOptions;
import com.dupfilecleaner.core.model.ScanResult;
import com.dupfilecleaner.core.progress.ScanListener;
import com.dupfilecleaner.core.progress.ScanPhase;
import com.dupfilecleaner.core.update.UpdateChecker;
import com.dupfilecleaner.core.update.UpdateDownloader;
import com.dupfilecleaner.core.update.UpdateInfo;
import com.dupfilecleaner.core.update.Version;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Tarama ekranı. Masaüstü uygulamasıyla AYNI core sınıflarını kullanır:
 * DupFileCleaner (Facade), ScanListener (Observer), KeepStrategy (Strategy)...
 * Sadece arayüz Android'e özel.
 */
public class ScanActivity extends AppCompatActivity {

    private static final int REQ_STORAGE = 42;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private SessionStore store;
    private Session session;
    private DupFileCleaner cleaner;

    private Spinner keepSpinner;
    private Button scanButton;
    private ProgressBar progress;
    private TextView phaseLabel;
    private TextView summary;
    private TextView status;
    private Button cleanButton;
    private Button undoButton;
    private Button emptyButton;
    private FileAdapter adapter;

    private final List<String> keepIds = KeepStrategyFactory.availableIds();
    private ScanResult lastResult;
    private boolean scanning;
    /** "Tüm dosyalara erişim" ayarına gönderildi; geri dönünce izin verildiyse tarama kendiliğinden başlar. */
    private boolean waitingForPermission;
    private final Deque<List<FileItem>> cleanedBatches = new ArrayDeque<>();

    /** Çöp kutusu ekranında bir dosya geri yüklendiyse ya da silindiyse listeyi ve "Geri al"ı günceller. */
    private final ActivityResultLauncher<Intent> trashScreen = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) onTrashChanged();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan);

        store = new SessionStore(this);
        boolean offline = getIntent().getBooleanExtra(LoginActivity.EXTRA_OFFLINE, false);
        session = offline ? null : store.getSession();

        // Android'de genel bir çöp kutusu olmadığı için uygulamanın kendi çöp kutusu kullanılır
        // (STRATEGY: masaüstünde aynı yere RecycleBinTrash verilir). Tarama bu klasörü atlar.
        File trashDir = TrashActivity.trashDir(this);
        cleaner = new DupFileCleaner(new AppTrash(trashDir.toPath()));

        keepSpinner = findViewById(R.id.keepSpinner);
        scanButton = findViewById(R.id.scanButton);
        progress = findViewById(R.id.progress);
        phaseLabel = findViewById(R.id.phaseLabel);
        summary = findViewById(R.id.summary);
        status = findViewById(R.id.status);
        cleanButton = findViewById(R.id.cleanButton);
        undoButton = findViewById(R.id.undoButton);
        emptyButton = findViewById(R.id.emptyButton);

        TextView userLabel = findViewById(R.id.userLabel);
        userLabel.setText(session != null
                ? "Giriş: " + session.getUsername() + " · sonuçlar panelinize gönderilir"
                : "Hesapsız mod · sonuçlar siteye gönderilmez");

        List<String> keepLabels = new ArrayList<>();
        for (String id : keepIds) keepLabels.add(KeepStrategyFactory.create(id).getDisplayName());
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, keepLabels);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        keepSpinner.setAdapter(spinnerAdapter);

        adapter = new FileAdapter(this::refreshButtons);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        scanButton.setOnClickListener(v -> {
            if (scanning) {
                cleaner.cancel();
                scanButton.setEnabled(false);
                scanButton.setText("Durduruluyor...");
            } else if (hasStoragePermission()) {
                startScan();
            } else {
                askStoragePermission();
            }
        });
        cleanButton.setOnClickListener(v -> confirmClean());
        undoButton.setOnClickListener(v -> undo());
        emptyButton.setOnClickListener(v -> confirmEmpty());

        refreshButtons();
        checkForUpdate();
    }

    /**
     * Arka planda siteye "yeni sürüm var mı?" diye sorar; varsa bir pencereyle haber verir.
     * İnternet yoksa ya da site uyuyorsa hiçbir şey göstermez.
     */
    private void checkForUpdate() {
        // Güncellemeler her zaman asıl siteden sorulur (test için başka sunucuya bağlanılmış olsa bile)
        UpdateChecker checker = new UpdateChecker(new ApiClient(getString(R.string.default_server_url)));
        executor.execute(() -> {
            UpdateInfo info = checker.check("ANDROID");
            if (info == null) return;
            main.post(() -> {
                if (isFinishing()) return;
                new AlertDialog.Builder(this)
                        .setTitle("Yeni sürüm mevcut")
                        .setMessage("DupFileCleaner " + info.getVersion() + " yayınlandı (sizdeki: "
                                + Version.CURRENT + "). Güncelle'ye basınca yeni sürüm indirilir ve kurulur; "
                                + "ayarlarınız korunur.")
                        .setPositiveButton("Güncelle", (d, w) -> downloadAndInstall(info))
                        .setNegativeButton("Sonra", null)
                        .show();
            });
        });
    }

    /**
     * Uygulama içinden güncelleme: yeni .apk dosyasını indirir ve Android'in kurulum ekranını açar.
     * Kullanıcı sadece "Güncelle"ye basar; tarayıcıya gidip dosya aramasına gerek kalmaz.
     * İlk seferde Android "bu uygulamadan yükleme yapılsın mı?" diye izin isteyebilir.
     */
    private void downloadAndInstall(UpdateInfo info) {
        AlertDialog progress = new AlertDialog.Builder(this)
                .setTitle("Güncelleniyor")
                .setMessage("Yeni sürüm indiriliyor...")
                .setCancelable(false)
                .show();
        File apk = new File(new File(getCacheDir(), "updates"), "DupFileCleaner.apk");
        executor.execute(() -> {
            try {
                UpdateDownloader.download(info.getDownloadUrl(), apk.toPath(), (done, total) -> {
                    if (total <= 0) return;
                    int percent = (int) (done * 100 / total);
                    main.post(() -> progress.setMessage("Yeni sürüm indiriliyor: %" + percent));
                });
                main.post(() -> {
                    progress.dismiss();
                    if (isFinishing()) return;
                    Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", apk);
                    Intent install = new Intent(Intent.ACTION_VIEW)
                            .setDataAndType(uri, "application/vnd.android.package-archive")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(install);
                });
            } catch (Exception e) {
                main.post(() -> {
                    progress.dismiss();
                    if (isFinishing()) return;
                    new AlertDialog.Builder(this)
                            .setTitle("Güncelleme indirilemedi")
                            .setMessage("İnternet bağlantınızı kontrol edin. Dosyayı tarayıcıdan da indirebilirsiniz.")
                            .setPositiveButton("Tarayıcıda aç", (d, w) ->
                                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(info.getDownloadUrl()))))
                            .setNegativeButton("Kapat", null)
                            .show();
                });
            }
        });
    }

    // ------------------------------------------------------------------ menü

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.scan_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_trash) {
            if (scanning) return true; // tarama sürerken çöp kutusu değişmesin
            trashScreen.launch(new Intent(this, TrashActivity.class));
            return true;
        }
        if (item.getItemId() == R.id.action_dashboard) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(store.getServerUrl() + "/dashboard.html")));
            return true;
        }
        if (item.getItemId() == R.id.action_logout) {
            store.clearSession();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ------------------------------------------------------------------ depolama izni

    private boolean hasStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        }
        return checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    private void askStoragePermission() {
        new AlertDialog.Builder(this)
                .setTitle("Dosya erişim izni gerekli")
                .setMessage("Kopya dosyaları bulup temizleyebilmek için uygulamanın telefonun dosyalarına "
                        + "erişmesi gerekiyor. Açılacak ekranda \"Tüm dosyalara erişime izin ver\" seçeneğini açın, "
                        + "sonra geri dönüp tekrar \"Telefonu tara\"ya dokunun.\n\n"
                        + "Dosyaların hiçbiri telefondan dışarı gönderilmez.")
                .setPositiveButton("İzin ver", (d, w) -> openPermissionScreen())
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private void openPermissionScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            waitingForPermission = true;
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            }
        } else {
            requestPermissions(new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_STORAGE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Ayarlardan "Tüm dosyalara erişim" verip geri dönünce tekrar dokunmaya gerek kalmasın
        if (waitingForPermission && hasStoragePermission()) {
            waitingForPermission = false;
            if (!scanning) startScan();
        }
    }

    /** Çöp kutusu ekranında değişiklik oldu: geri yüklenen dosyalar listede tekrar görünür. */
    private void onTrashChanged() {
        // Çöpteki dosyalar artık "Geri al"ın bildiği yerde olmayabilir
        cleaner.forgetUndo();
        cleanedBatches.clear();
        for (FileItem i : adapter.getItems()) {
            if (i.trashed && new File(i.entry.getPath()).exists()) i.trashed = false;
        }
        adapter.notifyDataSetChanged();
        status.setText("Çöp kutusu güncellendi.");
        refreshButtons();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_STORAGE && hasStoragePermission()) startScan();
    }

    // ------------------------------------------------------------------ tarama

    private void startScan() {
        String root = Environment.getExternalStorageDirectory().getAbsolutePath();
        ScanOptions options = ScanOptions.builder().addRoot(root).build();
        String keepId = keepIds.get(keepSpinner.getSelectedItemPosition());

        scanning = true;
        scanButton.setText("Durdur");
        progress.setVisibility(View.VISIBLE);
        progress.setIndeterminate(true);
        summary.setText("");
        status.setText("");
        adapter.setItems(new ArrayList<>());
        cleanedBatches.clear();
        refreshButtons();

        executor.execute(() -> {
            ScanResult result = cleaner.scan(options, HashStrategyFactory.create(HashStrategyFactory.SHA256),
                    KeepStrategyFactory.create(keepId), new UiListener());
            main.post(() -> onScanFinished(result));
        });
    }

    private void onScanFinished(ScanResult result) {
        lastResult = result;
        scanning = false;
        scanButton.setEnabled(true);
        scanButton.setText("Tekrar tara");
        progress.setVisibility(View.GONE);

        List<FileItem> items = new ArrayList<>();
        int groupNo = 0;
        for (DuplicateGroup g : result.getGroups()) {
            groupNo++;
            int size = g.getFiles().size();
            items.add(new FileItem(g.getKeep(), groupNo, size, true));
            for (FileEntry f : g.getRemovable()) items.add(new FileItem(f, groupNo, size, false));
        }
        adapter.setItems(items);

        phaseLabel.setText((result.isCancelled() ? "Durduruldu" : "Tamamlandı") + " · "
                + Format.count(result.getScannedFileCount()) + " dosya · " + Format.duration(result.getDurationMs()));
        if (result.getGroups().isEmpty()) {
            summary.setText("Kopya dosya bulunamadı 🎉");
        } else {
            summary.setText(result.getGroups().size() + " grup · " + result.getDuplicateFileCount() + " kopya · "
                    + Format.bytes(result.getWastedBytes()) + " kazanılabilir");
        }
        refreshButtons();
    }

    /** OBSERVER: core'dan gelen ilerlemeyi ekrana taşır (en fazla saniyede ~10 kez). */
    private class UiListener implements ScanListener {
        private volatile ScanPhase phase = ScanPhase.COLLECTING;
        private long lastUpdate;

        @Override
        public void onPhaseChanged(ScanPhase newPhase) {
            phase = newPhase;
            lastUpdate = 0;
            main.post(() -> {
                phaseLabel.setText(newPhase.getLabel());
                progress.setIndeterminate(newPhase == ScanPhase.COLLECTING);
            });
        }

        @Override
        public void onProgress(long done, long total) {
            long now = System.currentTimeMillis();
            if (now - lastUpdate < 100 && done != total) return;
            lastUpdate = now;
            ScanPhase current = phase;
            main.post(() -> {
                if (total > 0) {
                    progress.setIndeterminate(false);
                    progress.setProgress((int) (done * 1000 / total));
                    phaseLabel.setText(current.getLabel() + " · " + Format.count(done) + " / " + Format.count(total));
                } else {
                    phaseLabel.setText(current.getLabel() + " · " + Format.count(done) + " dosya");
                }
            });
        }
    }

    // ------------------------------------------------------------------ temizleme

    private void confirmClean() {
        int count = 0;
        long bytes = 0;
        for (FileItem i : adapter.getItems()) {
            if (i.checked && !i.trashed) {
                count++;
                bytes += i.entry.getSize();
            }
        }
        if (count == 0) return;

        new AlertDialog.Builder(this)
                .setTitle("Kopyalar temizlensin mi?")
                .setMessage(count + " dosya (" + Format.bytes(bytes) + ") çöp kutusuna taşınacak. "
                        + "\"Geri al\" ile eski yerlerine dönebilir. Her gruptan en az bir dosya mutlaka kalır.")
                .setPositiveButton("Temizle", (d, w) -> clean())
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    private void clean() {
        List<FileEntry> entries = new ArrayList<>();
        Map<String, FileItem> byPath = new HashMap<>();
        for (FileItem i : adapter.getItems()) {
            if (i.checked && !i.trashed) {
                entries.add(i.entry);
                byPath.put(i.entry.getPath(), i);
            }
        }
        List<DuplicateGroup> groups = lastResult.getGroups();
        setFooterEnabled(false);
        scanButton.setEnabled(false);
        status.setText("");
        progress.setVisibility(View.VISIBLE);
        progress.setIndeterminate(false);
        progress.setProgress(0);
        phaseLabel.setText("Siliniyor: 0 / " + entries.size());

        // OBSERVER: her dosya silindiğinde ilerleme çubuğu ve listedeki satır anında güncellenir
        DeleteListener listener = new DeleteListener() {
            private long lastUpdate;

            @Override
            public void onFileDone(FileEntry file, boolean success, int done, int total) {
                FileItem item = byPath.get(file.getPath());
                long now = System.currentTimeMillis();
                boolean refreshCounter = done == total || now - lastUpdate >= 50;
                if (refreshCounter) lastUpdate = now;
                main.post(() -> {
                    if (success && item != null) {
                        item.trashed = true;
                        item.checked = false;
                        int index = adapter.getItems().indexOf(item);
                        if (index >= 0) adapter.notifyItemChanged(index);
                    }
                    if (refreshCounter) {
                        progress.setProgress(done * 1000 / total);
                        phaseLabel.setText("Siliniyor: " + done + " / " + total + "  " + file.getFileName());
                    }
                });
            }
        };

        executor.execute(() -> {
            CleanResult result = cleaner.clean(groups, entries, listener);
            notifyMediaStore(result.getMovedPaths());
            main.post(() -> {
                progress.setVisibility(View.GONE);
                scanButton.setEnabled(true);
                phaseLabel.setText("Temizlik tamamlandı");
                showCleanSummary(result);
                List<FileItem> batch = new ArrayList<>();
                for (String path : result.getMovedPaths()) {
                    FileItem item = byPath.get(path);
                    if (item != null) {
                        item.trashed = true;
                        item.checked = false;
                        batch.add(item);
                    }
                }
                if (!batch.isEmpty()) cleanedBatches.push(batch);
                for (FileItem i : byPath.values()) if (!i.trashed) i.checked = false;
                adapter.notifyDataSetChanged();

                String text = result.getMovedCount() + " kopya çöp kutusuna taşındı ("
                        + Format.bytes(result.getMovedBytes()) + ").";
                if (!result.getFailures().isEmpty()) text += " " + result.getFailures().size() + " dosya taşınamadı.";
                status.setText(text);
                setFooterEnabled(true);
                refreshButtons();
                sendReport(result);
            });
        });
    }

    /** İşlem bitince kısa bir özet gösterir; silinemeyen dosya varsa nedenini yazar. */
    private void showCleanSummary(CleanResult result) {
        StringBuilder text = new StringBuilder();
        text.append(result.getMovedCount()).append(" kopya çöp kutusuna taşındı, ")
            .append(Format.bytes(result.getMovedBytes())).append(" yer açılacak.\n\n")
            .append("Fikrinizi değiştirirseniz \"Geri al\"a dokunun. Yer açmak için \"Çöp kutusunu boşalt\"ı kullanın.");
        if (!result.getFailures().isEmpty()) {
            text.append("\n\n").append(result.getFailures().size()).append(" dosya silinemedi:");
            int shown = 0;
            for (String f : result.getFailures()) {
                if (shown++ == 5) {
                    text.append("\n... ve ").append(result.getFailures().size() - 5).append(" dosya daha");
                    break;
                }
                text.append("\n• ").append(f);
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(result.getMovedCount() > 0 ? "Temizlik tamamlandı" : "Hiçbir dosya silinemedi")
                .setMessage(text.toString())
                .setPositiveButton("Tamam", null)
                .show();
    }

    private void undo() {
        if (!cleaner.canUndo()) return;
        List<FileItem> batch = cleanedBatches.poll();
        executor.execute(() -> {
            cleaner.undoLast();
            List<String> paths = new ArrayList<>();
            if (batch != null) for (FileItem i : batch) paths.add(i.entry.getPath());
            notifyMediaStore(paths);
            main.post(() -> {
                if (batch != null) for (FileItem i : batch) i.trashed = false;
                adapter.notifyDataSetChanged();
                status.setText("Son temizleme geri alındı.");
                refreshButtons();
            });
        });
    }

    private void confirmEmpty() {
        long size = cleaner.getTrashSize();
        if (size == 0) {
            status.setText("Çöp kutusu zaten boş.");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Çöp kutusu boşaltılsın mı?")
                .setMessage("Çöp kutusundaki dosyalar KALICI olarak silinecek ve " + Format.bytes(size)
                        + " yer açılacak. Bu işlem geri alınamaz.")
                .setPositiveButton("Boşalt", (d, w) -> executor.execute(() -> {
                    String text;
                    try {
                        text = "Çöp kutusu boşaltıldı, " + Format.bytes(cleaner.emptyTrash()) + " yer açıldı.";
                    } catch (IOException e) {
                        text = "Çöp kutusu boşaltılamadı: " + e.getMessage();
                    }
                    String finalText = text;
                    main.post(() -> {
                        cleanedBatches.clear();
                        status.setText(finalText);
                        refreshButtons();
                    });
                }))
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    /** Galeri uygulaması taşınan/geri gelen dosyaları doğru göstersin diye Android'e haber ver. */
    private void notifyMediaStore(List<String> paths) {
        if (paths.isEmpty()) return;
        MediaScannerConnection.scanFile(this, paths.toArray(new String[0]), null, null);
    }

    private void sendReport(CleanResult clean) {
        if (session == null || clean.getMovedCount() == 0) return;

        ScanReport report = new ScanReport();
        report.deviceName = Build.MANUFACTURER + " " + Build.MODEL;
        report.platform = "ANDROID";
        report.scannedFiles = lastResult.getScannedFileCount();
        report.duplicateGroups = lastResult.getGroups().size();
        report.duplicateFiles = lastResult.getDuplicateFileCount();
        report.deletedFiles = clean.getMovedCount();
        report.freedBytes = clean.getMovedBytes();
        report.durationMs = lastResult.getDurationMs();

        ApiClient client = new ApiClient(store.getServerUrl());
        executor.execute(() -> {
            String text;
            try {
                client.sendReport(session, report);
                text = " Sonuç panelinize gönderildi ✓";
            } catch (ApiException e) {
                text = e.getStatus() == 401
                        ? " Oturum süresi dolmuş; rapor gönderilemedi, tekrar giriş yapın."
                        : " Rapor gönderilemedi: " + e.getMessage();
            }
            String finalText = text;
            main.post(() -> status.append(finalText));
        });
    }

    // ------------------------------------------------------------------ yardımcılar

    private void refreshButtons() {
        int count = 0;
        long bytes = 0;
        for (FileItem i : adapter.getItems()) {
            if (i.checked && !i.trashed) {
                count++;
                bytes += i.entry.getSize();
            }
        }
        cleanButton.setText(count == 0 ? "Seçilenleri temizle"
                : count + " dosyayı temizle (" + Format.bytes(bytes) + ")");
        cleanButton.setEnabled(!scanning && count > 0);
        undoButton.setEnabled(!scanning && cleaner.canUndo());
        emptyButton.setEnabled(!scanning);
    }

    private void setFooterEnabled(boolean enabled) {
        cleanButton.setEnabled(enabled);
        undoButton.setEnabled(enabled);
        emptyButton.setEnabled(enabled);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cleaner.cancel();
        executor.shutdownNow();
    }
}
