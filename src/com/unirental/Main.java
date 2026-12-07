package com.unirental;

import com.unirental.controller.AplikasiWeb;
import com.unirental.model.RentalService;
import com.unirental.model.Storage;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Titik masuk aplikasi UniRental Mobil (Java MVC).
 */
public class Main {
    public static void main(String[] args) throws IOException {
        Path folderData = Path.of("data");
        RentalService service = new RentalService(new Storage(folderData));
        new AplikasiWeb(service).jalankan(true);
    }
}
