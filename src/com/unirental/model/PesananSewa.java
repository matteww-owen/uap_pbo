package com.unirental.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pesanan sewa yang sedang disusun kasir: beberapa mobil untuk N hari.
 */
public class PesananSewa {
    private final Map<String, Mobil> item = new LinkedHashMap<>();
    private int hari;

    public PesananSewa() {
        this(1);
    }

    public PesananSewa(int hari) {
        this.hari = Validasi.validasiHari(hari);
    }

    public int getHari() {
        return hari;
    }

    public void aturHari(int hari) {
        this.hari = Validasi.validasiHari(hari);
    }

    public void tambah(Mobil mobil) {
        if (mobil == null) {
            throw new ValidasiException("Mobil tidak ditemukan");
        }
        if (!mobil.tersedia()) {
            throw new ValidasiException(mobil.getNama() + " (" + mobil.getPlat()
                    + ") tidak tersedia, status: " + mobil.getStatus());
        }
        if (item.containsKey(mobil.getPlat())) {
            throw new ValidasiException(mobil.getNama() + " (" + mobil.getPlat()
                    + ") sudah ada di pesanan");
        }
        item.put(mobil.getPlat(), mobil);
    }

    public void hapus(String plat) {
        item.remove(plat);
    }

    public void kosongkan() {
        item.clear();
    }

    public boolean kosong() {
        return item.isEmpty();
    }

    public List<Mobil> daftar() {
        return new ArrayList<>(item.values());
    }

    public int subtotal() {
        int jumlahTarif = 0;
        for (Mobil m : item.values()) {
            jumlahTarif += m.getTarif();
        }
        return jumlahTarif * hari;
    }

    public int biayaTotal() {
        int jumlahBiaya = 0;
        for (Mobil m : item.values()) {
            jumlahBiaya += m.getBiaya();
        }
        return jumlahBiaya * hari;
    }

    /**
     * Hitung [subtotal, diskonRupiah, total]. Diskon harus 0-100 persen.
     */
    public int[] hitung(int diskonPersen) {
        if (diskonPersen < 0 || diskonPersen > 100) {
            throw new ValidasiException("Diskon harus antara 0 sampai 100 persen");
        }
        int sub = subtotal();
        int diskon = (int) (((long) sub * diskonPersen) / 100);
        return new int[]{sub, diskon, sub - diskon};
    }

    public String ringkasMobil() {
        List<String> teks = new ArrayList<>();
        for (Mobil m : item.values()) {
            teks.add(m.getNama() + " (" + m.getPlat() + ")");
        }
        return String.join("; ", teks);
    }

    public String ringkasPlat() {
        return String.join(";", item.keySet());
    }
}
