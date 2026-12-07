package com.unirental.model;

import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;

/**
 * Logika bisnis rental mobil (armada, sewa, pengembalian, laporan).
 */
public class RentalService {
    public record HasilSewa(Sewa sewa, int kembalian) {}
    public record RingkasanHarian(String tanggal, int jumlah, int pendapatan, int biaya, int laba) {}

    public static final DateTimeFormatter FORMAT_WAKTU = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final Set<String> KOLOM_URUT_MOBIL = Set.of(
            "plat", "nama", "tipe", "tarif", "biaya", "status");
    private static final Set<String> KOLOM_URUT_SEWA = Set.of(
            "id", "waktu", "pelanggan", "mobil", "hari", "total", "status");

    private static final Map<String, BiPredicate<Mobil, Object>> ATURAN_FILTER = Map.of(
            "tipe", (m, v) -> m.getTipe().equals(v),
            "status", (m, v) -> m.getStatus().equals(v),
            "tarif_min", (m, v) -> m.getTarif() >= Validasi.keInt(v, "tarif_min"),
            "tarif_maks", (m, v) -> m.getTarif() <= Validasi.keInt(v, "tarif_maks")
    );

    private final Storage storage;
    private final List<Mobil> armada;
    private final List<Sewa> sewa;
    private List<Mobil> indeksPlat; // cache list mobil terurut plat untuk binary search

    public RentalService(Storage storage) {
        this.storage = storage;
        this.armada = storage.muatMobil();
        this.sewa = storage.muatSewa();
        this.indeksPlat = null;
    }

    public List<String> getPeringatan() {
        return storage.getPeringatan();
    }

    public List<Mobil> getArmada() {
        return armada;
    }

    public List<Sewa> getSewa() {
        return sewa;
    }

    public static String rupiah(long angka) {
        NumberFormat nf = NumberFormat.getInstance(Locale.of("id", "ID"));
        nf.setGroupingUsed(true);
        return "Rp " + nf.format(angka);
    }

    public static int hitungTotal(int... angka) {
        int total = 0;
        for (int a : angka) {
            total += a;
        }
        return total;
    }

    // ---------------- armada ----------------
    private void simpanMobil() {
        indeksPlat = null;
        storage.simpanMobil(armada);
    }

    public Mobil cariPlat(String plat) {
        if (indeksPlat == null) {
            indeksPlat = Algoritma.mergeSort(armada, Mobil::getPlat, false);
        }
        String bersih;
        try {
            bersih = Validasi.normalisasiPlat(plat);
        } catch (ValidasiException e) {
            return null;
        }
        int pos = Algoritma.binarySearch(indeksPlat, bersih, Mobil::getPlat);
        return pos >= 0 ? indeksPlat.get(pos) : null;
    }

    public synchronized void tambahMobil(String plat, String nama, String tipe,
                                         Object tarif, Object biaya, String status) {
        Mobil baru = Validasi.validasiMobil(plat, nama, tipe, tarif, biaya, status);
        if ("Disewa".equals(baru.getStatus())) {
            throw new ValidasiException("Status Disewa hanya bisa lewat transaksi sewa");
        }
        if (cariPlat(baru.getPlat()) != null) {
            throw new ValidasiException("Plat " + baru.getPlat() + " sudah terdaftar");
        }
        armada.add(baru);
        simpanMobil();
    }

    public synchronized void ubahMobil(String platLama, String plat, String nama, String tipe,
                                       Object tarif, Object biaya, String status) {
        Mobil mobil = cariPlat(platLama);
        if (mobil == null) {
            throw new ValidasiException("Mobil tidak ditemukan");
        }
        Mobil bersih = Validasi.validasiMobil(plat, nama, tipe, tarif, biaya, status);
        if ("Disewa".equals(mobil.getStatus())) {
            if (!"Disewa".equals(bersih.getStatus())) {
                throw new ValidasiException("Mobil sedang disewa, selesaikan lewat pengembalian");
            }
            if (!bersih.getPlat().equals(mobil.getPlat())) {
                throw new ValidasiException("Plat mobil yang sedang disewa tidak bisa diubah");
            }
        } else if ("Disewa".equals(bersih.getStatus())) {
            throw new ValidasiException("Status Disewa hanya bisa lewat transaksi sewa");
        }
        if (!bersih.getPlat().equals(mobil.getPlat()) && cariPlat(bersih.getPlat()) != null) {
            throw new ValidasiException("Plat " + bersih.getPlat() + " sudah terdaftar");
        }
        mobil.setPlat(bersih.getPlat());
        mobil.setNama(bersih.getNama());
        mobil.setTipe(bersih.getTipe());
        mobil.setTarif(bersih.getTarif());
        mobil.setBiaya(bersih.getBiaya());
        mobil.setStatus(bersih.getStatus());
        simpanMobil();
    }

