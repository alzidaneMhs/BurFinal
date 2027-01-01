# Arsitektur dan keputusan

## Jalannya plugin

1. **Bootstrap**, sebelum Minecraft memuat registry. `BurFinalBootstrap` menulis file bawaan ke `plugins/BurFinal/`, membaca `config.yml` > `worldgen` dan
   folder `worldgen/`, lalu menyerahkan datapack dari dalam JAR lewat Datapack Discovery API milik Paper. Kalau ada pengaturan yang berbeda dari bawaan,
   `SettingsPack` menulis datapack kedua yang kecil di atasnya. Kesalahan di tahap ini tidak menghentikan plugin.
2. **Enable.** Semua YAML dibaca dan diperiksa sekaligus menjadi satu `Content` yang tidak bisa berubah. Reload menukar `Content` itu hanya kalau semuanya benar.
3. **Tick.** Hanya ada satu tugas berulang. Semua yang berjalan (pertarungan, balok sementara, penemuan, pencarian) dipanggil dari sana di main thread. Database
   punya thread sendiri dan menyerahkan hasilnya lewat antrean.

| Package | Tugas |
|---|---|
| `bootstrap`, `worldgen` | Datapack, pengaturan dunia, dan laporannya |
| `config` | Membaca YAML dengan lokasi kesalahan yang tepat, file bawaan, pesan |
| `boss`, `phase`, `ai`, `skill`, `combat`, `entity` | Satu boss: fase, keputusan, skill, damage |
| `encounter`, `arena`, `spawn`, `dungeon` | Pertarungan sebagai satu kesatuan, tempat, dan jadwalnya |
| `reward`, `loot`, `item` | Hadiah, peti, item sendiri |
| `structure`, `discovery`, `biome` | Mengenali bangunan di dunia, penemuan, bahaya biome |
| `guide` | Buku panduan, papan altar, prasasti, dan panah ke bangunan |
| `model`, `ui` | Item display, resource pack, boss bar |
| `integration` | Satu class per plugin lain, hanya dimuat kalau plugin itu ada |
| `api` | Satu-satunya bagian yang boleh dipakai plugin lain |
| `storage` | SQLite |

Tidak ada kode yang memakai isi internal Minecraft (NMS).

## Dari mana file bawaan berasal

World generation, structure, boss, dan sebagian besar YAML ditulis oleh skrip Python di `tools/`, supaya 152 structure dan 59 boss tetap konsisten:

| Perintah | Menulis |
|---|---|
| `python tools/build_worldgen.py` | Datapack, template `.nbt`, `structure-index.json`, `structures/`, `terrains/`, `loot/` |
| `python tools/build_fights.py` | `bosses/`, `skills/`, `encounters/`, `arenas/`, `dungeons/`, `models/`, `rewards/`, `spawns/`, `items.yml` |
| `python tools/build_pack.py` | `resourcepack/`: texture, model, dan item untuk 52 boss, dari `tools/burgen/looks_*.py` |
| `python tools/build_catalog.py` | `docs/KATALOG.md` |

Jangan mengedit hasilnya langsung di repository; ubah skripnya. Di server, file di `plugins/BurFinal/` tentu boleh diedit.

`config.yml`, `messages.yml`, `guide.yml`, `resourcepacks/packs.yml`, dan `worldgen/` ditulis tangan.

## Database

`plugins/BurFinal/data/burfinal.db`, SQLite dengan mode WAL. Versi formatnya ada di `PRAGMA user_version` (sekarang 1).

| Tabel | Isi |
|---|---|
| `sites` | Bangunan yang sudah ditemukan atau dibangun: ID, structure, dunia, posisi |
| `progress` | Tugas yang sudah selesai di sebuah bangunan |
| `discoveries` | Structure, biome, dan prasasti yang ditemukan setiap pemain, dan petunjuk yang sudah ia terima |
| `loot`, `loot_periods` | Isi peti per pemilik, dan sejak kapan isi yang sekarang berlaku |
| `encounters`, `contributions` | Riwayat pertarungan dan bantuan setiap pemain |
| `rewards` | Hadiah. Primary key (pertarungan, pemain) membuat hadiah dobel tidak mungkin |
| `lockouts` | Sampai kapan seorang pemain tidak mendapat hadiah lagi |
| `schedules` | Kapan sebuah jadwal terakhir berjalan |
| `snapshots` | Tanah asli di bawah structure yang dibangun lewat command |
| `blocks` | Balok sementara dari skill, supaya bisa dikembalikan setelah crash |
| `audit` | Command admin yang mengubah sesuatu |

