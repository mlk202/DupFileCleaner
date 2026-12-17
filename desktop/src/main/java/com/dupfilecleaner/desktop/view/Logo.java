package com.dupfilecleaner.desktop.view;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;

/**
 * Uygulamanın logosu: mavi bir "D" ve arkasında sarı kopyası.
 * Sitedeki favicon.svg ile aynı çizim; JavaFX'in SVGPath sınıfıyla çiziliyor.
 */
public final class Logo {

    public static final String BLUE = "#2f6bff";
    public static final String YELLOW = "#ffc21a";

    private Logo() {
    }

    /** @param size piksel cinsinden genişlik/yükseklik */
    public static Node create(double size) {
        SVGPath echo = path("M20 9h6a16 16 0 0 1 0 32h-6v-8h6a8 8 0 0 0 0-16h-6z", YELLOW);
        SVGPath stem = path("M7 5h5a3 3 0 0 1 3 3v28a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3z", BLUE);
        SVGPath bowl = path("M16.5 5h5.5a17 17 0 0 1 0 34h-5.5v-8.5h5.5a8.5 8.5 0 0 0 0-17h-5.5z", BLUE);

        Group logo = new Group(echo, stem, bowl);
        double scale = size / 48.0;
        logo.setScaleX(scale);
        logo.setScaleY(scale);
        // Ölçekleme merkezden yapıldığı için yerleşimin bozulmaması adına bir Group içine sarıyoruz
        return new Group(logo);
    }

    private static SVGPath path(String content, String color) {
        SVGPath p = new SVGPath();
        p.setContent(content);
        p.setFill(Color.web(color));
        return p;
    }
}
