package com.gymbarcelona.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntConsumer;

/** Komponen antarmuka yang dipakai bersama oleh semua layar. */
public final class Ui {
    private Ui() { }

    // ------------------------------------------------------------------ teks & tombol

    public static Label label(String text, String... styleClasses) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styleClasses);
        return label;
    }

    public static Label pill(String text, String tone) {
        return label(text, "pill", "pill-" + tone);
    }

    public static Button primary(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("btn-primary");
        return button;
    }

    public static Button outline(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("btn-outline");
        return button;
    }

    public static Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        VBox.setVgrow(region, Priority.ALWAYS);
        return region;
    }

    // ------------------------------------------------------------------ kartu & formulir

    public static VBox card(Node... children) {
        VBox box = new VBox(16, children);
        box.getStyleClass().add("card");
        return box;
    }

    public static VBox cardHeader(String title, String subtitle) {
        VBox box = new VBox(4, label(title, "card-title"));
        if (subtitle != null) {
            Label sub = label(subtitle, "card-subtitle");
            sub.setWrapText(true);
            box.getChildren().add(sub);
        }
        return box;
    }

    public static VBox field(String caption, Node input) {
        return field(caption, false, input);
    }

    public static VBox field(String caption, boolean required, Node input) {
        HBox cap = new HBox(3, label(caption, "field-label"));
        if (required) cap.getChildren().add(label("*", "required-mark"));
        return new VBox(7, cap, input);
    }

    /** Kolom isian yang tidak dapat diubah (tampilan abu-abu). */
    public static TextField readonly(String text) {
        TextField field = new TextField(text);
        field.setEditable(false);
        field.setFocusTraversable(false);
        field.getStyleClass().add("readonly");
        return field;
    }

    public static DatePicker datePicker(LocalDate value) {
        return datePicker(value, false);
    }

    /** Pemilih tanggal berformat Indonesia; bila {@code editable}, teks bisa dihapus untuk mengosongkan. */
    public static DatePicker datePicker(LocalDate value, boolean editable) {
        DatePicker picker = new DatePicker(value);
        picker.setEditable(editable);
        picker.setMaxWidth(Double.MAX_VALUE);
        picker.setConverter(new StringConverter<>() {
            @Override public String toString(LocalDate date) { return date == null ? "" : Fmt.dateLong(date); }
            @Override public LocalDate fromString(String text) { return Fmt.parse(text); }
        });
        return picker;
    }

    // ------------------------------------------------------------------ ikon berlatar

    public static StackPane iconCircle(String icon, double diameter, String tone) {
        StackPane box = new StackPane(Icons.icon(icon, diameter * 0.42, "icon-" + tone));
        box.getStyleClass().addAll("icon-circle", "tone-" + tone);
        box.setMinSize(diameter, diameter);
        box.setPrefSize(diameter, diameter);
        box.setMaxSize(diameter, diameter);
        box.setStyle("-fx-background-radius: " + (diameter / 2) + "px;");
        return box;
    }

    public static StackPane iconSquare(String icon, double size, String tone) {
        StackPane box = new StackPane(Icons.icon(icon, size * 0.46, "icon-" + tone));
        box.getStyleClass().addAll("icon-square", "tone-" + tone);
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        return box;
    }

    public static Label avatar(String initial, double size, String styleClass) {
        Label avatar = label(initial, "avatar", styleClass);
        avatar.setMinSize(size, size);
        avatar.setPrefSize(size, size);
        avatar.setMaxSize(size, size);
        avatar.setAlignment(Pos.CENTER);
        avatar.setStyle("-fx-background-radius: " + (size / 2) + "px;");
        return avatar;
    }

    // ------------------------------------------------------------------ kartu ringkasan

    public static VBox statCard(String title, String value, String note, String noteTone,
                                String icon, String iconTone) {
        HBox top = new HBox(label(title, "stat-title"), spacer(), iconSquare(icon, 36, iconTone));
        top.setAlignment(Pos.TOP_LEFT);
        VBox card = new VBox(6, top, label(value, "stat-value"), label(note, "stat-note", "note-" + noteTone));
        card.getStyleClass().add("card");
        card.setMinWidth(0);
        card.setPrefWidth(10);
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    public static HBox notice(String icon, String tone, String title, String text) {
        VBox texts = new VBox(3, label(title, "notice-title", "notice-title-" + tone));
        if (text != null) {
            Label body = label(text, "notice-text");
            body.setWrapText(true);
            texts.getChildren().add(body);
        }
        HBox box = new HBox(14, Icons.icon(icon, 20, "icon-" + tone), texts);
        box.getStyleClass().addAll("notice", "notice-" + tone);
        box.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(texts, Priority.ALWAYS);
        return box;
    }

    /** Baris "label ........ nilai" untuk kartu informasi. */
    public static HBox infoRow(String caption, Node value) {
        HBox row = new HBox(label(caption, "info-label"), spacer(), value);
        row.getStyleClass().add("info-row");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    // ------------------------------------------------------------------ tabel

    public record Col<T>(String title, double weight, Function<T, Node> cell) { }

    public static <T> Col<T> col(String title, double weight, Function<T, Node> cell) {
        return new Col<>(title, weight, cell);
    }

    public static Label text(String value) { return label(value, "cell-text"); }

    public static Label bold(String value) { return label(value, "cell-bold"); }

    public static Label link(String value, Runnable action) {
        Label link = label(value, "cell-link");
        if (action != null) link.setOnMouseClicked(e -> action.run());
        return link;
    }

    public static <T> Node table(List<Col<T>> cols, List<T> rows) {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("data-table");
        double total = cols.stream().mapToDouble(Col::weight).sum();
        for (Col<T> col : cols) {
            ColumnConstraints constraints = new ColumnConstraints();
            constraints.setPercentWidth(col.weight() / total * 100.0);
            constraints.setMinWidth(0);
            grid.getColumnConstraints().add(constraints);
        }
        for (int c = 0; c < cols.size(); c++) {
            HBox th = new HBox(label(cols.get(c).title(), "th-text"));
            th.getStyleClass().add("th");
            if (c == 0) th.getStyleClass().add("th-first");
            if (c == cols.size() - 1) th.getStyleClass().add("th-last");
            th.setAlignment(Pos.CENTER_LEFT);
            grid.add(th, c, 0);
        }
        for (int r = 0; r < rows.size(); r++) {
            for (int c = 0; c < cols.size(); c++) {
                HBox td = new HBox(cols.get(c).cell().apply(rows.get(r)));
                td.getStyleClass().add("td");
                if (r == rows.size() - 1) td.getStyleClass().add("td-last");
                td.setAlignment(Pos.CENTER_LEFT);
                grid.add(td, c, r + 1);
            }
        }
        return grid;
    }

    // ------------------------------------------------------------------ paginasi

    public static Node pager(int total, int page, int pageSize, String noun, IntConsumer onPage) {
        int pages = Math.max(1, (int) Math.ceil(total / (double) pageSize));
        int from = total == 0 ? 0 : (page - 1) * pageSize + 1;
        int to = Math.min(total, page * pageSize);
        Label info = label("Menampilkan " + from + "–" + to + " dari " + total + " " + noun, "pager-info");

        HBox buttons = new HBox(8);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        Button prev = new Button();
        prev.setGraphic(Icons.icon("chevron-left", 16, "icon-pager"));
        prev.getStyleClass().add("page-btn");
        prev.setDisable(page <= 1);
        prev.setOnAction(e -> onPage.accept(page - 1));
        buttons.getChildren().add(prev);
        for (int number : pageNumbers(pages, page)) {
            if (number < 0) {
                buttons.getChildren().add(label("···", "pager-dots"));
                continue;
            }
            Button button = new Button(String.valueOf(number));
            button.getStyleClass().add("page-btn");
            if (number == page) button.getStyleClass().add("page-btn-active");
            button.setOnAction(e -> onPage.accept(number));
            buttons.getChildren().add(button);
        }
        Button next = new Button();
        next.setGraphic(Icons.icon("chevron-right", 16, "icon-pager"));
        next.getStyleClass().add("page-btn");
        next.setDisable(page >= pages);
        next.setOnAction(e -> onPage.accept(page + 1));
        buttons.getChildren().add(next);

        HBox bar = new HBox(info, spacer(), buttons);
        bar.getStyleClass().add("pager");
        bar.setAlignment(Pos.CENTER_LEFT);
        return bar;
    }

    /** Daftar nomor halaman; angka negatif berarti elipsis. */
    private static List<Integer> pageNumbers(int pages, int page) {
        List<Integer> numbers = new ArrayList<>();
        if (pages <= 5) {
            for (int i = 1; i <= pages; i++) numbers.add(i);
            return numbers;
        }
        int[] shown;
        if (page <= 3) shown = new int[]{1, 2, 3, pages};
        else if (page >= pages - 2) shown = new int[]{1, pages - 2, pages - 1, pages};
        else shown = new int[]{1, page - 1, page, page + 1, pages};
        int last = 0;
        for (int n : shown) {
            if (last != 0 && n - last > 1) numbers.add(-1);
            numbers.add(n);
            last = n;
        }
        return numbers;
    }

    // ------------------------------------------------------------------ keadaan kosong

    public static VBox emptyState(String icon, String title, String text, String buttonText, Runnable action) {
        Label body = label(text, "empty-text");
        body.setWrapText(true);
        body.setTextAlignment(TextAlignment.CENTER);
        VBox box = new VBox(10, iconCircle(icon, 56, "blue"), label(title, "empty-title"), body);
        if (buttonText != null) {
            Button button = primary(buttonText);
            button.setOnAction(e -> action.run());
            VBox.setMargin(button, new Insets(6, 0, 0, 0));
            box.getChildren().add(button);
        }
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(44, 20, 44, 20));
        return box;
    }

    public static Pane padded(Node node, Insets insets) {
        StackPane pane = new StackPane(node);
        pane.setPadding(insets);
        return pane;
    }
}
