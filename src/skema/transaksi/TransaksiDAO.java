package skema.transaksi;

import Utils.KoneksiDatabase;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.Transaksi;
import model.DetailTransaksi;

public class TransaksiDAO {

    // ==========================================
    // MENGAMBIL SEMUA DATA TRANSAKSI
    // VIEW: vw_transaksi_admin
    // ==========================================
    public List<Transaksi> getAllTransaksi() throws SQLException {

        List<Transaksi> daftar = new ArrayList<>();

        String sql
                = "SELECT * "
                + "FROM public.vw_transaksi_admin "
                + "ORDER BY tanggal DESC";

        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Transaksi transaksi = new Transaksi(
                        rs.getLong("id_transaksi"),
                        rs.getString("kode_transaksi"),
                        rs.getString("nama_pelanggan"),
                        rs.getString("nama_metode"),
                        rs.getTimestamp("tanggal"),
                        rs.getString("id_player"),
                        rs.getString("id_server"),
                        rs.getString("process_mode"),
                        rs.getString("status"),
                        rs.getString("payment_status"),
                        rs.getBigDecimal("subtotal"),
                        rs.getBigDecimal("diskon"),
                        rs.getBigDecimal("total")
                );

                daftar.add(transaksi);
            }
        }

        return daftar;
    }

    // ==========================================
    // MENGAMBIL DETAIL TRANSAKSI
    // VIEW: vw_detail_transaksi_admin
    // ==========================================
    public List<DetailTransaksi> getDetailTransaksi(
            long idTransaksi) throws SQLException {

        List<DetailTransaksi> daftar = new ArrayList<>();

        String sql
                = "SELECT * "
                + "FROM public.vw_detail_transaksi_admin "
                + "WHERE id_transaksi = ? "
                + "ORDER BY id_detail ASC";

        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idTransaksi);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    DetailTransaksi detail = new DetailTransaksi(
                            rs.getLong("id_detail"),
                            rs.getLong("id_transaksi"),
                            rs.getString("nama_item"),
                            rs.getString("jenis_item"),
                            rs.getInt("jumlah"),
                            rs.getBigDecimal("harga_satuan"),
                            rs.getBigDecimal("subtotal")
                    );

                    daftar.add(detail);
                }
            }
        }

        return daftar;
    }

    // ==========================================
    // UPDATE STATUS TRANSAKSI
    // FUNCTION: fn_update_status_transaksi
    // ==========================================
    public boolean updateStatus(
            long idTransaksi,
            String status,
            Long actorUserId,
            String catatan) throws SQLException {

        return jalankanFunctionAudit(
                "fn_update_status_transaksi",
                idTransaksi,
                status,
                actorUserId,
                catatan
        );
    }

    // ==========================================
    // UPDATE STATUS PEMBAYARAN
    // FUNCTION: fn_update_payment_status_transaksi
    // ==========================================
    public boolean updatePaymentStatus(
            long idTransaksi,
            String paymentStatus,
            Long actorUserId,
            String catatan) throws SQLException {

        return jalankanFunctionAudit(
                "fn_update_payment_status_transaksi",
                idTransaksi,
                paymentStatus,
                actorUserId,
                catatan
        );
    }

    // ==========================================
    // MENGAMBIL DAFTAR STATUS TRANSAKSI
    // QUERY SEDERHANA
    // ==========================================
    public List<String> getDaftarStatus() throws SQLException {

        List<String> daftar = new ArrayList<>();

        String sql
                = "SELECT DISTINCT status "
                + "FROM public.transaksi "
                + "WHERE status IS NOT NULL "
                + "ORDER BY status";

        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftar.add(rs.getString("status"));
            }
        }

        return daftar;
    }

    // ==========================================
    // MENGAMBIL DAFTAR STATUS PEMBAYARAN
    // QUERY SEDERHANA
    // ==========================================
    public List<String> getDaftarPaymentStatus() throws SQLException {

        List<String> daftar = new ArrayList<>();

        String sql
                = "SELECT DISTINCT payment_status "
                + "FROM public.transaksi "
                + "WHERE payment_status IS NOT NULL "
                + "ORDER BY payment_status";

        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftar.add(rs.getString("payment_status"));
            }
        }

        return daftar;
    }

    // ==========================================
    // EKSEKUSI FUNCTION AUDIT
    // ==========================================
    private boolean jalankanFunctionAudit(
            String namaFunction,
            long idTransaksi,
            String nilaiBaru,
            Long actorUserId,
            String catatan) throws SQLException {

        String sql
                = "SELECT success, message "
                + "FROM public." + namaFunction + "(?, ?, ?, ?)";

        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idTransaksi);
            ps.setString(2, nilaiBaru);

            if (actorUserId == null) {
                ps.setNull(3, java.sql.Types.BIGINT);
            } else {
                ps.setLong(3, actorUserId);
            }

            ps.setString(4, catatan);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "Function tidak mengembalikan hasil."
                    );
                }

                boolean berhasil = rs.getBoolean("success");

                if (!berhasil) {
                    throw new SQLException(rs.getString("message"));
                }

                return true;
            }
        }
    }
}
