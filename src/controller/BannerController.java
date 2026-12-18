
package controller;

import Utils.BannerImageUtil;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.function.Supplier;
import model.Banner;
import skema.pengaturan.BannerDAO;

public class BannerController {

    private final BannerDAO bannerDAO;
    private final Supplier<Long> actorSupplier;

    public BannerController(Supplier<Long> actorSupplier) {
        this.bannerDAO = new BannerDAO();
        this.actorSupplier = actorSupplier;
    }

    // ==========================================
    // MENGAMBIL ID ADMIN YANG SEDANG LOGIN
    // ==========================================

    private long getActorId() {
        Long actorId = actorSupplier.get();

        if (actorId == null || actorId <= 0) {
            throw new IllegalStateException(
                "Sesi admin tidak ditemukan. Silakan login kembali."
            );
        }

        return actorId;
    }

    // ==========================================
    // AMBIL SEMUA BANNER UNTUK ADMIN
    // ==========================================

    public List<Banner> getSemuaBanner() throws Exception {
        return bannerDAO.getAll();
    }

    // ==========================================
    // AMBIL BANNER AKTIF UNTUK HOME
    // ==========================================

    public List<Banner> getBannerAktif() throws Exception {
        return bannerDAO.getAktifUntukHome();
    }

    // ==========================================
    // AMBIL DETAIL BANNER
    // ==========================================

    public Banner getDetailBanner(long idBanner) throws Exception {
        if (idBanner <= 0) {
            throw new IllegalArgumentException(
                "ID banner tidak valid."
            );
        }

        return bannerDAO.getById(idBanner);
    }

    // ==========================================
    // SIMPAN BANNER BARU / EDIT BANNER
    // ==========================================

    public long simpanBanner(Banner banner, File fileGambar)
            throws Exception {

        if (banner == null) {
            throw new IllegalArgumentException(
                "Data banner tidak boleh kosong."
            );
        }

        if (banner.getJudul() == null
                || banner.getJudul().trim().isEmpty()) {
            throw new IllegalArgumentException(
                "Judul banner wajib diisi."
            );
        }

        // Jika admin memilih gambar baru, validasi file.
        if (fileGambar != null) {

            BannerImageUtil.HasilGambar hasil =
                BannerImageUtil.validasiDanBaca(fileGambar);

            banner.setGambar(hasil.getData());
            banner.setNamaFile(hasil.getNamaFile());
            banner.setMimeType(hasil.getMimeType());

        } else if (banner.getIdBanner() <= 0) {

            // Banner baru wajib memiliki gambar.
            throw new IllegalArgumentException(
                "Silakan pilih gambar banner terlebih dahulu."
            );
        }

        return bannerDAO.simpan(banner, getActorId());
    }

    // ==========================================
    // AKTIF / NONAKTIF BANNER
    // ==========================================

    public void ubahStatus(long idBanner, String status)
            throws Exception {

        if (idBanner <= 0) {
            throw new IllegalArgumentException(
                "ID banner tidak valid."
            );
        }

        if (status == null
                || (!"ACTIVE".equalsIgnoreCase(status)
                && !"INACTIVE".equalsIgnoreCase(status))) {

            throw new IllegalArgumentException(
                "Status banner tidak valid."
            );
        }

        bannerDAO.ubahStatus(
            idBanner,
            status.toUpperCase(),
            getActorId()
        );
    }

    // ==========================================
    // ATUR URUTAN BANNER
    // ==========================================

    public void aturUrutan(long idBanner, int urutanBaru)
            throws Exception {

        if (idBanner <= 0) {
            throw new IllegalArgumentException(
                "ID banner tidak valid."
            );
        }

        if (urutanBaru <= 0) {
            throw new IllegalArgumentException(
                "Urutan banner harus lebih dari 0."
            );
        }

        bannerDAO.aturUrutan(
            idBanner,
            urutanBaru,
            getActorId()
        );
    }
}
