# Hasil Automated Testing

Tanggal: 30 Desember 2026. Versi 0.1.0, Windows 11, JDK 25 (target Java 21), Paper API 1.21.11-R0.1-20261212.192922-92.

**Paper dan client Minecraft tidak dijalankan.** Hasil di game ada di [HASIL-UJI-MANUAL.md](HASIL-UJI-MANUAL.md).

## Build dan unit test: lulus

`gradlew --offline clean jar test build --rerun-tasks`: BUILD SUCCESSFUL, 19 test, 0 gagal, 0 dilewati.

| Test | Jumlah | Yang dicek |
|---|---|---|
| `PackFilesTest` | 8 | Format pack 94.1, nama folder, semua referensi antar file, nama block dan mob, isi template `.nbt`, isi JAR |
| `EmbeddedPackTest` | 3 | Pack diserahkan ke registrar Paper (tiruan), dan kegagalan tidak menghentikan plugin |
| `WorldgenReportTest` | 5 | Isi laporan untuk setiap jenis masalah |
| `BootstrapSettingsTest` | 3 | `config.yml` dibuat, dibaca, dan salah isi dilaporkan |

## Generate chunk dengan engine asli: lulus

`python tools/check_worldgen.py` menjalankan game test server bawaan Mojang dari client 1.21.11, tanpa jendela game, dan
men-generate 576 chunk `burfinal:poc` per seed.

| Seed | Chunk selesai | Chunk penuh Void Wastes | Di antaranya dengan spire | Obelisk utuh |
|---|---|---|---|---|
| 2 | 576/576 | 194 | 51 | tidak ada di area |
| 3 | 576/576 | 547 | 171 | 2/2 |
| 5 | 576/576 | 513 | 143 | 2/2 |
| 6 | 576/576 | 42 | 12 | tidak ada di area |

Di keempat seed, `/locate biome`, `/locate structure`, `/place feature`, dan `/place structure` berhasil, dan log bebas dari error.

Game test server selalu mematikan structure dan memakai seed 0. `tools/WorldgenCheck.java` mengubah dua pengaturan itu, dan dunia
uji didaftarkan lewat preset khusus tes. File datapack-nya sama persis dengan yang ada di JAR.

**Uji kerusakan.** Field biome salah, referensi feature salah, dan block salah: engine menolak semuanya. Template spire yang hilang
tidak ditolak engine, tetapi ditemukan oleh unit test dan oleh `check_worldgen.py`.

## Waktu generate dibanding Overworld vanilla

576 chunk, enam proses berjalan bersamaan, satu kali ukur per seed, ketelitian 1 detik. Ini hanya perbandingan kasar, bukan benchmark server.

| Seed | `burfinal:poc` | Overworld vanilla |
|---|---|---|
| 2 | 15 detik | 16 detik |
| 3 | 12 detik | 17 detik |

Sebelumnya PoC lebih lambat (18-21 detik) karena aturan permukaan mengecek biome sampai dasar dunia. Itu sudah diperbaiki.

## Yang belum dibuktikan

- Paper menemukan dan mengaktifkan datapack dari dalam JAR.
- `burfinal:poc` dibuat otomatis di Paper dan tetap ada setelah restart.
- `/burfinal worldgen status` dan laporan console di server sungguhan.
- Tampilan di client: warna langit, kabut, air, partikel, dan cahaya.
- Performa di server Paper dengan pemain.
- Purpur 1.21.11.
