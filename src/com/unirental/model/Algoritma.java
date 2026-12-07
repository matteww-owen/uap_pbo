package com.unirental.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Algoritma pengurutan dan pencarian buatan sendiri (murni, tanpa UI/file).
 */
public final class Algoritma {
    private Algoritma() {
    }

    /**
     * Samakan perbandingan teks (abaikan huruf besar/kecil).
     */
    public static String kunciUrutTeks(String nilai) {
        return nilai == null ? "" : nilai.toLowerCase();
    }

    /**
     * Merge sort (stabil), kompleksitas O(n log n).
     */
    public static <T, K extends Comparable<? super K>> List<T> mergeSort(
            List<T> data, Function<T, K> key, boolean reverse) {
        if (key == null) {
            throw new IllegalArgumentException("key tidak boleh null");
        }
        if (data.size() <= 1) {
            return new ArrayList<>(data);
        }
        int tengah = data.size() / 2;
        List<T> kiri = mergeSort(data.subList(0, tengah), key, reverse);
        List<T> kanan = mergeSort(data.subList(tengah, data.size()), key, reverse);
        return gabung(kiri, kanan, key, reverse);
    }

    public static <T extends Comparable<? super T>> List<T> mergeSort(List<T> data) {
        return mergeSort(data, Function.identity(), false);
    }

    public static <T extends Comparable<? super T>> List<T> mergeSort(List<T> data, boolean reverse) {
        return mergeSort(data, Function.identity(), reverse);
    }

    private static <T, K extends Comparable<? super K>> List<T> gabung(
            List<T> kiri, List<T> kanan, Function<T, K> key, boolean reverse) {
        List<T> hasil = new ArrayList<>(kiri.size() + kanan.size());
        int i = 0;
        int j = 0;
        while (i < kiri.size() && j < kanan.size()) {
            K a = key.apply(kiri.get(i));
            K b = key.apply(kanan.get(j));
            int cmp = a.compareTo(b);
            // <= / >= menjaga urutan elemen sama tetap stabil
            boolean ambilKiri = reverse ? cmp >= 0 : cmp <= 0;
            if (ambilKiri) {
                hasil.add(kiri.get(i++));
            } else {
                hasil.add(kanan.get(j++));
            }
        }
        while (i < kiri.size()) {
            hasil.add(kiri.get(i++));
        }
        while (j < kanan.size()) {
            hasil.add(kanan.get(j++));
        }
        return hasil;
    }

    /**
     * Binary search O(log n) pada data yang SUDAH terurut naik menurut key.
     * Mengembalikan indeks elemen yang cocok, atau -1 bila tidak ditemukan.
     */
    public static <T, K extends Comparable<? super K>> int binarySearch(
            List<T> data, K target, Function<T, K> key) {
        int kiri = 0;
        int kanan = data.size() - 1;
        while (kiri <= kanan) {
            int tengah = (kiri + kanan) >>> 1;
            K nilai = key.apply(data.get(tengah));
            int cmp = Objects.compare(nilai, target, Comparable::compareTo);
            if (cmp == 0) {
                return tengah;
            }
            if (cmp < 0) {
                kiri = tengah + 1;
            } else {
                kanan = tengah - 1;
            }
        }
        return -1;
    }

    /**
     * Pencarian kata kunci (substring, tidak peka huruf besar/kecil).
     */
    public static <T> List<T> cariLinear(List<T> data, String kata, Function<T, String> ambilTeks) {
        String k = kata == null ? "" : kata.trim().toLowerCase();
        if (k.isEmpty()) {
            return new ArrayList<>(data);
        }
        List<T> hasil = new ArrayList<>();
        for (T d : data) {
            String teks = ambilTeks.apply(d);
            if (teks != null && teks.toLowerCase().contains(k)) {
                hasil.add(d);
            }
        }
        return hasil;
    }
}
