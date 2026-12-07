package com.unirental.view;

import com.unirental.model.RentalService;
import com.unirental.model.Sewa;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * View untuk menyusun teks nota sewa yang ditampilkan atau dicetak.
 */
public final class NotaView {
    private static final String GARIS = "-".repeat(36);

    private NotaView() {
    }

    public static String notaTeks(Sewa sewa) {
        return notaTeks(sewa, 0, 0);
    }

    public static String notaTeks(Sewa sewa, int uang, int kembalian) {
        String kembali;
        try {
            LocalDateTime mulai = LocalDateTime.parse(sewa.getWaktu(), RentalService.FORMAT_WAKTU);
            kembali = mulai.plusDays(sewa.getHari()).format(RentalService.FORMAT_WAKTU);
        } catch (DateTimeParseException e) {
            kembali = "-";
        }

        List<String> baris = new ArrayList<>();
        baris.add("      UNIRENTAL MOBIL");
        baris.add("     Rental Mobil Harian");
        baris.add(GARIS);
        baris.add(sewa.getId() + "  " + sewa.getWaktu());
        baris.add(kv("Penyewa", sewa.getPelanggan()));
        baris.add(GARIS);
        for (String m : sewa.getMobil().split("; ")) {
            baris.add("- " + m);
        }
        baris.add(GARIS);
        baris.add(kv("Lama sewa", sewa.getHari() + " hari"));
        baris.add(kv("Batas kembali", kembali));
        baris.add(kv("Status", sewa.getStatus()));
        baris.add(GARIS);
        baris.add(kv("Subtotal", RentalService.rupiah(sewa.getSubtotal())));
        if (sewa.getDiskon() != 0) {
            baris.add(kv("Diskon", "-" + RentalService.rupiah(sewa.getDiskon())));
        }
        baris.add(kv("TOTAL", RentalService.rupiah(sewa.getTotal())));
        baris.add(kv("Metode", sewa.getMetode()));
        if ("Tunai".equals(sewa.getMetode()) && uang != 0) {
            baris.add(kv("Tunai", RentalService.rupiah(uang)));
            baris.add(kv("Kembalian", RentalService.rupiah(kembalian)));
        }
        baris.add(GARIS);
        baris.add("  Terima kasih, selamat berkendara!");
        return String.join("\n", baris);
    }

    private static String kv(String label, String nilai) {
        return String.format("%-13s: %s", label, nilai);
    }
}
