package com.dupfilecleaner.core.detect;

import com.dupfilecleaner.core.model.FileEntry;
import com.dupfilecleaner.core.progress.ScanListener;
import com.dupfilecleaner.core.progress.ScanPhase;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * CHAIN OF RESPONSIBILITY deseni (+ Template Method).
 *
 * Kopya bulma işi, her biri bir öncekinden daha pahalı ama daha kesin olan
 * adımlardan oluşan bir zincirdir:
 *   1) Boyut  -> boyutu farklı olan dosyalar kesinlikle farklıdır (çok ucuz)
 *   2) İlk 64 KB'ın hash'i -> başı farklıysa dosya farklıdır (ucuz)
 *   3) Tüm dosyanın hash'i -> kesin sonuç (pahalı)
 *
 * Her adım grupları daha küçük gruplara böler, tek kalan dosyaları eler
 * ve sonucu zincirdeki bir sonraki adıma iletir. Böylece pahalı adımlar
 * sadece gerçekten kopya olma ihtimali olan az sayıda dosyada çalışır.
 */
public abstract class DuplicateFilterStep {

    private DuplicateFilterStep next;

    /** Zincire bir sonraki adımı ekler ve onu döndürür (a.then(b).then(c) yazılabilsin diye). */
    public DuplicateFilterStep then(DuplicateFilterStep nextStep) {
        this.next = nextStep;
        return nextStep;
    }

    /** Bu adımın aşaması (ilerleme bildirimi için). */
    protected abstract ScanPhase phase();

    /**
     * Dosyanın bu adımdaki anahtarı. Anahtarı aynı olan dosyalar aynı grupta kalır.
     * null dönerse dosya elenir (ör. okunamadı).
     */
    protected abstract String keyOf(FileEntry file) throws IOException;

    /** Bu grup bu adımda hiç işlenmeden geçirilebilir mi? (Varsayılan: hayır) */
    protected boolean canSkip(CandidateGroup group) {
        return false;
    }

    public final List<CandidateGroup> process(List<CandidateGroup> groups, ScanListener listener, AtomicBoolean cancelled) {
        listener.onPhaseChanged(phase());

        long total = 0;
        for (CandidateGroup g : groups) total += g.getFiles().size();
        long done = 0;

        List<CandidateGroup> result = new ArrayList<CandidateGroup>();
        for (CandidateGroup group : groups) {
            if (cancelled.get()) return result;

            if (canSkip(group)) {
                result.add(group);
                done += group.getFiles().size();
                continue;
            }

            Map<String, List<FileEntry>> buckets = new LinkedHashMap<String, List<FileEntry>>();
            for (FileEntry file : group.getFiles()) {
                if (cancelled.get()) return result;
                String key;
                try {
                    key = keyOf(file);
                } catch (IOException e) {
                    key = null; // okunamayan dosya: ele
                } catch (RuntimeException e) {
                    key = null; // beklenmeyen bir sorun: tek bir dosya yüzünden tarama durmasın
                }
                if (key != null) {
                    List<FileEntry> bucket = buckets.get(key);
                    if (bucket == null) {
                        bucket = new ArrayList<FileEntry>();
                        buckets.put(key, bucket);
                    }
                    bucket.add(file);
                }
                done++;
                listener.onProgress(done, total);
            }

            for (Map.Entry<String, List<FileEntry>> e : buckets.entrySet()) {
                if (e.getValue().size() > 1) { // tek kalan dosya kopya değildir
                    result.add(new CandidateGroup(e.getKey(), e.getValue()));
                }
            }
        }

        return next == null ? result : next.process(result, listener, cancelled);
    }
}
