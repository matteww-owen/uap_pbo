package com.unirental.model;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Penyimpanan data permanen ke file CSV (mobil.csv dan sewa.csv).
 */
public class Storage {
    private static final List<String> KOLOM_MOBIL = List.of(
            "plat", "nama", "tipe", "tarif", "biaya", "status");
    private static final List<String> KOLOM_SEWA = List.of(
            "id", "waktu", "pelanggan", "plat", "mobil", "hari",
            "subtotal", "diskon", "total", "biaya", "metode", "status");

    private final Path fileMobil;
    private final Path fileSewa;
    private final List<String> peringatan = new ArrayList<>();
    private final List<String> info = new ArrayList<>();

    public Storage(Path folder) {
        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            throw new RuntimeException("Gagal membuat folder data: " + folder, e);
        }
        this.fileMobil = folder.resolve("mobil.csv");
        this.fileSewa = folder.resolve("sewa.csv");
    }

    public List<String> getPeringatan() {
        return peringatan;
    }

    public List<String> getInfo() {
        return info;
    }

    public static List<Mobil> mobilAwal() {
        return new ArrayList<>(List.of(
                new Mobil("BE 1021 AB", "Toyota Agya", "City Car", 250000, 90000, "Tersedia"),
                new Mobil("BE 1135 CD", "Honda Brio", "City Car", 275000, 100000, "Tersedia"),
                new Mobil("BE 2210 EF", "Toyota Avanza", "MPV", 350000, 130000, "Tersedia"),
                new Mobil("BE 2318 GH", "Daihatsu Xenia", "MPV", 330000, 120000, "Tersedia"),
                new Mobil("BE 2456 IJ", "Mitsubishi Xpander", "MPV", 400000, 150000, "Tersedia"),
                new Mobil("BE 2589 KL", "Suzuki Ertiga", "MPV", 360000, 135000, "Tersedia"),
                new Mobil("BE 3107 MN", "Toyota Innova Reborn", "MPV", 550000, 220000, "Tersedia"),
                new Mobil("BE 4021 OP", "Toyota Fortuner", "SUV", 900000, 380000, "Tersedia"),
                new Mobil("BE 4133 QR", "Honda CR-V", "SUV", 850000, 350000, "Servis"),
                new Mobil("BE 5012 ST", "Toyota Camry", "Sedan", 1000000, 420000, "Tersedia"),
                new Mobil("BE 6001 UV", "Toyota Hiace Commuter", "Minibus", 950000, 400000, "Tersedia"),
                new Mobil("BE 6044 WX", "Isuzu Elf Long", "Minibus", 1100000, 480000, "Tersedia")
        ));
    }

    // ---------------- mobil ----------------
    public void simpanMobil(List<Mobil> daftar) {
        try (BufferedWriter w = Files.newBufferedWriter(fileMobil, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            w.write(formatCsvRow(KOLOM_MOBIL));
            w.newLine();
            for (Mobil m : daftar) {
                w.write(formatCsvRow(List.of(
                        m.getPlat(), m.getNama(), m.getTipe(),
                        String.valueOf(m.getTarif()), String.valueOf(m.getBiaya()), m.getStatus()
                )));
                w.newLine();
            }
        } catch (IOException e) {
            throw new RuntimeException("Gagal menyimpan mobil.csv", e);
        }
    }

    public List<Mobil> muatMobil() {
        List<Mobil> hasil = new ArrayList<>();
        int rusak = 0;
        try (BufferedReader r = Files.newBufferedReader(fileMobil, StandardCharsets.UTF_8)) {
            String headerLine = r.readLine();
            if (headerLine == null) {
                peringatan.add("mobil.csv kosong, memakai data awal");
                List<Mobil> awal = mobilAwal();
                simpanMobil(awal);
                return awal;
            }
            List<String> headers = parseCsvRow(headerLine);
            String line;
            int no = 2;
            while ((line = r.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    no++;
                    continue;
                }
                try {
                    Map<String, String> b = toRowMap(headers, parseCsvRow(line));
                    String status = b.get("status");
                    if (status == null || !Validasi.STATUS.contains(status)) {
                        throw new IllegalArgumentException("status tidak dikenal");
                    }
                    hasil.add(new Mobil(
                            requireField(b, "plat"),
                            requireField(b, "nama"),
                            requireField(b, "tipe"),
                            Integer.parseInt(requireField(b, "tarif")),
                            Integer.parseInt(requireField(b, "biaya")),
                            status
                    ));
                } catch (RuntimeException e) {
                    rusak++;
                    peringatan.add("mobil.csv baris " + no + " rusak, dilewati");
                }
                no++;
            }
        } catch (NoSuchFileException e) {
            info.add("mobil.csv tidak ditemukan, dibuat dari data awal");
            List<Mobil> awal = mobilAwal();
            simpanMobil(awal);
            return awal;
        } catch (IOException e) {
            peringatan.add("mobil.csv tidak bisa dibaca, memakai data awal");
            return mobilAwal();
        }

        if (hasil.isEmpty() && rusak > 0) {
            peringatan.add("Tidak ada mobil valid, memakai data awal");
            return mobilAwal();
        }
        return hasil;
    }

    // ---------------- sewa ----------------
    private static List<String> barisSewa(Sewa s) {
        return List.of(
                s.getId(), s.getWaktu(), s.getPelanggan(), s.getPlat(), s.getMobil(),
                String.valueOf(s.getHari()), String.valueOf(s.getSubtotal()),
                String.valueOf(s.getDiskon()), String.valueOf(s.getTotal()),
                String.valueOf(s.getBiaya()), s.getMetode(), s.getStatus()
        );
    }

    private void pastikanFileSewa() {
        try (BufferedWriter w = Files.newBufferedWriter(fileSewa, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE_NEW)) {
            w.write(formatCsvRow(KOLOM_SEWA));
            w.newLine();
        } catch (FileAlreadyExistsException ignored) {
            // sudah ada
        } catch (IOException e) {
            throw new RuntimeException("Gagal membuat sewa.csv", e);
        }
    }

    public void simpanSewa(Sewa sewa) {
        pastikanFileSewa();
        try (BufferedWriter w = Files.newBufferedWriter(fileSewa, StandardCharsets.UTF_8,
                StandardOpenOption.APPEND)) {
            w.write(formatCsvRow(barisSewa(sewa)));
            w.newLine();
        } catch (IOException e) {
            throw new RuntimeException("Gagal menambah sewa.csv", e);
        }
    }

    public void simpanSemuaSewa(List<Sewa> daftar) {
        try (BufferedWriter w = Files.newBufferedWriter(fileSewa, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            w.write(formatCsvRow(KOLOM_SEWA));
            w.newLine();
            for (Sewa s : daftar) {
                w.write(formatCsvRow(barisSewa(s)));
                w.newLine();
            }
        } catch (IOException e) {
            throw new RuntimeException("Gagal menyimpan sewa.csv", e);
        }
    }

    public List<Sewa> muatSewa() {
        List<Sewa> hasil = new ArrayList<>();
        try (BufferedReader r = Files.newBufferedReader(fileSewa, StandardCharsets.UTF_8)) {
            String headerLine = r.readLine();
            if (headerLine == null) {
                return hasil;
            }
            List<String> headers = parseCsvRow(headerLine);
            String line;
            int no = 2;
            while ((line = r.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    no++;
                    continue;
                }
                try {
                    Map<String, String> b = toRowMap(headers, parseCsvRow(line));
                    String status = b.get("status");
                    if (status == null || !Validasi.STATUS_SEWA.contains(status)) {
                        throw new IllegalArgumentException("status sewa tidak dikenal");
                    }
                    hasil.add(new Sewa(
                            requireField(b, "id"),
                            requireField(b, "waktu"),
                            requireField(b, "pelanggan"),
                            requireField(b, "plat"),
                            requireField(b, "mobil"),
                            Integer.parseInt(requireField(b, "hari")),
                            Integer.parseInt(requireField(b, "subtotal")),
                            Integer.parseInt(requireField(b, "diskon")),
                            Integer.parseInt(requireField(b, "total")),
                            Integer.parseInt(requireField(b, "biaya")),
                            requireField(b, "metode"),
                            status
                    ));
                } catch (RuntimeException e) {
                    peringatan.add("sewa.csv baris " + no + " rusak, dilewati");
                }
                no++;
            }
        } catch (NoSuchFileException e) {
            pastikanFileSewa();
        } catch (IOException e) {
            peringatan.add("sewa.csv tidak bisa dibaca, riwayat dikosongkan");
            return new ArrayList<>();
        }
        return hasil;
    }

    // ---------------- CSV helper ----------------
    private static String requireField(Map<String, String> map, String key) {
        String val = map.get(key);
        if (val == null) {
            throw new IllegalArgumentException("Kolom hilang: " + key);
        }
        return val;
    }

    private static Map<String, String> toRowMap(List<String> headers, List<String> values) {
        if (values.size() < headers.size()) {
            throw new IllegalArgumentException("Jumlah kolom tidak sesuai");
        }
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i < headers.size(); i++) {
            map.put(headers.get(i), values.get(i));
        }
        return map;
    }

    private static String formatCsvRow(List<String> fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeCsv(fields.get(i)));
        }
        return sb.toString();
    }

    private static String escapeCsv(String field) {
        if (field == null) {
            return "";
        }
        boolean perluQuote = field.contains(",") || field.contains("\"")
                || field.contains("\n") || field.contains("\r");
        if (!perluQuote) {
            return field;
        }
        return "\"" + field.replace("\"", "\"\"") + "\"";
    }

    private static List<String> parseCsvRow(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    result.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
        }
        result.add(current.toString());
        return result;
    }
}
