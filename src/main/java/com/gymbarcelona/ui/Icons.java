package com.gymbarcelona.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;

import java.util.Map;

/** Ikon garis (gaya Lucide, kisi 24x24) yang digambar dengan SVGPath. */
public final class Icons {
    private static final Map<String, String> PATHS = Map.ofEntries(
            Map.entry("grid", "M3 3 h7 v7 h-7 z M14 3 h7 v7 h-7 z M14 14 h7 v7 h-7 z M3 14 h7 v7 h-7 z"),
            Map.entry("users", "M16 21 v-2 a4 4 0 0 0 -4 -4 H6 a4 4 0 0 0 -4 4 v2 "
                    + "M5 7 a4 4 0 1 0 8 0 a4 4 0 1 0 -8 0 M22 21 v-2 a4 4 0 0 0 -3 -3.87 M16 3.13 a4 4 0 0 1 0 7.75"),
            Map.entry("card", "M4 5 h16 a2 2 0 0 1 2 2 v10 a2 2 0 0 1 -2 2 H4 a2 2 0 0 1 -2 -2 V7 a2 2 0 0 1 2 -2 z M2 10 h20"),
            Map.entry("tag", "M12.586 2.586 A2 2 0 0 0 11.172 2 H4 a2 2 0 0 0 -2 2 v7.172 a2 2 0 0 0 0.586 1.414 "
                    + "l8.704 8.704 a2.426 2.426 0 0 0 3.42 0 l6.58 -6.58 a2.426 2.426 0 0 0 0 -3.42 z "
                    + "M7.5 7.5 m-0.5 0 a0.5 0.5 0 1 0 1 0 a0.5 0.5 0 1 0 -1 0"),
            Map.entry("search", "M3 11 a8 8 0 1 0 16 0 a8 8 0 1 0 -16 0 M21 21 l-4.3 -4.3"),
            Map.entry("bell", "M6 8 a6 6 0 0 1 12 0 c0 7 3 9 3 9 H3 s3 -2 3 -9 M10.3 21 a1.94 1.94 0 0 0 3.4 0"),
            Map.entry("clock", "M2 12 a10 10 0 1 0 20 0 a10 10 0 1 0 -20 0 M12 6 v6 l4 2"),
            Map.entry("receipt", "M4 2 v20 l2 -1 l2 1 l2 -1 l2 1 l2 -1 l2 1 l2 -1 l2 1 V2 l-2 1 l-2 -1 l-2 1 l-2 -1 "
                    + "l-2 1 l-2 -1 l-2 1 z M8 8 h8 M8 12 h8 M8 16 h5"),
            Map.entry("plus", "M5 12 h14 M12 5 v14"),
            Map.entry("chevron-right", "M9 18 l6 -6 l-6 -6"),
            Map.entry("chevron-left", "M15 18 l-6 -6 l6 -6"),
            Map.entry("check", "M20 6 L9 17 l-5 -5"),
            Map.entry("logout", "M9 21 H5 a2 2 0 0 1 -2 -2 V5 a2 2 0 0 1 2 -2 h4 M16 17 l5 -5 l-5 -5 M21 12 H9"),
            Map.entry("user", "M19 21 v-2 a4 4 0 0 0 -4 -4 H9 a4 4 0 0 0 -4 4 v2 M8 7 a4 4 0 1 0 8 0 a4 4 0 1 0 -8 0"),
            Map.entry("calendar", "M8 2 v4 M16 2 v4 M3 10 h18 M5 4 h14 a2 2 0 0 1 2 2 v14 a2 2 0 0 1 -2 2 H5 "
                    + "a2 2 0 0 1 -2 -2 V6 a2 2 0 0 1 2 -2 z"),
            Map.entry("shield", "M20 13 c0 5 -3.5 7.5 -7.66 8.95 a1 1 0 0 1 -0.67 -0.01 C7.5 20.5 4 18 4 13 V6 "
                    + "a1 1 0 0 1 1 -1 c2 0 4.5 -1.2 6.24 -2.72 a1.17 1.17 0 0 1 1.52 0 C14.51 3.81 17 5 19 5 "
                    + "a1 1 0 0 1 1 1 z M9 12 l2 2 l4 -4"),
            Map.entry("node", "M3 12 h6 M15 12 h6 M9 12 a3 3 0 1 0 6 0 a3 3 0 1 0 -6 0"),
            Map.entry("alert", "M10.29 3.86 L1.82 18 a2 2 0 0 0 1.71 3 h16.94 a2 2 0 0 0 1.71 -3 L13.71 3.86 "
                    + "a2 2 0 0 0 -3.42 0 z M12 9 v4 M12 17 h0.01")
    );

    private Icons() { }

    /**
     * Membuat ikon berukuran {@code size} piksel. Warna garis diatur lewat CSS
     * (kelas "icon" dan {@code toneClass}, mis. "icon-blue").
     */
    public static Node icon(String name, double size, String toneClass) {
        SVGPath path = new SVGPath();
        path.setContent(PATHS.getOrDefault(name, PATHS.get("grid")));
        path.getStyleClass().addAll("icon", toneClass);
        double k = size / 24.0;
        path.getTransforms().add(new Scale(k, k, 0, 0));
        Pane box = new Pane(new Group(path));
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        box.setMouseTransparent(true);
        return box;
    }
}
