package com.dupfilecleaner.core.api;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Çok küçük bir JSON yardımcısı.
 * Core modülü hem masaüstünde hem Android'de çalıştığı için dış kütüphane
 * kullanmıyoruz; bizim ihtiyacımız sadece düz (iç içe olmayan) nesneler.
 */
public class Json {

    private final StringBuilder sb = new StringBuilder("{");
    private boolean first = true;

    public Json put(String key, String value) {
        appendKey(key);
        if (value == null) {
            sb.append("null");
        } else {
            sb.append('"').append(escape(value)).append('"');
        }
        return this;
    }

    public Json put(String key, long value) {
        appendKey(key);
        sb.append(value);
        return this;
    }

    private void appendKey(String key) {
        if (!first) sb.append(',');
        first = false;
        sb.append('"').append(escape(key)).append("\":");
    }

    @Override
    public String toString() {
        return sb.toString() + "}";
    }

    static String escape(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
            }
        }
        return out.toString();
    }

    /** Düz bir JSON nesnesinden metin alanını okur. Bulamazsa null döner. */
    public static String readString(String json, String key) {
        if (json == null) return null;
        Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
        Matcher m = p.matcher(json);
        if (!m.find()) return null;
        return unescape(m.group(1));
    }

    private static String unescape(String s) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                switch (n) {
                    case 'n': out.append('\n'); break;
                    case 'r': out.append('\r'); break;
                    case 't': out.append('\t'); break;
                    case 'u':
                        if (i + 4 < s.length()) {
                            out.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
                            i += 4;
                        }
                        break;
                    default: out.append(n);
                }
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
