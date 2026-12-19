package com.dupfilecleaner.desktop.view;

import com.dupfilecleaner.core.api.ApiClient;
import com.dupfilecleaner.core.api.Session;
import com.dupfilecleaner.desktop.DesktopApp;
import com.dupfilecleaner.desktop.util.AppConfig;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Giriş / kayıt ekranı.
 * Ağ isteği arayüzü dondurmasın diye arka planda (Task) yapılır.
 */
public class LoginView {

    private final DesktopApp app;
    private final AppConfig config;
    private final StackPane root = new StackPane();

    private final TextField serverField = new TextField();
    private final TextField usernameField = new TextField();
    private final TextField emailField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final Label message = new Label();
    private final Button loginButton = new Button("Giriş yap");
    private final Button registerButton = new Button("Kayıt ol");

    public LoginView(DesktopApp app, AppConfig config) {
        this.app = app;
        this.config = config;
        build();
    }

    public Parent getRoot() {
        return root;
    }

    private void build() {
        Node logo = Logo.create(52);
        Label title = new Label("DupFileCleaner");
        title.getStyleClass().add("login-title");
        Label subtitle = new Label("Sitedeki hesabınla giriş yap. Temizlik sonuçların panelinde görünecek.");
        subtitle.getStyleClass().add("muted");
        subtitle.setWrapText(true);

        usernameField.setPromptText("Kullanıcı adı veya e-posta");
        emailField.setPromptText("ornek@gmail.com");
        passwordField.setPromptText("Şifre");
        serverField.setText(config.getServerUrl());
        if (config.getUsername() != null) usernameField.setText(config.getUsername());

        loginButton.getStyleClass().add("primary");
        loginButton.setDefaultButton(true);
        loginButton.setMaxWidth(Double.MAX_VALUE);
        registerButton.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(loginButton, Priority.ALWAYS);
        HBox.setHgrow(registerButton, Priority.ALWAYS);
        HBox buttons = new HBox(10, loginButton, registerButton);

        message.getStyleClass().add("error");
        message.setWrapText(true);

        Hyperlink offline = new Hyperlink("Hesapsız devam et (sonuçlar siteye gönderilmez)");
        offline.setOnAction(e -> app.showMain(null));

        Hyperlink forgot = new Hyperlink("Şifremi unuttum");
        forgot.setOnAction(e -> app.openInBrowser(siteUrl() + "/forgot-password.html"));

        Hyperlink site = new Hyperlink("Siteyi tarayıcıda aç");
        site.setOnAction(e -> app.openInBrowser(siteUrl()));

        VBox serverBox = new VBox(6, new Label("Sunucu adresi"), serverField);
        TitledPane advanced = new TitledPane("Gelişmiş", serverBox);
        advanced.setExpanded(false);

        VBox card = new VBox(12,
                logo, title, subtitle,
                new Label("Kullanıcı adı (girişte e-posta da yazabilirsin)"), usernameField,
                new Label("Şifre"), passwordField,
                new Label("E-posta (sadece kayıt olurken)"), emailField,
                buttons, forgot, message, advanced, offline, site, credits());
        card.getStyleClass().add("card");
        card.setPadding(new Insets(32));
        card.setMaxWidth(420);
        card.setAlignment(Pos.CENTER_LEFT);

        root.getChildren().add(card);
        root.getStyleClass().add("login-root");
        root.setPadding(new Insets(24));

        loginButton.setOnAction(e -> submit(false));
        registerButton.setOnAction(e -> submit(true));
    }

    private static Label credits() {
        Label l = new Label("Melike Çelen ve Ahmet Alperen Doğan tarafından geliştirildi");
        l.getStyleClass().add("hint");
        l.setWrapText(true);
        l.setPadding(new Insets(8, 0, 0, 0));
        return l;
    }

    private String siteUrl() {
        String url = serverField.getText().trim();
        while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
        return url;
    }

    private void submit(boolean register) {
        String server = serverField.getText().trim();
        String username = usernameField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        if (username.isEmpty() || password.isEmpty()) {
            message.setText(register ? "Kullanıcı adı ve şifre gerekli" : "Kullanıcı adı (ya da e-posta) ve şifre gerekli");
            return;
        }
        if (register && !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            message.setText("Kayıt için geçerli bir e-posta adresi yaz (şifreni unutursan buraya bağlantı gelir)");
            return;
        }

        setBusy(true);
        message.setText(register ? "Hesap oluşturuluyor..." : "Giriş yapılıyor...");

        Task<Session> task = new Task<>() {
            @Override
            protected Session call() throws Exception {
                ApiClient client = new ApiClient(server);
                return register ? client.register(username, email, password) : client.login(username, password);
            }
        };
        task.setOnSucceeded(e -> {
            Session session = task.getValue();
            config.saveSession(server, session.getUsername(), session.getToken());
            app.showMain(session);
        });
        task.setOnFailed(e -> {
            setBusy(false);
            message.setText(task.getException().getMessage());
        });
        Thread t = new Thread(task, "login");
        t.setDaemon(true);
        t.start();
    }

    private void setBusy(boolean busy) {
        loginButton.setDisable(busy);
        registerButton.setDisable(busy);
    }
}
