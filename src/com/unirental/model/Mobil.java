package com.unirental.model;

/**
 * Satu unit mobil di armada.
 */
public class Mobil {
    private String plat;
    private String nama;
    private String tipe;
    private int tarif;
    private int biaya;
    private String status;

    public Mobil(String plat, String nama, String tipe, int tarif, int biaya, String status) {
        this.plat = plat;
        this.nama = nama;
        this.tipe = tipe;
        this.tarif = tarif;
        this.biaya = biaya;
        this.status = status;
    }

    public boolean tersedia() {
        return "Tersedia".equals(status);
    }

    public String teksCari() {
        return plat + " " + nama + " " + tipe + " " + status;
    }

    public String getPlat() { return plat; }
    public void setPlat(String plat) { this.plat = plat; }

    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }

    public String getTipe() { return tipe; }
    public void setTipe(String tipe) { this.tipe = tipe; }

    public int getTarif() { return tarif; }
    public void setTarif(int tarif) { this.tarif = tarif; }

    public int getBiaya() { return biaya; }
    public void setBiaya(int biaya) { this.biaya = biaya; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
