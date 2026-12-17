package com.dupfilecleaner.core.update;

/**
 * Uygulamanın sürümü ve sürüm karşılaştırma.
 *
 * YENİ SÜRÜM YAYINLARKEN:
 *   1) CURRENT değerini artırın (ör. "1.1.0"). Android için android/app/build.gradle'daki
 *      versionName'i aynı yapın ve versionCode'u 1 artırın. Sonra kurulum dosyalarını yeniden üretin.
 *   2) Dosyaları GitHub Release'e yükleyin.
 *   3) render.yaml içindeki APP_LATEST_VERSION değerini aynı sürüme getirip gönderin.
 *   Eski sürümü kullanan herkes uygulamayı açınca "Yeni sürüm mevcut" uyarısını görür.
 */
public final class Version {

    /** Bu uygulamanın sürümü. Masaüstü ve Android aynı değeri kullanır. */
    public static final String CURRENT = "1.0.0";

    private Version() {
    }

    /**
     * a, b'den yeni mi? "1.10.0" &gt; "1.9.2" gibi parça parça karşılaştırır.
     * Başındaki "v" harfi ve sayı olmayan ekler yok sayılır.
     */
    public static boolean isNewer(String a, String b) {
        return compare(a, b) > 0;
    }

    public static int compare(String a, String b) {
        int[] x = parse(a);
        int[] y = parse(b);
        for (int i = 0; i < 3; i++) {
            if (x[i] != y[i]) return x[i] < y[i] ? -1 : 1;
        }
        return 0;
    }

    private static int[] parse(String v) {
        int[] parts = new int[3];
        if (v == null) return parts;
        String s = v.trim();
        if (s.startsWith("v") || s.startsWith("V")) s = s.substring(1);
        String[] pieces = s.split("\\.");
        for (int i = 0; i < 3 && i < pieces.length; i++) {
            String digits = pieces[i].replaceAll("[^0-9].*$", "");
            parts[i] = digits.isEmpty() ? 0 : Integer.parseInt(digits);
        }
        return parts;
    }
}
