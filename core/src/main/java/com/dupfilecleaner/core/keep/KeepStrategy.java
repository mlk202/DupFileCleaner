package com.dupfilecleaner.core.keep;

import com.dupfilecleaner.core.model.FileEntry;

import java.util.List;

/**
 * STRATEGY deseni.
 * Bir kopya grubunda hangi dosyanın KALACAĞINA karar verir.
 * Diğer dosyalar silinmek üzere işaretlenir.
 */
public interface KeepStrategy {

    /** Kullanıcıya gösterilecek ad. */
    String getDisplayName();

    /** Gruptan tutulacak dosyayı seçer. Liste en az 2 elemanlıdır. */
    FileEntry chooseKeep(List<FileEntry> files);
}
