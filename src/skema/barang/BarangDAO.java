package skema.barang;

import Utils.KoneksiDatabase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.ArrayList;
import java.util.List;

import model.Barang;

public class BarangDAO {

    // ==========================================
    // GET ALL BARANG
    // VIEW: vw_barang_admin
    // ==========================================
    public List<Barang> getAll() throws SQLException {

        List<Barang> daftarBarang = new ArrayList<>();

        String sql
                = "SELECT * "
                + "FROM public.vw_barang_admin "
                + "ORDER BY id_barang";

        try (Connection con = KoneksiDatabase.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftarBarang.add(mapRow(rs));
            }
        }

        return daftarBarang;
    }

    // ==========================================
    // SIMPAN BARANG
    // FUNCTION: fn_simpan_barang
    // INSERT DAN UPDATE
    // ==========================================
    public void simpan(Barang barang) throws SQLException {

        String sql
                = "SELECT * FROM public.fn_simpan_barang("
                + "?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection con = KoneksiDatabase.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, barang.getIdBarang());
            ps.setLong(2, barang.getIdGame());
            ps.setString(3, barang.getNamaBarang());
            ps.setInt(4, barang.getNominal());
            ps.setBigDecimal(5, barang.getHarga());
            ps.setString(6, barang.getStatus());
            ps.setString(7, kosongJadiNull(barang.getSku()));
            ps.setString(8, kosongJadiNull(barang.getProviderSku()));
            ps.setString(9, kosongJadiNull(barang.getDelivery()));

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "Function fn_simpan_barang tidak mengembalikan hasil."
                    );
                }

                boolean success = rs.getBoolean("success");
                String message = rs.getString("message");

                if (!success) {
                    throw new SQLException(message);
                }

                System.out.println(
                        "Barang berhasil disimpan. ID: "
                        + rs.getLong("id_barang")
                );
            }
        }
    }

    // ==========================================
    // HAPUS BARANG
    // FUNCTION: fn_hapus_barang
    // ==========================================
    public void hapus(long idBarang) throws SQLException {

        String sql
                = "SELECT success, message, id_barang "
                + "FROM public.fn_hapus_barang(?)";

        try (Connection con = KoneksiDatabase.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, idBarang);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "Function fn_hapus_barang tidak mengembalikan hasil."
                    );
                }

                boolean success = rs.getBoolean("success");
                String message = rs.getString("message");

                if (!success) {
                    throw new SQLException(message);
                }

                System.out.println(message);
            }
        }
    }

    // ==========================================
    // MAPPING RESULTSET KE MODEL BARANG
    // ==========================================
    private Barang mapRow(ResultSet rs) throws SQLException {

        return new Barang(
                rs.getLong("id_barang"),
                rs.getLong("id_game"),
                rs.getString("nama_game"),
                rs.getString("nama_barang"),
                rs.getInt("nominal"),
                rs.getBigDecimal("harga"),
                rs.getString("sts_aktif"),
                rs.getString("sku"),
                rs.getString("provider_sku"),
                rs.getString("delivery_mode")
        );
    }

    // ==========================================
    // NORMALISASI STRING KOSONG
    // ==========================================
    private String kosongJadiNull(String value) {

        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        return value.trim();
    }
}
