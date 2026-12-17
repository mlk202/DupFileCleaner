package com.dupfilecleaner.desktop;

import com.dupfilecleaner.core.api.Session;
import com.dupfilecleaner.desktop.util.AppConfig;
import com.dupfilecleaner.desktop.view.LoginView;
import com.dupfilecleaner.desktop.view.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * JavaFX uygulaması. Ekranlar arası geçişi yönetir:
 *   Giriş ekranı  ->  Ana ekran (tarama)
 * Daha önce giriş yapılmışsa doğrudan ana ekran açılır.
 */
public class DesktopApp extends Application {

    private Stage stage;
    private AppConfig config;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        this.config = AppConfig.load();

        stage.setTitle("DupFileCleaner");
        // Pencere ve görev çubuğu simgesi: Java fincanı yerine kendi logomuz
        for (int size : new int[]{16, 32, 48, 64, 128, 256}) {
            stage.getIcons().add(new Image(getClass().getResourceAsStream(
                    "/com/dupfilecleaner/desktop/icons/icon-" + size + ".png")));
        }
        stage.setMinWidth(980);
        stage.setMinHeight(640);

        if (config.getToken() != null && config.getUsername() != null) {
            showMain(new Session(config.getUsername(), config.getToken()));
        } else {
            showLogin();
        }
        stage.show();
    }

    public void showLogin() {
        setScene(new LoginView(this, config).getRoot(), 560, 640);
    }

    /** @param session null ise "hesapsız" mod: tarama yapılır ama siteye rapor gönderilmez. */
    public void showMain(Session session) {
        setScene(new MainView(this, config, session).getRoot(), 1200, 780);
    }

    public void logout() {
        config.clearSession();
        showLogin();
    }

    /** Varsayılan tarayıcıda bir adres açar (ör. sitenin paneli). */
    public void openInBrowser(String url) {
        getHostServices().showDocument(url);
    }

    private void setScene(javafx.scene.Parent root, double width, double height) {
        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().add(getClass().getResource("/com/dupfilecleaner/desktop/style.css").toExternalForm());
        stage.setScene(scene);
        stage.centerOnScreen();
    }
}
