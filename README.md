# BurFinal

Boss, dungeon, structure, dan world generation untuk Paper 1.21.11, dalam satu JAR.

**Status: 0.12.0, lengkap dan lulus tes otomatis, dan sedang diuji di game.** Yang sudah terbukti di server sungguhan ada di [checklist](docs/HASIL-UJI-MANUAL.md).

| Isi | Jumlah |
|---|---|
| Dunia | 3: `burfinal:overworld`, `burfinal:nether`, `burfinal:end` |
| Biome | 65, dengan 10 biome utama |
| Structure | 152 |
| Boss | 59, dengan 382 skill. 52 punya model dan texture sendiri di [resource pack](docs/RESOURCE-PACK.md), 7 disusun dari balok |
| Pertarungan | 55 encounter, 8 dungeon |

Semua boss, skill, hadiah, dan loot ada di file YAML yang bisa diubah dan dimuat ulang tanpa restart. Tidak ada mod, datapack, atau resource pack yang wajib.

Pemain baru dibimbing sendiri: undangan saat pertama join, buku panduan dengan cerita dan daftar boss, papan di atas altar, dan panah menuju bangunan.

## Mulai

1. Taruh `BurFinal-0.12.0.jar` di `plugins/`, lalu nyalakan server. Untuk percobaan, pakai folder dunia yang baru.
2. `/burfinal status`
3. `/burfinal world enter overworld`
4. `/burfinal guide` untuk melihat yang dilihat pemain, atau `/burfinal spawn null_herald` untuk langsung bertarung

## Dokumentasi

| Untuk | Halaman |
|---|---|
| Menguji versi ini | [Checklist pengujian manual](docs/HASIL-UJI-MANUAL.md) dan [koordinat untuk seed 11](docs/LOKASI-UJI.md) |
| Admin | [Panduan admin](docs/PANDUAN-ADMIN.md): pemasangan, command, permission, masalah umum |
| Mengubah boss dan loot | [Konten YAML](docs/KONTEN-YAML.md), [Model dan resource pack](docs/RESOURCE-PACK.md) |
| Melihat isinya | [Katalog](docs/KATALOG.md) semua biome, structure, boss, dan dungeon |
| Developer | [API](docs/API.md), [Arsitektur](docs/ARSITEKTUR.md), [Kompatibilitas](docs/KOMPATIBILITAS.md) |
| Riwayat | [Changelog](CHANGELOG.md), [Hasil tes otomatis](docs/HASIL-UJI-OTOMATIS.md) |

## Build

Butuh JDK 21 atau lebih baru.

```
gradlew build       # JAR, API, dan resource pack di build/libs, setelah semua tes lulus
gradlew benchmark   # waktu per tick dengan banyak boss, di server tiruan
```

Alat Python di `tools/` hanya dibutuhkan untuk mengubah world generation atau konten bawaan:

```
python tools/check_worldgen.py   # generate dunia dengan engine Minecraft asli, beberapa seed
python tools/check_structures.py # memeriksa semua denah: tempat tidur setengah, lampu tanpa gantungan, dan sejenisnya
python tools/check_buildings.py  # membuat setiap jenis bangunan di alamnya, lalu mencari jalan ke setiap altar dan peti
python tools/check_features.py   # menghitung pohon, batu, kristal, dan lainnya yang benar-benar muncul di setiap biome
python tools/check_settings.py   # sama, dengan pengaturan worldgen/ yang diubah
```
