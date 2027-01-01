# Hasil Pengujian Manual

Diisi oleh pemilik proyek. Hasil tes otomatis ada di [HASIL-UJI-OTOMATIS.md](HASIL-UJI-OTOMATIS.md).

## Versi 0.9 sampai 0.12: sedang diuji

Yang sudah terisi ditulis dari sembilan screenshot versi 0.9.0, lalu lima screenshot dan pesan "1, 2, 3 aman" dari pemilik proyek untuk versi 0.10.0. Bagian G dan H
**belum pernah dicoba di game**: 0.11.0 belum sempat dipasang, dan 0.12.0 berisi keduanya.

- Tanggal: 31 Desember 2026 dan 1 Januari 2027
- Server dan build: Paper 1.21.11 build 133
- Java: 21.0.13.1.1
- Seed: `11` (supaya koordinat di [LOKASI-UJI.md](LOKASI-UJI.md) cocok)
- Plugin lain: Akashic, BurCore, BurEnchant, BurPath, ResourcePackManager

**Persiapan.** Server percobaan dengan folder dunia baru, `level-seed=11` di `server.properties`, dan `BurFinal-0.12.0.jar` di `plugins/`. Jadikan dirimu operator.

Cukup tulis `lulus` atau `gagal`. Kalau gagal: screenshot, koordinat, dan `logs/latest.log`.

### A. Server (5 menit)

| # | Yang dicek | Caranya | Lulus jika | Hasil |
|---|---|---|---|---|
| 1 | Plugin menyala | Baca console | Tidak ada `ERROR`, semua baris laporan `[OK]` | lulus |
| 2 | Status | `/burfinal status` | Storage dan world generation hijau, plugin lain yang terpasang `works` | lulus. Storage dan world generation hijau, 4 plugin `works` |
| 3 | Semua terdaftar | `/burfinal worldgen validate` | Tidak ada masalah | lulus. 65 biome, 152 structure, 59 profil loot ada |
| 4 | Tahan restart | `stop`, lalu nyalakan lagi | Baris 1 dan 2 tetap sama, dunia BurFinal masih ada | |
| 5 | Pengaturan dunia | Set `worldgen.profile: DEFAULT`, restart, cek console, lalu kembalikan ke `EXTREME` dan restart | Console menyebut profil DEFAULT, tidak ada error | |

### B. Dunia (20 menit)

Masuk dengan `/burfinal world enter overworld` (lalu `nether`, `end`), ganti ke spectator, dan pakai perintah `/tp` dari [LOKASI-UJI.md](LOKASI-UJI.md).

| # | Yang dicek | Lulus jika | Hasil |
|---|---|---|---|
| 6 | 10 biome utama | Terrain sesuai keterangannya di [KATALOG.md](KATALOG.md), langit dan airnya berwarna sendiri, tidak ada potongan yang rusak | |
| 7 | Warna langit Void Wastes | Ungu gelap (**matikan shader dulu**) | lulus. Langit Void Wastes ungu di screenshot versi 0.10.0 |
| 8 | Overworld lainnya | Beberapa biome dari tabel terlihat berbeda satu sama lain | lulus. Obsidian Divide, Celestial Monolith Fields, Cloudsea Plateaus, dan Shattered Sky Archipelago jelas berbeda |
| 9 | Nether tanpa atap | Bisa terbang bebas, lautan lava, tidak ada bedrock di atas | |
| 10 | End | Kepulauan, tidak ada Ender Dragon | |
| 11 | Structure di tanah | Kunjungi 5 dari tabel: utuh, menapak, pintunya bisa dimasuki | sebagian, 1 dari 5. Fallen Hero Memorial utuh dan menapak (X 4626, Z 807) |
| 12 | Structure di langit dan bawah tanah | Kunjungi `gravity_anomaly_station` (End, di langit) dan `abandoned_mine_complex` (Overworld, bawah tanah): utuh dan bisa dimasuki | sebagian. Desa di pulau melayang utuh (X 4461, Y 205, Z 497), dan `abandoned_mine_complex` di bawah tanah utuh. `gravity_anomaly_station` belum |
| 13 | Pesan penemuan | Dalam mode survival, mendekat ke structure baru: judul muncul sekali | sebagian. Judul dan pesan chat muncul (sambil terbang). Belum dicek apakah hanya sekali |
| 14 | Peti | Buka beberapa peti structure: berisi, dan kadang ada buku BurEnchant yang bisa dipasang ke item. Pemain kedua mendapat isi sendiri | sebagian. Berisi, ada buku BurEnchant (Harpoon I), dan pesannya menyebut 7 jam 59 menit sampai terisi lagi. **Bukunya terlalu jarang**, diperbaiki di 0.11.0. Pemain kedua belum dicek |
| 15 | Pulang | `/burfinal world leave` membawa ke tempat semula | |
| 16 | Beban | Terbang 5 menit ke daerah baru, lalu `/mspt` | MSPT kembali di bawah 50 setelah berhenti | **gagal di 0.10.0**: MSPT 178. Diperbaiki di 0.12.0, lihat baris 53 sampai 55 |

