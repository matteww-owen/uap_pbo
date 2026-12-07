package com.unirental.test;

import com.unirental.controller.AplikasiWeb;
import com.unirental.controller.JsonUtil;
import com.unirental.model.Algoritma;
import com.unirental.model.Mobil;
import com.unirental.model.PesananSewa;
import com.unirental.model.RentalService;
import com.unirental.model.Sewa;
import com.unirental.model.Storage;
import com.unirental.model.Validasi;
import com.unirental.model.ValidasiException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Unit & API test suite untuk UniRental Mobil (Java MVC) - tanpa dependency eksternal.
 */
public class RentalTest {
    private static int passed = 0;
    private static int failed = 0;

    @FunctionalInterface
    interface ThrowingRunnable {
        void run() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        // TestAlgoritma
        runTest("testMergeSortNaikDanTurun", RentalTest::testMergeSortNaikDanTurun);
        runTest("testMergeSortStabilDanKey", RentalTest::testMergeSortStabilDanKey);
        runTest("testBinarySearch", RentalTest::testBinarySearch);
        runTest("testCariLinearTidakPekaHuruf", RentalTest::testCariLinearTidakPekaHuruf);

        // TestLayanan
        runTest("testValidasiTarifNegatifRaise", RentalTest::testValidasiTarifNegatifRaise);
        runTest("testValidasiPlatDanNormalisasi", RentalTest::testValidasiPlatDanNormalisasi);
        runTest("testFilterDenganKriteria", RentalTest::testFilterDenganKriteria);
        runTest("testHitungTotalVarargs", RentalTest::testHitungTotalVarargs);
        runTest("testCariPlatBinarySearch", RentalTest::testCariPlatBinarySearch);
        runTest("testPesananMobilServisDitolak", RentalTest::testPesananMobilServisDitolak);
        runTest("testPesananHariDiLuarBatas", RentalTest::testPesananHariDiLuarBatas);
        runTest("testSewakanTotalKembalianDanStatus", RentalTest::testSewakanTotalKembalianDanStatus);
        runTest("testSewaUangKurangDanNamaKosongRaise", RentalTest::testSewaUangKurangDanNamaKosongRaise);
        runTest("testMobilDisewaTidakBisaDisewaAtauDihapus", RentalTest::testMobilDisewaTidakBisaDisewaAtauDihapus);
        runTest("testKembalikanMembebaskanMobil", RentalTest::testKembalikanMembebaskanMobil);
        runTest("testDataTersimpanPermanen", RentalTest::testDataTersimpanPermanen);
        runTest("testDaftarMobilTerurutTarif", RentalTest::testDaftarMobilTerurutTarif);
        runTest("testRingkasanHarianDanArmada", RentalTest::testRingkasanHarianDanArmada);
        runTest("testFileRusakTidakCrash", RentalTest::testFileRusakTidakCrash);

        // TestApiWeb
        runTest("testHalamanUtamaDanPathTraversal", RentalTest::testHalamanUtamaDanPathTraversal);
        runTest("testMobilUrutDanValidasiApi", RentalTest::testMobilUrutDanValidasiApi);
        runTest("testSewaDanKembaliLewatApi", RentalTest::testSewaDanKembaliLewatApi);

        System.out.println("\nHasil: " + passed + " lulus, " + failed + " gagal (total " + (passed + failed) + ")");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void runTest(String name, ThrowingRunnable test) {
        try {
            test.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable t) {
            failed++;
            System.err.println("[FAIL] " + name + ": " + t.getMessage());
            t.printStackTrace(System.err);
        }
    }

