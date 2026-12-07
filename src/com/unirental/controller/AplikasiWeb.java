package com.unirental.controller;

import com.sun.net.httpserver.HttpServer;
import com.unirental.model.RentalService;

import java.awt.Desktop;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Executors;

/**
 * Pembungkus HttpServer lokal; mencoba port berikutnya bila port sedang dipakai.
 */
public class AplikasiWeb {
    private final HttpServer server;
    private final String url;

    public AplikasiWeb(RentalService service) throws IOException {
        this(service, "127.0.0.1", 8000);
    }

    public AplikasiWeb(RentalService service, int port) throws IOException {
        this(service, "127.0.0.1", port);
    }

    public AplikasiWeb(RentalService service, String host, int port) throws IOException {
        HttpServer created = null;
        if (port == 0) {
            created = HttpServer.create(new InetSocketAddress(host, 0), 0);
        } else {
            for (int p = port; p < port + 10; p++) {
                try {
                    created = HttpServer.create(new InetSocketAddress(host, p), 0);
                    break;
                } catch (IOException ignored) {
                    // port sibuk -> coba port berikutnya
                }
            }
            if (created == null) {
                throw new IOException("Port " + port + "-" + (port + 9) + " semuanya sedang dipakai");
            }
        }
        this.server = created;
        Path folderStatic = cariFolderStatic();
        this.server.createContext("/", new ApiController(service, folderStatic));
        this.server.setExecutor(Executors.newCachedThreadPool());
        this.url = "http://" + host + ":" + this.server.getAddress().getPort();
    }

    private static Path cariFolderStatic() {
        Path[] kandidat = {
                Path.of("src/com/unirental/view/static"),
                Path.of("view/static"),
                Path.of("static")
        };
        for (Path p : kandidat) {
            if (Files.isDirectory(p)) {
                return p;
            }
        }
        return kandidat[0];
    }

    public String getUrl() {
        return url;
    }

    public void mulaiBackground() {
        server.start();
    }

    public void hentikan() {
        server.stop(0);
    }

    public void jalankan(boolean bukaBrowser) {
        System.out.println("UniRental Mobil (Java MVC) berjalan di " + url + "  (Ctrl+C untuk berhenti)");
        server.start();
        if (bukaBrowser) {
            bukaBrowserLokal(url);
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.stop(0);
            System.out.println("\nServer dihentikan.");
        }));
    }

    private static void bukaBrowserLokal(String url) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (Exception ignored) {
            // abaikan jika lingkungan headless
        }
    }
}
