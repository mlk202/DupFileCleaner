package com.dupfilecleaner.desktop.view;

import com.dupfilecleaner.core.DupFileCleaner;
import com.dupfilecleaner.core.Format;
import com.dupfilecleaner.core.api.ApiClient;
import com.dupfilecleaner.core.api.ApiException;
import com.dupfilecleaner.core.api.ScanReport;
import com.dupfilecleaner.core.api.Session;
import com.dupfilecleaner.core.clean.AppTrash;
import com.dupfilecleaner.core.clean.CleanResult;
import com.dupfilecleaner.core.clean.DeleteListener;
import com.dupfilecleaner.core.clean.TrashStrategy;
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
import com.dupfilecleaner.desktop.DesktopApp;
import com.dupfilecleaner.desktop.util.AppConfig;
import com.dupfilecleaner.desktop.util.MacUpdater;
import com.dupfilecleaner.desktop.util.RecycleBinTrash;
import com.dupfilecleaner.desktop.util.SystemInfo;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Ana ekran.
 *   Sol: taranacak yerler, ayarlar, tarama butonu ve ilerleme
 *   Orta: bulunan kopyaların tablosu (silinecekler işaretli)
 *   Alt: seçilenleri sil (Geri Dönüşüm Kutusu) / geri al ve çöpü boşalt (uygulama çöp kutusu varsa)
 *
 * Tüm iş mantığı core modülündeki DupFileCleaner (Facade) sınıfında;
 * bu sınıf sadece ekranı yönetir.
 */
public class MainView {

    /** Tutma stratejisi kimliği -> ekranda görünen ad */
    private static final Map<String, String> KEEP_LABELS = new LinkedHashMap<>();
    /** Ekranda görünen ad -> en küçük dosya boyutu */
    private static final Map<String, Long> SIZE_LIMITS = new LinkedHashMap<>();
    private static final String TYPE_PERSONAL = "Kişisel dosyalar (önerilen)";
    private static final String TYPE_ALL = "Tüm dosya türleri";

    static {
        for (String id : KeepStrategyFactory.availableIds()) {
            KEEP_LABELS.put(id, KeepStrategyFactory.create(id).getDisplayName());
        }
        SIZE_LIMITS.put("1 KB'tan büyükler (önerilen)", 1024L);
        SIZE_LIMITS.put("100 KB'tan büyükler", 100L * 1024);
        SIZE_LIMITS.put("1 MB'tan büyükler (daha hızlı)", 1024L * 1024);
    }

    private final DesktopApp app;
    private final AppConfig config;
    private final Session session;
    private final DupFileCleaner cleaner;

    private final BorderPane root = new BorderPane();

    // Sol panel
    private final ObservableList<String> roots = FXCollections.observableArrayList();
    private final ListView<String> rootList = new ListView<>(roots);
    private final ComboBox<String> keepBox = new ComboBox<>();
    private final ComboBox<String> sizeBox = new ComboBox<>();
    private final ComboBox<String> typeBox = new ComboBox<>();
    private final Button scanButton = new Button("Taramayı başlat");
    private final ProgressBar progress = new ProgressBar(0);
    private final Label phaseLabel = new Label("Hazır");
    private final Label countLabel = new Label();

    // Orta panel
    private final ObservableList<FileRow> rows = FXCollections.observableArrayList();
    private final TableView<FileRow> table = new TableView<>(rows);
    private final Label summaryLabel = new Label("Taramayı başlatınca kopyalar burada listelenecek.");

    // Alt panel
    private final Button cleanButton = new Button("Seçilenleri sil");
    private final Button undoButton = new Button("Geri al");
    private final Button emptyButton = new Button("Çöp kutusunu boşalt");
    private final Label statusLabel = new Label();
    // Yeni sürüm varsa üstte görünen şerit
    private final HBox updateBanner = new HBox(12);
    // Silme sırasında görünen ilerleme göstergesi
    private final ProgressBar deleteProgress = new ProgressBar(0);
    private final Label deleteLabel = new Label();
    private final VBox deleteBox = new VBox(6);

    private ScanResult lastResult;
    private boolean scanning;
    /** Toplu seçim yapılırken her kutu için ayrı ayrı yeniden hesaplama yapılmasın */
    private boolean bulkUpdate;
    /** Uygulama çöp kutusunun boyutu (diski her seferinde okumamak için saklanır) */
    private long trashSize;
    /** Silinen dosyalar nereye gidecek: Geri Dönüşüm Kutusu ya da uygulama çöp kutusu */
    private final TrashStrategy trash;
    /** Her temizleme işleminde taşınan satırlar; "Geri al" en sonuncuyu geri getirir. */
    private final Deque<List<FileRow>> cleanedBatches = new ArrayDeque<>();