    // ---------------- Helpers ----------------
    private static void assertEquals(Object expected, Object actual) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("Expected <" + expected + "> but got <" + actual + ">");
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError(msg);
        }
    }

    private static void assertThrowsValidasi(ThrowingRunnable action) {
        try {
            action.run();
        } catch (ValidasiException e) {
            return;
        } catch (Exception e) {
            throw new AssertionError("Expected ValidasiException, got " + e.getClass().getName(), e);
        }
        throw new AssertionError("Expected ValidasiException, but nothing was thrown");
    }

    private static Path tempDir() throws IOException {
        return Files.createTempDirectory("unirental-test-");
    }

    private static void deleteDir(Path dir) throws IOException {
        if (Files.exists(dir)) {
            try (var walk = Files.walk(dir)) {
                walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException ignored) {
                    }
                });
            }
        }
    }

    private static PesananSewa buatPesanan(RentalService service, int hari, String... plats) {
        PesananSewa p = new PesananSewa(hari);
        for (String plat : plats) {
            p.tambah(service.cariPlat(plat));
        }
        return p;
    }

    // ---------------- TestAlgoritma ----------------
    private static void testMergeSortNaikDanTurun() {
        assertEquals(List.of(1, 2, 5, 9), Algoritma.mergeSort(List.of(5, 2, 9, 1)));
        assertEquals(List.of(9, 5, 2, 1), Algoritma.mergeSort(List.of(5, 2, 9, 1), true));
    }

    private static void testMergeSortStabilDanKey() {
        record Pair(String k, int v) {}
        List<Pair> data = List.of(new Pair("b", 1), new Pair("a", 1), new Pair("c", 0));
        List<Pair> sorted = Algoritma.mergeSort(data, Pair::v, false);
        assertEquals(List.of(new Pair("c", 0), new Pair("b", 1), new Pair("a", 1)), sorted);
    }

    private static void testBinarySearch() {
        List<Integer> data = List.of(1, 3, 5, 7, 9);
        assertEquals(3, Algoritma.binarySearch(data, 7, x -> x));
        assertEquals(-1, Algoritma.binarySearch(data, 4, x -> x));
    }

    private static void testCariLinearTidakPekaHuruf() {
        List<String> data = List.of("Toyota Avanza", "Honda Brio", "toyota agya");
        assertEquals(List.of("Toyota Avanza", "toyota agya"),
                Algoritma.cariLinear(data, "TOYOTA", x -> x));
    }

    // ---------------- TestLayanan ----------------
    private static void testValidasiTarifNegatifRaise() {
        assertThrowsValidasi(() ->
                Validasi.validasiMobil("BE 1 AB", "Tes", "MPV", -1000, 0, "Tersedia"));
    }

    private static void testValidasiPlatDanNormalisasi() {
        assertEquals("BE 1234 AB", Validasi.normalisasiPlat("be1234ab"));
        assertThrowsValidasi(() -> Validasi.normalisasiPlat("1234 ABC"));
        assertThrowsValidasi(() -> Validasi.normalisasiPlat(""));
    }

    private static void testFilterDenganKriteria() throws IOException {
        Path tmp = tempDir();
        try {
            RentalService service = new RentalService(new Storage(tmp));
            List<Mobil> hasil = service.filterMobil(Map.of(
                    "kata", "toyota", "tipe", "MPV", "tarif_maks", 400000));
            assertTrue(!hasil.isEmpty(), "Hasil filter tidak boleh kosong");
            assertTrue(hasil.stream().allMatch(m -> "MPV".equals(m.getTipe()) && m.getTarif() <= 400000),
                    "Semua hasil harus MPV dengan tarif <= 400000");
            assertThrowsValidasi(() -> service.filterMobil(Map.of("warna", "merah")));
        } finally {
            deleteDir(tmp);
        }
    }

    private static void testHitungTotalVarargs() {
        assertEquals(4000, RentalService.hitungTotal(1000, 2500, 500));
        assertEquals(0, RentalService.hitungTotal());
    }

    private static void testCariPlatBinarySearch() throws IOException {
        Path tmp = tempDir();
        try {
            RentalService service = new RentalService(new Storage(tmp));
            assertEquals("Toyota Avanza", service.cariPlat("be2210ef").getNama());
            assertEquals(null, service.cariPlat("TIDAK ADA"));
        } finally {
            deleteDir(tmp);
        }
    }

    private static void testPesananMobilServisDitolak() throws IOException {
        Path tmp = tempDir();
        try {
            RentalService service = new RentalService(new Storage(tmp));
            assertThrowsValidasi(() -> buatPesanan(service, 1, "BE 4133 QR"));
        } finally {
            deleteDir(tmp);
        }
    }

    private static void testPesananHariDiLuarBatas() {
        assertThrowsValidasi(() -> new PesananSewa(0));
        assertThrowsValidasi(() -> new PesananSewa(31));
    }

    private static void testSewakanTotalKembalianDanStatus() throws IOException {
        Path tmp = tempDir();
        try {
            RentalService service = new RentalService(new Storage(tmp));
            PesananSewa p = buatPesanan(service, 3, "BE 2210 EF");
            RentalService.HasilSewa res = service.sewakan(p, "Budi", "Tunai", 10, 1000000);
            assertEquals(945000, res.sewa().getTotal());
            assertEquals(55000, res.kembalian());
            assertEquals(945000 - 3 * 130000, res.sewa().getLaba());
            assertEquals("Disewa", service.cariPlat("BE 2210 EF").getStatus());
            assertEquals(945000, service.ringkasanTotal().get("pendapatan"));
        } finally {
            deleteDir(tmp);
        }
    }

    private static void testSewaUangKurangDanNamaKosongRaise() throws IOException {
        Path tmp = tempDir();
        try {
            RentalService service = new RentalService(new Storage(tmp));
            assertThrowsValidasi(() -> service.sewakan(buatPesanan(service, 1, "BE 1021 AB"), "Sari", "Tunai", 0, 1000));
            assertThrowsValidasi(() -> service.sewakan(buatPesanan(service, 1, "BE 1021 AB"), "  ", "QRIS", 0, 0));
        } finally {
            deleteDir(tmp);
        }
    }

    private static void testMobilDisewaTidakBisaDisewaAtauDihapus() throws IOException {
        Path tmp = tempDir();
        try {
            RentalService service = new RentalService(new Storage(tmp));
            service.sewakan(buatPesanan(service, 1, "BE 1135 CD"), "Andi", "QRIS", 0, 0);
            assertThrowsValidasi(() -> buatPesanan(service, 1, "BE 1135 CD"));
            assertThrowsValidasi(() -> service.hapusMobil("BE 1135 CD"));
        } finally {
            deleteDir(tmp);
        }
    }

    private static void testKembalikanMembebaskanMobil() throws IOException {
        Path tmp = tempDir();
        try {
            RentalService service = new RentalService(new Storage(tmp));
            RentalService.HasilSewa res = service.sewakan(
                    buatPesanan(service, 2, "BE 2318 GH", "BE 2456 IJ"), "Dewi", "Transfer", 0, 0);
            service.kembalikan(res.sewa().getId());
            assertEquals("Selesai", res.sewa().getStatus());
            assertTrue(service.cariPlat("BE 2318 GH").tersedia(), "BE 2318 GH harus tersedia");
            assertTrue(service.cariPlat("BE 2456 IJ").tersedia(), "BE 2456 IJ harus tersedia");
            assertThrowsValidasi(() -> service.kembalikan(res.sewa().getId()));
        } finally {
            deleteDir(tmp);
        }
    }

    private static void testDataTersimpanPermanen() throws IOException {
        Path tmp = tempDir();
        try {
            RentalService service = new RentalService(new Storage(tmp));
            RentalService.HasilSewa res = service.sewakan(
                    buatPesanan(service, 1, "BE 1021 AB"), "Rina", "QRIS", 0, 0);
            service.kembalikan(res.sewa().getId());

            RentalService baru = new RentalService(new Storage(tmp));
            assertEquals(1, baru.getSewa().size());
            assertEquals("Selesai", baru.getSewa().get(0).getStatus());
            assertTrue(baru.cariPlat("BE 1021 AB").tersedia(), "BE 1021 AB harus tersedia");
        } finally {
            deleteDir(tmp);
        }
    }

    private static void testDaftarMobilTerurutTarif() throws IOException {
        Path tmp = tempDir();
        try {
            RentalService service = new RentalService(new Storage(tmp));
            List<Integer> naik = service.daftarMobil("tarif", false, Map.of()).stream().map(Mobil::getTarif).toList();
            List<Integer> turun = service.daftarMobil("tarif", true, Map.of()).stream().map(Mobil::getTarif).toList();
            assertEquals(naik.stream().sorted().toList(), naik);
            assertEquals(naik.stream().sorted(Comparator.reverseOrder()).toList(), turun);
            assertThrowsValidasi(() -> service.daftarMobil("password", false, Map.of()));
        } finally {
            deleteDir(tmp);
        }
    }

    private static void testRingkasanHarianDanArmada() throws IOException {
        Path tmp = tempDir();
        try {
            RentalService service = new RentalService(new Storage(tmp));
            service.sewakan(buatPesanan(service, 2, "BE 1021 AB"), "A", "QRIS", 0, 0);
            service.sewakan(buatPesanan(service, 1, "BE 1135 CD"), "B", "QRIS", 0, 0);
            List<RentalService.RingkasanHarian> harian = service.ringkasanHarian();
            assertEquals(1, harian.size());
            assertEquals(2, harian.get(0).jumlah());
            assertEquals(775000, harian.get(0).pendapatan());
            assertEquals(2, service.ringkasanArmada().get("disewa"));
        } finally {
            deleteDir(tmp);
        }
    }

    private static void testFileRusakTidakCrash() throws IOException {
        Path tmp = tempDir();
        try {
            Files.writeString(tmp.resolve("mobil.csv"),
                    "plat,nama,tipe,tarif,biaya,status\nBE 1 AB,Tes,MPV,abc,1,Tersedia\n",
                    StandardCharsets.UTF_8);
            RentalService service = new RentalService(new Storage(tmp));
            assertTrue(!service.getPeringatan().isEmpty(), "Harus ada peringatan baris rusak");
            assertTrue(!service.getArmada().isEmpty(), "Harus jatuh ke data awal, tidak kosong");
        } finally {
            deleteDir(tmp);
        }
    }

    // ---------------- TestApiWeb ----------------
    private static HttpResponse<String> callApi(HttpClient client, String baseUrl, String path,
                                                String method, Map<String, Object> body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Content-Type", "application/json");
        if (body != null) {
            builder.method(method, HttpRequest.BodyPublishers.ofString(JsonUtil.toJson(body)));
        } else if ("POST".equals(method) || "PUT".equals(method) || "DELETE".equals(method)) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.GET();
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void testHalamanUtamaDanPathTraversal() throws Exception {
        Path tmp = tempDir();
        AplikasiWeb app = new AplikasiWeb(new RentalService(new Storage(tmp)), 0);
        app.mulaiBackground();
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpResponse<String> res = callApi(client, app.getUrl(), "/", "GET", null);
            assertEquals(200, res.statusCode());
            assertTrue(res.body().contains("UniRental"), "Halaman utama harus memuat UniRental");

            HttpResponse<String> trav = callApi(client, app.getUrl(), "/..%2FMain.java", "GET", null);
            assertEquals(404, trav.statusCode());
        } finally {
            app.hentikan();
            deleteDir(tmp);
        }
    }

    @SuppressWarnings("unchecked")
    private static void testMobilUrutDanValidasiApi() throws Exception {
        Path tmp = tempDir();
        AplikasiWeb app = new AplikasiWeb(new RentalService(new Storage(tmp)), 0);
        app.mulaiBackground();
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpResponse<String> res = callApi(client, app.getUrl(), "/api/mobil?urut=tarif&arah=desc", "GET", null);
            assertEquals(200, res.statusCode());
            Map<String, Object> json = JsonUtil.parseObject(res.body());
            List<Map<String, Object>> mobilList = (List<Map<String, Object>>) json.get("mobil");
            List<Integer> tarif = mobilList.stream().map(m -> ((Number) m.get("tarif")).intValue()).toList();
            assertEquals(tarif.stream().sorted(Comparator.reverseOrder()).toList(), tarif);

            HttpResponse<String> err = callApi(client, app.getUrl(), "/api/mobil", "POST", Map.of(
                    "plat", "BE 9 ZZ", "nama", "Tes", "tipe", "MPV",
                    "tarif", "-5", "biaya", "1", "status", "Tersedia"));
            assertEquals(400, err.statusCode());
            assertTrue(JsonUtil.parseObject(err.body()).get("error").toString().contains("negatif"),
                    "Error harus menyebut negatif");
        } finally {
            app.hentikan();
            deleteDir(tmp);
        }
    }

    @SuppressWarnings("unchecked")
    private static void testSewaDanKembaliLewatApi() throws Exception {
        Path tmp = tempDir();
        AplikasiWeb app = new AplikasiWeb(new RentalService(new Storage(tmp)), 0);
        app.mulaiBackground();
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpResponse<String> res = callApi(client, app.getUrl(), "/api/sewa", "POST", Map.of(
                    "plat", List.of("BE 2318 GH"),
                    "hari", 2,
                    "pelanggan", "Tono",
                    "metode", "Tunai",
                    "diskon", 0,
                    "uang", 700000
            ));
            assertEquals(200, res.statusCode());
            Map<String, Object> hasil = JsonUtil.parseObject(res.body());
            Map<String, Object> sewa = (Map<String, Object>) hasil.get("sewa");
            assertEquals(660000, ((Number) sewa.get("total")).intValue());
            assertEquals(40000, ((Number) hasil.get("kembalian")).intValue());

            // Mobil yang sama tidak bisa disewa dua kali
            HttpResponse<String> dup = callApi(client, app.getUrl(), "/api/sewa", "POST", Map.of(
                    "plat", List.of("BE 2318 GH"),
                    "hari", 1,
                    "pelanggan", "Lain",
                    "metode", "QRIS"
            ));
            assertEquals(400, dup.statusCode());

            HttpResponse<String> kem = callApi(client, app.getUrl(),
                    "/api/kembali/" + sewa.get("id"), "POST", null);
            assertEquals(200, kem.statusCode());

            HttpResponse<String> kosong = callApi(client, app.getUrl(), "/api/sewa", "POST", Map.of(
                    "plat", List.of(),
                    "hari", 1,
                    "pelanggan", "X",
                    "metode", "QRIS"
            ));
            assertEquals(400, kosong.statusCode());
        } finally {
            app.hentikan();
            deleteDir(tmp);
        }
    }
}
