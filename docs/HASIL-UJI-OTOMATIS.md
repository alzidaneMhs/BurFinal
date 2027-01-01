# Hasil Automated Testing

Hasil di game ada di [HASIL-UJI-MANUAL.md](HASIL-UJI-MANUAL.md).

## Versi 0.12.0

1 Januari 2027. Windows 11, 24 thread, 95 GB RAM, JDK 25 (target Java 21), Paper API 1.21.11-R0.1-20261212.192922-92.

**Server Paper dan client Minecraft tidak dijalankan.** Ada tiga jenis tes, dan semuanya punya batas:

- **Tes unit dan integrasi** menjalankan plugin yang asli di server tiruan (MockBukkit). Yang ditiru adalah Minecraft: makhluk tidak berjalan sendiri, tidak ada
  jaringan, dan tidak ada gambar.
- **Pembacaan resource pack** memakai kode client Minecraft 1.21.11 yang asli, tanpa membuka game. Ini membuktikan bahwa client menerima file-nya, bukan bahwa
  modelnya terlihat bagus.
- **Tes world generation** memakai engine Minecraft 1.21.11 yang asli, lewat game test server di dalam client. Ini tidak membuktikan bahwa Paper menemukan
  datapack di dalam JAR.

### Unit dan integrasi

`gradlew build`: BUILD SUCCESSFUL, **229 tes di 39 class, 0 gagal, 0 dilewati**. Tes yang dilewati dihitung sebagai gagal.

| Bagian | Yang dibuktikan |
|---|---|
| Boss | Semua 59 boss muncul, memakai **semua** 382 skill, melewati semua fase, bisa dikalahkan, dan memberi hadiah |
| Pertarungan | Semua 55 encounter dari langkah pertama sampai hadiah, dan 8 dungeon |
| Hadiah | Tepat sekali, juga saat pemain offline, inventory penuh, atau server berhenti di detik itu |
| Crash | Boss, balok sementara, dan pertarungan lama dibersihkan setelah server mati mendadak |
| Loot | Isi per pemain, per party, dan bersama; terisi lagi tepat waktu; tidak bisa digandakan; peti pemain tidak disentuh |
| Reload | File yang salah ditolak dengan lokasi yang tepat, dan pertarungan yang berjalan tidak terganggu |
| Integrasi | JAR asli BurCore, BurPath, BurEnchant, dan Akashic, satu per satu dan bersama-sama |
| Buku BurEnchant di peti | Dengan JAR asli BurEnchant 0.1.0, 3.000 peti per tingkat: 31,0% common, 47,0% uncommon, 58,5% rare, 77,0% epic, 90,5% legendary, dan 100% mythic berisi buku. Rarity dan levelnya benar, SUPREME tidak pernah muncul. Peluang yang diubah di `config.yml` dipakai. Tanpa BurEnchant, peti tetap sama penuhnya |
| Bangunan yang rusak | Null Temple yang altar, ruangan, dan petinya dikubur kembali sama persis dengan denahnya, di keempat arah. Yang lama dikunjungi pemain hanya diperbaiki kalau altarnya hilang. Yang berisi peti pemain dibiarkan, yang sudah dibongkar tidak muncul lagi. Altar tidak bisa dihancurkan atau diledakkan |
| Mencari bangunan | Tempat yang dihitung plugin sama dengan yang dibuat engine asli di dua seed: semua chunk awal benar, dan jenis bangunannya benar di 298 dari 303. Lima sisanya ditandai "belum pasti" dan diperiksa dulu di chunk-nya |
| Pekerjaan besar | Membangun, menghapus, dan memperbaiki berjalan bertahap, diselesaikan saat server berhenti, dan tidak mengganggu pertarungan yang sedang atau baru mulai |
| Tempat tidur | Yang tinggal setengah dihilangkan, juga di bangunan yang sudah dipakai pemain, tanpa mengubah yang lain |
| Petunjuk pemain | Isi buku muat (paling banyak 14 baris per halaman menurut lebar huruf Minecraft, di bawah 100 halaman), semua tautannya menuju halaman atau command yang benar, dan semua bangunan boss ada di dalamnya. 41 prasasti dan 10 cerita lengkap. Undangan dan buku hanya sekali. Papan, pesan, hitung mundur, dan panah benar, dan semuanya bisa dimatikan |
| Model boss | Ke-52 boss dengan pack: paling banyak 64 part, semua fase dan 7 animasi berjalan, dan tidak ada part yang tertinggal. Siapa melihat apa: dengan pack, tanpa pack, datang belakangan, dan pindah dunia. Armor dan senjata makhluknya disembunyikan tetapi tetap dipakai |
| Resource pack | Setiap part punya model dan texture, tidak ada file yang tidak terpakai, ukuran dan sudut dalam batas Minecraft. Pack gabungan ResourcePackManager dikenali (dengan file tiruan). ZIP di dalam JAR sama dengan yang di `build/libs` |
| Command | Semua command, permission, dan masukan yang salah |
| Datapack | Semua referensi antar file ada, dan isi JAR lengkap |
| Dokumentasi | Contoh YAML di panduan dijalankan persis seperti yang tertulis |

