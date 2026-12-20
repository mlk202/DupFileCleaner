package com.dupfilecleaner.core;

import com.dupfilecleaner.core.clean.CleanResult;
import com.dupfilecleaner.core.clean.Command;
import com.dupfilecleaner.core.clean.CommandHistory;
import com.dupfilecleaner.core.clean.DeleteCommand;
import com.dupfilecleaner.core.clean.DeleteListener;
import com.dupfilecleaner.core.clean.TrashStrategy;
import com.dupfilecleaner.core.detect.DuplicateFinder;
import com.dupfilecleaner.core.hash.HashStrategy;
import com.dupfilecleaner.core.keep.KeepStrategy;
import com.dupfilecleaner.core.model.DuplicateGroup;
import com.dupfilecleaner.core.model.FileEntry;
import com.dupfilecleaner.core.model.ScanOptions;
import com.dupfilecleaner.core.model.ScanResult;
import com.dupfilecleaner.core.progress.ScanListener;
import com.dupfilecleaner.core.progress.ScanPhase;
import com.dupfilecleaner.core.scan.FileScanner;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * FACADE deseni.
 * Masaüstü ve Android uygulamalarının konuştuğu TEK sınıf.
 * Tarama, kopya bulma, tutma stratejisi, çöp kutusu ve geri alma gibi
 * alt sistemlerin karmaşıklığını basit birkaç metodun arkasına saklar.
 *
 * Kullanım:
 *   DupFileCleaner cleaner = new DupFileCleaner(new AppTrash(klasor));      // Android
 *   DupFileCleaner cleaner = new DupFileCleaner(new RecycleBinTrash());     // Masaüstü
 *   ScanResult r = cleaner.scan(options, hashStrategy, keepStrategy, listener);
 *   CleanResult c = cleaner.clean(r.getGroups(), seciliDosyalar);
 */
public class DupFileCleaner {

    private final TrashStrategy trash;
    private final CommandHistory history = new CommandHistory();
    private final AtomicBoolean cancelled = new AtomicBoolean(false);

    /** @param trash silinen dosyaların gideceği çöp kutusu (platforma göre seçilir) */
    public DupFileCleaner(TrashStrategy trash) {
        this.trash = trash;
    }

    public TrashStrategy getTrash() {
        return trash;
    }

    /** Taramayı yapar, kopyaları bulur ve her grupta tutulacak dosyayı seçer. */
    public ScanResult scan(ScanOptions options, HashStrategy hashStrategy,
                           KeepStrategy keepStrategy, ScanListener listener) {
        cancelled.set(false);
        long start = System.currentTimeMillis();

        listener.onPhaseChanged(ScanPhase.COLLECTING);
        List<FileEntry> files = new FileScanner(options, listener, cancelled).collect();

        List<DuplicateGroup> groups = new ArrayList<DuplicateGroup>();
        if (!cancelled.get()) {
            groups = new DuplicateFinder(hashStrategy).find(files, listener, cancelled);
            for (DuplicateGroup g : groups) {
                g.setKeep(keepStrategy.chooseKeep(g.getFiles()));
            }
        }

        listener.onPhaseChanged(ScanPhase.DONE);
        return new ScanResult(groups, files.size(), System.currentTimeMillis() - start, cancelled.get());
    }

    /** Devam eden taramayı durdurur (başka bir thread'den çağrılabilir). */
    public void cancel() {
        cancelled.set(true);
    }

    /**
     * Seçilen kopyaları çöp kutusuna gönderir.
     * GÜVENLİK: Kullanıcı bir gruptaki dosyaların HEPSİNİ seçse bile
     * en az bir dosya (tutulacak olan) her zaman yerinde bırakılır.
     */
    public CleanResult clean(List<DuplicateGroup> groups, Collection<FileEntry> selected) {
        return clean(groups, selected, DeleteListener.NONE);
    }

    /**
     * Seçilen kopyaları çöp kutusuna gönderir ve her dosyadan sonra listener'a haber verir
     * (arayüzdeki ilerleme çubuğu için).
     */
    public CleanResult clean(List<DuplicateGroup> groups, Collection<FileEntry> selected, DeleteListener listener) {
        Set<FileEntry> selectedSet = new HashSet<FileEntry>(selected);
        List<FileEntry> toDelete = new ArrayList<FileEntry>();

        for (DuplicateGroup g : groups) {
            List<FileEntry> chosen = new ArrayList<FileEntry>();
            for (FileEntry f : g.getFiles()) {
                if (selectedSet.contains(f)) chosen.add(f);
            }
            if (!chosen.isEmpty() && chosen.size() == g.getFiles().size()) {
                FileEntry keep = g.getKeep() != null ? g.getKeep() : chosen.get(0);
                chosen.remove(keep);
            }
            toDelete.addAll(chosen);
        }

        if (toDelete.isEmpty()) {
            return new CleanResult(new ArrayList<String>(), 0, new ArrayList<String>());
        }

        DeleteCommand command = new DeleteCommand(toDelete, trash, listener);
        history.run(command);
        return new CleanResult(command.getMovedOriginalPaths(), command.getMovedBytes(), command.getFailures());
    }

    /** "Geri al" yapılabilir mi? (Çöp kutusu destekliyorsa ve geri alınacak işlem varsa) */
    public boolean canUndo() {
        return history.canUndo();
    }

    /** Son temizleme işlemini geri alır; geri alınan işlemi döndürür (yoksa null). */
    public Command undoLast() {
        return history.undoLast();
    }

    /**
     * "Geri al" bilgisini unutur. Çöpteki dosyalar başka bir yerden (ör. çöp kutusu ekranından)
     * geri yüklendiyse ya da silindiyse çağrılır; aksi halde "Geri al" olmayan dosyaları arardı.
     */
    public void forgetUndo() {
        history.clear();
    }

    /** Çöp kutusundaki dosyaların toplam boyutu (uygulama çöp kutusu için). */
    public long getTrashSize() {
        return trash.sizeBytes();
    }

    /** Çöp kutusunu kalıcı olarak boşaltır. Bundan sonra geri alma yapılamaz. */
    public long emptyTrash() throws IOException {
        long freed = trash.empty();
        history.clear();
        return freed;
    }
}
