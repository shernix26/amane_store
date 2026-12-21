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
    // GET ALL BANNER UNTUK ADMIN
    // VIEW: vw_banner_admin
    // Tidak mengambil BYTEA gambar
    // ==========================================
    public List<Banner> getAll() throws SQLException {

        List<Banner> daftar = new ArrayList<>();

        String sql
                = "SELECT * "
                + "FROM public.vw_banner_admin "
                + "ORDER BY urutan ASC, id_banner DESC";

        try (Connection con = KoneksiDatabase.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftar.add(mapRow(rs, false));
            }
        }

        return daftar;
    }

    // ==========================================
    // GET BANNER AKTIF UNTUK HOME CUSTOMER
    // VIEW: vw_banner_aktif_home
    // Mengambil BYTEA gambar
    // ==========================================
    public List<Banner> getAktifUntukHome() throws SQLException {

        List<Banner> daftar = new ArrayList<>();

        String sql
                = "SELECT * "
                + "FROM public.vw_banner_aktif_home "
                + "ORDER BY urutan ASC, id_banner ASC";

        try (Connection con = KoneksiDatabase.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                daftar.add(mapRow(rs, true));
            }
        }

        return daftar;
    }

    // ==========================================
    // GET BANNER BERDASARKAN ID
    // VIEW: vw_banner_media
    // Untuk preview / edit
    // ==========================================
    public Banner getById(long idBanner) throws SQLException {

        String sql
                = "SELECT * "
                + "FROM public.vw_banner_media "
                + "WHERE id_banner = ?";

        try (Connection con = KoneksiDatabase.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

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
    // FUNCTION: fn_simpan_banner
    // INSERT / UPDATE
    // ==========================================
    public long simpan(
            Banner banner,
            long actorUserId) throws SQLException {

        String sql
                = "SELECT success, message, result_id_banner "
                + "FROM public.fn_simpan_banner("
                + "?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection con = KoneksiDatabase.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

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

                return resultId;
            }
        }
    }

    // ==========================================
    // UBAH STATUS BANNER
    // FUNCTION: fn_ubah_status_banner
    // ==========================================
    public void ubahStatus(
            long idBanner,
            String status,
            long actorUserId) throws SQLException {

        String sql
                = "SELECT success, message, result_id_banner "
                + "FROM public.fn_ubah_status_banner(?, ?, ?)";

        try (Connection con = KoneksiDatabase.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {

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

        // Ambil gambar hanya jika dibutuhkan
        if (includeImage) {
            banner.setGambar(
                    rs.getBytes("gambar")
            );
        }

        return banner;
    }
}