    public MainView(DesktopApp app, AppConfig config, Session session) {
        this.app = app;
        this.config = config;
        this.session = session;
        // STRATEGY seçimi: sistem çöp kutusu varsa onu, yoksa uygulamanın kendi çöp kutusunu kullan
        this.trash = RecycleBinTrash.isAvailable() ? new RecycleBinTrash() : new AppTrash(config.getTrashDir());
        this.cleaner = new DupFileCleaner(trash);
        this.trashSize = cleaner.getTrashSize();
        build();
        refreshButtons();
        checkForUpdate();
    }

    public Parent getRoot() {
        return root;
    }

    // ------------------------------------------------------------------ arayüz kurulumu

    private void build() {
        root.setTop(new VBox(buildHeader(), updateBanner));
        updateBanner.setVisible(false);
        updateBanner.setManaged(false);
        root.setLeft(buildSidebar());
        root.setCenter(buildResults());
        root.setBottom(buildFooter());
        root.getStyleClass().add("main-root");
    }

    private Parent buildHeader() {
        Label brandName = new Label("DupFileCleaner");
        brandName.getStyleClass().add("brand");
        HBox brand = new HBox(10, Logo.create(28), brandName);
        brand.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(12, brand, spacer);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("header");

        if (session != null) {
            Label user = new Label("👤 " + session.getUsername());
            user.getStyleClass().add("header-text");
            Button panel = new Button("Panelim");
            panel.getStyleClass().add("header-button");
            panel.setOnAction(e -> app.openInBrowser(config.getServerUrl() + "/dashboard.html"));
            Button logout = new Button("Çıkış");
            logout.getStyleClass().add("header-button");
            logout.setOnAction(e -> app.logout());
            header.getChildren().addAll(user, panel, logout);
        } else {
            Label offline = new Label("Hesapsız mod: sonuçlar siteye gönderilmez");
            offline.getStyleClass().add("header-text");
            Button login = new Button("Giriş yap");
            login.getStyleClass().add("header-button");
            login.setOnAction(e -> app.showLogin());
            header.getChildren().addAll(offline, login);
        }
        return header;
    }

    private Parent buildSidebar() {
        roots.add(SystemInfo.userHome());
        rootList.setPrefHeight(150);

        Button addFolder = new Button("Klasör ekle");
        addFolder.setOnAction(e -> {
            DirectoryChooser chooser = new DirectoryChooser();
            chooser.setTitle("Taranacak klasörü seç");
            File dir = chooser.showDialog(root.getScene().getWindow());
            if (dir != null && !roots.contains(dir.getAbsolutePath())) roots.add(dir.getAbsolutePath());
        });

        Button wholePc = new Button("Tüm bilgisayar");
        wholePc.setOnAction(e -> roots.setAll(SystemInfo.allDrives()));

        Button remove = new Button("Kaldır");
        remove.setOnAction(e -> {
            String selected = rootList.getSelectionModel().getSelectedItem();
            if (selected != null) roots.remove(selected);
        });

        HBox folderButtons = new HBox(6, addFolder, wholePc, remove);

        keepBox.getItems().addAll(KEEP_LABELS.values());
        keepBox.getSelectionModel().selectFirst();
        keepBox.setMaxWidth(Double.MAX_VALUE);

        // Varsayılan: sadece kişisel dosyalar. Programlar ve oyunlar çalışmak için
        // aynı dosyanın kopyalarına ihtiyaç duyar; onların dosyaları taranmaz.
        typeBox.getItems().addAll(TYPE_PERSONAL, TYPE_ALL);
        typeBox.getSelectionModel().selectFirst();
        typeBox.setMaxWidth(Double.MAX_VALUE);
        typeBox.setOnAction(e -> {
            if (TYPE_ALL.equals(typeBox.getValue()) && !confirmAllTypes()) {
                typeBox.getSelectionModel().select(TYPE_PERSONAL);
            }
        });

        sizeBox.getItems().addAll(SIZE_LIMITS.keySet());
        sizeBox.getSelectionModel().selectFirst();
        sizeBox.setMaxWidth(Double.MAX_VALUE);

        scanButton.getStyleClass().add("primary");
        scanButton.setMaxWidth(Double.MAX_VALUE);
        scanButton.setOnAction(e -> {
            if (scanning) {
                cleaner.cancel();
                scanButton.setText("Durduruluyor...");
                scanButton.setDisable(true);
            } else {
                startScan();
            }
        });

        progress.setMaxWidth(Double.MAX_VALUE);
        phaseLabel.getStyleClass().add("phase");
        countLabel.getStyleClass().add("muted");

        Label keepHint = new Label("Tablodan istediğin dosyayı ayrıca seçebilirsin.");
        keepHint.getStyleClass().add("hint");
        keepHint.setWrapText(true);
        keepHint.setMaxWidth(Double.MAX_VALUE);
        keepHint.setMinHeight(Region.USE_PREF_SIZE);

        Label safety = new Label("Sistem ve program klasörleri taranmaz.");
        safety.setWrapText(true);
        // Uzun yazı "..." ile kesilmesin, alt satıra geçsin
        safety.setMaxWidth(Double.MAX_VALUE);
        safety.setMinHeight(Region.USE_PREF_SIZE);
        safety.getStyleClass().add("hint");

        VBox side = new VBox(8,
                section("Taranacak yerler"), rootList, folderButtons,
                section("Kopyalardan hangisi kalsın?"), keepBox, keepHint,
                section("Taranacak dosyalar"), typeBox, sizeBox,
                spacer(8), scanButton, progress, phaseLabel, countLabel,
                spacer(4), safety);
        side.setPadding(new Insets(20));
        side.setPrefWidth(330);
        side.getStyleClass().add("sidebar");
        return side;
    }

