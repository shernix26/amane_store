package skema.pengaturan;

import Utils.KoneksiDatabase;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

import java.util.ArrayList;
import java.util.List;

import model.Banner;

public class BannerDAO {

    // ==========================================
    // SQL DASAR DATA BANNER
    // ==========================================
    private static final String SELECT_BANNER
            = "SELECT "
            + "b.id_banner, "
            + "b.judul, "
            + "b.deskripsi, "
            + "b.nama_file, "
            + "b.mime_type, "
            + "b.urutan, "
            + "b.sts_aktif, "
            + "b.mulai_tampil, "
            + "b.akhir_tampil, "
            + "b.created_by, "
            + "b.updated_by, "
            + "u.nama AS nama_pengunggah, "
            + "b.tgl_created, "
            + "b.tgl_updated ";

    // ==========================================
    // GET ALL BANNER UNTUK ADMIN
    // Tidak mengambil BYTEA agar lebih ringan
    // ==========================================
    public List<Banner> getAll() throws SQLException {

        List<Banner> daftar = new ArrayList<>();

        String sql = SELECT_BANNER
                + "FROM public.banner_home b "
                + "LEFT JOIN public.users u "
                + "ON u.user_id = b.created_by "
                + "ORDER BY b.urutan ASC, "
                + "b.id_banner DESC";

        try (
                Connection con = KoneksiDatabase.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                daftar.add(mapRow(rs, false));
            }
        }

        return daftar;
    }

    // ==========================================
