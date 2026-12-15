package model;

import java.sql.Timestamp;

public class Banner {

    private long idBanner;

    private String judul;
    private String deskripsi;

    private String namaFile;
    private String mimeType;

    private byte[] gambar;

    private int urutan;
    private String status;

    private Timestamp mulaiTampil;
    private Timestamp akhirTampil;

    private Long createdBy;
    private Long updatedBy;

    private String namaPengunggah;

    private Timestamp tglCreated;
    private Timestamp tglUpdated;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================
    public Banner() {
    }

    // ==========================================
    // GETTER DAN SETTER
    // ==========================================
    public long getIdBanner() {
        return idBanner;
    }

    public void setIdBanner(long idBanner) {
        this.idBanner = idBanner;
    }

    public String getJudul() {
        return judul;
    }

    public void setJudul(String judul) {
        this.judul = judul;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public void setDeskripsi(String deskripsi) {
        this.deskripsi = deskripsi;
    }

    public String getNamaFile() {
        return namaFile;
    }

    public void setNamaFile(String namaFile) {
        this.namaFile = namaFile;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public byte[] getGambar() {
        return gambar;
    }

    public void setGambar(byte[] gambar) {
        this.gambar = gambar;
    }

    public int getUrutan() {
        return urutan;
    }

    public void setUrutan(int urutan) {
        this.urutan = urutan;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Timestamp getMulaiTampil() {
        return mulaiTampil;
    }

    public void setMulaiTampil(Timestamp mulaiTampil) {
        this.mulaiTampil = mulaiTampil;
    }

    public Timestamp getAkhirTampil() {
        return akhirTampil;
    }

    public void setAkhirTampil(Timestamp akhirTampil) {
        this.akhirTampil = akhirTampil;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Long createdBy) {
        this.createdBy = createdBy;
    }

    public Long getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(Long updatedBy) {
        this.updatedBy = updatedBy;
    }

    public String getNamaPengunggah() {
        return namaPengunggah;
    }

    public void setNamaPengunggah(String namaPengunggah) {
        this.namaPengunggah = namaPengunggah;
    }

    public Timestamp getTglCreated() {
        return tglCreated;
    }

    public void setTglCreated(Timestamp tglCreated) {
        this.tglCreated = tglCreated;
    }

    public Timestamp getTglUpdated() {
        return tglUpdated;
    }

    public void setTglUpdated(Timestamp tglUpdated) {
        this.tglUpdated = tglUpdated;
    }
}
