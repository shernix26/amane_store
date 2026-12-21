package skema.transaksi;

import Utils.KoneksiDatabase;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LaporanDAO {

    // =====================================================
    // PENDAPATAN PER GAME
    // FUNCTION: fn_laporan_pendapatan_per_game
    // =====================================================
    public List<PendapatanGame> getPendapatanPerGame()
            throws SQLException {

        return getPendapatanPerGame(null, null);
    }

    public List<PendapatanGame> getPendapatanPerGame(
            LocalDate awal,
            LocalDate akhir) throws SQLException {

        List<PendapatanGame> daftar = new ArrayList<>();

        String sql
                = "SELECT nama_game, pendapatan "
                + "FROM public.fn_laporan_pendapatan_per_game(?, ?)";

        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {

            isiRentangTanggal(ps, awal, akhir);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    daftar.add(new PendapatanGame(
                            rs.getString("nama_game"),
                            rs.getBigDecimal("pendapatan")
                    ));
                }
            }
        }

        return daftar;
    }

    // =====================================================
    // REKAP STATUS TRANSAKSI
    // FUNCTION: fn_laporan_status_transaksi
    // =====================================================
    public List<StatusTransaksi> getStatusTransaksi()
            throws SQLException {

        return getStatusTransaksi(null, null);
    }

    public List<StatusTransaksi> getStatusTransaksi(
            LocalDate awal,
            LocalDate akhir) throws SQLException {

        List<StatusTransaksi> daftar = new ArrayList<>();

        String sql
                = "SELECT status, jumlah "
                + "FROM public.fn_laporan_status_transaksi(?, ?)";

        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {

            isiRentangTanggal(ps, awal, akhir);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    daftar.add(new StatusTransaksi(
                            rs.getString("status"),
                            rs.getLong("jumlah")
                    ));
                }
            }
        }

        return daftar;
    }

    // =====================================================
    // REKAP TRANSAKSI MINGGUAN
    // FUNCTION: fn_laporan_transaksi_mingguan
    // Digunakan untuk laporan tanpa filter tanggal
    // =====================================================
    public List<TransaksiHarian> getTransaksiPerHari()
            throws SQLException {

        List<TransaksiHarian> daftar = new ArrayList<>();

        String sql
                = "SELECT tanggal, jumlah "
                + "FROM public.fn_laporan_transaksi_mingguan()";

        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                daftar.add(new TransaksiHarian(
                        rs.getDate("tanggal").toLocalDate(),
                        rs.getLong("jumlah")
                ));
            }
        }

        return daftar;
    }

    // =====================================================
    // REKAP TRANSAKSI HARIAN
    // FUNCTION: fn_laporan_transaksi_harian
    // Digunakan untuk laporan berdasarkan periode
    // =====================================================
    public List<TransaksiHarian> getTransaksiPerHari(
            LocalDate awal,
            LocalDate akhir) throws SQLException {

        List<TransaksiHarian> daftar = new ArrayList<>();

        String sql
                = "SELECT tanggal, jumlah "
                + "FROM public.fn_laporan_transaksi_harian(?, ?)";

        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, java.sql.Date.valueOf(awal));
            ps.setDate(2, java.sql.Date.valueOf(akhir));

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    daftar.add(new TransaksiHarian(
                            rs.getDate("tanggal").toLocalDate(),
                            rs.getLong("jumlah")
                    ));
                }
            }
        }

        return daftar;
    }

    // =====================================================
    // MODEL PENDAPATAN GAME
    // =====================================================
    public static class PendapatanGame {

        public final String namaGame;
        public final BigDecimal pendapatan;

        public PendapatanGame(
                String namaGame,
                BigDecimal pendapatan) {

            this.namaGame = namaGame;
            this.pendapatan = pendapatan;
        }
    }

    // =====================================================
    // MODEL STATUS TRANSAKSI
    // =====================================================
    public static class StatusTransaksi {

        public final String status;
        public final long jumlah;

        public StatusTransaksi(
                String status,
                long jumlah) {

            this.status = status;
            this.jumlah = jumlah;
        }
    }

    // =====================================================
    // MODEL TRANSAKSI HARIAN
    // =====================================================
    public static class TransaksiHarian {

        public final LocalDate tanggal;
        public final long jumlah;

        public TransaksiHarian(
                LocalDate tanggal,
                long jumlah) {

            this.tanggal = tanggal;
            this.jumlah = jumlah;
        }
    }

    // =====================================================
    // MODEL DATA LAPORAN
    // =====================================================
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
                List<TransaksiHarian> transaksiHarian) {

            this.ringkasan = ringkasan;
            this.pendapatanPerGame = pendapatanPerGame;
            this.statusTransaksi = statusTransaksi;
            this.transaksiHarian = transaksiHarian;
        }
    }

    // =====================================================
    // DATA LAPORAN TANPA FILTER TANGGAL
    // =====================================================
    public DataLaporan getDataLaporan() throws SQLException {

        DashboardDAO.RingkasanDashboard ringkasan
                = new DashboardDAO().getRingkasanDashboard();

        return new DataLaporan(
                ringkasan,
                getPendapatanPerGame(),
                getStatusTransaksi(),
                getTransaksiPerHari()
        );
    }

    // =====================================================
    // DATA LAPORAN BERDASARKAN PERIODE
    // =====================================================
    public DataLaporan getDataLaporan(
            LocalDate awal,
            LocalDate akhir) throws SQLException {

        if (awal == null || akhir == null) {
            throw new IllegalArgumentException(
                    "Tanggal awal dan akhir wajib diisi."
            );
        }

        if (awal.isAfter(akhir)) {
            throw new IllegalArgumentException(
                    "Tanggal awal tidak boleh melebihi tanggal akhir."
            );
        }

        DataLaporan data = new DataLaporan(
                getRingkasan(awal, akhir),
                getPendapatanPerGame(awal, akhir),
                getStatusTransaksi(awal, akhir),
                getTransaksiPerHari(awal, akhir)
        );

        DateTimeFormatter format
                = DateTimeFormatter.ofPattern(
                        "dd MMMM yyyy",
                        new Locale("id", "ID")
                );

        data.periode
                = awal.format(format)
                + " - "
                + akhir.format(format);

        return data;
    }

    // =====================================================
    // RINGKASAN LAPORAN BERDASARKAN PERIODE
    // FUNCTION: fn_laporan_ringkasan
    // =====================================================
    private DashboardDAO.RingkasanDashboard getRingkasan(
            LocalDate awal,
            LocalDate akhir) throws SQLException {

        String sql
                = "SELECT total_transaksi, "
                + "total_pendapatan, "
                + "total_customer "
                + "FROM public.fn_laporan_ringkasan(?, ?)";

        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, java.sql.Date.valueOf(awal));
            ps.setDate(2, java.sql.Date.valueOf(akhir));

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "Function laporan ringkasan tidak mengembalikan data."
                    );
                }

                return new DashboardDAO.RingkasanDashboard(
                        rs.getLong("total_transaksi"),
                        rs.getBigDecimal("total_pendapatan"),
                        rs.getLong("total_customer")
                );
            }
        }
    }

    // =====================================================
    // HELPER PARAMETER RENTANG TANGGAL
    // =====================================================
    private void isiRentangTanggal(
            PreparedStatement ps,
            LocalDate awal,
            LocalDate akhir) throws SQLException {

        if (awal == null) {
            ps.setNull(1, Types.DATE);
        } else {
            ps.setDate(1, java.sql.Date.valueOf(awal));
        }

        if (akhir == null) {
            ps.setNull(2, Types.DATE);
        } else {
            ps.setDate(2, java.sql.Date.valueOf(akhir));
        }
    }
}
