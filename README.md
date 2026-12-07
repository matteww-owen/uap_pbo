# UniRental Mobil (Java + Arsitektur MVC)

Aplikasi kasir untuk usaha **rental mobil harian** yang dikonversi dari proyek Python ke **Java** dengan penerapan **arsitektur folder MVC (Model-View-Controller)**. Menggunakan JDK standar (`com.sun.net.httpserver.HttpServer`, `java.nio.file`, `java.net.http`) tanpa dependency eksternal.

## Struktur Folder MVC
```text
rental_mobil_java/
├── README.md
├── run.sh
├── test.sh
└── src/
    └── com/
        └── unirental/
            ├── Main.java                       # Titik masuk aplikasi
            ├── model/                          # M - Model (entitas, validasi, algoritma, CSV storage, service)
            │   ├── Mobil.java
            │   ├── Sewa.java
            │   ├── PesananSewa.java
            │   ├── Validasi.java
            │   ├── ValidasiException.java
            │   ├── Algoritma.java
            │   ├── Storage.java
            │   └── RentalService.java
            ├── view/                           # V - View (tampilan web HTML/CSS/JS + formatter nota)
            │   ├── NotaView.java
            │   └── static/
            │       ├── index.html
            │       ├── styles.css
            │       └── app.js
            ├── controller/                     # C - Controller (server HTTP, routing API, JSON helper)
            │   ├── AplikasiWeb.java
            │   ├── ApiController.java
            │   └── JsonUtil.java
            └── test/                           # Unit & API tests
                └── RentalTest.java
```

## Menjalankan
```bash
./run.sh        # Compile dan jalankan server di http://127.0.0.1:8000
./test.sh       # Compile dan jalankan 22 unit & API tests
```
Atau manual dengan `javac` dan `java`:
```bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out com.unirental.Main
```
Data tersimpan otomatis di folder `data/` (`mobil.csv`, `sewa.csv`).