### Resource pack dengan kode client

Semua file dibaca dengan pembaca model dan item dari `1.21.11.jar`: **742 model (4.348 kotak) dan 743 item, 0 yang ditolak**. Dua file yang sengaja dirusak ditolak,
jadi pembacanya memang memeriksa. Texture-nya ada di folder yang dimuat client (`textures/item/`). Tidak ada yang digambar di layar.

Semua boss juga digambar dengan `tools/preview_models.py` dan dilihat satu per satu, dari depan dan belakang, di beberapa fase dan gerakan, dengan dan tanpa pack.
Itu penggambar buatan sendiri, jadi cahaya dan warnanya di game bisa berbeda.

### World generation

Diulang dengan versi 0.12.0, kecuali kecepatan membuat chunk (0.9.0). Terrain dan letak structure sama dengan 0.9.0; yang berubah hanya bangunannya dan urutan pembuatannya.

Seed 11, 2026, -7531, 8675309, dan 424242. **0 error dari engine di semua tes.**

| Yang dites | Hasil |
|---|---|
| Biome (`check_worldgen.py`) | Setiap seed: 49/49 di Overworld (termasuk biome gua), 8/8 di Nether, 9/9 di End, semuanya dalam jarak 6.400 blok |
| Structure yang muncul sendiri | Overworld 471 di 500 petak (70 dari 83 jenis) dan 274 di 500 petak bawah tanah (5 dari 5), Nether 412 di 500 (28 dari 30), End 320 di 500 (33 dari 34) |
| 16 jenis yang tidak kebetulan muncul | Semuanya ditemukan `/locate structure` di seed 11, 2.588 sampai 10.691 blok dari tengah dunia |
| Jarak ke structure terdekat | Overworld 195 blok (paling dekat 112), Nether 264 (160), End 299 (177). Tidak ada yang bertabrakan atau terpotong |
| Bentuk structure | Semua 152 dipasang engine dan dibandingkan dengan denahnya: 151 sama persis. Di The Drowned Dominion 0,4% ruang kosongnya terisi air |
| Isi biome (`check_features.py`) | 212 dari 213 jenis pohon, batu, kristal, bijih, kolam, dan lainnya terbukti muncul. Yang belum terlihat hanya `blue_ice_mountain`, versi langka dari gunung es |
| Pengaturan pemilik (`check_settings.py`) | Profil DEFAULT, DRAMATIC, dan EXTREME dimuat. Biome yang dimatikan hilang dan yang lain tetap ada. Tier MYTHIC yang dimatikan tidak muncul. Structure End yang dimatikan tidak ada |
| Profil | Tinggi tengah Overworld di area yang sama: DEFAULT Y 113, DRAMATIC Y 119, EXTREME Y 127 |

### Bangunan di alamnya sendiri

`check_buildings.py` membuat setiap jenis bangunan di dunia yang sebenarnya, menunggu sampai semua chunk di sekitarnya selesai, lalu membandingkan setiap balok dengan denahnya.
Setelah itu ia berjalan dari luar ke setiap altar, boss, dan peti.

| Versi | Jenis yang diperiksa | Altar, segel, atau peti hilang atau tertutup |
|---|---|---|
| 0.11.0 | 110 | 12 |
| 0.12.0 | 152 dari 152, sampai tiga bangunan per jenis (381 bangunan) | 0 |

