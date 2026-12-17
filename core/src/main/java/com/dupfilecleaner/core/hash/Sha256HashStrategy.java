package com.dupfilecleaner.core.hash;

/** SHA-256: güvenilir ve yaygın; varsayılan algoritma. */
public class Sha256HashStrategy extends MessageDigestHashStrategy {
    public Sha256HashStrategy() {
        super("SHA-256");
    }
}