**Migrasi.** `Database.MIGRATIONS` berisi daftar langkah. Format baru berarti menambah satu langkah di akhir; langkah lama tidak pernah diubah. Sebelum migrasi,
file lama disalin menjadi `burfinal.db.v<versi>.bak`. Setiap langkah berjalan dalam satu transaksi.

## Keputusan

- **Dunia sendiri, bukan mengubah Overworld.** Dunia pemain yang sudah ada tidak bisa rusak, dan melepas plugin tidak membuat lubang di dunia utama.
- **Tiga dimensi dari datapack, bukan dibuat lewat command.** Minecraft tidak bisa menambah dunia seperti ini saat berjalan. `/burfinal world create` hanya
  menjelaskan caranya.
- **ID biome dan `noise_settings/poc.json` tidak pernah dihapus dari pack**, karena `level.dat` di server lama mungkin masih menyebutnya.
- **Badan boss dari item display, bukan entity baru.** Tanpa mod dan tanpa NMS. Serangan selalu mengenai makhluk aslinya.
- **Fight tanpa instance dungeon.** Dungeon adalah bangunan di dunia, bukan salinan per party. Karena itu satu bangunan hanya punya satu pertarungan pada satu waktu.
- **Hadiah paling banyak sekali.** Status "sudah diambil" ditulis sebelum barang diserahkan. Crash di antaranya menghilangkan hadiah, tetapi tidak pernah menggandakannya.
- **Tidak ada command atau kode di dalam YAML boss.** Hadiah hanya boleh menyebut nama command yang didaftarkan di `config.yml`.
- **Bangunan dibuat paling akhir.** Semua structure memakai langkah `top_layer_modification`, sesudah pohon, batu, dan danau. Batu besar dari chunk sebelah tidak boleh
  mengganti balok bangunan (`protected_blocks`, tag `burfinal:building`).
- **Bangunan membawa ruang kosongnya sendiri.** Minecraft hanya meratakan sekitar 3 blok di atas lantai. Karena itu denah menyebut udara di ruangan, arena, dan jalan ke
  setiap peti dan altar (`tools/burgen/opening.py`), dan setiap pintu mendapat halaman landai sebagai potongan tersendiri (`yard0`, `yard1`). `Sites` hanya menghitung
  potongan milik bangunannya.
- **Yang tetap rusak dipasang ulang.** `Restorer` membandingkan setiap balok dengan denahnya saat pemain masih beberapa chunk jauhnya, dan hanya mengganti yang salah.
- **Server tidak pernah menunggu.** `Grid` menghitung tempat structure dari seed, seperti Minecraft sendiri. `Locator` memakainya (2 ms per tick) dan hanya menyiapkan satu
  chunk di latar belakang. Pekerjaan atas banyak balok berjalan lewat `Works` (3 ms per tick). `Timings` mencatat waktu setiap bagian untuk `/burfinal status`.
- **Boss Minecraft asli (Wither, Ender Dragon, Warden) tidak disentuh.**

## Berbeda dari spesifikasi

| Spesifikasi | Kenyataannya |
|---|---|
| MySQL/MariaDB sebagai pilihan | Belum ada. Hanya SQLite |
| Vault sebagai integrasi opsional | Belum ada. Uang lewat `rewards.commands` |
| `/burfinal structure list [world] [dimension]` | Satu argumen: dimensi atau dunia, lalu halaman |
| `/structure spawn` sebagai singkatan | Tidak dibuat, supaya tidak bertabrakan dengan plugin lain. `/bf structure spawn` tersedia |

## Performa

Angka dan cara mengukurnya ada di [HASIL-UJI-OTOMATIS.md](HASIL-UJI-OTOMATIS.md).

- Pencarian pemain selalu dibatasi jarak, dan boss tanpa pemain di sekitarnya tidak berpikir.
- Partikel, boss bar, dan model hanya dikirim ke pemain yang dekat.
- Setiap jenis benda sementara punya batas di `config.yml` > `limits`.
- Mencari structure dan mengubah banyak balok dicicil, jadi satu tick hanya bertambah beberapa milidetik.
