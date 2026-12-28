package com.gymbarcelona;

import com.gymbarcelona.ui.AppDate;

import com.gymbarcelona.data.Database;
import com.gymbarcelona.model.Rows;
import com.gymbarcelona.model.SessionUser;
import com.gymbarcelona.service.GymService;
import com.gymbarcelona.ui.Fmt;
import com.gymbarcelona.ui.Icons;
import com.gymbarcelona.ui.Ui;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.prefs.Preferences;

/** Aplikasi desktop JavaFX Gym Barcelona: login, ringkasan, keanggotaan, pembayaran, tarif, dan akun. */
public class MainApp extends Application {
    private static final int PAGE_SIZE = 8;
    private static final String ALL_CATEGORIES = "Semua kategori";
    private static final String ALL_STATUS = "Semua status";
    private static final String ALL_TYPES = "Semua jenis";

    private final GymService service = new GymService();
    private Stage stage;
    private SessionUser currentUser;
    private StackPane overlay;
    private VBox pageHost;
    private ScrollPane scroll;
    private Label crumbLabel;
    private final Map<String, Button> navButtons = new LinkedHashMap<>();

    // Status filter tiap daftar, dipertahankan selama pengguna berpindah halaman.
    private String memberQuery = "";
    private String memberCategory = ALL_CATEGORIES;
    private String memberStatus = ALL_STATUS;
    private int memberPage = 1;
    private String paymentQuery = "";
    private String paymentType = ALL_TYPES;
    private LocalDate paymentDate;
    private int paymentPage = 1;
    private String accountQuery = "";
    private String accountStatus = ALL_STATUS;

    @Override
    public void start(Stage primaryStage) throws Exception {
        Database.initialize();
        this.stage = primaryStage;
        stage.setTitle("Gym Barcelona");
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        showLogin();
        stage.show();
        stage.centerOnScreen();
    }

    // =====================================================================================
    // Login
    // =====================================================================================

   private void showLogin() {
        Preferences prefs = Preferences.userNodeForPackage(MainApp.class);

        // Panel kiri (gelap)
        VBox brandText = new VBox(2, Ui.label("GYM BARCELONA", "login-brand-title"),
                Ui.label("MEMBERSHIP MANAGEMENT", "login-brand-sub"));
        HBox brand = new HBox(14, Ui.label("GB", "brand-mark"), brandText);
        brand.setAlignment(Pos.CENTER_LEFT);

        int jam = java.time.LocalTime.now().getHour();
        String sapaan = jam >= 4 && jam < 11 ? "Selamat pagi,\nsiap bertugas?"
                : jam >= 11 && jam < 15 ? "Selamat siang,\ntetap semangat!"
                : jam >= 15 && jam < 18 ? "Selamat sore,\nsemangat terus!"
                : "Selamat malam,\nsiap bertugas?";
        Label judul = Ui.label(sapaan, "login-headline");
        judul.setWrapText(true);
        Label info = Ui.label("Data member dan pembayaran\nsudah siap dikelola.", "login-lead");
        VBox hero = new VBox(10, judul, info);
        VBox features = new VBox(18,
                featureItem("users", "Data anggota terpusat", "Pendaftaran dan status keanggotaan."),
                featureItem("receipt", "Transaksi tercatat", "Riwayat pembayaran tersimpan rapi."),
                featureItem("shield", "Akses sesuai peran", "Menu Owner dan Kasir terpisah."));
        VBox left = new VBox(brand, Ui.spacer(), hero, Ui.spacer(), features, Ui.spacer(),
                Ui.label("© " + AppDate.today().getYear() + " Gym Barcelona", "login-footer"));
        left.getStyleClass().add("login-left");
        VBox.setMargin(hero, new Insets(0, 0, 44, 0));

        // Panel kanan (formulir)
        TextField username = new TextField(prefs.get("remembered_username", ""));
        username.setPromptText("Masukkan username");
        PasswordField password = new PasswordField();
        password.setPromptText("Masukkan password");
        CheckBox remember = new CheckBox("Ingat akun di perangkat ini");
        remember.setSelected(!username.getText().isEmpty());
        HBox rememberRow = new HBox(remember);
        rememberRow.setAlignment(Pos.CENTER_LEFT);
        Button login = Ui.primary("Masuk ke dashboard");
        login.setMaxWidth(Double.MAX_VALUE);
        Label error = Ui.label("", "error-text");
        error.setWrapText(true);
        error.setMaxWidth(Double.MAX_VALUE);
        error.setVisible(false);
        error.managedProperty().bind(error.visibleProperty());

        login.setOnAction(event -> {
            try {
                currentUser = service.login(username.getText(), password.getText());
                if (remember.isSelected()) prefs.put("remembered_username", username.getText().trim());
                else prefs.remove("remembered_username");
                showApplication();
            } catch (Exception ex) {
                error.setText(ex.getMessage() == null ? "Terjadi kesalahan." : ex.getMessage());
                error.setVisible(true);
            }
        });
        password.setOnAction(event -> login.fire());
        username.setOnAction(event -> password.requestFocus());

        VBox formCard = new VBox(16,
                Ui.field("Username", true, username),
                Ui.field("Password", true, password),
                rememberRow, login, error,
                Ui.label("Akses diberikan sesuai peran pengguna.", "login-note"),
                Ui.label("GYM BARCELONA • SECURE ACCESS", "login-secure"));
        formCard.getStyleClass().addAll("card", "login-card");
        formCard.setAlignment(Pos.TOP_CENTER);

        VBox heading = new VBox(8,
                Ui.label("Masuk ke akunmu", "login-title"),
                Ui.label("Gunakan akun yang sudah terdaftar.", "login-subtitle"));
        heading.setAlignment(Pos.CENTER);
        VBox column = new VBox(26, heading, formCard);
        column.setAlignment(Pos.CENTER);
        column.setMinWidth(394);
        column.setPrefWidth(394);
        column.setMaxWidth(394);
        StackPane right = new StackPane(column);
        right.getStyleClass().add("login-right");
        HBox.setHgrow(right, Priority.ALWAYS);

        HBox root = new HBox(left, right);
        left.prefWidthProperty().bind(root.widthProperty().multiply(0.362));
        left.setMinWidth(380);
        stage.setScene(createScene(root));
        animasiMasuk(hero, 500);
        animasiMasuk(features, 800);
        gantiTeks(info);
        Platform.runLater(username.getText().isEmpty() ? username::requestFocus : password::requestFocus);
    }

