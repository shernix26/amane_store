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
import java.util.Collections;

public class TransaksiDAO {

    // ==========================================
    // MENGAMBIL SEMUA DATA TRANSAKSI
    // ==========================================
    public List<Transaksi> getAllTransaksi() throws SQLException {

        List<Transaksi> daftar = new ArrayList<>();

        String sql
                = "SELECT t.id_transaksi, "
                + "t.kode_transaksi, "
                + "u.nama AS nama_pelanggan, "
                + "mp.nama_metode, "
                + "t.tanggal, "
                + "t.id_player, "
                + "t.id_server, "
                + "t.process_mode, "
                + "t.status, "
                + "t.payment_status, "
                + "t.subtotal, "
                + "t.diskon, "
                + "t.total "
                + "FROM transaksi t "
                + "JOIN users u ON t.id_user = u.user_id "
                + "JOIN metodepembayaran mp ON t.id_metode = mp.id_metode "
                + "ORDER BY t.tanggal DESC";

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
    // ==========================================
    public List<DetailTransaksi> getDetailTransaksi(
            long idTransaksi) throws SQLException {

        List<DetailTransaksi> daftar = new ArrayList<>();

        String sql
                = "SELECT id_detail, "
                + "id_transaksi, "
                + "nama_item, "
                + "jenis_item, "
                + "jumlah, "
                + "harga_satuan, "
                + "subtotal "
                + "FROM \"detailTransaksi\" "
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

    public List<String> getDaftarStatus() throws SQLException {
        List<String> daftar = new ArrayList<>();

        String sql = "SELECT DISTINCT status "
                + "FROM transaksi "
                + "WHERE status IS NOT NULL "
                + "ORDER BY status";

        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftar.add(rs.getString("status"));
            }
        }

        return daftar;
    }

    public List<String> getDaftarPaymentStatus() throws SQLException {
        List<String> daftar = new ArrayList<>();

        String sql = "SELECT DISTINCT payment_status "
                + "FROM transaksi "
                + "WHERE payment_status IS NOT NULL "
                + "ORDER BY payment_status";

        try (Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftar.add(rs.getString("payment_status"));
            }
        }

        return daftar;
    }

    private boolean jalankanFunctionAudit(
            String namaFunction,
            long idTransaksi,
            String nilaiBaru,
            Long actorUserId,
            String catatan) throws SQLException {

        String sql = "SELECT success, message "
                + "FROM public." + namaFunction + "(?, ?, ?, ?)";

        try (
                Connection conn = KoneksiDatabase.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {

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
