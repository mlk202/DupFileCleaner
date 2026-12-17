package com.dupfilecleaner.core.clean;

/**
 * COMMAND deseni.
 * Bir işlemi (ör. dosyaları çöp kutusuna göndermek) nesne olarak paketler.
 * Böylece işlem saklanabilir ve destekleniyorsa sonradan geri alınabilir (undo).
 */
public interface Command {

    String getDescription();

    void execute();

    /** Bu komut geri alınabilir mi? */
    boolean canUndo();

    void undo();
}