    private Parent buildResults() {
        table.setEditable(true);
        table.setPlaceholder(new Label("Henüz sonuç yok"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<FileRow, Boolean> deleteCol = new TableColumn<>("Sil");
        deleteCol.setCellValueFactory(c -> c.getValue().deleteProperty());
        deleteCol.setCellFactory(CheckBoxTableCell.forTableColumn(deleteCol));
        deleteCol.setEditable(true);
        deleteCol.setPrefWidth(50);
        deleteCol.setMaxWidth(60);

        TableColumn<FileRow, String> groupCol = new TableColumn<>("Grup");
        groupCol.setCellValueFactory(c -> new SimpleStringProperty("#" + c.getValue().getGroupNo()));
        groupCol.setPrefWidth(60);
        groupCol.setMaxWidth(70);

        TableColumn<FileRow, String> nameCol = new TableColumn<>("Dosya");
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEntry().getFileName()));
        nameCol.setPrefWidth(200);

        TableColumn<FileRow, String> folderCol = new TableColumn<>("Klasör");
        folderCol.setCellValueFactory(c -> {
            File parent = c.getValue().getEntry().toPath().toFile().getParentFile();
            return new SimpleStringProperty(parent == null ? "" : parent.getAbsolutePath());
        });
        folderCol.setPrefWidth(330);

        TableColumn<FileRow, String> sizeCol = new TableColumn<>("Boyut");
        sizeCol.setCellValueFactory(c -> new SimpleStringProperty(Format.bytes(c.getValue().getEntry().getSize())));
        sizeCol.setPrefWidth(90);

        SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy HH:mm");
        TableColumn<FileRow, String> dateCol = new TableColumn<>("Değiştirilme");
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(
                dateFormat.format(new Date(c.getValue().getEntry().getLastModified()))));
        dateCol.setPrefWidth(130);