Yang tertutup di 0.11.0: pohon, batu, dan danau yang dibuat sesudah bangunannya, dan tanah lereng yang mengisi ruangan dan pintu.
154 dari 381 bangunan sama persis dengan denahnya. Bedanya di yang lain adalah salju, tanaman, dan air, ditambah paling banyak 1,6% balok yang
menjadi es, batu, atau sculk. Semuanya dikenali plugin. **0 error dari engine.**
Selain itu ada 6 tempat tidur di 5 bangunan yang tinggal setengah, karena peti atau sculk di denah menimpa bagian lainnya. `check_structures.py` sekarang memeriksa itu di semua 152 denah.

### Apa yang membuat server berhenti

Diukur di engine Minecraft yang asli, bukan di Paper. Satu tick normal adalah 50 ms.

| Pekerjaan | Lamanya di 0.10.0 | Di 0.12.0 |
|---|---|---|
| Mencari bangunan biasa (`abandoned_watchtower`) | sekitar 530 ms sekali cari | paling banyak 2 ms per tick |
| Mencari bangunan langka (`null_temple`) | sekitar 1.470 ms sekali cari | paling banyak 2 ms per tick |
| Memasang bangunan terbesar dalam satu tick | sekitar 80 ms, belum termasuk menyimpan tanahnya | paling banyak 3 ms per tick |

Waktu 0.10.0 adalah rata-rata dari 15 pencarian (24 pemasangan) dengan command Minecraft yang memakai kode yang sama. Angka 0.12.0 adalah batas di dalam kode dan dites di
server tiruan. **Spark dari server pemilik proyek belum dilihat**, jadi ini penyebab yang paling mungkin untuk MSPT 178, bukan yang sudah pasti.

Dunianya sendiri tidak lebih berat daripada dunia biasa. 363 chunk yang aktif terus, 6.000 tick, dua kali ukur:

| Dunia | BurFinal | Minecraft biasa |
|---|---|---|
| Overworld | 0,67 dan 0,33 ms per tick | 0,67 dan 0,33 |
| Nether | 0,50 dan 0,33 | 1,33 dan 1,00 |
| End | 0,00 dan 0,17 | 0,17 dan 0,00 |

### Kecepatan membuat chunk

484 chunk per dunia, seed 7, satu worker thread seperti di server pemilik proyek, satu kali ukur, ketelitian 1 detik per 121 chunk. Structure dan semua isi
biome ikut dibuat. Angka ini untuk membandingkan, bukan ramalan untuk server lain.

| Dunia | Chunk per detik | Dunia Minecraft biasa |
|---|---|---|
| `burfinal:overworld` | 13,4 | 15,6 |
| `burfinal:nether` | 26,9 | 23,0 |
| `burfinal:end` | 48,4 | tidak diukur |

### Beban pertarungan

`gradlew benchmark`: waktu yang dipakai BurFinal per tick, selama 2.400 tick di **fase terakhir** boss. Satu tick server adalah 50 ms.

| Skenario | Boss | Pemain | Skill dipakai | Pemain terkena | Rata-rata | 95% di bawah | Paling lama |
|---|---|---|---|---|---|---|---|
| Satu boss, party kecil | 1 | 4 | 31 | 76 | 0,04 ms | 0,12 ms | 3,51 ms |
| Delapan mini boss bersamaan | 8 | 24 | 170 | 264 | 0,21 ms | 0,43 ms | 7,22 ms |
| Satu raid boss, grup besar | 1 | 40 | 20 | 280 | 0,14 ms | 0,45 ms | 4,05 ms |
| Tiga world boss di tempat berbeda | 3 | 45 | 82 | 1.853 | 0,42 ms | 1,47 ms | 8,08 ms |
| Sepuluh boss, skill dipercepat | 10 | 60 | 339 | 1.691 | 0,71 ms | 1,48 ms | 8,80 ms |
| Sama, semua pemain memakai resource pack | 10 | 60 | 342 | 1.500 | 0,71 ms | 1,42 ms | 7,91 ms |

Server-nya tiruan. Kerja Minecraft sendiri (gerakan makhluk, mencari jalan, partikel, jaringan) tidak ikut terukur, jadi ini **bukan** ramalan TPS. Satu kali ukur per baris; selisih
kecil antar baris hanya kebetulan. Model dari pack tidak menambah beban yang terlihat di sini.

