package com.dupfilecleaner.android;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.dupfilecleaner.core.api.ApiClient;
import com.dupfilecleaner.core.api.ApiException;
import com.dupfilecleaner.core.api.Session;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Giriş / kayıt ekranı.
 * Android'de ağ isteği ana thread'de yapılamaz; bu yüzden ExecutorService ile
 * arka planda yapılıp sonuç Handler ile ekrana geri getirilir.
 */
public class LoginActivity extends AppCompatActivity {

    /** ScanActivity'ye "hesapsız mod" bilgisini taşımak için */
    public static final String EXTRA_OFFLINE = "offline";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private SessionStore store;
    private EditText username;
    private EditText password;
    private EditText email;
    private EditText server;
    private Button loginButton;
    private Button registerButton;
    private ProgressBar progress;
    private TextView message;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new SessionStore(this);

        // Daha önce giriş yapıldıysa doğrudan tarama ekranına geç
        if (store.getSession() != null) {
            openScan(false);
            return;
        }

        setContentView(R.layout.activity_login);
        if (getSupportActionBar() != null) getSupportActionBar().hide();

        username = findViewById(R.id.username);
        password = findViewById(R.id.password);
        email = findViewById(R.id.email);
        server = findViewById(R.id.server);
        loginButton = findViewById(R.id.login);
        registerButton = findViewById(R.id.register);
        progress = findViewById(R.id.progress);
        message = findViewById(R.id.message);

        server.setText(store.getServerUrl());
        if (store.getUsername() != null) username.setText(store.getUsername());

        loginButton.setOnClickListener(v -> submit(false));
        registerButton.setOnClickListener(v -> submit(true));
        findViewById(R.id.offline).setOnClickListener(v -> openScan(true));
        findViewById(R.id.forgot).setOnClickListener(v -> {
            String url = server.getText().toString().trim();
            while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url + "/forgot-password.html")));
        });
    }

    private void submit(boolean register) {
        String user = username.getText().toString().trim();
        String pass = password.getText().toString();
        String mail = email.getText().toString().trim();
        String url = server.getText().toString().trim();
        if (user.isEmpty() || pass.isEmpty()) {
            message.setText(register ? "Kullanıcı adı ve şifre gerekli" : "Kullanıcı adı (ya da e-posta) ve şifre gerekli");
            return;
        }
        if (register && !android.util.Patterns.EMAIL_ADDRESS.matcher(mail).matches()) {
            message.setText("Kayıt için geçerli bir e-posta adresi yaz (şifreni unutursan buraya bağlantı gelir)");
            return;
        }

        setBusy(true);
        message.setText(register ? "Hesap oluşturuluyor..." : "Giriş yapılıyor...");

        executor.execute(() -> {
            try {
                ApiClient client = new ApiClient(url);
                Session session = register ? client.register(user, mail, pass) : client.login(user, pass);
                main.post(() -> {
                    store.save(url, session);
                    openScan(false);
                });
            } catch (ApiException e) {
                main.post(() -> {
                    setBusy(false);
                    message.setText(e.getMessage());
                });
            }
        });
    }

    private void setBusy(boolean busy) {
        loginButton.setEnabled(!busy);
        registerButton.setEnabled(!busy);
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
    }

    private void openScan(boolean offline) {
        Intent intent = new Intent(this, ScanActivity.class);
        intent.putExtra(EXTRA_OFFLINE, offline);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
