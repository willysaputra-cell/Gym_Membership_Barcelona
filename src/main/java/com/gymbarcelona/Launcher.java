package com.gymbarcelona;

/**
 * Titik masuk yang tidak meng-extend Application, sehingga aplikasi dapat dijalankan
 * langsung dari tombol Run di VS Code tanpa pengaturan module-path JavaFX.
 */
public class Launcher {
    public static void main(String[] args) {
        MainApp.main(args);
    }
}
