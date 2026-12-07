package com.unirental.controller;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.unirental.model.Mobil;
import com.unirental.model.PesananSewa;
import com.unirental.model.RentalService;
import com.unirental.model.Sewa;
import com.unirental.model.Validasi;
import com.unirental.view.NotaView;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Controller HTTP: menangani rute JSON API (/api/...) dan berkas statis (View).
 */
public class ApiController implements HttpHandler {
    private final RentalService layanan;
    private final Path folderStatic;

    public ApiController(RentalService layanan, Path folderStatic) {
        this.layanan = layanan;
        this.folderStatic = folderStatic.toAbsolutePath().normalize();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String metode = exchange.getRequestMethod();
        URI uri = exchange.getRequestURI();
        String rawPath = uri.getRawPath() == null ? "/" : uri.getRawPath();

        if (rawPath.startsWith("/api/")) {
            tanganiApi(exchange, metode, rawPath, uri.getRawQuery());
        } else if ("GET".equals(metode)) {
            kirimStatis(exchange, rawPath);
        } else {
            kirim(exchange, 405, "Metode tidak diizinkan".getBytes(StandardCharsets.UTF_8),
                    "text/plain; charset=utf-8");
        }
    }

    private void tanganiApi(HttpExchange exchange, String metode, String rawPath, String rawQuery)
            throws IOException {
        try {
            Map<String, String> query = parseQuery(rawQuery);
            List<String> bagian = parseSegments(rawPath);
            Object hasil = ruteApi(exchange, metode, bagian, query);
            kirimJson(exchange, 200, hasil);
        } catch (IllegalArgumentException e) {
            kirimJson(exchange, 400, Map.of("error", e.getMessage() == null ? "Input tidak valid" : e.getMessage()));
        } catch (NoSuchElementException e) {
            kirimJson(exchange, 404, Map.of("error", "Rute tidak ditemukan"));
        } catch (Exception e) {
            kirimJson(exchange, 500, Map.of("error", "Terjadi kesalahan pada server"));
        }
    }

    private Object ruteApi(HttpExchange exchange, String metode, List<String> bagian, Map<String, String> q)
            throws IOException {
        String sumber = bagian.size() > 1 ? bagian.get(1) : "";
        String id = bagian.size() > 2 ? bagian.get(2) : null;

        if ("meta".equals(sumber) && "GET".equals(metode)) {
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("tipe", Validasi.TIPE);
            meta.put("status", Validasi.STATUS);
            meta.put("metode", Validasi.METODE);
            meta.put("hari_maks", Validasi.HARI_MAKS);
            meta.put("peringatan", layanan.getPeringatan());
            return meta;
        }

        if ("mobil".equals(sumber)) {
            if ("GET".equals(metode) && id == null) {
                Map<String, Object> kriteria = new HashMap<>();
                kriteria.put("kata", q.getOrDefault("kata", ""));
                kriteria.put("tipe", emptyToNull(q.get("tipe")));
                kriteria.put("status", "1".equals(q.get("tersedia")) ? "Tersedia" : null);
                List<Mobil> hasil = layanan.daftarMobil(
                        emptyToNull(q.get("urut")),
                        "desc".equals(q.get("arah")),
                        kriteria
                );
                Map<String, Object> res = new LinkedHashMap<>();
                res.put("mobil", hasil);
                res.put("tidak_tersedia", layanan.tidakTersedia().size());
                res.put("total", layanan.getArmada().size());
                return res;
            }
            if ("POST".equals(metode) && id == null) {
                Map<String, Object> body = bacaJson(exchange);
                layanan.tambahMobil(
                        str(body.get("plat")),
                        str(body.get("nama")),
                        str(body.get("tipe")),
                        body.getOrDefault("tarif", ""),
                        body.getOrDefault("biaya", ""),
                        str(body.get("status"))
                );
                return Map.of("ok", true);
            }
            if ("PUT".equals(metode) && id != null) {
                Map<String, Object> body = bacaJson(exchange);
                layanan.ubahMobil(
                        id,
                        str(body.get("plat")),
                        str(body.get("nama")),
                        str(body.get("tipe")),
                        body.getOrDefault("tarif", ""),
                        body.getOrDefault("biaya", ""),
                        str(body.get("status"))
                );
                return Map.of("ok", true);
            }
            if ("DELETE".equals(metode) && id != null) {
                layanan.hapusMobil(id);
                return Map.of("ok", true);
            }
        }

        if ("sewa".equals(sumber) && "POST".equals(metode)) {
            Map<String, Object> body = bacaJson(exchange);
            Object daftarPlatObj = body.get("plat");
            if (!(daftarPlatObj instanceof List<?> daftarPlat)) {
                throw new IllegalArgumentException("Daftar mobil tidak valid");
            }
            PesananSewa pesanan = new PesananSewa(Validasi.keInt(body.getOrDefault("hari", 0), "Lama sewa"));
            for (Object item : daftarPlat) {
                Mobil mobil = (item instanceof String platStr) ? layanan.cariPlat(platStr) : null;
                if (mobil == null) {
                    throw new IllegalArgumentException("Ada mobil yang tidak ditemukan");
                }
                pesanan.tambah(mobil);
            }
            int uang = Validasi.keInt(body.getOrDefault("uang", 0), "Uang diterima");
            int diskon = Validasi.keInt(body.getOrDefault("diskon", 0), "Diskon");
            RentalService.HasilSewa hasil = layanan.sewakan(
                    pesanan,
                    str(body.get("pelanggan")),
                    str(body.get("metode")),
                    diskon,
                    uang
            );
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("sewa", hasil.sewa());
            res.put("kembalian", hasil.kembalian());
            res.put("nota", NotaView.notaTeks(hasil.sewa(), uang, hasil.kembalian()));
            return res;
        }

        if ("sewa".equals(sumber) && "GET".equals(metode)) {
            List<Sewa> hasil = layanan.daftarSewa(
                    q.getOrDefault("kata", ""),
                    q.getOrDefault("urut", "waktu"),
                    "desc".equals(q.getOrDefault("arah", "desc"))
            );
            return Map.of("sewa", hasil);
        }

        if ("kembali".equals(sumber) && "POST".equals(metode) && id != null) {
            return Map.of("sewa", layanan.kembalikan(id));
        }

        if ("nota".equals(sumber) && "GET".equals(metode) && id != null) {
            Sewa sewa = layanan.ambilSewa(id);
            if (sewa == null) {
                throw new NoSuchElementException("Sewa tidak ada");
            }
            return Map.of("nota", NotaView.notaTeks(sewa));
        }

        if ("laporan".equals(sumber) && "GET".equals(metode)) {
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("total", layanan.ringkasanTotal());
            res.put("harian", layanan.ringkasanHarian());
            res.put("armada", layanan.ringkasanArmada());
            res.put("tidak_tersedia", layanan.tidakTersedia().size());
            return res;
        }

        throw new NoSuchElementException("Rute tidak dikenal");
    }