### C. Boss (20 menit)

Mode survival dengan armor diamond. `/burfinal spawn <id>` di tempat terbuka yang luas.

| # | Yang dicek | Boss | Lulus jika | Hasil |
|---|---|---|---|---|
| 17 | Bertarung | `null_herald` | Boss bar muncul, boss bergerak dan menyerang | lulus |
| 18 | Peringatan skill | `null_herald` | Tanda di tanah muncul sebelum serangan, dan keluar dari tanda berarti tidak kena | lulus |
| 19 | Fase | `null_herald` | Di bawah 45% ada pesan, suara, dan skill baru | lulus |
| 20 | Hadiah | `null_herald` | Hadiah dan ringkasan setelah menang, hanya sekali | lulus. "Your part: 38%", 4 item dan 189 XP: diamond, crying obsidian, rift shard |
| 21 | Model dari balok | `prism_golem` | Badannya menyatu tanpa celah, menghadap kamu, dan bergerak | |
| 22 | Boss besar | `winter_sovereign` | Terasa berat tapi adil. Catat skill yang terlalu sakit atau tidak bisa dihindari | |
| 23 | Boss terbang | `aerial_sentinel` | Terbang, dan masih bisa dipukul | |
| 24 | Balok kembali | `winter_sovereign` | Es atau balok dari skill hilang lagi setelah pertarungan | |
| 25 | Kabur | mana saja | Pergi jauh: boss berhenti. Kembali: nyawanya tetap | |
| 26 | Server mati saat bertarung | mana saja | `stop` di tengah pertarungan, nyalakan: tidak ada boss atau balok yang tertinggal | |

### D. Dungeon dan altar (15 menit)

| # | Yang dicek | Caranya | Lulus jika | Hasil |
|---|---|---|---|---|
| 27 | Altar | Bawa ender pearl ke altar Rift Obelisk, klik | Null Herald muncul | lulus |
| 28 | Dungeon | `/burfinal dungeon enter null_temple`, `/burfinal give rift_shard 2`, lalu klik altar di dalam | Judul dungeon muncul saat masuk, shard terpakai, boss muncul | **gagal di 0.10.0**: judul dungeon muncul, tetapi altarnya tidak ada. Terkubur batu dari chunk sebelah. Diperbaiki di 0.11.0, lihat baris 45 |
| 29 | Pintu | Coba keluar saat bertarung | Selalu bisa keluar | |
| 30 | Bangun sendiri | `/burfinal structure spawn rift_obelisk`, lalu `/burfinal structure remove <instance>` | Bangunan muncul, lalu tanahnya kembali seperti semula | sebagian. Bangunan muncul. Menghapusnya belum dicek |

### E. Plugin lain dan resource pack (kalau dipakai)

| # | Yang dicek | Lulus jika | Hasil |
|---|---|---|---|
| 31 | BurPath, BurEnchant, Akashic | Damage dan skill mereka tetap bekerja pada boss | |
| 32 | WorldGuard: `/rg flag <region> burfinal-bosses deny` | `/burfinal spawn` ditolak di region itu | |
| 33 | WorldGuard: `/rg flag <region> burfinal-hazards deny` | Panas atau spora biome tidak melukai di region itu | |
| 34 | PlaceholderAPI: `/papi parse me %burfinal_bosses%` | Menampilkan angka | |
| 35 | Purpur 1.21.11 | Bagian A lulus | |