    public synchronized void hapusMobil(String plat) {
        Mobil mobil = cariPlat(plat);
        if (mobil == null) {
            throw new ValidasiException("Mobil tidak ditemukan");
        }
        if ("Disewa".equals(mobil.getStatus())) {
            throw new ValidasiException("Mobil sedang disewa, tidak bisa dihapus");
        }
        armada.remove(mobil);
        simpanMobil();
    }

    public List<Mobil> filterMobil(Map<String, Object> kriteria) {
        Map<String, Object> copy = kriteria == null ? Map.of() : new HashMap<>(kriteria);
        Object kataObj = copy.remove("kata");
        String kata = kataObj == null ? "" : kataObj.toString();
        List<Mobil> hasil = Algoritma.cariLinear(armada, kata, Mobil::teksCari);

        for (Map.Entry<String, Object> entry : copy.entrySet()) {
            Object nilai = entry.getValue();
            if (nilai == null || "".equals(nilai)) {
                continue;
            }
            BiPredicate<Mobil, Object> aturan = ATURAN_FILTER.get(entry.getKey());
            if (aturan == null) {
                throw new ValidasiException("Filter tidak dikenal: " + entry.getKey());
            }
            List<Mobil> tersaring = new ArrayList<>();
            for (Mobil m : hasil) {
                if (aturan.test(m, nilai)) {
                    tersaring.add(m);
                }
            }
            hasil = tersaring;
        }
        return hasil;
    }

    public List<Mobil> daftarMobil(String urut, boolean terbalik, Map<String, Object> kriteria) {
        List<Mobil> hasil = filterMobil(kriteria);
        if (urut != null && !urut.isEmpty()) {
            hasil = urutkanMobil(hasil, urut, terbalik);
        }
        return hasil;
    }

    private List<Mobil> urutkanMobil(List<Mobil> data, String kolom, boolean terbalik) {
        if (!KOLOM_URUT_MOBIL.contains(kolom)) {
            throw new ValidasiException("Kolom urut tidak dikenal: " + kolom);
        }
        return switch (kolom) {
            case "plat" -> Algoritma.mergeSort(data, m -> Algoritma.kunciUrutTeks(m.getPlat()), terbalik);
            case "nama" -> Algoritma.mergeSort(data, m -> Algoritma.kunciUrutTeks(m.getNama()), terbalik);
            case "tipe" -> Algoritma.mergeSort(data, m -> Algoritma.kunciUrutTeks(m.getTipe()), terbalik);
            case "tarif" -> Algoritma.mergeSort(data, Mobil::getTarif, terbalik);
            case "biaya" -> Algoritma.mergeSort(data, Mobil::getBiaya, terbalik);
            case "status" -> Algoritma.mergeSort(data, m -> Algoritma.kunciUrutTeks(m.getStatus()), terbalik);
            default -> throw new ValidasiException("Kolom urut tidak dikenal: " + kolom);
        };
    }

    public List<Mobil> tidakTersedia() {
        List<Mobil> hasil = new ArrayList<>();
        for (Mobil m : armada) {
            if (!m.tersedia()) {
                hasil.add(m);
            }
        }
        return hasil;
    }

    public Map<String, Integer> ringkasanArmada() {
        Map<String, Integer> hitung = new LinkedHashMap<>();
        hitung.put("total", armada.size());
        hitung.put("tersedia", 0);
        hitung.put("disewa", 0);
        hitung.put("servis", 0);
        for (Mobil m : armada) {
            String key = m.getStatus().toLowerCase();
            hitung.put(key, hitung.getOrDefault(key, 0) + 1);
        }
        return hitung;
    }

    // ---------------- sewa ----------------
    private String idBaru() {
        int nomor = 0;
        for (Sewa s : sewa) {
            String[] bagian = s.getId().split("-");
            if (bagian.length > 1) {
                try {
                    nomor = Math.max(nomor, Integer.parseInt(bagian[1]));
                } catch (NumberFormatException ignored) {
                    // abaikan ID yang tidak sesuai format
                }
            }
        }
        return String.format("SWA-%04d", nomor + 1);
    }

    public synchronized HasilSewa sewakan(PesananSewa pesanan, String pelanggan,
                                          String metode, int diskonPersen, int uang) {
        String penyewa = Validasi.validasiPelanggan(pelanggan);
        if (pesanan == null || pesanan.kosong()) {
            throw new ValidasiException("Pesanan masih kosong, pilih minimal satu mobil");
        }
        if (!Validasi.METODE.contains(metode)) {
            throw new ValidasiException("Metode pembayaran tidak valid");
        }
        int[] rincian = pesanan.hitung(diskonPersen);
        int sub = rincian[0];
        int diskon = rincian[1];
        int total = rincian[2];
        if ("Tunai".equals(metode) && uang < total) {
            throw new ValidasiException("Uang diterima kurang dari total");
        }
        for (Mobil mobil : pesanan.daftar()) {
            if (cariPlat(mobil.getPlat()) != mobil) {
                throw new ValidasiException("Mobil " + mobil.getNama() + " sudah tidak ada di armada");
            }
            if (!mobil.tersedia()) {
                throw new ValidasiException(mobil.getNama() + " (" + mobil.getPlat() + ") tidak tersedia");
            }
        }

        for (Mobil mobil : pesanan.daftar()) {
            mobil.setStatus("Disewa");
        }
        Sewa transaksi = new Sewa(
                idBaru(),
                LocalDateTime.now().format(FORMAT_WAKTU),
                penyewa,
                pesanan.ringkasPlat(),
                pesanan.ringkasMobil(),
                pesanan.getHari(),
                sub,
                diskon,
                total,
                pesanan.biayaTotal(),
                metode,
                "Berjalan"
        );
        sewa.add(transaksi);
        simpanMobil();
        storage.simpanSewa(transaksi);
        int kembalian = "Tunai".equals(metode) ? uang - total : 0;
        return new HasilSewa(transaksi, kembalian);
    }