    private void kirimStatis(HttpExchange exchange, String rawPath) throws IOException {
        String jalur = URLDecoder.decode(rawPath, StandardCharsets.UTF_8);
        if (jalur.isEmpty() || "/".equals(jalur)) {
            jalur = "/index.html";
        }
        String relatif = jalur.startsWith("/") ? jalur.substring(1) : jalur;
        Path lokasi = folderStatic.resolve(relatif).normalize();
        if (!lokasi.startsWith(folderStatic) || !Files.isRegularFile(lokasi)) {
            kirim(exchange, 404, "Tidak ditemukan".getBytes(StandardCharsets.UTF_8),
                    "text/plain; charset=utf-8");
            return;
        }
        byte[] isi = Files.readAllBytes(lokasi);
        kirim(exchange, 200, isi, tebakContentType(lokasi));
    }

    private Map<String, Object> bacaJson(HttpExchange exchange) throws IOException {
        byte[] raw = exchange.getRequestBody().readAllBytes();
        String teks = raw.length == 0 ? "{}" : new String(raw, StandardCharsets.UTF_8);
        return JsonUtil.parseObject(teks);
    }

    private void kirimJson(HttpExchange exchange, int status, Object data) throws IOException {
        byte[] bytes = JsonUtil.toJson(data).getBytes(StandardCharsets.UTF_8);
        kirim(exchange, status, bytes, "application/json; charset=utf-8");
    }

    private void kirim(HttpExchange exchange, int status, byte[] isi, String contentType) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, isi.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(isi);
        }
    }

    private static String tebakContentType(Path lokasi) {
        String name = lokasi.getFileName().toString().toLowerCase();
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css")) return "text/css; charset=utf-8";
        if (name.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (name.endsWith(".json")) return "application/json; charset=utf-8";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".svg")) return "image/svg+xml";
        return "application/octet-stream";
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> map = new HashMap<>();
        if (rawQuery == null || rawQuery.isEmpty()) {
            return map;
        }
        for (String pair : rawQuery.split("&")) {
            int idx = pair.indexOf('=');
            if (idx >= 0) {
                String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.putIfAbsent(k, v);
            }
        }
        return map;
    }

    private static List<String> parseSegments(String rawPath) {
        String trimmed = rawPath.replaceAll("^/+|/+$", "");
        List<String> list = new ArrayList<>();
        if (trimmed.isEmpty()) {
            return list;
        }
        for (String seg : trimmed.split("/")) {
            list.add(URLDecoder.decode(seg, StandardCharsets.UTF_8));
        }
        return list;
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString();
    }

    private static String emptyToNull(String s) {
        return (s == null || s.isEmpty()) ? null : s;
    }
}
