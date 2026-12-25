package com.gymbarcelona.service;

import com.gymbarcelona.ui.AppDate;

import com.gymbarcelona.data.Database;
import com.gymbarcelona.model.Rows;
import com.gymbarcelona.model.SessionUser;
import org.mindrot.jbcrypt.BCrypt;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Aturan bisnis inti. Operasi registrasi/perpanjangan/pembayaran dibuat atomik
 * agar data pembayaran dan keanggotaan tidak tersimpan setengah jalan.
 */
public class GymService {

    public SessionUser login(String username, String password) throws SQLException {
        String sql = "SELECT id_pengguna, username, password_hash, peran FROM pengguna WHERE username = ? AND aktif = 1";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !BCrypt.checkpw(password, rs.getString("password_hash"))) {
                    throw new IllegalArgumentException("Username atau password salah.");
                }
                return new SessionUser(rs.getInt("id_pengguna"), rs.getString("username"), rs.getString("peran"));
            }
        }
    }

    public int createTariff(SessionUser actor, boolean daily, boolean monthly,
                            String category, BigDecimal amount) throws SQLException {
        requireOwner(actor);
        if (daily == monthly) throw new IllegalArgumentException("Pilih tepat satu: harian atau bulanan.");
        if (amount == null || amount.signum() < 0)
            throw new IllegalArgumentException("Nominal tarif tidak valid.");
        if (amount.signum() == 0)
            throw new IllegalArgumentException("Nominal tarif harus lebih dari nol.");

        validateCategory(category);

        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                // Nonaktifkan tarif lama pada kombinasi yang sama agar aturan satu tarif aktif terjaga.
                try (PreparedStatement off = c.prepareStatement("""
                    UPDATE tarif_keanggotaan SET status_aktif = 0
                    WHERE is_harian = ? AND is_bulanan = ? AND kategori_anggota = ? AND status_aktif = 1
                    """)) {
                    off.setInt(1, daily ? 1 : 0);
                    off.setInt(2, monthly ? 1 : 0);
                    off.setString(3, category);
                    off.executeUpdate();
                }
                int id;
                try (PreparedStatement insert = c.prepareStatement("""
                    INSERT INTO tarif_keanggotaan
                    (id_pengguna, is_harian, is_bulanan, kategori_anggota, nominal, status_aktif)
                    VALUES (?, ?, ?, ?, ?, 1)
                    """, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    insert.setInt(1, actor.id());
                    insert.setInt(2, daily ? 1 : 0);
                    insert.setInt(3, monthly ? 1 : 0);
                    insert.setString(4, category);
                    insert.setBigDecimal(5, amount);
                    insert.executeUpdate();
                    try (ResultSet keys = insert.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("ID tarif tidak berhasil dibuat.");
                        id = keys.getInt(1);
                    }
                }
                c.commit();
                return id;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    /** Registrasi bulanan + pembayaran pertama dalam satu transaksi database. */
    public int registerMember(String name, String category, LocalDate joinDate,
                              SessionUser actor) throws SQLException {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Nama anggota wajib diisi.");
        validateCategory(category);
        if (joinDate == null) throw new IllegalArgumentException("Tanggal masuk wajib diisi.");

        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                Rows.Tariff tariff = findActiveTariff(c, false, true, category);
                if (tariff == null) throw new IllegalArgumentException("Tarif bulanan aktif untuk kategori tersebut belum tersedia.");

                LocalDate endDate = joinDate.plusMonths(1);
                int memberId;
                try (PreparedStatement insert = c.prepareStatement("""
                    INSERT INTO keanggotaan
                    (id_tarif, id_pengguna, nama_anggota, tanggal_masuk, tanggal_berakhir)
                    VALUES (?, ?, ?, ?, ?)
                    """, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    insert.setInt(1, tariff.id());
                    insert.setInt(2, actor.id());
                    insert.setString(3, name.trim());
                    insert.setString(4, joinDate.toString());
                    insert.setString(5, endDate.toString());
                    insert.executeUpdate();
                    try (ResultSet keys = insert.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("ID anggota tidak berhasil dibuat.");
                        memberId = keys.getInt(1);
                    }
                }
                insertPayment(c, tariff.id(), memberId, actor.id(), name.trim(), joinDate, tariff.amount());
                c.commit();
                return memberId;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    /** Perpanjangan satu bulan; jika masih aktif, hitung dari tanggal berakhir saat ini. */
    public int extendMembership(int memberId, LocalDate paymentDate, SessionUser actor) throws SQLException {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                String memberSql = """
                    SELECT k.nama_anggota, k.tanggal_berakhir, t.kategori_anggota
                    FROM keanggotaan k JOIN tarif_keanggotaan t ON t.id_tarif = k.id_tarif
                    WHERE k.id_keanggotaan = ?
                    """;
                String name;
                LocalDate oldEnd;
                String category;
                try (PreparedStatement ps = c.prepareStatement(memberSql)) {
                    ps.setInt(1, memberId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new IllegalArgumentException("Anggota tidak ditemukan.");
                        name = rs.getString("nama_anggota");
                        oldEnd = LocalDate.parse(rs.getString("tanggal_berakhir"));
                        category = rs.getString("kategori_anggota");
                    }
                }
                Rows.Tariff tariff = findActiveTariff(c, false, true, category);
                if (tariff == null) throw new IllegalArgumentException("Tarif bulanan aktif tidak ditemukan.");
                LocalDate baseDate = oldEnd.isAfter(paymentDate) ? oldEnd : paymentDate;
                LocalDate newEnd = baseDate.plusMonths(1);

                try (PreparedStatement update = c.prepareStatement("""
                    UPDATE keanggotaan SET id_tarif = ?, tanggal_berakhir = ? WHERE id_keanggotaan = ?
                    """)) {
                    update.setInt(1, tariff.id());
                    update.setString(2, newEnd.toString());
                    update.setInt(3, memberId);
                    update.executeUpdate();
                }
                int paymentId = insertPayment(c, tariff.id(), memberId, actor.id(), name, paymentDate, tariff.amount());
                c.commit();
                return paymentId;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    /** Pembayaran pengunjung harian: id_keanggotaan sengaja NULL, tetapi kunjungan tercatat. */
    public int recordDailyVisitor(String visitorName, LocalDate date, SessionUser actor) throws SQLException {
        if (visitorName == null || visitorName.isBlank()) throw new IllegalArgumentException("Nama pengunjung wajib diisi.");
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                Rows.Tariff tariff = findActiveTariff(c, true, false, "SEMUA");
                if (tariff == null) throw new IllegalArgumentException("Tarif harian aktif belum tersedia.");
                int paymentId = insertPayment(c, tariff.id(), null, actor.id(), visitorName.trim(), date, tariff.amount());
                try (PreparedStatement visit = c.prepareStatement("""
                    INSERT INTO kunjungan
                    (id_keanggotaan, nama_pengunjung, jenis_kunjungan, id_pembayaran, id_pengguna, tanggal_kunjungan)
                    VALUES (NULL, ?, 'HARIAN', ?, ?, ?)
                    """)) {
                    visit.setString(1, visitorName.trim());
                    visit.setInt(2, paymentId);
                    visit.setInt(3, actor.id());
                    visit.setString(4, date.toString());
                    visit.executeUpdate();
                }
                c.commit();
                return paymentId;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    /** Check-in anggota bulanan tidak membuat pembayaran baru. */
    public void checkInMember(int memberId, LocalDate date, SessionUser actor) throws SQLException {
        try (Connection c = Database.getConnection()) {
            String sql = "SELECT nama_anggota, tanggal_berakhir FROM keanggotaan WHERE id_keanggotaan = ?";
            String name;
            LocalDate end;
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, memberId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new IllegalArgumentException("Anggota tidak ditemukan.");
                    name = rs.getString("nama_anggota");
                    end = LocalDate.parse(rs.getString("tanggal_berakhir"));
                }
            }
            if (end.isBefore(date)) throw new IllegalArgumentException("Keanggotaan sudah berakhir. Lakukan perpanjangan terlebih dahulu.");
            try (PreparedStatement insert = c.prepareStatement("""
                INSERT INTO kunjungan
                (id_keanggotaan, nama_pengunjung, jenis_kunjungan, id_pembayaran, id_pengguna, tanggal_kunjungan)
                VALUES (?, ?, 'ANGGOTA', NULL, ?, ?)
                """)) {
                insert.setInt(1, memberId);
                insert.setString(2, name);
                insert.setInt(3, actor.id());
                insert.setString(4, date.toString());
                insert.executeUpdate();
            }
        }
    }

    private int insertPayment(Connection c, int tariffId, Integer memberId, int userId,
                              String payer, LocalDate date, BigDecimal amount) throws SQLException {
        try (PreparedStatement insert = c.prepareStatement("""
            INSERT INTO pembayaran
            (id_tarif, id_keanggotaan, id_pengguna, nama_pembayar, tanggal_pembayaran, nominal)
            VALUES (?, ?, ?, ?, ?, ?)
            """, PreparedStatement.RETURN_GENERATED_KEYS)) {
            insert.setInt(1, tariffId);
            if (memberId == null) insert.setNull(2, java.sql.Types.INTEGER);
            else insert.setInt(2, memberId);
            insert.setInt(3, userId);
            insert.setString(4, payer);
            insert.setString(5, date.toString());
            insert.setBigDecimal(6, amount);
            insert.executeUpdate();
            try (ResultSet keys = insert.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("ID pembayaran tidak berhasil dibuat.");
                return keys.getInt(1);
            }
        }
    }

    private Rows.Tariff findActiveTariff(Connection c, boolean daily, boolean monthly,
                                         String category) throws SQLException {
        String sql = """
            SELECT id_tarif, is_harian, is_bulanan, kategori_anggota, nominal, status_aktif
            FROM tarif_keanggotaan
            WHERE is_harian = ? AND is_bulanan = ? AND status_aktif = 1
              AND kategori_anggota IN (?, 'SEMUA')
            ORDER BY CASE WHEN kategori_anggota = ? THEN 0 ELSE 1 END
            LIMIT 1
            """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, daily ? 1 : 0);
            ps.setInt(2, monthly ? 1 : 0);
            ps.setString(3, category);
            ps.setString(4, category);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                int id = rs.getInt("id_tarif");
                String code = formatCode("TR", id);
                String type = daily ? "Harian" : "Bulanan";
                return new Rows.Tariff(id, code, type, rs.getString("kategori_anggota"),
                        rs.getBigDecimal("nominal"), rs.getInt("status_aktif") == 1, "");
            }
        }
    }

    /** Tarif aktif untuk kombinasi tertentu; kategori spesifik didahulukan, lalu SEMUA. */
    public Rows.Tariff activeTariff(boolean daily, boolean monthly, String category) throws SQLException {
        try (Connection c = Database.getConnection()) {
            return findActiveTariff(c, daily, monthly, category);
        }
    }

    /** Kode tarif aktif dengan kategori yang persis sama (tanpa fallback); null bila belum ada. */
    public String exactActiveTariffCode(boolean daily, boolean monthly, String category) throws SQLException {
        String sql = """
            SELECT id_tarif FROM tarif_keanggotaan
            WHERE is_harian = ? AND is_bulanan = ? AND kategori_anggota = ? AND status_aktif = 1
            LIMIT 1
            """;
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, daily ? 1 : 0);
            ps.setInt(2, monthly ? 1 : 0);
            ps.setString(3, category);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? formatCode("TR", rs.getInt(1)) : null;
            }
        }
    }

    public Rows.DashboardStats dashboardStats(LocalDate date) throws SQLException {
        String today = date.toString();
        String monthStart = date.withDayOfMonth(1).toString();
        long total = scalarLong("SELECT COUNT(*) FROM keanggotaan");
        long active = scalarLong("SELECT COUNT(*) FROM keanggotaan WHERE tanggal_berakhir >= ?", today);
        long expired = scalarLong("SELECT COUNT(*) FROM keanggotaan WHERE tanggal_berakhir < ?", today);
        long newThisMonth = scalarLong(
                "SELECT COUNT(*) FROM keanggotaan WHERE tanggal_masuk >= ? AND tanggal_masuk <= ?", monthStart, today);
        long payments = scalarLong("SELECT COUNT(*) FROM pembayaran WHERE tanggal_pembayaran = ?", today);
        long visits = scalarLong("SELECT COUNT(*) FROM kunjungan WHERE tanggal_kunjungan = ?", today);
        BigDecimal income = scalarDecimal(
                "SELECT COALESCE(SUM(nominal), 0) FROM pembayaran WHERE tanggal_pembayaran = ?", today);
        return new Rows.DashboardStats(total, active, newThisMonth, expired, payments, income, visits);
    }

    /** Ringkasan transaksi pada satu tanggal, dipisah bulanan dan harian. */
    public Rows.PaymentStats paymentStats(LocalDate date) throws SQLException {
        String sql = """
            SELECT t.is_harian AS harian, COUNT(*) AS jumlah, COALESCE(SUM(p.nominal), 0) AS total
            FROM pembayaran p JOIN tarif_keanggotaan t ON t.id_tarif = p.id_tarif
            WHERE p.tanggal_pembayaran = ?
            GROUP BY t.is_harian
            """;
        long monthlyCount = 0, dailyCount = 0;
        BigDecimal monthlyAmount = BigDecimal.ZERO, dailyAmount = BigDecimal.ZERO;
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, date.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal total = rs.getBigDecimal("total");
                    if (total == null) total = BigDecimal.ZERO;
                    if (rs.getInt("harian") == 1) { dailyCount = rs.getLong("jumlah"); dailyAmount = total; }
                    else { monthlyCount = rs.getLong("jumlah"); monthlyAmount = total; }
                }
            }
        }
        return new Rows.PaymentStats(monthlyCount + dailyCount, monthlyAmount, monthlyCount, dailyAmount, dailyCount);
    }

    /** Total pembayaran per hari untuk {@code days} hari yang berakhir pada tanggal {@code end}. */
    public List<Rows.DayTotal> revenueByDay(LocalDate end, int days) throws SQLException {
        LocalDate start = end.minusDays(days - 1L);
        Map<LocalDate, BigDecimal> sums = new HashMap<>();
        String sql = """
            SELECT tanggal_pembayaran AS tgl, SUM(nominal) AS total FROM pembayaran
            WHERE tanggal_pembayaran >= ? AND tanggal_pembayaran <= ?
            GROUP BY tanggal_pembayaran
            """;
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, start.toString());
            ps.setString(2, end.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal total = rs.getBigDecimal("total");
                    sums.put(LocalDate.parse(rs.getString("tgl")), total == null ? BigDecimal.ZERO : total);
                }
            }
        }
        List<Rows.DayTotal> rows = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            LocalDate d = start.plusDays(i);
            rows.add(new Rows.DayTotal(d, sums.getOrDefault(d, BigDecimal.ZERO)));
        }
        return rows;
    }

    private long scalarLong(String sql, String... params) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setString(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getLong(1); }
        }
    }

    private BigDecimal scalarDecimal(String sql, String... params) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setString(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                BigDecimal value = rs.getBigDecimal(1);
                return value == null ? BigDecimal.ZERO : value;
            }
        }
    }

    public List<Rows.Tariff> listTariffs() throws SQLException {
        List<Rows.Tariff> rows = new ArrayList<>();
        String sql = """
            SELECT t.id_tarif, t.is_harian, t.kategori_anggota, t.nominal, t.status_aktif, u.username
            FROM tarif_keanggotaan t JOIN pengguna u ON u.id_pengguna = t.id_pengguna
            ORDER BY t.id_tarif ASC
            """;
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("id_tarif");
                rows.add(new Rows.Tariff(id, formatCode("TR", id), rs.getInt("is_harian") == 1 ? "Harian" : "Bulanan",
                        rs.getString("kategori_anggota"), rs.getBigDecimal("nominal"),
                        rs.getInt("status_aktif") == 1, rs.getString("username")));
            }
        }
        return rows;
    }

    private static final String MEMBER_SELECT = """
        SELECT k.id_keanggotaan, k.id_tarif, k.id_pengguna, k.nama_anggota, k.tanggal_masuk, k.tanggal_berakhir,
               t.kategori_anggota, t.nominal, u.username
        FROM keanggotaan k
        JOIN tarif_keanggotaan t ON t.id_tarif = k.id_tarif
        JOIN pengguna u ON u.id_pengguna = k.id_pengguna
        """;

    private Rows.Member mapMember(ResultSet rs) throws SQLException {
        int id = rs.getInt("id_keanggotaan");
        LocalDate end = LocalDate.parse(rs.getString("tanggal_berakhir"));
        return new Rows.Member(id, formatCode("AG", id), rs.getString("nama_anggota"),
                rs.getString("kategori_anggota"), LocalDate.parse(rs.getString("tanggal_masuk")), end,
                end.isBefore(AppDate.today()) ? "Berakhir" : "Aktif",
                formatCode("TR", rs.getInt("id_tarif")), rs.getBigDecimal("nominal"),
                rs.getString("username"), formatCode("USR", rs.getInt("id_pengguna")));
    }

    public List<Rows.Member> listMembers() throws SQLException {
        List<Rows.Member> rows = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(MEMBER_SELECT + "ORDER BY k.id_keanggotaan DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) rows.add(mapMember(rs));
        }
        return rows;
    }

    /** Satu anggota berdasarkan ID, atau null bila tidak ada. */
    public Rows.Member getMember(int memberId) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(MEMBER_SELECT + "WHERE k.id_keanggotaan = ?")) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapMember(rs) : null;
            }
        }
    }

    private static final String PAYMENT_SELECT = """
        SELECT p.id_pembayaran, p.id_tarif, p.id_keanggotaan, p.nama_pembayar, p.tanggal_pembayaran, p.nominal,
               t.is_harian, u.username
        FROM pembayaran p
        JOIN tarif_keanggotaan t ON t.id_tarif = p.id_tarif
        JOIN pengguna u ON u.id_pengguna = p.id_pengguna
        """;

    public List<Rows.Payment> listPayments() throws SQLException {
        return queryPayments("", null, 0);
    }

    /** Pembayaran terbaru, dibatasi sejumlah {@code limit}. */
    public List<Rows.Payment> listPayments(int limit) throws SQLException {
        return queryPayments("", null, limit);
    }

    public List<Rows.Payment> listMemberPayments(int memberId) throws SQLException {
        return queryPayments("WHERE p.id_keanggotaan = ? ", memberId, 0);
    }

    private List<Rows.Payment> queryPayments(String where, Integer param, int limit) throws SQLException {
        List<Rows.Payment> rows = new ArrayList<>();
        String sql = PAYMENT_SELECT + where + "ORDER BY p.id_pembayaran DESC" + (limit > 0 ? " LIMIT " + limit : "");
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (param != null) ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id_pembayaran");
                    int memberId = rs.getInt("id_keanggotaan");
                    String memberCode = rs.wasNull() ? "—" : formatCode("AG", memberId);
                    rows.add(new Rows.Payment(id, formatCode("PY", id), rs.getString("nama_pembayar"),
                            rs.getInt("is_harian") == 1 ? "Harian" : "Bulanan", memberCode,
                            formatCode("TR", rs.getInt("id_tarif")), rs.getBigDecimal("nominal"),
                            LocalDate.parse(rs.getString("tanggal_pembayaran")), rs.getString("username")));
                }
            }
        }
        return rows;
    }

    public List<Rows.Visit> listVisits() throws SQLException {
        List<Rows.Visit> rows = new ArrayList<>();
        String sql = """
            SELECT v.*, u.username FROM kunjungan v
            JOIN pengguna u ON u.id_pengguna = v.id_pengguna
            ORDER BY v.id_kunjungan DESC
            """;
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("id_kunjungan");
                rows.add(new Rows.Visit(id, formatCode("KN", id), rs.getString("nama_pengunjung"),
                        rs.getString("jenis_kunjungan"), LocalDate.parse(rs.getString("tanggal_kunjungan")),
                        rs.getString("username")));
            }
        }
        return rows;
    }

    public List<Rows.Account> listAccounts() throws SQLException {
        List<Rows.Account> rows = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(
                "SELECT id_pengguna, username, peran, aktif FROM pengguna ORDER BY id_pengguna");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("id_pengguna");
                rows.add(new Rows.Account(id, formatCode("USR", id), rs.getString("username"),
                        rs.getString("peran"), rs.getInt("aktif") == 1));
            }
        }
        return rows;
    }

    public void createAccount(SessionUser actor, String username, String password, String role) throws SQLException {
        requireOwner(actor);
        if (username == null || username.isBlank() || password == null || password.length() < 6)
            throw new IllegalArgumentException("Username wajib diisi dan password minimal 6 karakter.");
        if (!"OWNER".equals(role) && !"KASIR".equals(role)) throw new IllegalArgumentException("Peran tidak valid.");
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(
                "INSERT INTO pengguna(username, password_hash, peran, aktif) VALUES (?, ?, ?, 1)")) {
            ps.setString(1, username.trim());
            ps.setString(2, BCrypt.hashpw(password, BCrypt.gensalt()));
            ps.setString(3, role);
            ps.executeUpdate();
        } catch (SQLException e) {
            String message = e.getMessage() == null ? "" : e.getMessage().toUpperCase();
            if (message.contains("UNIQUE")) throw new IllegalArgumentException("Username sudah digunakan.");
            throw e;
        }
    }

    public void setAccountActive(SessionUser actor, int accountId, boolean active) throws SQLException {
        requireOwner(actor);
        if (actor.id() == accountId && !active)
            throw new IllegalArgumentException("Akun yang sedang digunakan tidak dapat dinonaktifkan.");
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(
                "UPDATE pengguna SET aktif = ? WHERE id_pengguna = ?")) {
            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, accountId);
            ps.executeUpdate();
        }
    }

    /** Kode tampilan: AG berformat 5 digit (AG-00241), lainnya 4 digit (PY-0048, TR-0003, USR-0002). */
    public static String formatCode(String prefix, int id) {
        int width = "AG".equals(prefix) ? 5 : 4;
        return prefix + "-" + String.format("%0" + width + "d", id);
    }

    private static void validateCategory(String category) {
        if (!List.of("LAKI_LAKI", "PEREMPUAN", "SEMUA").contains(category))
            throw new IllegalArgumentException("Kategori anggota tidak valid.");
    }

    private static void requireOwner(SessionUser actor) {
        if (actor == null || !actor.isOwner()) throw new SecurityException("Fitur ini hanya dapat digunakan Owner.");
    }
}
