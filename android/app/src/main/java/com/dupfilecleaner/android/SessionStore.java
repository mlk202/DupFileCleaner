package com.dupfilecleaner.android;

import android.content.Context;
import android.content.SharedPreferences;

import com.dupfilecleaner.core.api.Session;

/** Oturum bilgisini telefonda saklar (SharedPreferences = Android'in küçük ayar deposu). */
public class SessionStore {

    private static final String PREFS = "dupfilecleaner";

    private final SharedPreferences prefs;
    private final String defaultServer;

    public SessionStore(Context context) {
        this.prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.defaultServer = context.getString(R.string.default_server_url);
    }

    public String getServerUrl() {
        return prefs.getString("serverUrl", defaultServer);
    }

    public String getUsername() {
        return prefs.getString("username", null);
    }

    /** Kayıtlı oturum; yoksa null. */
    public Session getSession() {
        String user = prefs.getString("username", null);
        String token = prefs.getString("token", null);
        return (user != null && token != null) ? new Session(user, token) : null;
    }

    public void save(String serverUrl, Session session) {
        prefs.edit()
                .putString("serverUrl", serverUrl)
                .putString("username", session.getUsername())
                .putString("token", session.getToken())
                .apply();
    }

    public void clearSession() {
        prefs.edit().remove("token").apply();
    }
}