    public synchronized Sewa kembalikan(String idSewa) {
        Sewa s = ambilSewa(idSewa);
        if (s == null) {
            throw new ValidasiException("Data sewa tidak ditemukan");
        }
        if ("Selesai".equals(s.getStatus())) {
            throw new ValidasiException("Sewa ini sudah dikembalikan");
        }
        for (String plat : s.daftarPlat()) {
            Mobil mobil = cariPlat(plat);
            if (mobil != null && "Disewa".equals(mobil.getStatus())) {
                mobil.setStatus("Tersedia");
            }
        }
        s.setStatus("Selesai");
        simpanMobil();
        storage.simpanSemuaSewa(sewa);
        return s;
    }

    public List<Sewa> cariSewa(String kata) {
        return Algoritma.cariLinear(sewa, kata, s ->
                s.getId() + " " + s.getWaktu() + " " + s.getPelanggan() + " "
                        + s.getMobil() + " " + s.getMetode() + " " + s.getStatus());
    }

    public List<Sewa> daftarSewa(String kata, String urut, boolean terbalik) {
        String kolom = (urut == null || urut.isEmpty()) ? "waktu" : urut;
        if (!KOLOM_URUT_SEWA.contains(kolom)) {
            throw new ValidasiException("Kolom urut tidak dikenal: " + kolom);
        }
        List<Sewa> hasil = cariSewa(kata);
        return switch (kolom) {
            case "id" -> Algoritma.mergeSort(hasil, s -> Algoritma.kunciUrutTeks(s.getId()), terbalik);
            case "waktu" -> Algoritma.mergeSort(hasil, s -> Algoritma.kunciUrutTeks(s.getWaktu()), terbalik);
            case "pelanggan" -> Algoritma.mergeSort(hasil, s -> Algoritma.kunciUrutTeks(s.getPelanggan()), terbalik);
            case "mobil" -> Algoritma.mergeSort(hasil, s -> Algoritma.kunciUrutTeks(s.getMobil()), terbalik);
            case "hari" -> Algoritma.mergeSort(hasil, Sewa::getHari, terbalik);
            case "total" -> Algoritma.mergeSort(hasil, Sewa::getTotal, terbalik);
            case "status" -> Algoritma.mergeSort(hasil, s -> Algoritma.kunciUrutTeks(s.getStatus()), terbalik);
            default -> throw new ValidasiException("Kolom urut tidak dikenal: " + kolom);
        };
    }

    public Sewa ambilSewa(String idSewa) {
        for (Sewa s : sewa) {
            if (s.getId().equals(idSewa)) {
                return s;
            }
        }
        return null;
    }

    // ---------------- laporan ----------------
    public List<RingkasanHarian> ringkasanHarian() {
        Map<String, int[]> perHari = new HashMap<>();
        for (Sewa s : sewa) {
            String tgl = s.getWaktu().length() >= 10 ? s.getWaktu().substring(0, 10) : s.getWaktu();
            int[] agg = perHari.computeIfAbsent(tgl, k -> new int[3]);
            agg[0] += 1;
            agg[1] += s.getTotal();
            agg[2] += s.getBiaya();
        }
        List<RingkasanHarian> baris = new ArrayList<>();
        for (Map.Entry<String, int[]> e : perHari.entrySet()) {
            int[] agg = e.getValue();
            baris.add(new RingkasanHarian(e.getKey(), agg[0], agg[1], agg[2], agg[1] - agg[2]));
        }
        return Algoritma.mergeSort(baris, RingkasanHarian::tanggal, true);
    }

    public Map<String, Integer> ringkasanTotal() {
        int pendapatan = 0;
        int biaya = 0;
        int berjalan = 0;
        for (Sewa s : sewa) {
            pendapatan += s.getTotal();
            biaya += s.getBiaya();
            if ("Berjalan".equals(s.getStatus())) {
                berjalan++;
            }
        }
        Map<String, Integer> hasil = new LinkedHashMap<>();
        hasil.put("jumlah", sewa.size());
        hasil.put("pendapatan", pendapatan);
        hasil.put("biaya", biaya);
        hasil.put("laba", pendapatan - biaya);
        hasil.put("berjalan", berjalan);
        return hasil;
    }
}
