package com.dupfilecleaner.core.detect;

import com.dupfilecleaner.core.hash.HashStrategy;
import com.dupfilecleaner.core.model.DuplicateGroup;
import com.dupfilecleaner.core.model.FileEntry;
import com.dupfilecleaner.core.progress.ScanListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Zinciri kurar ve çalıştırır: Boyut -> İlk 64 KB -> Tam hash.
 * Sonuçları, en çok yer kaplayan grup en üstte olacak şekilde sıralar.
 */
public class DuplicateFinder {

    private final DuplicateFilterStep chain;

    public DuplicateFinder(HashStrategy hashStrategy) {
        DuplicateFilterStep first = new SizeFilterStep();
        first.then(new PartialHashFilterStep(hashStrategy))
             .then(new FullHashFilterStep(hashStrategy));
        this.chain = first;
    }

    public List<DuplicateGroup> find(List<FileEntry> files, ScanListener listener, AtomicBoolean cancelled) {
        List<CandidateGroup> start = new ArrayList<CandidateGroup>();
        start.add(new CandidateGroup("all", files));

        List<CandidateGroup> candidates = chain.process(start, listener, cancelled);

        List<DuplicateGroup> groups = new ArrayList<DuplicateGroup>();
        for (CandidateGroup c : candidates) {
            groups.add(new DuplicateGroup(c.getKey(), c.getFiles()));
        }
        Collections.sort(groups, new Comparator<DuplicateGroup>() {
            @Override
            public int compare(DuplicateGroup a, DuplicateGroup b) {
                return Long.compare(b.getWastedBytes(), a.getWastedBytes());
            }
        });
        return groups;
    }
}
