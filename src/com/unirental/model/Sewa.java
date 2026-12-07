package com.unirental.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Satu transaksi sewa (bisa berisi lebih dari satu mobil).
 */
public class Sewa {
    private final String id;
    private final String waktu;
    private final String pelanggan;
    private final String plat;
    private final String mobil;
    private final int hari;
    private final int subtotal;
    private final int diskon;
    private final int total;
    private final int biaya;
    private final String metode;
    private String status;

    public Sewa(String id, String waktu, String pelanggan, String plat, String mobil,
                int hari, int subtotal, int diskon, int total, int biaya,
                String metode, String status) {
        this.id = id;
        this.waktu = waktu;
        this.pelanggan = pelanggan;
        this.plat = plat;
        this.mobil = mobil;
        this.hari = hari;
        this.subtotal = subtotal;
        this.diskon = diskon;
        this.total = total;
        this.biaya = biaya;
        this.metode = metode;
        this.status = status;
    }

    public int getLaba() {
        return total - biaya;
    }

    public List<String> daftarPlat() {
        List<String> hasil = new ArrayList<>();
        if (plat != null) {
            for (String p : plat.split(";")) {
                if (!p.isEmpty()) {
                    hasil.add(p);
                }
            }
        }
        return hasil;
    }

    public String getId() { return id; }
    public String getWaktu() { return waktu; }
    public String getPelanggan() { return pelanggan; }
    public String getPlat() { return plat; }
    public String getMobil() { return mobil; }
    public int getHari() { return hari; }
    public int getSubtotal() { return subtotal; }
    public int getDiskon() { return diskon; }
    public int getTotal() { return total; }
    public int getBiaya() { return biaya; }
    public String getMetode() { return metode; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
