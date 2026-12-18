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
                = "SELECT hari::date, COALESCE(COUNT(t.id_transaksi), 0) "
                + "FROM generate_series( "
                + "    COALESCE((SELECT MIN(tanggal)::date FROM transaksi), CURRENT_DATE), "
                + "    CURRENT_DATE, "
                + "    INTERVAL '1 day' "
                + ") AS hari "
                + "LEFT JOIN transaksi t ON t.tanggal::date = hari::date "
                + "GROUP BY hari ORDER BY hari";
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
}