// GET METADATA BANNER AKTIF UNTUK HOME
// TANPA MENGAMBIL BYTEA
// ==========================================
    public List<Banner> getAktifUntukHome() throws SQLException {

        List<Banner> daftar = new ArrayList<>();

        String sql = SELECT_BANNER
                + "FROM public.banner_home b "
                + "LEFT JOIN public.users u "
                + "ON u.user_id = b.created_by "
                + "WHERE b.sts_aktif = 'ACTIVE' "
                + "AND b.mulai_tampil <= CURRENT_TIMESTAMP "
                + "AND ("
                + "b.akhir_tampil IS NULL "
                + "OR b.akhir_tampil > CURRENT_TIMESTAMP"
                + ") "
                + "ORDER BY b.urutan ASC, b.id_banner ASC";

        try (
                Connection con = KoneksiDatabase.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftar.add(mapRow(rs, false));
            }
        }

        return daftar;
    }

    // ==========================================
    // GET BANNER BERDASARKAN ID
    // Untuk kebutuhan preview / edit
    // ==========================================
    public Banner getById(long idBanner) throws SQLException {

        String sql = SELECT_BANNER
                + ", b.gambar "
                + "FROM public.banner_home b "
                + "LEFT JOIN public.users u "
                + "ON u.user_id = b.created_by "
                + "WHERE b.id_banner = ?";

        try (
                Connection con = KoneksiDatabase.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, idBanner);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapRow(rs, true);
                }
            }
        }

        return null;
    }

    // ==========================================
    // SIMPAN BANNER
    // INSERT / UPDATE MELALUI FUNCTION
    // ==========================================
    public long simpan(
            Banner banner,
            long actorUserId) throws SQLException {

        String sql
                = "SELECT success, message, result_id_banner "
                + "FROM public.fn_simpan_banner("
                + "CAST(? AS VARCHAR(150)), "
                + "CAST(? AS VARCHAR(255)), "
                + "CAST(? AS VARCHAR(50)), "
                + "CAST(? AS BYTEA), "
                + "CAST(? AS INTEGER), "
                + "CAST(? AS TIMESTAMP), "
                + "CAST(? AS TIMESTAMP), "
                + "CAST(? AS BIGINT), "
                + "CAST(? AS TEXT), "
                + "CAST(? AS BIGINT)"
                + ")";
        try (
                Connection con = KoneksiDatabase.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

            // 1. JUDUL
            ps.setString(1, banner.getJudul());

            // 2. NAMA FILE
            ps.setString(2, banner.getNamaFile());

            // 3. MIME TYPE
            ps.setString(3, banner.getMimeType());

            // 4. BYTEA GAMBAR
            if (banner.getGambar() == null) {
                ps.setNull(4, Types.BINARY);
            } else {
                ps.setBytes(4, banner.getGambar());
            }

            // 5. URUTAN
            ps.setInt(5, banner.getUrutan());

            // 6. MULAI TAMPIL
            if (banner.getMulaiTampil() == null) {
                ps.setNull(6, Types.TIMESTAMP);
            } else {
                ps.setTimestamp(6, banner.getMulaiTampil());
            }

            // 7. AKHIR TAMPIL
            if (banner.getAkhirTampil() == null) {
                ps.setNull(7, Types.TIMESTAMP);
            } else {
                ps.setTimestamp(7, banner.getAkhirTampil());
            }

            // 8. ADMIN
            ps.setLong(8, actorUserId);

            // 9. DESKRIPSI
            ps.setString(9, banner.getDeskripsi());

            // 10. ID BANNER
            if (banner.getIdBanner() <= 0) {
                ps.setNull(10, Types.BIGINT);
            } else {
                ps.setLong(10, banner.getIdBanner());
            }

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "Function tidak memberikan hasil."
                    );
                }

                boolean success = rs.getBoolean("success");

                String message = rs.getString("message");

                long resultId = rs.getLong("result_id_banner");

                if (!success) {
                    throw new SQLException(message);
                }

                // Simpan ID hasil database ke object Banner
                banner.setIdBanner(resultId);

                return resultId;
            }
        }
    }

    // ==========================================
    // UBAH STATUS BANNER
    // ACTIVE / INACTIVE
    // ==========================================
    public void ubahStatus(
            long idBanner,
            String status,
            long actorUserId) throws SQLException {

        String sql
                = "SELECT success, message, result_id_banner "
                + "FROM public.fn_ubah_status_banner(?, ?, ?)";

        try (
                Connection con = KoneksiDatabase.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, idBanner);
            ps.setString(2, status);
            ps.setLong(3, actorUserId);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "Function tidak memberikan hasil."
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
    // MAPPING RESULTSET KE MODEL BANNER
    // ==========================================
    private Banner mapRow(
            ResultSet rs,
            boolean includeImage) throws SQLException {

        Banner banner = new Banner();

        banner.setIdBanner(
                rs.getLong("id_banner")
        );

        banner.setJudul(
                rs.getString("judul")
        );

        banner.setDeskripsi(
                rs.getString("deskripsi")
        );

        banner.setNamaFile(
                rs.getString("nama_file")
        );

        banner.setMimeType(
                rs.getString("mime_type")
        );

        banner.setUrutan(
                rs.getInt("urutan")
        );

        banner.setStatus(
                rs.getString("sts_aktif")
        );

        banner.setMulaiTampil(
                rs.getTimestamp("mulai_tampil")
        );

        banner.setAkhirTampil(
                rs.getTimestamp("akhir_tampil")
        );

        long createdId = rs.getLong("created_by");

        banner.setCreatedBy(
                rs.wasNull() ? null : createdId
        );

        long updatedId = rs.getLong("updated_by");

        banner.setUpdatedBy(
                rs.wasNull() ? null : updatedId
        );

        banner.setNamaPengunggah(
                rs.getString("nama_pengunggah")
        );

        banner.setTglCreated(
                rs.getTimestamp("tgl_created")
        );

        banner.setTglUpdated(
                rs.getTimestamp("tgl_updated")
        );

        // Gambar hanya diambil jika dibutuhkan
        if (includeImage) {

            banner.setGambar(
                    rs.getBytes("gambar")
            );
        }

        return banner;
    }

    // ==========================================
    // GET GAMBAR BANNER BERDASARKAN ID
    // HANYA MENGAMBIL SATU BYTEA
    // ==========================================
    public byte[] getGambarBanner(long idBanner)
            throws SQLException {

        String sql
                = "SELECT gambar "
                + "FROM public.banner_home "
                + "WHERE id_banner = ? "
                + "AND sts_aktif = 'ACTIVE' "
                + "AND mulai_tampil <= CURRENT_TIMESTAMP "
                + "AND ("
                + "akhir_tampil IS NULL "
                + "OR akhir_tampil > CURRENT_TIMESTAMP"
                + ")";

        try (
                Connection con = KoneksiDatabase.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, idBanner);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getBytes("gambar");
                }
            }
        }

        return null;
    }

    // ==========================================
    // MENGATUR URUTAN BANNER
    // ==========================================
    public void aturUrutan(
            long idBanner,
            int urutanBaru,
            long actorUserId) throws SQLException {

        String sql
                = "SELECT success, message "
                + "FROM public.fn_atur_urutan_banner(?, ?, ?)";

        try (
                Connection con = KoneksiDatabase.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, idBanner);
            ps.setInt(2, urutanBaru);
            ps.setLong(3, actorUserId);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    throw new SQLException(
                            "Function tidak mengembalikan hasil."
                    );
                }

                boolean success = rs.getBoolean("success");
                String message = rs.getString("message");

                if (!success) {
                    throw new SQLException(message);
                }
            }
        }
    }
}
