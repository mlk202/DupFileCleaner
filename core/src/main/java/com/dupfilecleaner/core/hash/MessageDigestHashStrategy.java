package com.dupfilecleaner.core.hash;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Java'nın MessageDigest sınıfını kullanan ortak hash uygulaması.
 * SHA-256 ve MD5 sınıfları bundan türer; sadece algoritma adı değişir.
 */
public abstract class MessageDigestHashStrategy implements HashStrategy {

    private static final int BUFFER_SIZE = 64 * 1024;

    private final String algorithm;

    protected MessageDigestHashStrategy(String algorithm) {
        this.algorithm = algorithm;
    }

    @Override
    public String getName() {
        return algorithm;
    }

    @Override
    public String hash(Path file, long maxBytes) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance(algorithm);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(algorithm + " desteklenmiyor", e);
        }

        byte[] buffer = new byte[BUFFER_SIZE];
        long remaining = maxBytes < 0 ? Long.MAX_VALUE : maxBytes;
        InputStream in = Files.newInputStream(file);
        try {
            while (remaining > 0) {
                int toRead = (int) Math.min(buffer.length, remaining);
                int read = in.read(buffer, 0, toRead);
                if (read == -1) break;
                digest.update(buffer, 0, read);
                remaining -= read;
            }
        } finally {
            in.close();
        }
        return toHex(digest.digest());
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }
}