### Bug yang ditemukan tes ini

Semuanya sudah diperbaiki:

- Batu besar, gunung es, geode, logam mentah, dan beberapa isi biome lain tidak pernah muncul di sebagian biome, tanpa pesan error.
- 14 structure (di langit, bawah tanah, dan laut merah) tidak akan pernah muncul, tanpa pesan error.
- Boss yang badannya dari balok terlihat setengah ukuran dengan celah di antara bagiannya.
- Peti structure yang diklik dua kali bisa menggandakan isinya.
- Boss bisa berhenti bertindak setelah skill-nya digagalkan.
- Boss terjadwal yang jarang tidak pernah muncul di server yang restart setiap hari.
- Reload macet setelah ada satu file yang salah.
- Stalaktit besar dari Minecraft memenuhi console dengan `Detected setBlock in a far chunk`.

- Batu dari chunk sebelah mengubur altar Null Temple. **Ini ditemukan pemilik proyek di game**, bukan oleh tes; tes lama hanya memeriksa bangunan yang baru dipasang.
- Pemain yang masuk server atau pindah dunia saat boss sudah hidup tidak melihat part yang punya model di resource pack.
- Tempat tidur yang tinggal setengah, dan MSPT 178. **Keduanya ditemukan pemilik proyek di game.** Mencari sebabnya juga menemukan semua yang tertulis di atas tentang bangunan.

### Yang belum dibuktikan

- Semua yang belum terisi di [checklist](HASIL-UJI-MANUAL.md), dan Purpur.
- Semua yang terlihat dan terasa: partikel, buku panduan, papan altar, panah, dan tingkat kesulitan.
- MSPT versi 0.12.0 di server Paper dengan pemain sungguhan.
- Region WorldGuard dan pendaftaran PlaceholderAPI yang asli.
- Apa yang terjadi kalau `worldgen.enabled` dimatikan di server yang sudah memakai dunianya.
- TPS dengan banyak pemain.

---

## Versi 0.1.0 (Proof of Concept)

Tanggal: 30 Desember 2026. Versi 0.1.0, Windows 11, JDK 25 (target Java 21), Paper API 1.21.11-R0.1-20261212.192922-92.

**Paper dan client Minecraft tidak dijalankan.** Hasil di game ada di [HASIL-UJI-MANUAL.md](HASIL-UJI-MANUAL.md).

### Build dan unit test: lulus

`gradlew --offline clean jar test build --rerun-tasks`: BUILD SUCCESSFUL, 19 test, 0 gagal, 0 dilewati.

| Test | Jumlah | Yang dicek |
|---|---|---|
| `PackFilesTest` | 8 | Format pack 94.1, nama folder, semua referensi antar file, nama block dan mob, isi template `.nbt`, isi JAR |
| `EmbeddedPackTest` | 3 | Pack diserahkan ke registrar Paper (tiruan), dan kegagalan tidak menghentikan plugin |
| `WorldgenReportTest` | 5 | Isi laporan untuk setiap jenis masalah |
| `BootstrapSettingsTest` | 3 | `config.yml` dibuat, dibaca, dan salah isi dilaporkan |

### Generate chunk dengan engine asli: lulus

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

### Waktu generate dibanding Overworld vanilla

576 chunk, enam proses berjalan bersamaan, satu kali ukur per seed, ketelitian 1 detik. Ini hanya perbandingan kasar, bukan benchmark server.

| Seed | `burfinal:poc` | Overworld vanilla |
|---|---|---|
| 2 | 15 detik | 16 detik |
| 3 | 12 detik | 17 detik |

Sebelumnya PoC lebih lambat (18-21 detik) karena aturan permukaan mengecek biome sampai dasar dunia. Itu sudah diperbaiki.

### Yang tidak dibuktikan oleh tes otomatis

Sebagian sudah dicek di game, lihat [HASIL-UJI-MANUAL.md](HASIL-UJI-MANUAL.md).

- Paper menemukan dan mengaktifkan datapack dari dalam JAR.
- `burfinal:poc` dibuat otomatis di Paper dan tetap ada setelah restart.
- `/burfinal worldgen status` dan laporan console di server sungguhan.
- Tampilan di client: warna langit, kabut, air, partikel, dan cahaya.
- Performa di server Paper dengan pemain.
- Purpur 1.21.11.
