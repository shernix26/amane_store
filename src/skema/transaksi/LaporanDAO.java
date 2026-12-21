package skema.transaksi;

import Utils.KoneksiDatabase;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class LaporanDAO {

    public List<PendapatanGame> getPendapatanPerGame() throws SQLException {
        String sql
                = "SELECT g.nama_game, COALESCE(SUM(s.subtotal), 0) AS pendapatan "
                + "FROM public.game g "
                + "LEFT JOIN ( "
                + "    SELECT b.id_game, dt.subtotal FROM \"detailTransaksi\" dt "
                + "    JOIN transaksi t ON t.id_transaksi = dt.id_transaksi "
                + "    JOIN public.barang b ON b.id_barang = dt.id_barang "
                + "    WHERE UPPER(t.status) = 'SUCCESS' "
                + "    UNION ALL "
                + "    SELECT p.id_game, dt.subtotal FROM \"detailTransaksi\" dt "
                + "    JOIN transaksi t ON t.id_transaksi = dt.id_transaksi "
                + "    JOIN public.paket p ON p.id_paket = dt.id_paket "
                + "    WHERE UPPER(t.status) = 'SUCCESS' "
                + ") s ON s.id_game = g.id_game "
                + "GROUP BY g.nama_game ORDER BY pendapatan DESC, g.nama_game";
        List<PendapatanGame> daftar = new ArrayList<>();
        try (Connection conn = KoneksiDatabase.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                daftar.add(new PendapatanGame(rs.getString(1), rs.getBigDecimal(2)));
            }
        }
        return daftar;
    }

    public List<StatusTransaksi> getStatusTransaksi() throws SQLException {
        String sql
                = "SELECT s.status, COALESCE(c.jumlah, 0) "
                + "FROM (VALUES ('SUCCESS'), ('FAILED'), ('PENDING'), "
                + "('PROCESSING'), ('CANCELLED')) AS s(status) "
                + "LEFT JOIN (SELECT UPPER(status) AS status, COUNT(*) AS jumlah "
                + "FROM transaksi GROUP BY UPPER(status)) c ON c.status = s.status";
        List<StatusTransaksi> daftar = new ArrayList<>();
        try (Connection conn = KoneksiDatabase.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                daftar.add(new StatusTransaksi(rs.getString(1), rs.getLong(2)));
            }
        }
        return daftar;
    }

    public List<TransaksiHarian> getTransaksiPerHari() throws SQLException {
        String sql
                = "SELECT minggu::date, COALESCE(COUNT(t.id_transaksi), 0) "
                + "FROM generate_series( "
                + "    date_trunc('week', COALESCE((SELECT MIN(tanggal) FROM transaksi), CURRENT_DATE))::date, "
                + "    date_trunc('week', CURRENT_DATE)::date, "
                + "    INTERVAL '1 week' "
                + ") AS minggu "
                + "LEFT JOIN transaksi t "
                + "    ON date_trunc('week', t.tanggal)::date = minggu::date "
                + "GROUP BY minggu ORDER BY minggu";
        List<TransaksiHarian> daftar = new ArrayList<>();
        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                daftar.add(new TransaksiHarian(rs.getDate(1).toLocalDate(), rs.getLong(2)));
            }
        }
        return daftar;
    }

    public static class PendapatanGame {
        public final String namaGame;
        public final BigDecimal pendapatan;
        public PendapatanGame(String namaGame, BigDecimal pendapatan) {
            this.namaGame = namaGame;
            this.pendapatan = pendapatan;
        }
    }

    public static class StatusTransaksi {
        public final String status;
        public final long jumlah;
        public StatusTransaksi(String status, long jumlah) {
            this.status = status;
            this.jumlah = jumlah;
        }
    }

    public static class TransaksiHarian {
        public final LocalDate tanggal;
        public final long jumlah;
        public TransaksiHarian(LocalDate tanggal, long jumlah) {
            this.tanggal = tanggal;
            this.jumlah = jumlah;
        }
    }
    
    
    
    public DataLaporan getDataLaporan() throws SQLException {
        DashboardDAO.RingkasanDashboard ringkasan = new DashboardDAO().getRingkasanDashboard();
        return new DataLaporan(ringkasan, getPendapatanPerGame(), getStatusTransaksi(), getTransaksiPerHari());
    }
    public static class DataLaporan {
        public final DashboardDAO.RingkasanDashboard ringkasan;
        public final List<PendapatanGame> pendapatanPerGame;
        public final List<StatusTransaksi> statusTransaksi;
        public final List<TransaksiHarian> transaksiHarian;
        public String periode;
        public DataLaporan(
                DashboardDAO.RingkasanDashboard ringkasan,
                List<PendapatanGame> pendapatanPerGame,
                List<StatusTransaksi> statusTransaksi,
                List<TransaksiHarian> transaksiHarian
        ) {
            this.ringkasan = ringkasan;
            this.pendapatanPerGame = pendapatanPerGame;
            this.statusTransaksi = statusTransaksi;
            this.transaksiHarian = transaksiHarian;
        }
    }
    
    
    
    public DataLaporan getDataLaporan(LocalDate awal, LocalDate akhir) throws SQLException {
        DataLaporan data = new DataLaporan(
                getRingkasan(awal, akhir),
                getPendapatanPerGame(awal, akhir),
                getStatusTransaksi(awal, akhir),
                getTransaksiPerHari(awal, akhir)
        );
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd MMMM yyyy", new Locale("id", "ID"));
        data.periode = awal.format(format) + " - " + akhir.format(format);
        return data;
    }

    private DashboardDAO.RingkasanDashboard getRingkasan(LocalDate awal, LocalDate akhir) throws SQLException {
        String sql
                = "SELECT COUNT(*), "
                + "COALESCE(SUM(CASE WHEN UPPER(status) = 'SUCCESS' THEN total ELSE 0 END), 0), "
                + "COUNT(DISTINCT id_user) "
                + "FROM transaksi WHERE tanggal::date BETWEEN ? AND ?";
        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            isiTanggal(ps, awal, akhir);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new DashboardDAO.RingkasanDashboard(
                        rs.getLong(1),
                        rs.getBigDecimal(2),
                        rs.getLong(3)
                );
            }
        }
    }

    public List<PendapatanGame> getPendapatanPerGame(LocalDate awal, LocalDate akhir) throws SQLException {
        String sql
                = "SELECT g.nama_game, COALESCE(SUM(s.subtotal), 0) AS pendapatan "
                + "FROM public.game g "
                + "LEFT JOIN ( "
                + "    SELECT b.id_game, dt.subtotal FROM \"detailTransaksi\" dt "
                + "    JOIN transaksi t ON t.id_transaksi = dt.id_transaksi "
                + "    JOIN public.barang b ON b.id_barang = dt.id_barang "
                + "    WHERE UPPER(t.status) = 'SUCCESS' "
                + "      AND t.tanggal::date BETWEEN ? AND ? "
                + "    UNION ALL "
                + "    SELECT p.id_game, dt.subtotal FROM \"detailTransaksi\" dt "
                + "    JOIN transaksi t ON t.id_transaksi = dt.id_transaksi "
                + "    JOIN public.paket p ON p.id_paket = dt.id_paket "
                + "    WHERE UPPER(t.status) = 'SUCCESS' "
                + "      AND t.tanggal::date BETWEEN ? AND ? "
                + ") s ON s.id_game = g.id_game "
                + "GROUP BY g.nama_game ORDER BY pendapatan DESC, g.nama_game";
        List<PendapatanGame> daftar = new ArrayList<>();
        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            java.sql.Date mulai = java.sql.Date.valueOf(awal);
            java.sql.Date selesai = java.sql.Date.valueOf(akhir);
            ps.setDate(1, mulai);
            ps.setDate(2, selesai);
            ps.setDate(3, mulai);
            ps.setDate(4, selesai);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(new PendapatanGame(rs.getString(1), rs.getBigDecimal(2)));
                }
            }
        }
        return daftar;
    }

    public List<StatusTransaksi> getStatusTransaksi(LocalDate awal, LocalDate akhir) throws SQLException {
        String sql
                = "SELECT s.status, COALESCE(c.jumlah, 0) "
                + "FROM (VALUES ('SUCCESS'), ('FAILED'), ('PENDING'), "
                + "('PROCESSING'), ('CANCELLED')) AS s(status) "
                + "LEFT JOIN (SELECT UPPER(status) AS status, COUNT(*) AS jumlah "
                + "FROM transaksi WHERE tanggal::date BETWEEN ? AND ? "
                + "GROUP BY UPPER(status)) c ON c.status = s.status";
        List<StatusTransaksi> daftar = new ArrayList<>();
        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            isiTanggal(ps, awal, akhir);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(new StatusTransaksi(rs.getString(1), rs.getLong(2)));
                }
            }
        }
        return daftar;
    }

    public List<TransaksiHarian> getTransaksiPerHari(LocalDate awal, LocalDate akhir) throws SQLException {
        String sql
                = "SELECT hari::date, COALESCE(COUNT(t.id_transaksi), 0) "
                + "FROM generate_series(CAST(? AS date), CAST(? AS date), INTERVAL '1 day') AS hari "
                + "LEFT JOIN transaksi t ON t.tanggal::date = hari::date "
                + "GROUP BY hari ORDER BY hari";
        List<TransaksiHarian> daftar = new ArrayList<>();
        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            isiTanggal(ps, awal, akhir);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(new TransaksiHarian(rs.getDate(1).toLocalDate(), rs.getLong(2)));
                }
            }
        }
        return daftar;
    }

    private void isiTanggal(PreparedStatement ps, LocalDate awal, LocalDate akhir) throws SQLException {
        ps.setDate(1, java.sql.Date.valueOf(awal));
        ps.setDate(2, java.sql.Date.valueOf(akhir));
    }
}