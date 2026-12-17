package com.dupfilecleaner.core.hash;

/** MD5: SHA-256'dan biraz daha hızlı; kopya bulmak için yeterli. */
public class Md5HashStrategy extends MessageDigestHashStrategy {
    public Md5HashStrategy() {
        super("MD5");
    }
}