        TableColumn<FileRow, String> statusCol = new TableColumn<>("Durum");
        statusCol.setCellValueFactory(c -> c.getValue().statusProperty());
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("status-keep", "status-copy", "status-trashed");
                if (empty || item == null) {
                    setText(null);
                    return;
                }
                setText(item);
                if (item.equals("Kalacak")) getStyleClass().add("status-keep");
                else if (item.equals("Silindi")) getStyleClass().add("status-trashed");
                else getStyleClass().add("status-copy");
            }
        });
        statusCol.setPrefWidth(110);

        table.getColumns().add(deleteCol);
        table.getColumns().add(groupCol);
        table.getColumns().add(nameCol);
        table.getColumns().add(folderCol);
        table.getColumns().add(sizeCol);
        table.getColumns().add(dateCol);
        table.getColumns().add(statusCol);

        // Grupları görsel olarak ayırmak için satırları dönüşümlü renklendir;
        // çift tıklayınca dosyanın bulunduğu klasörü aç.
        table.setRowFactory(tv -> {
            TableRow<FileRow> row = new TableRow<>() {
                @Override
                protected void updateItem(FileRow item, boolean empty) {
                    super.updateItem(item, empty);
                    getStyleClass().removeAll("group-odd", "group-even", "row-trashed");
                    if (!empty && item != null) {
                        getStyleClass().add(item.getGroupNo() % 2 == 0 ? "group-even" : "group-odd");
                        if (item.isTrashed()) getStyleClass().add("row-trashed");
                    }
                }
            };
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) openFolder(row.getItem());
            });
            return row;
        });

        Button selectAll = new Button("Tüm kopyaları seç");
        selectAll.setOnAction(e -> {
            bulkUpdate = true;
            for (FileRow r : rows) if (!r.isKeep() && !r.isTrashed()) r.deleteProperty().set(true);
            bulkUpdate = false;
            refreshButtons();
        });
        Button selectNone = new Button("Seçimi temizle");
        selectNone.setOnAction(e -> {
            bulkUpdate = true;
            for (FileRow r : rows) r.deleteProperty().set(false);
            bulkUpdate = false;
            refreshButtons();
        });

        summaryLabel.getStyleClass().add("summary");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox top = new HBox(8, summaryLabel, spacer, selectAll, selectNone);
        top.setAlignment(Pos.CENTER_LEFT);

        Label hint = new Label("İpucu: Bir satıra çift tıklayınca dosyanın klasörü açılır.");
        hint.getStyleClass().add("hint");

        VBox.setVgrow(table, Priority.ALWAYS);
        VBox center = new VBox(12, top, table, hint);
        center.setPadding(new Insets(20));
        return center;
    }

    private Parent buildFooter() {
        cleanButton.getStyleClass().add("danger");
        cleanButton.setOnAction(e -> cleanSelected());
        undoButton.setOnAction(e -> undo());
        emptyButton.setOnAction(e -> emptyTrash());
        // Geri Dönüşüm Kutusu kullanılıyorsa "Geri al" ve "boşalt" Windows'un kendisinden yapılır
        undoButton.setVisible(trash.supportsUndo());
        undoButton.setManaged(trash.supportsUndo());
        emptyButton.setVisible(trash.supportsEmpty());
        emptyButton.setManaged(trash.supportsEmpty());
        statusLabel.getStyleClass().add("muted");
        statusLabel.setWrapText(true);

        deleteLabel.getStyleClass().add("delete-label");
        deleteProgress.setPrefWidth(360);
        deleteProgress.getStyleClass().add("delete-progress");
        deleteBox.getChildren().addAll(deleteLabel, deleteProgress);
        showDeleteProgress(false);

        VBox left = new VBox(4, deleteBox, statusLabel);
        left.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(left, Priority.SOMETIMES);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox footer = new HBox(10, left, spacer, emptyButton, undoButton, cleanButton);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.getStyleClass().add("footer");
        return footer;
    }

    private static Label section(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("section");
        return l;
    }

    private static Region spacer(double height) {
        Region r = new Region();
        r.setMinHeight(height);
        return r;
    }

    // ------------------------------------------------------------------ tarama

    private void startScan() {
        if (roots.isEmpty()) {
            showInfo("Önce taranacak en az bir klasör ekleyin.");
            return;
        }

        String keepId = keyFor(KEEP_LABELS, keepBox.getValue());
        ScanOptions options = ScanOptions.builder()
                .addRoots(new ArrayList<>(roots))
                .minFileSize(SIZE_LIMITS.get(sizeBox.getValue()))
                .allFileTypes(TYPE_ALL.equals(typeBox.getValue()))
                .build();

        scanning = true;
        scanButton.setText("Durdur");
        rows.clear();
        cleanedBatches.clear();
        summaryLabel.setText("Taranıyor...");
        progress.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
        refreshButtons();

        Task<ScanResult> task = new Task<>() {
            @Override
            protected ScanResult call() {
                return cleaner.scan(options, HashStrategyFactory.create(HashStrategyFactory.SHA256),
                        KeepStrategyFactory.create(keepId), new UiListener());
            }
        };
        task.setOnSucceeded(e -> onScanFinished(task.getValue()));
        task.setOnFailed(e -> {
            scanFinishedUi();
            showError("Tarama sırasında hata: " + task.getException().getMessage());
        });
        Thread t = new Thread(task, "scan");
        t.setDaemon(true);
        t.start();
    }

    private void onScanFinished(ScanResult result) {
        lastResult = result;
        scanFinishedUi();

        int groupNo = 0;
        List<FileRow> newRows = new ArrayList<>();
        for (DuplicateGroup g : result.getGroups()) {
            groupNo++;
            // Tutulacak dosya her grubun en üstünde görünsün
            newRows.add(new FileRow(g.getKeep(), groupNo, true));
            for (FileEntry f : g.getRemovable()) newRows.add(new FileRow(f, groupNo, false));
        }
        rows.setAll(newRows);
        for (FileRow r : newRows) r.deleteProperty().addListener((obs, o, n) -> {
            if (!bulkUpdate) refreshButtons();
        });

        String prefix = result.isCancelled() ? "Tarama durduruldu. " : "";
        if (result.getGroups().isEmpty()) {
            summaryLabel.setText(prefix + Format.count(result.getScannedFileCount()) + " dosya tarandı, kopya bulunamadı. 🎉");
        } else {
            summaryLabel.setText(prefix + result.getGroups().size() + " grup · "
                    + result.getDuplicateFileCount() + " kopya · "
                    + Format.bytes(result.getWastedBytes()) + " kazanılabilir");
        }
        phaseLabel.setText((result.isCancelled() ? "Durduruldu" : "Tamamlandı") + " · " + Format.duration(result.getDurationMs()));
        countLabel.setText(Format.count(result.getScannedFileCount()) + " dosya tarandı");
        refreshButtons();
    }

    private void scanFinishedUi() {
        scanning = false;
        scanButton.setText("Taramayı başlat");
        scanButton.setDisable(false);
        progress.setProgress(1);
        refreshButtons();
    }

    /**
     * OBSERVER: core'dan gelen ilerleme bildirimlerini ekrana yansıtır.
     * Bildirimler arka plan thread'inden gelir; JavaFX ekranı sadece kendi thread'inde
     * güncellenebildiği için Platform.runLater kullanılır. Ekranı boğmamak için
     * en fazla saniyede ~10 güncelleme yapılır.
     */
    private class UiListener implements ScanListener {
        private ScanPhase phase = ScanPhase.COLLECTING;
        private long lastUpdate;

        @Override
        public void onPhaseChanged(ScanPhase newPhase) {
            phase = newPhase;
            lastUpdate = 0;
            Platform.runLater(() -> {
                phaseLabel.setText(newPhase.getLabel());
                if (newPhase == ScanPhase.COLLECTING) progress.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
            });
        }

        @Override
        public void onProgress(long done, long total) {
            long now = System.currentTimeMillis();
            if (now - lastUpdate < 100 && done != total) return;
            lastUpdate = now;
            ScanPhase current = phase;
            Platform.runLater(() -> {
                if (total > 0) {
                    progress.setProgress((double) done / total);
                    countLabel.setText(Format.count(done) + " / " + Format.count(total) + " dosya");
                } else if (current == ScanPhase.COLLECTING) {
                    countLabel.setText(Format.count(done) + " dosya bulundu");
                }
            });
        }
    }

    // ------------------------------------------------------------------ temizleme

    private void cleanSelected() {
        List<FileRow> selectedRows = new ArrayList<>();
        long bytes = 0;
        for (FileRow r : rows) {
            if (r.deleteProperty().get() && !r.isTrashed()) {
                selectedRows.add(r);
                bytes += r.getEntry().getSize();
            }
        }
        if (selectedRows.isEmpty() || lastResult == null) return;

        StringBuilder message = new StringBuilder();
        message.append(selectedRows.size()).append(" dosya (").append(Format.bytes(bytes)).append(") ")
                .append(trash.getDisplayName()).append("'na gönderilecek.\n\n");
        if (trash.supportsUndo()) {
            message.append("Yanlışlıkla silerseniz \"Geri al\" ile eski yerlerine dönebilir.\n");
        } else {
            message.append("Yanlışlıkla silerseniz Geri Dönüşüm Kutusu'nu açıp \"Geri yükle\" diyebilirsiniz.\n");
            String otherDrives = drivesOutsideSystem(selectedRows);
            if (!otherDrives.isEmpty()) {
                message.append("\nDİKKAT: Bazı dosyalar ").append(otherDrives).append(" sürücüsünde. ")
                        .append("USB bellek ve ağ sürücülerinde Windows çöp kutusu olmayabilir; ")
                        .append("oradaki dosyalar KALICI olarak silinebilir.\n");
            }
        }
        message.append("Bir gruptaki tüm dosyaları seçseniz bile en az biri yerinde bırakılır.");
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, message.toString(), ButtonType.OK, ButtonType.CANCEL);
        confirm.setHeaderText("Kopyalar silinsin mi?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        List<FileEntry> entries = new ArrayList<>();
        Map<String, FileRow> byPath = new HashMap<>();
        for (FileRow r : selectedRows) {
            entries.add(r.getEntry());
            byPath.put(r.getEntry().getPath(), r);
        }
        List<DuplicateGroup> groups = lastResult.getGroups();

        setFooterBusy(true);
        scanButton.setDisable(true);
        statusLabel.setText("");
        deleteProgress.setProgress(0);
        deleteLabel.setText("Kopyalar siliniyor... 0 / " + entries.size());
        showDeleteProgress(true);

        Task<CleanResult> task = new Task<>() {
            @Override
            protected CleanResult call() {
                return cleaner.clean(groups, entries, new UiDeleteListener(byPath));
            }
        };
        task.setOnSucceeded(e -> {
            CleanResult result = task.getValue();
            showDeleteProgress(false);
            scanButton.setDisable(false);
            List<FileRow> batch = new ArrayList<>();
            for (String path : result.getMovedPaths()) {
                FileRow row = byPath.get(path);
                if (row != null) {
                    row.markTrashed();
                    batch.add(row);
                }
            }
            if (!batch.isEmpty()) cleanedBatches.push(batch);
            // Seçilmeyip yerinde kalan satırların işaretini kaldır (ör. "hepsini seçme" koruması)
            Set<String> moved = new HashSet<>(result.getMovedPaths());
            for (FileRow r : selectedRows) if (!moved.contains(r.getEntry().getPath())) r.deleteProperty().set(false);
            table.refresh();

            String text = result.getMovedCount() + " kopya " + trash.getDisplayName() + "'na gönderildi ("
                    + Format.bytes(result.getMovedBytes()) + ").";
            if (!result.getFailures().isEmpty()) {
                text += " " + result.getFailures().size() + " dosya silinemedi.";
            }
            statusLabel.setText(text);
            trashSize = cleaner.getTrashSize();
            setFooterBusy(false);
            showCleanSummary(result);
            sendReport(result);
        });
        task.setOnFailed(e -> {
            showDeleteProgress(false);
            scanButton.setDisable(false);
            setFooterBusy(false);
            showError("Temizleme hatası: " + task.getException().getMessage());
        });
        Thread t = new Thread(task, "clean");
        t.setDaemon(true);
        t.start();
    }

    /**
     * OBSERVER: silme işlemi her dosyadan sonra haber verir; ilerleme çubuğu ve tablodaki
     * satır anında güncellenir. Çok sayıda dosyada ekranı boğmamak için sayaç ve çubuk
     * en fazla saniyede ~20 kez yenilenir.
     */
    private class UiDeleteListener implements DeleteListener {
        private final Map<String, FileRow> byPath;
        private long lastUpdate;

        UiDeleteListener(Map<String, FileRow> byPath) {
            this.byPath = byPath;
        }

        @Override
        public void onFileDone(FileEntry file, boolean success, int done, int total) {
            FileRow row = byPath.get(file.getPath());
            long now = System.currentTimeMillis();
            boolean refreshCounter = done == total || now - lastUpdate >= 50;
            if (refreshCounter) lastUpdate = now;

            Platform.runLater(() -> {
                if (success && row != null) row.markTrashed();
                if (refreshCounter) {
                    deleteProgress.setProgress((double) done / total);
                    deleteLabel.setText("Siliniyor: " + done + " / " + total + "   " + file.getFileName());
                    table.refresh();
                }
            });
        }
    }

    private void showDeleteProgress(boolean show) {
        deleteBox.setVisible(show);
        deleteBox.setManaged(show);
        statusLabel.setVisible(!show);
        statusLabel.setManaged(!show);
    }

    /** İşlem bitince kısa bir özet gösterir; silinemeyen dosya varsa nedenini yazar. */
    private void showCleanSummary(CleanResult result) {
        StringBuilder text = new StringBuilder();
        text.append(result.getMovedCount()).append(" kopya ").append(trash.getDisplayName()).append("'na gönderildi.\n")
            .append(Format.bytes(result.getMovedBytes())).append(" yer açıldı.");
        if (!trash.supportsUndo() && result.getMovedCount() > 0) {
            text.append("\n\nYanlışlıkla sildiğiniz bir dosya varsa ").append(trash.getDisplayName())
                .append("'ndan geri yükleyebilirsiniz.");
        }
        Alert.AlertType type = Alert.AlertType.INFORMATION;
        if (!result.getFailures().isEmpty()) {
            type = Alert.AlertType.WARNING;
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
        Alert alert = new Alert(type, text.toString(), ButtonType.OK);
        alert.setHeaderText(result.getMovedCount() > 0 ? "Temizlik tamamlandı" : "Hiçbir dosya silinemedi");
        alert.initOwner(root.getScene().getWindow());
        alert.showAndWait();
    }

    /**
     * Arka planda siteye "yeni sürüm var mı?" diye sorar. Varsa üstte bir şerit gösterir.
     * İnternet yoksa ya da site uyuyorsa hiçbir şey göstermez.
     */
    private void checkForUpdate() {
        String platform = SystemInfo.updatePlatform(); // Mac'te işlemciye uygun dosya seçilir
        // Güncellemeler her zaman asıl siteden sorulur: kullanıcı test için başka bir sunucuya
        // (ör. localhost) bağlanmış olsa bile yeni sürümü kaçırmaz.
        UpdateChecker checker = new UpdateChecker(new ApiClient(AppConfig.DEFAULT_SERVER_URL));
        Task<UpdateInfo> task = new Task<>() {
            @Override
            protected UpdateInfo call() {
                return checker.check(platform);
            }
        };
        task.setOnSucceeded(e -> {
            UpdateInfo info = task.getValue();
            if (info != null) showUpdateBanner(info);
        });
        Thread t = new Thread(task, "update-check");
        t.setDaemon(true);
        t.start();
    }

    private void showUpdateBanner(UpdateInfo info) {
        // Windows'ta ve kurulum paketinden çalışan Mac uygulamasında güncelleme program içinden yapılır
        boolean inApp = "WINDOWS".equals(SystemInfo.platform())
                || ("MAC".equals(SystemInfo.platform()) && MacUpdater.appBundle() != null);
        Label text = new Label("Yeni sürüm mevcut: " + info.getVersion() + " (sizdeki: " + Version.CURRENT + "). "
                + (inApp ? "Tek tıkla güncelleyebilirsiniz; ayarlarınız korunur."
                         : "Güncellemek için indirip kurun; ayarlarınız korunur."));
        text.getStyleClass().add("update-text");
        text.setWrapText(true);
        HBox.setHgrow(text, Priority.ALWAYS);

        Button update = new Button(inApp ? "Güncelle" : "İndir");
        update.getStyleClass().add("primary");
        if (inApp) {
            update.setOnAction(e -> installUpdate(info, text, update));
        } else {
            update.setOnAction(e -> app.openInBrowser(info.getDownloadUrl()));
        }

        Button close = new Button("✕");
        close.getStyleClass().add("update-close");
        close.setOnAction(e -> {
            updateBanner.setVisible(false);
            updateBanner.setManaged(false);
        });

        updateBanner.getChildren().setAll(text, update, close);
        updateBanner.setAlignment(Pos.CENTER_LEFT);
        updateBanner.getStyleClass().add("update-banner");
        updateBanner.setVisible(true);
        updateBanner.setManaged(true);
    }

    /**
     * Uygulama içinden güncelleme: yeni sürümü arka planda indirir ve kurar.
     * Windows: sessiz kurulum başlar, program kapanır, kurulum bitince yeniden açılır.
     * Mac: program kapanınca yeni DupFileCleaner.app eskisinin yerine konur ve açılır (MacUpdater).
     * Her iki durumda da ayarlar ve çöp kutusu kullanıcının klasöründe durduğu için korunur.
     */
    private void installUpdate(UpdateInfo info, Label text, Button button) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "DupFileCleaner " + info.getVersion() + " indirilip kurulacak. Program birkaç saniyeliğine "
                        + "kapanıp yeniden açılacak; ayarlarınız ve çöp kutunuz korunur.",
                ButtonType.OK, ButtonType.CANCEL);
        confirm.setHeaderText("Şimdi güncellensin mi?");
        confirm.initOwner(root.getScene().getWindow());
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        button.setDisable(true);
        boolean mac = "MAC".equals(SystemInfo.platform());
        java.nio.file.Path setup = java.nio.file.Paths.get(System.getProperty("java.io.tmpdir"),
                (mac ? "DupFileCleaner-" : "DupFileCleaner-Setup-") + info.getVersion() + (mac ? ".dmg" : ".exe"));
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                updateMessage("Yeni sürüm indiriliyor...");
                UpdateDownloader.download(info.getDownloadUrl(), setup, (done, total) -> {
                    String msg = total > 0
                            ? "Yeni sürüm indiriliyor: %" + (done * 100 / total)
                            : "Yeni sürüm indiriliyor: " + Format.bytes(done);
                    updateMessage(msg);
                });
                return null;
            }
        };
        text.textProperty().bind(task.messageProperty());
        task.setOnSucceeded(e -> {
            text.textProperty().unbind();
            try {
                if (mac) {
                    java.nio.file.Path app = MacUpdater.appBundle();
                    if (!MacUpdater.canReplace(app)) {
                        // Program kendi klasörüne yazamıyor: disk görüntüsünü açıp kullanıcıya bırak
                        MacUpdater.openDiskImage(setup);
                        text.setText("Açılan pencerede DupFileCleaner'ı Uygulamalar klasörüne sürükleyin, "
                                + "sonra programı kapatıp yeniden açın.");
                        return;
                    }
                    text.setText("Kuruluyor; program birazdan yeniden açılacak...");
                    MacUpdater.installAfterExit(setup, app);
                } else {
                    text.setText("Kuruluyor; program birazdan yeniden açılacak...");
                    new ProcessBuilder(setup.toString(), "/VERYSILENT", "/SUPPRESSMSGBOXES", "/NORESTART",
                            "/CLOSEAPPLICATIONS").start();
                }
                Platform.exit();
                System.exit(0);
            } catch (IOException ex) {
                updateFailed(info, text, button);
            }
        });
        task.setOnFailed(e -> {
            text.textProperty().unbind();
            updateFailed(info, text, button);
        });
        Thread t = new Thread(task, "update-download");
        t.setDaemon(true);
        t.start();
    }

    /** Uygulama içi güncelleme olmazsa (internet kesildi vb.) indirme sayfasını açmayı önerir. */
    private void updateFailed(UpdateInfo info, Label text, Button button) {
        text.setText("Güncelleme indirilemedi. Kurulum dosyasını tarayıcıdan indirebilirsiniz.");
        button.setText("İndir");
        button.setDisable(false);
        button.setOnAction(e -> app.openInBrowser(info.getDownloadUrl()));
    }

    /** "Tüm dosya türleri" seçilince kullanıcıyı bir kez uyarır. */
    private boolean confirmAllTypes() {
        Alert alert = new Alert(Alert.AlertType.WARNING,
                "Bu seçenekte program ve oyun dosyaları da taranır. Bazı programlar çalışmak için "
                        + "aynı dosyanın kopyalarına ihtiyaç duyar; bunları silerseniz program açılmayabilir.\n\n"
                        + "Sadece ne olduğunu bildiğiniz dosyaları silin.",
                ButtonType.OK, ButtonType.CANCEL);
        alert.setHeaderText("Tüm dosya türleri taransın mı?");
        alert.initOwner(root.getScene().getWindow());
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    private void undo() {
        if (!cleaner.canUndo()) return;
        cleaner.undoLast();
        List<FileRow> batch = cleanedBatches.poll();
        if (batch != null) for (FileRow r : batch) r.markRestored();
        table.refresh();
        statusLabel.setText("Son temizleme geri alındı; dosyalar eski yerlerinde.");
        trashSize = cleaner.getTrashSize();
        refreshButtons();
    }

    private void emptyTrash() {
        long size = trashSize = cleaner.getTrashSize();
        if (size == 0) {
            showInfo("Çöp kutusu zaten boş.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.WARNING,
                "Çöp kutusundaki dosyalar KALICI olarak silinecek ve " + Format.bytes(size) + " yer açılacak.\n"
                        + "Bu işlem geri alınamaz.",
                ButtonType.OK, ButtonType.CANCEL);
        confirm.setHeaderText("Çöp kutusu boşaltılsın mı?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        try {
            long freed = cleaner.emptyTrash();
            cleanedBatches.clear();
            statusLabel.setText("Çöp kutusu boşaltıldı, " + Format.bytes(freed) + " yer açıldı.");
        } catch (IOException ex) {
            showError("Çöp kutusu boşaltılamadı: " + ex.getMessage());
        }
        trashSize = cleaner.getTrashSize();
        refreshButtons();
    }

    /**
     * Seçilen dosyalardan, kullanıcının ev klasörünün bulunduğu sürücü (genelde C:) dışında
     * olanların sürücü adlarını döndürür (ör. "E:\"). Hepsi aynı sürücüdeyse boş metin.
     */
    private static String drivesOutsideSystem(List<FileRow> selected) {
        java.nio.file.Path systemRoot = java.nio.file.Paths.get(SystemInfo.userHome()).getRoot();
        Set<String> others = new java.util.TreeSet<>();
        for (FileRow r : selected) {
            java.nio.file.Path root = r.getEntry().toPath().getRoot();
            if (root != null && systemRoot != null && !root.equals(systemRoot)) others.add(root.toString());
        }
        return String.join(", ", others);
    }

    /** Temizlik sonucunu siteye gönderir (arka planda; hata olursa sadece bilgi verir). */
    private void sendReport(CleanResult clean) {
        if (session == null || clean.getMovedCount() == 0) return;

        ScanReport report = new ScanReport();
        report.deviceName = SystemInfo.deviceName();
        report.platform = SystemInfo.platform();
        report.scannedFiles = lastResult.getScannedFileCount();
        report.duplicateGroups = lastResult.getGroups().size();
        report.duplicateFiles = lastResult.getDuplicateFileCount();
        report.deletedFiles = clean.getMovedCount();
        report.freedBytes = clean.getMovedBytes();
        report.durationMs = lastResult.getDurationMs();

        ApiClient client = new ApiClient(config.getServerUrl());
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws ApiException {
                client.sendReport(session, report);
                return null;
            }
        };
        task.setOnSucceeded(e -> statusLabel.setText(statusLabel.getText() + " Sonuç sitedeki panelinize gönderildi ✓"));
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            String msg = (ex instanceof ApiException && ((ApiException) ex).getStatus() == 401)
                    ? "Oturum süresi dolmuş, rapor gönderilemedi. Çıkış yapıp tekrar giriş yapın."
                    : "Rapor siteye gönderilemedi: " + ex.getMessage();
            statusLabel.setText(statusLabel.getText() + " " + msg);
        });
        Thread t = new Thread(task, "report");
        t.setDaemon(true);
        t.start();
    }

    // ------------------------------------------------------------------ yardımcılar

    private void refreshButtons() {
        int count = 0;
        long bytes = 0;
        for (FileRow r : rows) {
            if (r.deleteProperty().get() && !r.isTrashed()) {
                count++;
                bytes += r.getEntry().getSize();
            }
        }
        cleanButton.setText(count == 0 ? "Seçilenleri sil"
                : count + " kopyayı sil (" + Format.bytes(bytes) + ")");
        cleanButton.setDisable(scanning || count == 0);
        undoButton.setDisable(scanning || !cleaner.canUndo());
        emptyButton.setText(trashSize == 0 ? "Çöp kutusunu boşalt"
                : "Çöp kutusunu boşalt (" + Format.bytes(trashSize) + ")");
        emptyButton.setDisable(scanning);
    }

    private void setFooterBusy(boolean busy) {
        cleanButton.setDisable(busy);
        undoButton.setDisable(busy);
        emptyButton.setDisable(busy);
        if (!busy) refreshButtons();
    }

    private void openFolder(FileRow row) {
        File file = row.getEntry().toPath().toFile();
        File target = file.getParentFile();
        if (target != null) app.openInBrowser(target.toURI().toString());
    }

    private static String keyFor(Map<String, String> map, String value) {
        for (Map.Entry<String, String> e : map.entrySet()) if (e.getValue().equals(value)) return e.getKey();
        return null;
    }

    private void showInfo(String text) {
        new Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK).showAndWait();
    }

    private void showError(String text) {
        new Alert(Alert.AlertType.ERROR, text, ButtonType.OK).showAndWait();
    }
}
