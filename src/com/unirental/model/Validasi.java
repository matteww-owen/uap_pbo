package com.unirental.model;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Aturan validasi input (murni logika, tanpa UI).
 */
public final class Validasi {
    public static final List<String> TIPE = List.of("City Car", "MPV", "SUV", "Sedan", "Minibus");
    public static final List<String> STATUS = List.of("Tersedia", "Disewa", "Servis");
    public static final List<String> STATUS_SEWA = List.of("Berjalan", "Selesai");
    public static final List<String> METODE = List.of("Tunai", "QRIS", "Transfer");
    public static final int HARI_MAKS = 30;

    private static final Pattern POLA_PLAT = Pattern.compile("([A-Z]{1,2})(\\d{1,4})([A-Z]{1,3})");

    private Validasi() {
    }

    public static int keInt(Object nilai, String namaField) {
        if (nilai instanceof Integer i) {
            return i;
        }
        if (nilai instanceof Number n) {
            double d = n.doubleValue();
            if (d != Math.floor(d) || Double.isInfinite(d)) {
                throw new ValidasiException(namaField + " harus berupa angka bulat");
            }
            return n.intValue();
        }
        if (nilai == null) {
            throw new ValidasiException(namaField + " harus berupa angka bulat");
        }
        String teks = nilai.toString().trim();
        if (teks.isEmpty()) {
            throw new ValidasiException(namaField + " harus berupa angka bulat");
        }
        try {
            return Integer.parseInt(teks);
        } catch (NumberFormatException e) {
            throw new ValidasiException(namaField + " harus berupa angka bulat");
        }
    }

    public static String normalisasiPlat(String plat) {
        String mentah = (plat == null ? "" : plat).replaceAll("\\s+", "").toUpperCase();
        if (mentah.isEmpty()) {
            throw new ValidasiException("Plat nomor wajib diisi");
        }
        Matcher cocok = POLA_PLAT.matcher(mentah);
        if (!cocok.matches()) {
            throw new ValidasiException("Plat nomor tidak valid (contoh: BE 1234 AB)");
        }
        return cocok.group(1) + " " + cocok.group(2) + " " + cocok.group(3);
    }

    public static String validasiPelanggan(String nama) {
        String bersih = (nama == null ? "" : nama).trim().replaceAll("\\s+", " ");
        if (bersih.isEmpty()) {
            throw new ValidasiException("Nama penyewa wajib diisi");
        }
        if (bersih.length() > 60) {
            throw new ValidasiException("Nama penyewa maksimal 60 karakter");
        }
        return bersih;
    }

    public static int validasiHari(Object hari) {
        int h = keInt(hari, "Lama sewa");
        if (h < 1 || h > HARI_MAKS) {
            throw new ValidasiException("Lama sewa harus 1 sampai " + HARI_MAKS + " hari");
        }
        return h;
    }

    public static Mobil validasiMobil(String plat, String nama, String tipe,
                                      Object tarifObj, Object biayaObj, String status) {
        String platBersih = normalisasiPlat(plat);
        String namaBersih = nama == null ? "" : nama.trim();
        if (namaBersih.isEmpty()) {
            throw new ValidasiException("Nama mobil wajib diisi");
        }
        if (!TIPE.contains(tipe)) {
            throw new ValidasiException("Tipe mobil tidak valid");
        }
        if (!STATUS.contains(status)) {
            throw new ValidasiException("Status mobil tidak valid");
        }
        int tarif = keInt(tarifObj, "Tarif per hari");
        int biaya = keInt(biayaObj, "Biaya operasional");
        if (tarif < 0) {
            throw new ValidasiException("Tarif tidak boleh negatif");
        }
        if (biaya < 0) {
            throw new ValidasiException("Biaya operasional tidak boleh negatif");
        }
        if (biaya > tarif) {
            throw new ValidasiException("Biaya operasional tidak boleh melebihi tarif sewa");
        }
        return new Mobil(platBersih, namaBersih, tipe, tarif, biaya, status);
    }
}
