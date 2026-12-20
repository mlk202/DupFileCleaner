package com.dupfilecleaner.core.update;

import com.dupfilecleaner.core.api.ApiClient;
import com.dupfilecleaner.core.api.ApiException;
import com.dupfilecleaner.core.api.Json;

/**
 * Siteye "en son sürüm hangisi?" diye sorar. Uygulamanın sürümü eskiyse
 * yeni sürümün bilgisini döndürür; değilse ya da siteye ulaşılamazsa null.
 *
 * NOT: Ağ isteği yaptığı için arayüz thread'inde çağrılmamalıdır.
 */
public class UpdateChecker {

    private final ApiClient client;

    public UpdateChecker(ApiClient client) {
        this.client = client;
    }

    /** @param platform "WINDOWS", "MAC" (Apple işlemci), "MAC_INTEL" veya "ANDROID" */
    public UpdateInfo check(String platform) {
        try {
            String json = client.get("/api/downloads");
            return fromJson(json, platform, client.getBaseUrl(), Version.CURRENT);
        } catch (ApiException e) {
            return null; // internet yok, site uyuyor vb.: sessizce geç
        }
    }

    /** Sitenin cevabını yorumlar (ağdan bağımsız olduğu için testi kolaydır). */
    static UpdateInfo fromJson(String json, String platform, String baseUrl, String currentVersion) {
        String latest = Json.readString(json, "version");
        if (latest == null) return null;
        latest = latest.trim(); // sunucu ayarına yanlışlıkla boşluk/satır sonu girilmiş olabilir
        if (!latest.matches("[vV]?[0-9]+(\\.[0-9]+)*") || !Version.isNewer(latest, currentVersion)) return null;

        String key;
        if ("WINDOWS".equals(platform)) key = "windowsUrl";
        else if ("MAC".equals(platform)) key = "macUrl";            // Apple işlemcili Mac (M1, M2...)
        else if ("MAC_INTEL".equals(platform)) key = "macIntelUrl"; // Intel işlemcili Mac
        else if ("ANDROID".equals(platform)) key = "androidUrl";
        else return null;

        String url = Json.readString(json, key);
        if (url == null) return null; // bu platformun dosyası henüz yüklenmemiş
        if (url.startsWith("/")) url = baseUrl + url;
        return new UpdateInfo(latest, url);
    }
}