### F. Model boss (15 menit)

Pasang pack-nya dulu: [caranya](RESOURCE-PACK.md#2-memasang-pack). Bandingkan dengan [gambar pratinjau](pratinjau-boss.png).

| # | Yang dicek | Caranya | Lulus jika | Hasil |
|---|---|---|---|---|
| 36 | Pack dikenali | `/burfinal status` | Baris `Boss models` menghitung kamu | lulus |
| 37 | Bentuk dan warna | `/burfinal spawn pale_huntress`, lalu `null_herald`, `astral_smith`, `dying_sun`, `winter_sovereign` | Sama dengan gambar, tidak ada kubus ungu-hitam, tidak ada bagian yang terpisah | lulus |
| 38 | Makhluk aslinya hilang | Boss yang sama, juga dari dekat | Tidak ada armor, senjata, atau badan mob yang ikut terlihat | lulus |
| 39 | Mata yang bersinar | `null_herald`, `void_stalker`, `shardwing`, `crown_of_the_tempest` | Mata Enderman, Spider, Phantom, atau Breeze tidak menembus modelnya | lulus |
| 40 | Gerakan | Lari mengelilingi boss mana saja | Kepala menoleh dulu lalu badan menyusul, jalannya halus, dan ada gerakan saat menyerang | lulus |
| 41 | Fase | `first_bloom` atau `magma_tyrant` sampai fase terakhir | Tampilannya berubah | |
| 42 | Tanpa pack | Pemain kedua tanpa pack berdiri di dekatmu | Ia melihat boss dari balok dan bisa bertarung | |
| 43 | Datang belakangan | Boss sudah hidup, lalu kamu masuk server | Boss terlihat utuh | |
| 44 | Teleport | `outer_dark`, bertarung sebentar | Saat boss berpindah tempat, seluruh modelnya ikut | |

### G. Petunjuk pemain dan perbaikan bangunan (15 menit, baru di 0.11.0)

Sebaiknya dicoba dengan akun yang **bukan** operator, supaya terlihat persis seperti pemain biasa.

| # | Yang dicek | Caranya | Lulus jika | Hasil |
|---|---|---|---|---|
| 45 | Altar Null Temple kembali | Di dunia yang sama seperti kemarin (seed 11): `/burfinal dungeon enter null_temple` | Altar dan papan "Altar" ada, `2 × Rift Shard` tertulis di sana. Console menyebut `burfinal:null_temple ... is whole again` | |
| 46 | Pertarungan Null Temple | Klik altar dengan 2 Rift Shard | The Hollow Sovereign muncul | |
| 47 | Undangan | Join dengan akun yang belum pernah masuk dunia BurFinal | Satu pesan tentang tiga dunia, hanya sekali | |
| 48 | Buku | Masuk dengan `/burfinal world enter overworld` | Dapat Wanderer's Guide. Semua halaman terbaca, tidak ada teks yang terpotong, dan tautannya bisa diklik | |
| 49 | Panah | Klik salah satu bangunan di buku, atau klik kanan ke udara dengan Rift Shard | Panah di atas hotbar menunjuk ke arah yang benar sampai tiba | |
| 50 | Beban pencarian | Saat panah mencari bangunan yang jauh, lihat `/mspt` | Server tidak berhenti terasa | |
| 51 | Prasasti | `/burfinal structure locate void_gate_ruins`, lalu klik batunya | Teksnya muncul di chat dan masuk ke halaman terakhir buku | |
| 52 | Buku BurEnchant | Buka sekitar 10 peti **baru** | Kira-kira setengahnya berisi satu buku, lebih sering di bangunan yang langka | |

### H. Bangunan dan beban server (30 menit, baru di 0.12.0)

Bangunan di chunk yang **sudah pernah dibuat** hanya diperbaiki kalau belum lama didatangi pemain. Untuk melihat hasil yang sebenarnya, pakai folder dunia baru
(`level-seed=11`), atau pergi ke daerah yang belum pernah dibuka.

| # | Yang dicek | Caranya | Lulus jika | Hasil |
|---|---|---|---|---|
| 53 | Mencari bangunan | `/burfinal structure locate null_temple`, sambil melihat `/mspt` | Tidak ada lonjakan, dan titiknya tepat di bangunannya | |
| 54 | Membangun dan menghapus | `/burfinal structure spawn worldtree_hollow` di tempat luas, lalu `/burfinal structure remove <instance>` | Bangunan muncul sedikit demi sedikit, server tetap lancar, dan tanahnya kembali | |
| 55 | Beban BurFinal | `/burfinal status` setelah bermain beberapa menit | `Time per tick` hanya beberapa milidetik, dan console tidak menulis peringatan tentang waktu per tick | |
| 56 | Tempat tidur | Di Nether: `/burfinal structure locate lost_expedition_station` | Semua tempat tidur utuh. Di bangunan lama, yang tinggal setengah hilang | |
| 57 | Batu prasasti | Lodestone di `broken_portal_nexus` | Ada papan "Inscription", dan ceritanya muncul saat diklik. Ini memang bukan altar | |
| 58 | 8 dungeon | `/burfinal dungeon enter` untuk `null_temple`, `the_outer_dark_citadel`, `heart_of_the_end_sanctum`, `solar_crucible`, `the_first_flame_sanctum`, `crystalheart_sanctum`, `skygrave_citadel`, `the_drowned_dominion` | Di semuanya: pintunya terbuka, altarnya ada, dan boss-nya bisa dipanggil | |
| 59 | Pintu bangunan | 5 bangunan mana saja di lereng atau gunung | Bisa masuk tanpa menggali, dan tidak ada tanah atau pohon di dalam ruangan | |

Yang paling penting kalau waktunya sedikit: **53, 54, 55, 58, 59**, lalu 45, 46, 48, 49, dan 52.

---

## Versi 0.1.0 (Proof of Concept)

**Kesimpulan pemilik proyek: lulus uji coba.** Kolom catatan ditulis dari tiga screenshot dan `latest.log`
(server menyala pukul 17:40) yang dikirim pemilik proyek. Yang masih tersisa: warna langit dan Purpur.

- Tanggal: 30 Desember 2026
- BurFinal: 0.1.0
- Paper 1.21.11 build: 133 (`55000b1`), Linux
- Java: 21.0.13 (Azul Zulu)
- Seed: belum dicatat
- Plugin lain di server: Akashic, BurCore, BurEnchant, BurPath, ResourcePackManager
- Client: memakai shader

| # | Yang dicek | Hasil (lulus / gagal) | Catatan, koordinat, screenshot |
|---|---|---|---|
| 1 | Plugin dimuat | lulus | BurFinal hijau di `/plugins`, bersama 5 plugin lain |
| 2 | Datapack ditemukan | lulus | Log: `Found the embedded datapack BurFinal/worldgen (COMPATIBLE)` |
| 3 | Datapack enabled | lulus | Log: `[OK] Datapack enabled` |
| 4 | Biome terdaftar | lulus | Log: `[OK] Biome registered: burfinal:void_wastes`. HUD client menulis "Void Wastes" |
| 5 | Biome ada di dunia baru | lulus | Terlihat di sekitar X 102 Z 55 dan X 337 Z 171, tanah blackstone. Langit terlihat biru, kemungkinan karena shader. Langit ungu dicek belakangan |
| 6 | Terrain feature muncul sendiri | lulus | Banyak batu miring dengan retakan ungu di kedua lokasi |
| 7 | Structure muncul sendiri | lulus | Obelisk dengan 4 pilar, menapak di tanah, di dekat kedua lokasi |
| 8 | Console tanpa error kritis | lulus | Tidak ada `ERROR` di log, dan tidak ada `WARN` dari BurFinal atau worldgen. Semua baris laporan BurFinal `[OK]` |
| 9 | Tetap ada setelah restart | lulus | Dikonfirmasi pemilik proyek. Log: `[OK] World burfinal:poc loaded` |
| 10 | Performa wajar | lulus | TPS 20,0 (15 menit: 19,96). Tick dalam 1 menit: median 1,1 ms, 95% di bawah 3,1 ms, terlama 30,1 ms |

Purpur 1.21.11 (terpisah dari Paper): belum diuji.
