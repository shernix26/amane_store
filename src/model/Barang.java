package model;

import java.math.BigDecimal;

/** Model untuk tabel public.barang (+ public.detail_barang). */
public class Barang {

    private final long idBarang;
    private final long idGame;
    private final String namaGame;
    private final String namaBarang;
    private final int nominal;
    private final BigDecimal harga;
    private final String status;
    private final String sku;
    private final String providerSku;
    private final String delivery;

    public Barang(long idBarang, long idGame, String namaGame, String namaBarang,
            int nominal, BigDecimal harga, String status,
            String sku, String providerSku, String delivery) {
        this.idBarang = idBarang;
        this.idGame = idGame;
        this.namaGame = namaGame;
        this.namaBarang = namaBarang;
        this.nominal = nominal;
        this.harga = harga;
        this.status = status;
        this.sku = sku;
        this.providerSku = providerSku;
        this.delivery = delivery;
    }

    public long getIdBarang() {
        return idBarang;
    }

    public long getIdGame() {
        return idGame;
    }

    public String getNamaGame() {
        return namaGame;
    }

    public String getNamaBarang() {
        return namaBarang;
    }

    public int getNominal() {
        return nominal;
    }

    public BigDecimal getHarga() {
        return harga;
    }

    public String getStatus() {
        return status;
    }

    public String getSku() {
        return sku;
    }

    public String getProviderSku() {
        return providerSku;
    }

    public String getDelivery() {
        return delivery;
    }
}