    private Node featureItem(String icon, String title, String text) {
        VBox texts = new VBox(3, Ui.label(title, "feature-title"), Ui.label(text, "feature-text"));
        HBox row = new HBox(18, Ui.iconSquare(icon, 48, "feature"), texts);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void animasiMasuk(Node node, int jedaMs) {
        node.setOpacity(0);
        var muncul = new javafx.animation.FadeTransition(javafx.util.Duration.millis(600), node);
        muncul.setToValue(1);
        var naik = new javafx.animation.TranslateTransition(javafx.util.Duration.millis(600), node);
        naik.setFromY(20);
        naik.setToY(0);
        var animasi = new javafx.animation.ParallelTransition(muncul, naik);
        animasi.setDelay(javafx.util.Duration.millis(jedaMs));
        animasi.play();
    }

    private void gantiTeks(Label label) {
        String[] teks = {
                "Data member dan pembayaran\nsudah siap dikelola.",
                "Cek status keanggotaan\nlebih cepat dan mudah.",
                "Setiap transaksi\ntercatat dengan rapi."
        };
        int[] urutan = {0};
        var timer = new javafx.animation.Timeline();
        timer.getKeyFrames().add(new javafx.animation.KeyFrame(javafx.util.Duration.seconds(3), e -> {
            if (label.getScene() == null || label.getScene().getRoot() != stage.getScene().getRoot()) {
                timer.stop(); // sudah pindah dari halaman login
                return;
            }
            var hilang = new javafx.animation.FadeTransition(javafx.util.Duration.millis(400), label);
            hilang.setToValue(0);
            hilang.setOnFinished(x -> {
                urutan[0] = (urutan[0] + 1) % teks.length;
                label.setText(teks[urutan[0]]);
                animasiMasuk(label, 0);
            });
            hilang.play();
        }));
        timer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        timer.play();
    }

    // =====================================================================================
    // Kerangka aplikasi (sidebar, topbar, konten)
    // =====================================================================================

    private void showApplication() {
        navButtons.clear();
        resetPageState();
        stage.setScene(createScene(buildRoot()));
        showDashboard();
    }

    private void resetPageState() {
        memberQuery = "";
        memberCategory = ALL_CATEGORIES;
        memberStatus = ALL_STATUS;
        memberPage = 1;
        paymentQuery = "";
        paymentType = ALL_TYPES;
        paymentDate = null;
        paymentPage = 1;
        accountQuery = "";
        accountStatus = ALL_STATUS;
    }

    private StackPane buildRoot() {
        Node sidebar = buildSidebar();

        crumbLabel = Ui.label("Ringkasan", "topbar-crumb");
        VBox heading = new VBox(3, Ui.label("Gym Barcelona", "topbar-title"), crumbLabel);

        Button search = circleButton("search");
        search.setOnAction(e -> showMembers());
        Button bell = circleButton("bell");
        bell.setOnAction(e -> showNotice("Belum ada notifikasi baru."));
        VBox who = new VBox(1, Ui.label(currentUser.username(), "topbar-user"),
                Ui.label(roleLabel(), "topbar-role"));
        HBox user = new HBox(10, Ui.avatar(Fmt.initial(currentUser.username()), 34, "avatar-light"), who);
        user.setAlignment(Pos.CENTER_LEFT);
        Region divider = new Region();
        divider.getStyleClass().add("topbar-divider");
        HBox topbar = new HBox(12, heading, Ui.spacer(), search, bell, user, divider,
                Ui.label(Fmt.dateShort(AppDate.today()), "topbar-date"));
        topbar.getStyleClass().add("topbar");
        topbar.setAlignment(Pos.CENTER_LEFT);
        HBox.setMargin(divider, new Insets(0, 4, 0, 10));

        pageHost = new VBox(18);
        pageHost.getStyleClass().add("page-host");
        scroll = new ScrollPane(pageHost);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("content-scroll");
        VBox center = new VBox(topbar, scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        HBox shell = new HBox(sidebar, center);
        shell.getStyleClass().add("app-root");
        HBox.setHgrow(center, Priority.ALWAYS);

        overlay = new StackPane();
        overlay.getStyleClass().add("overlay");
        overlay.setVisible(false);
        return new StackPane(shell, overlay);
    }

    private String roleLabel() {
        return currentUser.isOwner() ? "Owner" : "Kasir";
    }

    private Button circleButton(String icon) {
        Button button = new Button();
        button.setGraphic(Icons.icon(icon, 17, "icon-muted"));
        button.getStyleClass().add("circle-button");
        return button;
    }

    private Node buildSidebar() {
        HBox logo = new HBox(12, Ui.label("GB", "brand-mark"),
                new VBox(1, Ui.label("GYM", "sidebar-brand"), Ui.label("BARCELONA", "sidebar-brand-sub")));
        logo.setAlignment(Pos.CENTER_LEFT);
        logo.setPadding(new Insets(4, 6, 30, 8));

        VBox side = new VBox(6, logo, Ui.label("MENU UTAMA", "sidebar-caption"));
        side.getStyleClass().add("sidebar");
        side.setMinWidth(212);
        side.setPrefWidth(212);
        side.setMaxWidth(212);
        side.getChildren().add(navButton("dashboard", "grid", "Ringkasan", this::showDashboard));
        side.getChildren().add(navButton("members", "users", "Keanggotaan", this::showMembers));
        side.getChildren().add(navButton("payments", "card", "Pembayaran", this::showPayments));
        if (currentUser.isOwner()) {
            side.getChildren().add(navButton("tariffs", "tag", "Tarif keanggotaan", this::showTariffs));
            side.getChildren().add(navButton("accounts", "node", "Kelola akun", this::showAccounts));
        }

        HBox account = new HBox(10, Ui.avatar(Fmt.initial(currentUser.username()), 34, "avatar-dark"),
                new VBox(1, Ui.label(currentUser.username(), "sidebar-user"), Ui.label(roleLabel(), "sidebar-role")));
        account.setAlignment(Pos.CENTER_LEFT);
        account.setPadding(new Insets(0, 0, 8, 8));

        Button logout = new Button("Keluar");
        logout.setGraphic(Icons.icon("logout", 17, "icon-nav"));
        logout.setGraphicTextGap(14);
        logout.getStyleClass().add("nav-button");
        logout.setMaxWidth(Double.MAX_VALUE);
        logout.setAlignment(Pos.CENTER_LEFT);
        logout.setOnAction(event -> {
            currentUser = null;
            showLogin();
        });

        Region line = new Region();
        line.getStyleClass().add("sidebar-line");
        VBox.setMargin(line, new Insets(0, 4, 8, 4));
        side.getChildren().addAll(Ui.spacer(), line, account, logout);
        return side;
    }

    private Button navButton(String key, String icon, String text, Runnable action) {
        Button button = new Button(text);
        button.setGraphic(Icons.icon(icon, 18, "icon-nav"));
        button.setGraphicTextGap(14);
        button.getStyleClass().add("nav-button");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setOnAction(event -> action.run());
        navButtons.put(key, button);
        return button;
    }

    /** Menampilkan satu halaman: menandai menu aktif, mengatur breadcrumb, dan mengganti isi. */
    private void open(String navKey, String crumb, Node... content) {
        navButtons.forEach((key, button) -> {
            button.getStyleClass().remove("nav-active");
            if (key.equals(navKey)) button.getStyleClass().add("nav-active");
        });
        crumbLabel.setText(crumb);
        pageHost.getChildren().setAll(content);
        scroll.setVvalue(0);
    }

    private Node pageHeader(String title, String subtitle, Node right) {
        Label sub = Ui.label(subtitle, "page-subtitle");
        sub.setWrapText(true);
        VBox left = new VBox(6, Ui.label(title, "page-title"), sub);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox header = new HBox(16, left);
        header.setAlignment(Pos.TOP_LEFT);
        if (right != null) header.getChildren().add(right);
        return header;
    }

    private Node badge(String text) {
        return Ui.pill(text, "blue");
    }

    // =====================================================================================
    // Dialog modal (overlay)
    // =====================================================================================

    private void showModal(String icon, String tone, String title, String subtitle, String[][] rows,
                           String cancelText, Runnable onCancel, String confirmText, Runnable onConfirm) {
        if (overlay == null) return;
        Label subtitleLabel = Ui.label(subtitle, "modal-subtitle");
        subtitleLabel.setWrapText(true);
        VBox titles = new VBox(4, Ui.label(title, "modal-title"), subtitleLabel);
        HBox.setHgrow(titles, Priority.ALWAYS);
        HBox head = new HBox(16, Ui.iconCircle(icon, 44, tone), titles);
        head.setAlignment(Pos.TOP_LEFT);

        VBox card = new VBox(22, head);
        card.getStyleClass().add("modal-card");
        if (rows != null && rows.length > 0) {
            GridPane details = new GridPane();
            details.getStyleClass().add("modal-details");
            details.setHgap(18);
            details.setVgap(10);
            ColumnConstraints keyColumn = new ColumnConstraints();
            ColumnConstraints valueColumn = new ColumnConstraints();
            valueColumn.setHgrow(Priority.ALWAYS);
            valueColumn.setHalignment(HPos.RIGHT);
            details.getColumnConstraints().addAll(keyColumn, valueColumn);
            for (int i = 0; i < rows.length; i++) {
                details.add(Ui.label(rows[i][0], "modal-key"), 0, i);
                details.add(Ui.label(rows[i][1], "modal-value"), 1, i);
            }
            card.getChildren().add(details);
        }

        HBox buttons = new HBox(10);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        if (cancelText != null) {
            Button cancel = Ui.outline(cancelText);
            cancel.setOnAction(e -> {
                closeModal();
                if (onCancel != null) onCancel.run();
            });
            buttons.getChildren().add(cancel);
        }
        Button confirm = Ui.primary(confirmText);
        confirm.setOnAction(e -> {
            closeModal();
            if (onConfirm != null) onConfirm.run();
        });
        buttons.getChildren().add(confirm);
        card.getChildren().add(buttons);

        card.setPrefWidth(540);
        card.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        overlay.getChildren().setAll(card);
        StackPane.setAlignment(card, Pos.CENTER);
        overlay.setVisible(true);
        confirm.requestFocus();
    }

    private void closeModal() {
        if (overlay == null) return;
        overlay.setVisible(false);
        overlay.getChildren().clear();
    }

    /** Dialog sukses dengan tombol Tutup / Selesai. */
    private void showSuccess(String title, String subtitle, String[][] rows, Runnable afterClose) {
        showModal("check", "green", title, subtitle, rows, "Tutup", afterClose, "Selesai", afterClose);
    }

    private void showNotice(String message) {
        showModal("bell", "blue", "Pemberitahuan", message, null, null, null, "Tutup", null);
    }

    private void showError(Exception ex) {
        String message = ex.getMessage() == null ? "Terjadi kesalahan." : ex.getMessage();
        showModal("alert", "orange", "Operasi gagal", message, null, null, null, "Tutup", null);
    }

    // =====================================================================================
    // Ringkasan
    // =====================================================================================

    private void showDashboard() {
        try {
            LocalDate today = AppDate.today();
            Rows.DashboardStats stats = service.dashboardStats(today);
            List<Rows.DayTotal> week = service.revenueByDay(today, 7);
            List<Rows.Payment> recent = service.listPayments(4);

            HBox cards = new HBox(16,
                    Ui.statCard("Anggota terdaftar", String.valueOf(stats.totalMembers()),
                            "+" + stats.newMembersThisMonth() + " anggota bulan ini", "blue", "users", "blue"),
                    Ui.statCard("Keanggotaan berakhir", String.valueOf(stats.expiredMembers()),
                            "Perlu tindak lanjut", "orange", "clock", "orange"),
                    Ui.statCard("Pembayaran hari ini", Fmt.rupiah(stats.incomeToday()),
                            stats.paymentsToday() + " transaksi tercatat", "green", "receipt", "green"),
                    Ui.statCard("Kunjungan harian", String.valueOf(stats.visitsToday()),
                            "Pengunjung hari ini", "purple", "card", "purple"));

            HBox chartHead = new HBox(Ui.cardHeader("Aktivitas pembayaran", "Ringkasan transaksi tujuh hari terakhir"),
                    Ui.spacer(), Ui.pill("7 hari terakhir", "grey"));
            chartHead.setAlignment(Pos.TOP_LEFT);
            VBox chartCard = Ui.card(chartHead, new BarsPane(week));
            chartCard.setMinWidth(0);
            HBox.setHgrow(chartCard, Priority.ALWAYS);

            VBox quick = Ui.card(Ui.cardHeader("Aksi cepat", "Akses proses yang sering digunakan."),
                    quickAction("plus", "Registrasi anggota", "Daftarkan anggota bulanan.", this::showRegistration),
                    quickAction("card", "Pembayaran harian", "Catat kunjungan pengunjung.", this::showPayments));
            if (currentUser.isOwner()) {
                quick.getChildren().add(quickAction("tag", "Kelola tarif", "Buat versi tarif baru.", this::showTariffs));
            }
            quick.setSpacing(6);
            quick.setMinWidth(330);
            quick.setPrefWidth(330);
            quick.setMaxWidth(330);
            HBox middle = new HBox(16, chartCard, quick);

            Button all = Ui.outline("Lihat semua");
            all.setOnAction(e -> showPayments());
            HBox recentHead = new HBox(Ui.cardHeader("Pembayaran terbaru",
                    "Riwayat transaksi anggota dan pengunjung harian."), Ui.spacer(), all);
            recentHead.setAlignment(Pos.TOP_LEFT);
            Node recentBody = recent.isEmpty()
                    ? Ui.emptyState("receipt", "Belum ada pembayaran",
                    "Riwayat transaksi akan muncul setelah pembayaran dicatat.", null, null)
                    : Ui.table(List.of(
                    Ui.<Rows.Payment>col("ID Bayar", 1.1, p -> Ui.bold("#" + p.code())),
                    Ui.<Rows.Payment>col("Pembayar", 1.5, p -> Ui.text(p.payer())),
                    Ui.<Rows.Payment>col("Jenis", 1.0, p -> Ui.text(p.type())),
                    Ui.<Rows.Payment>col("ID Anggota", 1.2, p -> Ui.text(p.memberCode())),
                    Ui.<Rows.Payment>col("Nominal", 1.3, p -> Ui.text(Fmt.rupiah(p.amount()))),
                    Ui.<Rows.Payment>col("Dicatat oleh", 1.4, p -> Ui.text(p.cashier())),
                    Ui.<Rows.Payment>col("Tanggal", 1.4, p -> Ui.text(Fmt.dateShort(p.paidAt())))), recent);
            VBox recentCard = Ui.card(recentHead, recentBody);

            open("dashboard", "Ringkasan",
                    pageHeader("Ringkasan operasional", "Pantau keanggotaan dan transaksi Gym Barcelona dari satu tampilan.",
                            badge(currentUser.isOwner() ? "OWNER VIEW" : "KASIR VIEW")),
                    cards, middle, recentCard);
        } catch (Exception ex) { showError(ex); }
    }

    private Node quickAction(String icon, String title, String text, Runnable action) {
        VBox texts = new VBox(3, Ui.label(title, "quick-title"), Ui.label(text, "quick-text"));
        HBox row = new HBox(14, Ui.iconSquare(icon, 44, "blue"), texts, Ui.spacer(),
                Icons.icon("chevron-right", 16, "icon-muted"));
        row.getStyleClass().add("quick-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setOnMouseClicked(e -> action.run());
        return row;
    }

    /** Grafik batang sederhana untuk total pembayaran per hari. */
    private static final class BarsPane extends Pane {
        private final List<Rows.DayTotal> data;

        BarsPane(List<Rows.DayTotal> data) {
            this.data = data;
            setMinHeight(240);
            setPrefHeight(240);
            widthProperty().addListener((o, a, b) -> rebuild());
            heightProperty().addListener((o, a, b) -> rebuild());
        }

        private static double niceStep(double max) {
            double[] steps = {50_000, 100_000, 200_000, 250_000, 500_000, 1_000_000, 2_000_000, 2_500_000,
                    5_000_000, 10_000_000, 20_000_000, 50_000_000, 100_000_000};
            for (double step : steps) if (max / step <= 4) return step;
            return steps[steps.length - 1];
        }

        private void rebuild() {
            getChildren().clear();
            double w = getWidth(), h = getHeight();
            if (w < 80 || h < 80) return;
            double left = 56, top = 10, bottom = 30;
            double plotH = h - top - bottom, plotW = w - left;
            double max = data.stream().mapToDouble(d -> d.amount().doubleValue()).max().orElse(0);
            double step = max <= 0 ? 500_000 : niceStep(max);
            int ticks = (int) Math.max(1, Math.ceil(max / step));
            double axisMax = ticks * step;

            for (int i = 0; i <= ticks; i++) {
                double y = top + plotH - plotH * i / ticks;
                Line line = new Line(left, y, w, y);
                line.getStyleClass().add("chart-grid");
                Label tick = Ui.label(Fmt.axis(step * i), "chart-label");
                tick.setPrefWidth(left - 12);
                tick.setAlignment(Pos.CENTER_RIGHT);
                tick.relocate(0, y - 8);
                getChildren().addAll(line, tick);
            }
            int n = data.size();
            double slot = plotW / n;
            double barW = Math.min(34, slot * 0.46);
            for (int i = 0; i < n; i++) {
                double value = data.get(i).amount().doubleValue();
                double barH = axisMax <= 0 ? 0 : plotH * value / axisMax;
                double x = left + slot * i + (slot - barW) / 2;
                Rectangle bar = new Rectangle(barW, Math.max(barH, value > 0 ? 3 : 0));
                bar.setArcWidth(12);
                bar.setArcHeight(12);
                bar.getStyleClass().add(i == n - 1 ? "chart-bar-today" : "chart-bar");
                bar.relocate(x, top + plotH - bar.getHeight());
                Label day = Ui.label(Fmt.dayShort(data.get(i).date()), "chart-label");
                day.setPrefWidth(slot);
                day.setAlignment(Pos.CENTER);
                day.relocate(left + slot * i, top + plotH + 8);
                getChildren().addAll(bar, day);
            }
        }
    }

    // =====================================================================================
    // Keanggotaan: daftar
    // =====================================================================================

    private void showMembers() {
        try {
            List<Rows.Member> all = service.listMembers();
            String q = memberQuery.trim().toLowerCase(Locale.ROOT);
            List<Rows.Member> filtered = all.stream()
                    .filter(m -> q.isEmpty() || m.name().toLowerCase(Locale.ROOT).contains(q)
                            || m.code().toLowerCase(Locale.ROOT).contains(q))
                    .filter(m -> ALL_CATEGORIES.equals(memberCategory) || Fmt.category(m.category()).equals(memberCategory))
                    .filter(m -> ALL_STATUS.equals(memberStatus) || m.status().equals(memberStatus))
                    .toList();
            int pages = Math.max(1, (int) Math.ceil(filtered.size() / (double) PAGE_SIZE));
            memberPage = Math.max(1, Math.min(memberPage, pages));

            TextField search = new TextField(memberQuery);
            search.setPromptText("Contoh: AG-00241 / Andi");
            ComboBox<String> category = new ComboBox<>(FXCollections.observableArrayList(
                    ALL_CATEGORIES, "Laki-laki", "Perempuan"));
            category.setValue(memberCategory);
            category.setMaxWidth(Double.MAX_VALUE);
            ComboBox<String> status = new ComboBox<>(FXCollections.observableArrayList(ALL_STATUS, "Aktif", "Berakhir"));
            status.setValue(memberStatus);
            status.setMaxWidth(Double.MAX_VALUE);
            Button apply = Ui.outline("Terapkan");
            Runnable applyFilter = () -> {
                memberQuery = search.getText() == null ? "" : search.getText();
                memberCategory = category.getValue();
                memberStatus = status.getValue();
                memberPage = 1;
                showMembers();
            };
            apply.setOnAction(e -> applyFilter.run());
            search.setOnAction(e -> applyFilter.run());

            VBox searchField = Ui.field("Cari nama atau ID anggota", search);
            HBox.setHgrow(searchField, Priority.ALWAYS);
            VBox categoryField = Ui.field("Kategori", category);
            categoryField.setPrefWidth(220);
            VBox statusField = Ui.field("Status", status);
            statusField.setPrefWidth(190);
            HBox filters = new HBox(18, searchField, categoryField, statusField, apply);
            filters.setAlignment(Pos.BOTTOM_LEFT);
            filters.getStyleClass().add("card");

            Node body;
            if (all.isEmpty()) {
                body = Ui.emptyState("users", "Belum ada anggota", "Data anggota yang didaftarkan akan muncul di sini.",
                        "Registrasi anggota", this::showRegistration);
            } else if (filtered.isEmpty()) {
                body = Ui.emptyState("search", "Data tidak ditemukan", "Coba ubah kata kunci atau filter pencarian.",
                        "Reset filter", () -> {
                            memberQuery = "";
                            memberCategory = ALL_CATEGORIES;
                            memberStatus = ALL_STATUS;
                            memberPage = 1;
                            showMembers();
                        });
            } else {
                List<Rows.Member> pageRows = filtered.subList((memberPage - 1) * PAGE_SIZE,
                        Math.min(filtered.size(), memberPage * PAGE_SIZE));
                body = Ui.table(List.of(
                        Ui.<Rows.Member>col("ID Anggota", 1.15, m -> Ui.bold(m.code())),
                        Ui.<Rows.Member>col("Nama anggota", 1.6, m -> Ui.text(m.name())),
                        Ui.<Rows.Member>col("Kategori", 1.1, m -> Ui.text(Fmt.category(m.category()))),
                        Ui.<Rows.Member>col("ID Tarif", 1.0, m -> Ui.text(m.tariffCode())),
                        Ui.<Rows.Member>col("Tanggal berakhir", 1.5, m -> Ui.text(Fmt.dateShort(m.expires()))),
                        Ui.<Rows.Member>col("Status", 1.1, m -> Ui.pill(m.status(), "Aktif".equals(m.status()) ? "green" : "red")),
                        Ui.<Rows.Member>col("Pendaftar", 1.1, m -> Ui.text(m.registrar())),
                        Ui.<Rows.Member>col("Aksi", 0.8, m -> Ui.link("Detail", () -> showMemberDetail(m.id())))), pageRows);
            }
            VBox listCard = Ui.card(Ui.cardHeader("Daftar keanggotaan", "Data anggota yang tersimpan dalam sistem."), body);
            if (!filtered.isEmpty()) {
                listCard.getChildren().add(Ui.pager(filtered.size(), memberPage, PAGE_SIZE, "anggota", p -> {
                    memberPage = p;
                    showMembers();
                }));
            }

            Button register = Ui.primary("+ Registrasi anggota");
            register.setOnAction(e -> showRegistration());
            open("members", "Keanggotaan",
                    pageHeader("Data anggota", "Cari anggota, periksa status keanggotaan, dan buka detail perpanjangan.", register),
                    filters, listCard);
        } catch (Exception ex) { showError(ex); }
    }

    // =====================================================================================
    // Keanggotaan: registrasi
    // =====================================================================================

    private void showRegistration() {
        try {
            TextField name = new TextField();
            name.setPromptText("Contoh: Andi Pratama");
            ComboBox<String> category = new ComboBox<>(FXCollections.observableArrayList("Laki-laki", "Perempuan"));
            category.setPromptText("Pilih kategori");
            category.setMaxWidth(Double.MAX_VALUE);
            TextField tariffField = Ui.readonly("Pilih kategori terlebih dahulu");
            DatePicker joinDate = Ui.datePicker(AppDate.today());
            TextField endField = Ui.readonly("");

            Label sumTariff = Ui.label("—", "summary-code");
            Label sumTariffNote = Ui.label("Pilih kategori anggota", "summary-note");
            Label sumDate = Ui.label("—", "summary-date");
            Label sumAmount = Ui.label("—", "summary-amount");

            Runnable refresh = () -> {
                LocalDate date = joinDate.getValue();
                endField.setText(date == null ? "—" : Fmt.dateLong(date.plusMonths(1)));
                sumDate.setText(Fmt.dateLong(date));
                String code = Fmt.categoryCode(category.getValue());
                if (code == null) {
                    tariffField.setText("Pilih kategori terlebih dahulu");
                    sumTariff.setText("—");
                    sumTariffNote.setText("Pilih kategori anggota");
                    sumAmount.setText("—");
                    return;
                }
                try {
                    Rows.Tariff tariff = service.activeTariff(false, true, code);
                    if (tariff == null) {
                        tariffField.setText("Tarif bulanan belum tersedia");
                        sumTariff.setText("—");
                        sumTariffNote.setText("Tambahkan tarif terlebih dahulu");
                        sumAmount.setText("—");
                    } else {
                        tariffField.setText(tariff.code() + " · Bulanan " + Fmt.category(tariff.category()).toLowerCase(Locale.ROOT));
                        sumTariff.setText(tariff.code());
                        sumTariffNote.setText("Bulanan · " + Fmt.category(tariff.category()));
                        sumAmount.setText(Fmt.rupiah(tariff.amount()));
                    }
                } catch (Exception ex) { showError(ex); }
            };
            category.valueProperty().addListener((o, a, b) -> refresh.run());
            joinDate.valueProperty().addListener((o, a, b) -> refresh.run());
            refresh.run();

            String userCode = GymService.formatCode("USR", currentUser.id());
            HBox registrar = new HBox(12, Ui.avatar(Fmt.initial(currentUser.username()), 30, "avatar-light"),
                    new VBox(2, Ui.label(currentUser.username() + " · ID Pengguna #" + userCode, "registrar-name"),
                            Ui.label("Terisi otomatis dari akun yang sedang login", "registrar-note")),
                    Ui.spacer(), Ui.pill("Otomatis", "green"));
            registrar.setAlignment(Pos.CENTER_LEFT);
            registrar.getStyleClass().add("soft-box");

            Button cancel = Ui.outline("Batal");
            cancel.setPrefWidth(104);
            cancel.setOnAction(e -> showMembers());
            Button save = Ui.primary("Simpan anggota");
            save.setMinWidth(Region.USE_PREF_SIZE);
            save.setOnAction(e -> {
                String code = Fmt.categoryCode(category.getValue());
                if (name.getText() == null || name.getText().isBlank()) {
                    showError(new IllegalArgumentException("Nama anggota wajib diisi."));
                    return;
                }
                if (code == null) {
                    showError(new IllegalArgumentException("Pilih kategori anggota terlebih dahulu."));
                    return;
                }
                try {
                    int id = service.registerMember(name.getText(), code, joinDate.getValue(), currentUser);
                    Rows.Member created = service.getMember(id);
                    showSuccess("Anggota berhasil didaftarkan", "Data anggota dan pembayaran pertama sudah tersimpan.",
                            new String[][]{
                                    {"ID anggota", created.code()},
                                    {"Nama anggota", created.name()},
                                    {"Berlaku sampai", Fmt.dateLong(created.expires())},
                                    {"Pembayaran pertama", Fmt.rupiah(created.tariffAmount())}},
                            this::showMembers);
                } catch (Exception ex) { showError(ex); }
            });
            HBox actions = new HBox(10, Ui.label("Tanggal pembayaran pertama mengikuti tanggal masuk.", "form-note"),
                    Ui.spacer(), cancel, save);
            actions.setAlignment(Pos.CENTER_LEFT);

            GridPane form = new GridPane();
            form.setHgap(20);
            form.setVgap(18);
            ColumnConstraints half = new ColumnConstraints();
            half.setPercentWidth(50);
            form.getColumnConstraints().addAll(half, half);
            form.add(Ui.field("Nama anggota", true, name), 0, 0);
            form.add(Ui.field("Kategori anggota", true, category), 1, 0);
            form.add(Ui.field("Jenis keanggotaan", Ui.readonly("Bulanan")), 0, 1);
            form.add(Ui.field("Tarif aktif terpilih", tariffField), 1, 1);
            form.add(Ui.field("Tanggal masuk", true, joinDate), 0, 2);
            form.add(Ui.field("Tanggal berakhir (otomatis)", endField), 1, 2);

            VBox left = Ui.card(
                    Ui.cardHeader("Data keanggotaan", "ID anggota dibuat otomatis setelah data berhasil disimpan."),
                    form,
                    Ui.notice("check", "blue", "Tarif ditentukan otomatis",
                            "Sistem memilih tarif bulanan aktif berdasarkan kategori anggota."),
                    Ui.field("Didaftarkan oleh", registrar),
                    actions);
            left.setMinWidth(0);
            HBox.setHgrow(left, Priority.ALWAYS);

            VBox summaryTariff = new VBox(4, Ui.label("Tarif terpilih", "summary-label"), sumTariff, sumTariffNote);
            Region rule = new Region();
            rule.getStyleClass().add("rule");
            HBox dateRow = new HBox(Ui.label("Tanggal pembayaran", "summary-label"), Ui.spacer(), sumDate);
            VBox amountBox = new VBox(6, Ui.label("Nominal pembayaran", "summary-label"), sumAmount);
            HBox recorder = Ui.notice("check", "green", "Dicatat oleh " + currentUser.username(),
                    "ID Pengguna #" + userCode);
            VBox after = new VBox(6, Ui.label("Setelah disimpan", "summary-heading"),
                    Ui.label("•  Data anggota dibuat.", "summary-bullet"),
                    Ui.label("•  Pembayaran pertama dicatat.", "summary-bullet"),
                    Ui.label("•  Masa aktif dihitung satu bulan.", "summary-bullet"));
            VBox idNote = new VBox(3, Ui.label("ID pembayaran dibuat otomatis", "summary-heading"),
                    Ui.label("Setelah transaksi berhasil disimpan.", "summary-bullet"));
            idNote.getStyleClass().add("soft-box");
            VBox right = Ui.card(Ui.cardHeader("Pembayaran pertama", "Ringkasan biaya registrasi anggota."),
                    Ui.pill("PEMBAYARAN BULANAN", "blue"), summaryTariff, rule, dateRow, amountBox, recorder, after, idNote);
            right.setMinWidth(300);
            right.setPrefWidth(310);
            right.setMaxWidth(310);

            open("members", "Keanggotaan / Registrasi",
                    pageHeader("Registrasi anggota baru", "Buat keanggotaan bulanan dan catat pembayaran pertama dalam satu proses.",
                            badge(roleLabel().toUpperCase(Locale.ROOT))),
                    new HBox(18, left, right));
        } catch (Exception ex) { showError(ex); }
    }

    // =====================================================================================
    // Keanggotaan: detail & perpanjangan
    // =====================================================================================

    private void showMemberDetail(int memberId) {
        try {
            Rows.Member member = service.getMember(memberId);
            if (member == null) throw new IllegalArgumentException("Anggota tidak ditemukan.");
            LocalDate today = AppDate.today();
            Rows.Tariff next = service.activeTariff(false, true, member.category());
            List<Rows.Payment> history = service.listMemberPayments(memberId);
            boolean active = "Aktif".equals(member.status());
            String userCode = GymService.formatCode("USR", currentUser.id());

            // Kartu profil
            Button checkIn = Ui.outline("Catat check-in hari ini");
            checkIn.setOnAction(e -> {
                try {
                    service.checkInMember(memberId, today, currentUser);
                    showSuccess("Check-in berhasil dicatat", "Kunjungan anggota tercatat tanpa membuat pembayaran baru.",
                            new String[][]{{"Anggota", member.name() + " · " + member.code()},
                                    {"Tanggal", Fmt.dateLong(today)}}, null);
                } catch (Exception ex) { showError(ex); }
            });
            VBox profileRight = new VBox(8, Ui.pill(active ? "AKTIF" : "BERAKHIR", active ? "green" : "red"),
                    Ui.label("Berakhir " + Fmt.dateShort(member.expires()), "profile-end"), checkIn);
            profileRight.setAlignment(Pos.TOP_RIGHT);
            VBox profileInfo = new VBox(6, Ui.label(member.name(), "profile-name"),
                    Ui.label("ID Anggota " + member.code() + " • " + Fmt.category(member.category()), "profile-meta"),
                    Ui.label("Didaftarkan oleh " + member.registrar() + " • ID Pengguna #" + member.registrarCode(), "profile-meta-small"));
            HBox profile = new HBox(18, Ui.iconCircle("user", 62, "blue"), profileInfo, Ui.spacer(), profileRight);
            profile.setAlignment(Pos.CENTER_LEFT);
            profile.getStyleClass().add("card");

            // Informasi keanggotaan
            VBox info = Ui.card(Ui.cardHeader("Informasi keanggotaan", "Data yang tersimpan pada profil anggota."),
                    Ui.infoRow("Tanggal masuk", Ui.bold(Fmt.dateLong(member.joined()))),
                    Ui.infoRow("Tanggal berakhir", Ui.bold(Fmt.dateLong(member.expires()))),
                    Ui.infoRow("Tarif saat ini", Ui.bold(member.tariffCode() + " · " + Fmt.rupiah(member.tariffAmount()) + " / bulan")),
                    Ui.infoRow("Status keanggotaan", Ui.bold(member.status())));
            info.setSpacing(4);
            info.getChildren().get(0).setStyle("-fx-padding: 0 0 8 0;");

            Node historyBody = history.isEmpty()
                    ? Ui.emptyState("receipt", "Belum ada pembayaran", "Riwayat transaksi akan muncul setelah pembayaran dicatat.", null, null)
                    : Ui.table(List.of(
                    Ui.<Rows.Payment>col("ID Bayar", 1.0, p -> Ui.bold(p.code())),
                    Ui.<Rows.Payment>col("Tanggal", 1.3, p -> Ui.text(Fmt.dateShort(p.paidAt()))),
                    Ui.<Rows.Payment>col("Nominal", 1.2, p -> Ui.text(Fmt.rupiah(p.amount()))),
                    Ui.<Rows.Payment>col("ID Tarif", 1.0, p -> Ui.text(p.tariffCode())),
                    Ui.<Rows.Payment>col("Dicatat", 1.0, p -> Ui.text(p.cashier()))), history);
            VBox historyCard = Ui.card(Ui.cardHeader("Riwayat pembayaran", "Riwayat transaksi yang terkait dengan anggota ini."),
                    historyBody, Ui.label("Tarif dan nominal historis tetap tersimpan.", "form-note"));
            VBox left = new VBox(16, info, historyCard);
            left.setMinWidth(0);
            left.setPrefWidth(10);
            HBox.setHgrow(left, Priority.ALWAYS);

            // Perpanjangan
            LocalDate base = member.expires().isAfter(today) ? member.expires() : today;
            LocalDate newEnd = base.plusMonths(1);
            Button back = Ui.outline("Kembali");
            back.setPrefWidth(110);
            back.setOnAction(e -> showMembers());
            Button confirm = Ui.primary("Konfirmasi perpanjangan");
            confirm.setMinWidth(Region.USE_PREF_SIZE);
            confirm.setDisable(next == null);
            confirm.setOnAction(e -> showModal("receipt", "blue", "Konfirmasi perpanjangan",
                    "Periksa ringkasan sebelum pembayaran dicatat.",
                    new String[][]{
                            {"Anggota", member.name() + " · " + member.code()},
                            {"Tarif baru", next.code() + " · " + Fmt.rupiah(next.amount())},
                            {"Tanggal berakhir baru", Fmt.dateLong(newEnd)}},
                    "Kembali", null, "Konfirmasi", () -> {
                        try {
                            int paymentId = service.extendMembership(memberId, today, currentUser);
                            showSuccess("Perpanjangan berhasil dicatat", "Keanggotaan diperpanjang satu bulan.",
                                    new String[][]{
                                            {"ID pembayaran", GymService.formatCode("PY", paymentId)},
                                            {"Anggota", member.name() + " · " + member.code()},
                                            {"Berakhir hingga", Fmt.dateLong(newEnd)}},
                                    () -> showMemberDetail(memberId));
                        } catch (Exception ex) { showError(ex); }
                    }));

            GridPane dates = new GridPane();
            dates.setHgap(16);
            ColumnConstraints half = new ColumnConstraints();
            half.setPercentWidth(50);
            dates.getColumnConstraints().addAll(half, half);
            dates.add(Ui.field("Tanggal pembayaran", Ui.readonly(Fmt.dateLong(today))), 0, 0);
            dates.add(Ui.field("Tarif aktif terbaru", Ui.readonly(next == null ? "Belum tersedia"
                    : next.code() + " · " + Fmt.rupiah(next.amount()))), 1, 0);

            VBox calc = new VBox(12, Ui.label("PERHITUNGAN PERIODE OTOMATIS", "calc-title"),
                    new HBox(Ui.label("Tanggal acuan", "calc-label"), Ui.spacer(), Ui.label(Fmt.dateLong(base), "calc-value")),
                    new HBox(Ui.label("Tanggal berakhir baru", "calc-label"), Ui.spacer(), Ui.label(Fmt.dateLong(newEnd), "calc-value-blue")));
            calc.getStyleClass().add("calc-box");

            VBox amountBox = new VBox(4, Ui.label("Nominal pembayaran", "summary-label"),
                    Ui.label(next == null ? "—" : Fmt.rupiah(next.amount()), "summary-amount"));
            VBox recorder = new VBox(4, Ui.label("Dicatat oleh", "recorder-label"),
                    Ui.label(currentUser.username() + " · #" + userCode, "recorder-value"));
            recorder.getStyleClass().add("recorder-box");
            HBox amountRow = new HBox(16, amountBox, Ui.spacer(), recorder);
            amountRow.setAlignment(Pos.CENTER_LEFT);
            Region rule = new Region();
            rule.getStyleClass().add("rule");
            HBox actions = new HBox(10, back, Ui.spacer(), confirm);
            actions.setAlignment(Pos.CENTER_LEFT);

            VBox right = Ui.card(Ui.cardHeader("Perpanjang keanggotaan",
                    "Tarif bulanan aktif dipilih otomatis sesuai kategori anggota."),
                    dates, calc, amountRow, rule,
                    Ui.label("Periode keanggotaan akan diperpanjang satu bulan.", "form-note"), Ui.spacer(), actions);
            right.setMinWidth(0);
            right.setPrefWidth(10);
            HBox.setHgrow(right, Priority.ALWAYS);

            open("members", "Keanggotaan / Detail anggota",
                    pageHeader("Detail & perpanjangan", "Periksa informasi anggota dan lanjutkan masa keanggotaan.", null),
                    profile, new HBox(18, left, right));
        } catch (Exception ex) { showError(ex); }
    }

    // =====================================================================================
    // Pembayaran
    // =====================================================================================

    private void showPayments() {
        try {
            LocalDate today = AppDate.today();
            Rows.PaymentStats stats = service.paymentStats(today);
            List<Rows.Payment> all = service.listPayments();
            Rows.Tariff daily = service.activeTariff(true, false, "SEMUA");
            String userCode = GymService.formatCode("USR", currentUser.id());

            HBox cards = new HBox(16,
                    Ui.statCard("Total transaksi hari ini", String.valueOf(stats.count()), "Semua jenis pembayaran",
                            "blue", "receipt", "blue"),
                    Ui.statCard("Pembayaran bulanan", Fmt.rupiah(stats.monthlyAmount()), stats.monthlyCount() + " transaksi",
                            "green", "users", "green"),
                    Ui.statCard("Pembayaran harian", Fmt.rupiah(stats.dailyAmount()), stats.dailyCount() + " transaksi",
                            "purple", "card", "purple"),
                    Ui.statCard("Total pendapatan", Fmt.rupiah(stats.totalAmount()), "Pendapatan hari ini",
                            "orange", "tag", "orange"));

            // Riwayat + filter
            String q = paymentQuery.trim().toLowerCase(Locale.ROOT);
            List<Rows.Payment> filtered = all.stream()
                    .filter(p -> q.isEmpty() || p.code().toLowerCase(Locale.ROOT).contains(q)
                            || p.payer().toLowerCase(Locale.ROOT).contains(q))
                    .filter(p -> ALL_TYPES.equals(paymentType) || p.type().equals(paymentType))
                    .filter(p -> paymentDate == null || p.paidAt().equals(paymentDate))
                    .toList();
            int pages = Math.max(1, (int) Math.ceil(filtered.size() / (double) PAGE_SIZE));
            paymentPage = Math.max(1, Math.min(paymentPage, pages));

            TextField search = new TextField(paymentQuery);
            search.setPromptText("Cari pembayaran...");
            ComboBox<String> type = new ComboBox<>(FXCollections.observableArrayList(ALL_TYPES, "Bulanan", "Harian"));
            type.setValue(paymentType);
            type.setMaxWidth(Double.MAX_VALUE);
            DatePicker date = Ui.datePicker(paymentDate, true);
            date.setPromptText("Semua tanggal");
            Runnable applyFilter = () -> {
                paymentQuery = search.getText() == null ? "" : search.getText();
                paymentType = type.getValue();
                paymentDate = date.getValue();
                paymentPage = 1;
                showPayments();
            };
            search.setOnAction(e -> applyFilter.run());
            type.setOnAction(e -> applyFilter.run());
            date.valueProperty().addListener((o, a, b) -> {
                if (!Objects.equals(b, paymentDate)) applyFilter.run();
            });
            VBox searchField = Ui.field("Cari ID / nama pembayar", search);
            HBox.setHgrow(searchField, Priority.ALWAYS);
            VBox typeField = Ui.field("Jenis transaksi", type);
            typeField.setPrefWidth(170);
            VBox dateField = Ui.field("Tanggal", date);
            dateField.setPrefWidth(190);
            HBox filters = new HBox(14, searchField, typeField, dateField);

            Node body;
            if (all.isEmpty()) {
                body = Ui.emptyState("receipt", "Belum ada pembayaran",
                        "Riwayat transaksi akan muncul setelah pembayaran dicatat.", null, null);
            } else if (filtered.isEmpty()) {
                body = Ui.emptyState("search", "Data tidak ditemukan", "Coba ubah kata kunci atau filter pencarian.",
                        "Reset filter", () -> {
                            paymentQuery = "";
                            paymentType = ALL_TYPES;
                            paymentDate = null;
                            paymentPage = 1;
                            showPayments();
                        });
            } else {
                List<Rows.Payment> pageRows = filtered.subList((paymentPage - 1) * PAGE_SIZE,
                        Math.min(filtered.size(), paymentPage * PAGE_SIZE));
                body = Ui.table(List.of(
                        Ui.<Rows.Payment>col("ID Bayar", 1.0, p -> Ui.bold(p.code())),
                        Ui.<Rows.Payment>col("Pembayar", 1.5, p -> Ui.text(p.payer())),
                        Ui.<Rows.Payment>col("Jenis", 1.0, p -> Ui.text(p.type())),
                        Ui.<Rows.Payment>col("ID Anggota", 1.1, p -> Ui.text(p.memberCode())),
                        Ui.<Rows.Payment>col("ID Tarif", 1.0, p -> Ui.text(p.tariffCode())),
                        Ui.<Rows.Payment>col("Nominal", 1.0, p -> Ui.text(Fmt.number(p.amount()))),
                        Ui.<Rows.Payment>col("Tanggal", 1.3, p -> Ui.text(Fmt.dateShort(p.paidAt()))),
                        Ui.<Rows.Payment>col("Pencatat", 1.0, p -> Ui.text(p.cashier()))), pageRows);
            }
            VBox history = Ui.card(Ui.cardHeader("Riwayat pembayaran", null), filters, body);
            if (!filtered.isEmpty()) {
                history.getChildren().add(Ui.pager(filtered.size(), paymentPage, PAGE_SIZE, "pembayaran", p -> {
                    paymentPage = p;
                    showPayments();
                }));
            }
            history.setMinWidth(0);
            HBox.setHgrow(history, Priority.ALWAYS);

            // Form pembayaran harian
            TextField visitor = new TextField();
            visitor.setPromptText("Masukkan nama pengunjung");
            Button save = Ui.primary("Simpan pembayaran");
            save.setMaxWidth(Double.MAX_VALUE);
            save.setDisable(daily == null);
            save.setOnAction(e -> {
                try {
                    int id = service.recordDailyVisitor(visitor.getText(), today, currentUser);
                    showSuccess("Pembayaran berhasil dicatat", "Transaksi sudah masuk ke riwayat pembayaran.",
                            new String[][]{
                                    {"ID pembayaran", GymService.formatCode("PY", id)},
                                    {"Nama pembayar", visitor.getText().trim()},
                                    {"Nominal", Fmt.rupiah(daily.amount())}},
                            this::showPayments);
                } catch (Exception ex) { showError(ex); }
            });
            visitor.setOnAction(e -> save.fire());
            HBox amountRow = new HBox(Ui.label("Nominal pembayaran", "summary-label"), Ui.spacer(),
                    Ui.label(daily == null ? "—" : Fmt.rupiah(daily.amount()), "summary-amount-sm"));
            amountRow.setAlignment(Pos.CENTER_LEFT);
            VBox form = Ui.card(Ui.cardHeader("Catat pembayaran harian", "Transaksi tanpa membuat data keanggotaan."),
                    Ui.pill("KUNJUNGAN HARIAN", "blue"),
                    Ui.field("Nama pembayar", true, visitor),
                    Ui.field("Jenis kunjungan", Ui.readonly("Harian · Semua")),
                    Ui.field("Tarif aktif", Ui.readonly(daily == null ? "Tarif harian belum tersedia"
                            : daily.code() + " · " + Fmt.rupiah(daily.amount()))),
                    Ui.field("Tanggal pembayaran", Ui.readonly(Fmt.dateLong(today))),
                    amountRow,
                    Ui.label("Dicatat oleh " + currentUser.username() + " · #" + userCode, "form-note"),
                    save);
            form.setMinWidth(300);
            form.setPrefWidth(310);
            form.setMaxWidth(310);

            open("payments", "Pembayaran",
                    pageHeader("Pembayaran", "Catat kunjungan harian dan telusuri seluruh riwayat transaksi.", null),
                    cards, new HBox(18, history, form));
        } catch (Exception ex) { showError(ex); }
    }

    // =====================================================================================
    // Tarif keanggotaan (Owner)
    // =====================================================================================

    private void showTariffs() {
        if (!currentUser.isOwner()) { showNotice("Hanya Owner yang dapat mengelola tarif."); return; }
        try {
            List<Rows.Tariff> tariffs = service.listTariffs();
            String userCode = GymService.formatCode("USR", currentUser.id());

            Node listBody = tariffs.isEmpty()
                    ? Ui.emptyState("tag", "Tarif belum tersedia", "Tambahkan master tarif agar pendaftaran dapat dilakukan.", null, null)
                    : Ui.table(List.of(
                    Ui.<Rows.Tariff>col("ID Tarif", 1.0, t -> Ui.bold(t.code())),
                    Ui.<Rows.Tariff>col("Jenis", 1.0, t -> Ui.text(t.type())),
                    Ui.<Rows.Tariff>col("Kategori", 1.1, t -> Ui.text(Fmt.category(t.category()))),
                    Ui.<Rows.Tariff>col("Nominal", 1.2, t -> Ui.text(Fmt.rupiah(t.amount()))),
                    Ui.<Rows.Tariff>col("Status", 1.1, t -> Ui.pill(t.active() ? "Aktif" : "Nonaktif", t.active() ? "green" : "red")),
                    Ui.<Rows.Tariff>col("Dibuat", 1.0, t -> Ui.text(t.createdBy()))), tariffs);
            VBox list = Ui.card(Ui.cardHeader("Daftar tarif", "Master tarif aktif dan riwayat versi sebelumnya."), listBody);
            list.setMinWidth(0);
            HBox.setHgrow(list, Priority.ALWAYS);

            // Formulir tarif baru
            ToggleGroup group = new ToggleGroup();
            RadioButton daily = choice("Harian", group);
            RadioButton monthly = choice("Bulanan", group);
            daily.setSelected(true);
            HBox.setHgrow(daily, Priority.ALWAYS);
            HBox.setHgrow(monthly, Priority.ALWAYS);
            HBox kind = new HBox(10, daily, monthly);

            ComboBox<String> category = new ComboBox<>(FXCollections.observableArrayList("Laki-laki", "Perempuan", "Semua"));
            category.setPromptText("Pilih kategori");
            category.setMaxWidth(Double.MAX_VALUE);
            TextField dailyCategory = Ui.readonly("Semua (otomatis untuk harian)");
            StackPane categoryHolder = new StackPane(dailyCategory, category);
            categoryHolder.setAlignment(Pos.CENTER_LEFT);
            Runnable syncKind = () -> {
                boolean isDaily = daily.isSelected();
                dailyCategory.setVisible(isDaily);
                category.setVisible(!isDaily);
            };
            group.selectedToggleProperty().addListener((o, a, b) -> syncKind.run());
            syncKind.run();

            TextField amount = new TextField();
            amount.setPromptText("Contoh: 175000");
            Label hint = Ui.label("Masukkan nominal dalam Rupiah.", "form-note");

            Button save = Ui.primary("Simpan tarif baru");
            save.setMaxWidth(Double.MAX_VALUE);
            save.setOnAction(e -> {
                try {
                    boolean isDaily = daily.isSelected();
                    String code = isDaily ? "SEMUA" : Fmt.categoryCode(category.getValue());
                    if (code == null) throw new IllegalArgumentException("Pilih kategori anggota terlebih dahulu.");
                    String digits = amount.getText().trim()
                                .replaceAll("(?i)^rp", "")
                                .replaceAll("[\\s.]", "");
                        if (digits.isEmpty())
                        throw new IllegalArgumentException("Nominal tarif wajib diisi.");
                        if (!digits.matches("\\d+"))
                        throw new IllegalArgumentException("Nominal tarif hanya boleh berisi angka.");

                    if (digits.isEmpty()) throw new IllegalArgumentException("Nominal tarif wajib diisi.");
                    String previous = service.exactActiveTariffCode(isDaily, !isDaily, code);
                    int id = service.createTariff(currentUser, isDaily, !isDaily, code, new BigDecimal(digits));
                    showSuccess("Tarif baru berhasil dibuat", "Versi tarif baru sudah disimpan sebagai master tarif aktif.",
                            new String[][]{
                                    {"ID tarif baru", GymService.formatCode("TR", id)},
                                    {"Tarif sebelumnya", previous == null ? "—" : previous + " · Nonaktif"},
                                    {"Dibuat oleh", currentUser.username() + " · #" + userCode}},
                            this::showTariffs);
                } catch (Exception ex) { showError(ex); }
            });

            VBox form = Ui.card(Ui.cardHeader("Tambah tarif baru", "Isi jenis dan kategori tarif."),
                    Ui.field("Jenis kunjungan", kind),
                    Ui.field("Kategori anggota", categoryHolder),
                    new VBox(7, Ui.field("Nominal tarif", true, amount), hint),
                    Ui.field("Dibuat oleh", Ui.label(currentUser.username() + " · ID Pengguna #" + userCode, "soft-value")),
                    Ui.notice("check", "green", "Versi tarif baru", "Tarif dibuat sebagai data baru."),
                    save);
            form.setMinWidth(330);
            form.setPrefWidth(340);
            form.setMaxWidth(340);

            open("tariffs", "Tarif keanggotaan",
                    pageHeader("Tarif keanggotaan", "Kelola master tarif. Perubahan harga membuat versi baru dan mempertahankan riwayat.",
                            badge("OWNER ONLY")),
                    Ui.notice("clock", "blue", "Perubahan tarif membuat versi baru.",
                            "Tarif lama dinonaktifkan dan tetap tersimpan sebagai riwayat transaksi."),
                    new HBox(18, list, form));
        } catch (Exception ex) { showError(ex); }
    }

    private RadioButton choice(String text, ToggleGroup group) {
        RadioButton radio = new RadioButton(text);
        radio.setToggleGroup(group);
        radio.getStyleClass().add("choice-box");
        radio.setMaxWidth(Double.MAX_VALUE);
        return radio;
    }

    // =====================================================================================
    // Kelola akun (Owner)
    // =====================================================================================

    private void showAccounts() {
        if (!currentUser.isOwner()) { showNotice("Hanya Owner yang dapat mengelola akun."); return; }
        try {
            List<Rows.Account> all = service.listAccounts();
            long activeCount = all.stream().filter(Rows.Account::active).count();
            String userCode = GymService.formatCode("USR", currentUser.id());

            HBox cards = new HBox(16,
                    Ui.statCard("Total pengguna", all.size() + " akun", "Termasuk Owner", "blue", "users", "blue"),
                    Ui.statCard("Akun aktif", activeCount + " akun", "Dapat masuk ke sistem", "green", "check", "green"),
                    Ui.statCard("Akun nonaktif", (all.size() - activeCount) + " akun", "Tidak dapat login", "orange", "shield", "orange"));
            Region fill = new Region();
            fill.setPrefWidth(10);
            HBox.setHgrow(fill, Priority.ALWAYS);
            cards.getChildren().add(fill);

            String q = accountQuery.trim().toLowerCase(Locale.ROOT);
            List<Rows.Account> filtered = all.stream()
                    .filter(a -> q.isEmpty() || a.username().toLowerCase(Locale.ROOT).contains(q)
                            || a.code().toLowerCase(Locale.ROOT).contains(q))
                    .filter(a -> ALL_STATUS.equals(accountStatus) || ("Aktif".equals(accountStatus) == a.active()))
                    .toList();

            TextField search = new TextField(accountQuery);
            search.setPromptText("Cari akun...");
            ComboBox<String> status = new ComboBox<>(FXCollections.observableArrayList(ALL_STATUS, "Aktif", "Nonaktif"));
            status.setValue(accountStatus);
            status.setMaxWidth(Double.MAX_VALUE);
            Runnable applyFilter = () -> {
                accountQuery = search.getText() == null ? "" : search.getText();
                accountStatus = status.getValue();
                showAccounts();
            };
            search.setOnAction(e -> applyFilter.run());
            status.setOnAction(e -> applyFilter.run());
            VBox searchField = Ui.field("Cari username / ID pengguna", search);
            HBox.setHgrow(searchField, Priority.ALWAYS);
            VBox statusField = Ui.field("Status akun", status);
            statusField.setPrefWidth(190);
            HBox filters = new HBox(14, searchField, statusField);

            Node body = filtered.isEmpty()
                    ? Ui.emptyState("search", "Data tidak ditemukan", "Coba ubah kata kunci atau filter pencarian.",
                    "Reset filter", () -> {
                        accountQuery = "";
                        accountStatus = ALL_STATUS;
                        showAccounts();
                    })
                    : Ui.table(List.of(
                    Ui.<Rows.Account>col("ID Pengguna", 1.2, a -> Ui.bold(a.code())),
                    Ui.<Rows.Account>col("Username", 1.4, a -> Ui.text(a.username())),
                    Ui.<Rows.Account>col("Peran", 1.0, a -> Ui.text("OWNER".equals(a.role()) ? "Owner" : "Kasir")),
                    Ui.<Rows.Account>col("Status", 1.2, a -> Ui.pill(a.active() ? "Aktif" : "Nonaktif", a.active() ? "green" : "red")),
                    Ui.<Rows.Account>col("Aksi", 1.3, a -> accountAction(a))), filtered);
            VBox list = Ui.card(Ui.cardHeader("Daftar pengguna", null), filters, body);
            list.setMinWidth(0);
            HBox.setHgrow(list, Priority.ALWAYS);

            TextField username = new TextField();
            username.setPromptText("Contoh: kasir04");
            PasswordField password = new PasswordField();
            password.setPromptText("Minimal 6 karakter");
            Button create = Ui.primary("Buat akun Kasir");
            create.setMaxWidth(Double.MAX_VALUE);
            create.setOnAction(e -> {
                try {
                    service.createAccount(currentUser, username.getText(), password.getText(), "KASIR");
                    showSuccess("Akun Kasir berhasil dibuat", "Akun baru dapat langsung digunakan untuk login.",
                            new String[][]{{"Username", username.getText().trim()}, {"Peran", "Kasir"},
                                    {"Dibuat oleh", currentUser.username() + " · #" + userCode}},
                            this::showAccounts);
                } catch (Exception ex) { showError(ex); }
            });
            VBox createdBy = new VBox(4, Ui.label("Dibuat oleh", "calc-label"),
                    Ui.label(currentUser.username() + " · #" + userCode, "calc-value-blue"));
            createdBy.getStyleClass().add("calc-box");
            VBox form = Ui.card(Ui.cardHeader("Tambah akun Kasir", "Buat akun untuk petugas baru."),
                    Ui.field("Username", true, username),
                    Ui.field("Password awal", true, password),
                    Ui.field("Peran", Ui.readonly("Kasir")),
                    createdBy, create,
                    Ui.label("Akun dapat dinonaktifkan jika tidak lagi digunakan.", "form-note"));
            form.setMinWidth(320);
            form.setPrefWidth(330);
            form.setMaxWidth(330);

            open("accounts", "Kelola akun",
                    pageHeader("Kelola akun", "Atur akun pengguna yang dapat mengakses sistem operasional Gym Barcelona.",
                            badge("OWNER ONLY")),
                    cards, new HBox(18, list, form));
        } catch (Exception ex) { showError(ex); }
    }

    private Node accountAction(Rows.Account account) {
        if ("OWNER".equals(account.role())) return Ui.label("Akun utama", "cell-link-muted");
        if (account.active()) {
            return Ui.link("Nonaktifkan", () -> showModal("shield", "orange", "Nonaktifkan akun Kasir?",
                    "Akun tidak dapat login setelah dinonaktifkan.",
                    new String[][]{{"Username", account.username()}, {"ID pengguna", account.code()},
                            {"Status setelah tindakan", "Nonaktif"}},
                    "Batal", null, "Nonaktifkan", () -> toggleAccount(account, false)));
        }
        return Ui.link("Aktifkan", () -> showModal("shield", "green", "Aktifkan akun Kasir?",
                "Akun dapat login kembali setelah diaktifkan.",
                new String[][]{{"Username", account.username()}, {"ID pengguna", account.code()},
                        {"Status setelah tindakan", "Aktif"}},
                "Batal", null, "Aktifkan", () -> toggleAccount(account, true)));
    }

    private void toggleAccount(Rows.Account account, boolean active) {
        try {
            service.setAccountActive(currentUser, account.id(), active);
            showAccounts();
        } catch (Exception ex) { showError(ex); }
    }

    // =====================================================================================
    // Util
    // =====================================================================================

    private Scene createScene(Region root) {
        var bounds = Screen.getPrimary().getVisualBounds();
        double width = Math.min(1440, bounds.getWidth() * 0.96);
        double height = Math.min(900, bounds.getHeight() * 0.94);
        Scene scene = new Scene(root, width, height);
        var css = getClass().getResource("/com/gymbarcelona/app.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        return scene;
    }

    public static void main(String[] args) { launch(args); }
}
