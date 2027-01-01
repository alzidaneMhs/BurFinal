# Panduan admin

Untuk BurFinal 0.12.0 di Paper 1.21.11 dengan Java 21 atau lebih baru.

## 1. Memasang

1. Backup server. Untuk percobaan pertama, pakai folder dunia yang baru.
2. Pilih seed di `server.properties` (`level-seed=`). Dunia BurFinal memakai seed yang sama. Koordinat di [LOKASI-UJI.md](LOKASI-UJI.md) berlaku untuk seed yang
   tertulis di sana.
3. Taruh `BurFinal-0.12.0.jar` di `plugins/`. Hapus JAR BurFinal yang lama. Tidak ada datapack yang dipasang manual.
4. Nyalakan server. Tunggu sampai laporan `[OK]` muncul di console.
5. `/burfinal status`, lalu `/burfinal worldgen validate`.
6. `/burfinal world enter overworld` (atau `nether`, `end`). Kembali dengan `/burfinal world leave`.
7. Supaya boss memakai modelnya sendiri: pasang `plugins/BurFinal/BurFinal-ResourcePack.zip` dengan salah satu [cara ini](RESOURCE-PACK.md#2-memasang-pack).

BurCore, BurPath, BurEnchant, Akashic, WorldGuard, dan PlaceholderAPI dipakai kalau ada. Semuanya opsional.

**Pakai `stop` lalu nyalakan lagi, bukan `/reload`.** Minecraft hanya mendaftarkan biome dan structure saat server menyala.

## 2. Tiga dunia BurFinal

| Dunia | Isi |
|---|---|
| `burfinal:overworld` | Tinggi -64 sampai 320, terrain ekstrem, pulau melayang, dan jaringan gua raksasa |
| `burfinal:nether` | Tinggi 256, tanpa atap bedrock, lautan lava |
| `burfinal:end` | Tinggi 256, kepulauan tanpa Ender Dragon |

Dunia lama kamu tidak diubah. Semua pemain boleh `world enter` dan `world leave`, kecuali saat sedang bertarung. Kalau kamu ingin pemain masuk lewat cara lain, misalnya
portal atau NPC, set `guide.travel-for-everyone: false` di `config.yml`. Setelah itu hanya yang punya permission `burfinal.command.world.enter` yang bisa.

Portal Nether yang dibuat di dalam dunia BurFinal menuju Nether **vanilla**, dan pulangnya ke Overworld vanilla. Itu aturan Minecraft untuk dunia tambahan.

### Server yang sudah punya dunia

Dunia BurFinal ditambahkan di samping dunia lama. Kalau kamu pernah memakai versi 0.1.0, dunia uji `burfinal:poc` tidak dibuat lagi, dan foldernya boleh dihapus
setelah backup.

### Jangan dimatikan setelah dipakai

Minecraft mencatat dunia tambahan di `level.dat`. Kalau `worldgen.enabled: false` diset, atau plugin dilepas, dari server yang sudah pernah memakai dunia ini, server
**mungkin menolak menyala**. Ini belum diuji. Panduan versi 0.1.0 menyarankan pengaturan itu sebagai jalan keluar; saran itu ditarik untuk dunia yang penting.

Kalau memang ingin melepas BurFinal: pulangkan semua pemain, stop, backup seluruh folder dunia, lepas plugin, lalu coba menyalakan. Kalau gagal, kembalikan backup
bersama plugin-nya.

## 3. Mengatur world generation

Semua ini dibaca saat server menyala dan hanya berlaku untuk **chunk baru**. Mengubahnya setelah dijelajahi membuat tebing lurus di batas chunk lama.

| Yang diatur | Di mana |
|---|---|
| Seberapa ekstrem | `config.yml` > `worldgen.profile`: `DEFAULT`, `DRAMATIC`, `EXTREME` |
| Angka setiap profil | `worldgen/profiles.yml` |
| Jarak structure, ukuran biome, biome yang dimatikan | `worldgen/dimensions/*.yml` |
| Peluang satu structure | `structures/**` > `placement.weight` atau `enabled: false` |

Membuat ulang satu dunia: stop, backup, hapus **hanya** folder dunia itu (`/burfinal worldgen status` menampilkan lokasinya), lalu nyalakan. Data di `burfinal.db`
tentang dunia itu, misalnya peti yang sudah dibuka, masih ada; peti baru mendapat isi baru.

Untuk mengurangi beban pemain yang menjelajah, generate lebih dulu dengan plugin pre-generator seperti Chunky, dan batasi luasnya dengan world border.

## 4. Command

Alias `/bf`. Semua command punya tab-complete.

### Pemain

| Command | Fungsi | Permission |
|---|---|---|
| `/burfinal guide` | Buku panduan: langkah pertama, semua boss dan kebutuhannya, cerita | `burfinal.command.guide` |
| `/burfinal track <structure>` | Panah menuju bangunan boss terdekat; `track stop` mematikannya | `burfinal.command.track` |
| `/burfinal journal` | Structure dan biome yang sudah ditemukan | `burfinal.command.journal` |
| `/burfinal rewards` | Ambil hadiah yang tidak muat di inventory | `burfinal.command.rewards` |
| `/burfinal world leave` | Pulang dari dunia BurFinal | `burfinal.command.world.leave` |
| `/burfinal world enter <overworld\|nether\|end>` | Masuk ke dunia BurFinal | semua orang, atau `burfinal.command.world.enter` kalau `guide.travel-for-everyone: false` |

### Boss dan pertarungan

| Command | Fungsi | Permission `burfinal.admin.` |
|---|---|---|
| `/burfinal list <bosses\|active\|encounters\|schedules> [halaman]` | Daftar | `list` |
| `/burfinal info <boss\|pertarungan>` | Detail | `info` |
| `/burfinal spawn <boss> [x y z] [dunia]` | Munculkan boss | `spawn` |
| `/burfinal despawn <boss\|pertarungan\|all>` | Hilangkan tanpa hadiah | `despawn` |
| `/burfinal encounter <start\|stop> <id>` | Mulai atau hentikan pertarungan | `encounter` |
| `/burfinal give <item> [jumlah] [pemain]` | Item BurFinal | `give` |
| `/burfinal dungeon list` | Daftar dungeon | `dungeon.list` |
| `/burfinal dungeon enter <dungeon> [pemain\|party]` | Bawa ke pintu dungeon | `dungeon.enter` |
| `/burfinal dungeon reset <dungeon\|instance>` | Ulangi dungeon | `dungeon.reset` |

### Structure, loot, dan dunia

| Command | Fungsi | Permission `burfinal.admin.` |
|---|---|---|
| `/burfinal structure list [dimensi\|dunia] [halaman]` | Daftar, atau yang sudah ditemukan di satu dunia | `structure.list` |
| `/burfinal structure info <structure>` | Detail dan marker | `structure.info` |
| `/burfinal structure locate <structure> [radius]` | Cari yang terdekat | `structure.locate` |
| `/burfinal structure spawn <structure> [dunia] [x y z] [rotasi] [preview]` | Bangun; `preview` hanya memeriksa | `structure.spawn` |
| `/burfinal structure remove <instance>` | Hapus yang dibangun lewat command, dan kembalikan tanahnya | `structure.remove` |
| `/burfinal structure repair` | Perbaiki bangunan tempat kamu berdiri; balasannya menyebut berapa balok yang salah | `structure.repair` |
| `/burfinal loot status [instance]` | Kapan peti terisi lagi | `loot.status` |
| `/burfinal loot reset <instance\|profil>` | Isi ulang sekarang | `loot.reset` |
| `/burfinal discover <pemain> <structure>` | Tandai sudah ditemukan | `discover` |
| `/burfinal biome <list\|info\|locate\|reload>` | Biome | `biome.list`, `biome.info`, `biome.locate`, `biome.reload` |
| `/burfinal worldgen status [dunia]` | Apakah world generation bekerja | `worldgen.status` |
| `/burfinal worldgen validate` | Periksa semua biome dan structure | `worldgen.validate` |
| `/burfinal world create` | Menjelaskan cara dunia dibuat; tidak mengubah apa-apa | `world.create` |

### Lainnya

| Command | Fungsi | Permission `burfinal.admin.` |
|---|---|---|
| `/burfinal status` | Server, integrasi, database, jumlah konten, beban per tick, siapa yang memakai resource pack | `status` |
| `/burfinal reload` | Baca ulang semua file | `reload` |
| `/burfinal debug <on\|off>` | Pesan rinci di console | `debug` |

Dua permission tanpa command: `burfinal.admin.loot.break` (menghancurkan peti structure) dan `burfinal.admin.build` (membangun di arena saat pertarungan).

Command admin yang mengubah sesuatu dicatat di database beserta pelaku, waktu, dan hasilnya.

## 5. Aturan main yang perlu diketahui

- **Yang mendapat hadiah** adalah semua yang cukup membantu: damage, menahan serangan, menyelesaikan tugas, dan waktu ikut. Batasnya di `config.yml` > `contribution`.
- **Hadiah diberikan sekali.** Kalau inventory penuh, isinya jatuh dan hanya pemiliknya yang bisa mengambil, atau disimpan untuk `/burfinal rewards`
  (`rewards.full-inventory: KEEP`). Kalau server mati mendadak tepat saat hadiah diserahkan, hadiah itu bisa hilang, tetapi tidak pernah dobel.
- **Kalah atau kabur.** Boss berhenti dan menyimpan nyawanya selama waktu di `rules.pause-limit`, lalu menghilang. Tempatnya bisa dipakai lagi setelah cooldown.
- **Altar, segel, dan batu prasasti** tidak bisa dihancurkan pemain atau ledakan. Yang boleh: mode creative dengan permission `burfinal.admin.build`.
- **Bangunan yang rusak karena alam** diperbaiki saat pemain mendekat. Hanya balok yang salah yang diganti, sedikit demi sedikit. Ini juga membawa perbaikan versi baru ke
  dunia lama. Bangunan yang sudah lama didatangi pemain hanya diperbaiki kalau altar, segel, atau prasastinya hilang; itu ikut mengembalikan balok yang diubah pemain di
  bangunan itu. Selain itu, di sana hanya tempat tidur yang tinggal setengah yang dihilangkan. Kalau ada peti pemain yang berisi di dalamnya, bangunan itu dibiarkan dan
  alasannya ditulis di console. Bangunan yang sudah dibongkar tidak muncul lagi. Mematikannya: `exploration.repair-structures: false`.
- **Pintu dungeon tidak pernah dikunci**, supaya tidak ada pemain yang terjebak.
- **Party** adalah tim scoreboard Minecraft (`/team`).
- Serangan skill tidak memedulikan jeda kebal sesaat setelah terkena serangan biasa. Totem, armor, perisai, dan enchantment tetap berlaku, kecuali skill yang
  ditandai `ignore-armor`.
- **Peti structure** punya isi sendiri untuk setiap pemain dan terisi lagi setelah beberapa waktu. Peti yang ditaruh pemain tidak pernah disentuh.
- **Bahaya biome** (panas, spora, dan sebagainya) bisa dimatikan dengan `exploration.biome-hazards: false`.

## 6. Petunjuk untuk pemain

| Kapan | Yang dilihat pemain |
|---|---|
| Pertama kali join | Satu pesan bahwa dunia BurFinal ada, dan cara ke sana |
| Pertama kali masuk dunia BurFinal | Buku **Wanderer's Guide**. Kalau hilang, `/burfinal guide` membuka buku yang sama |
| Tiba di bangunan boss | Pesan: siapa bossnya, altar mana yang diklik, item apa yang dibutuhkan, dan boss mana yang menjatuhkannya |
| Dekat altar | Papan melayang yang terlihat menembus dinding. Setelah boss kalah, papan itu menghitung mundur |
| Memegang item kunci, misalnya Rift Shard | Klik kanan ke udara: panah menuju tempat item itu dipakai |
| Bangunan tanpa boss | 41 di antaranya punya batu prasasti yang bisa dibaca. Yang sudah dibaca masuk ke buku |

Semuanya bisa dimatikan satu per satu di `config.yml` > `guide`. Isi buku, cerita, dan prasasti ada di `guide.yml`, dan pesan lainnya di `messages.yml` > `guide`. Semuanya
berbahasa Inggris seperti pesan lain, dan boleh diterjemahkan langsung di file itu. Daftar boss di buku dibuat sendiri dari konten, jadi boss dan bangunan yang kamu ubah ikut
berubah di buku.

Panah hanya bisa mencari di dunia tempat pemain berdiri, sampai 12.000 blok. Mencari di daerah yang belum pernah dibuat butuh waktu, jadi setiap pemain hanya boleh mencari
sekali per 20 detik (`guide.tracker-cooldown`).

## 7. Hadiah dari plugin lain

**Buku BurEnchant** ada di peti structure kalau BurEnchant terpasang. Semakin langka structure-nya, semakin sering dan semakin bagus bukunya:

| Structure | Peti yang berisi buku | Rarity |
|---|---|---|
| Common | 30% | COMMON, RARE |
| Uncommon | 45% | COMMON, RARE, EPIC |
| Rare | 60% | COMMON, RARE, EPIC |
| Epic | 75% | RARE, EPIC, SAINT |
| Legendary | 90% | RARE, EPIC, SAINT |
| Mythic | 100% | EPIC, SAINT |

Angka ini milik BurFinal, jadi BurEnchant tidak perlu diatur. Mengubahnya di `config.yml`, lalu `/burfinal reload`:

```yaml
loot:
  enchantment-books:
    common: 30
    mythic: 100
```

SUPREME tidak ada di peti, karena di BurEnchant rarity itu hanya dijual librarian. Enchantment yang dimatikan di BurEnchant tidak muncul, dan yang baru ikut muncul sendiri.
Pengaturan `looting: false` di satu enchantment **tidak** terbaca oleh BurFinal. Rarity mana yang keluar diatur lewat `weight` di `loot/tables/books_*.yml`, lihat
[KONTEN-YAML.md](KONTEN-YAML.md#loot-peti-loottables-dan-lootprofiles). Peti yang isinya sudah pernah dilihat baru berubah saat terisi lagi, atau setelah
`/burfinal loot reset`.

Di **hadiah boss**, senjata Akashic, buku BurEnchant, dan command seperti uang tidak ada secara bawaan. Contoh menambahkannya ada di
[KONTEN-YAML.md](KONTEN-YAML.md#hadiah-rewards). Command hanya bisa dijalankan kalau kamu menulisnya sendiri di `config.yml`:

```yaml
rewards:
  commands:
    coins: "eco give {player} 500"
```

BurFinal belum punya hubungan langsung dengan Vault. Command di atas adalah cara untuk memberi uang.

## 8. WorldGuard

| Flag | `deny` berarti |
|---|---|
| `burfinal-bosses` | Boss tidak bisa muncul di region ini |
| `burfinal-blocks` | Skill tidak mengubah balok sementara di region ini |
| `burfinal-hazards` | Bahaya biome (panas, spora, dan sebagainya) tidak berlaku bagi pemain di region ini |

Contoh: `/rg flag spawn burfinal-bosses deny`. Bawaannya `allow`. Bagian ini baru dicocokkan dengan API WorldGuard, **belum dicoba dengan WorldGuard yang berjalan**.

## 9. PlaceholderAPI

`%burfinal_bosses%`, `%burfinal_encounters%`, `%burfinal_boss%`, `%burfinal_boss_health%`, `%burfinal_boss_health_percent%`, `%burfinal_boss_phase%`,
`%burfinal_share%`, `%burfinal_structures_found%`, `%burfinal_structures_all%`, `%burfinal_biomes_found%`, `%burfinal_biomes_all%`, `%burfinal_structure%`.

## 10. Memperbarui BurFinal

1. Stop server. Backup dunia **dan** `plugins/BurFinal/`.
2. Ganti JAR, lalu nyalakan.
3. File konten yang belum kamu ubah ikut diperbarui. Yang sudah kamu ubah dibiarkan.
4. `burfinal.db` diperbarui otomatis. Database dari versi yang lebih baru ditolak oleh versi lama, supaya tidak rusak.
5. `/burfinal worldgen validate`.

## 11. Kalau ada masalah

| Gejala | Penyebab dan solusi |
|---|---|
| Server berhenti dengan `Registry loading errors` atau `Failed to load datapacks` | Data world generation ditolak. Simpan `logs/latest.log`. Kalau baru mengubah `worldgen/` atau `structures/`, kembalikan file itu. |
| `[PROBLEM] Datapack disabled` | `/datapack enable "BurFinal/worldgen"`, lalu restart. |
| `[PROBLEM] World ... not loaded` | Restart sekali lagi. Kalau tetap sama, kirim log-nya. |
| `/burfinal reload` menolak | Pesannya menyebut file, kunci, dan alasannya. Yang lama tetap aktif sampai itu diperbaiki. |
| Boss tidak bisa muncul | Alasannya ada di balasan command. Biasanya batas di `limits`, cooldown, region WorldGuard, atau tidak ada tempat yang cukup luas. |
| Boss diam saja | `/burfinal debug on`, lalu lihat console. Biasanya pemain dalam mode creative atau spectator. |
| Tidak ada hadiah | Bantuan di bawah `contribution.least-share` atau `least-time`, atau masih dalam `lockout` dungeon. |
| Altar tidak ada | Berdiri di dalam bangunannya, lalu `/burfinal structure repair`. Kalau ditolak, balasannya menyebut alasannya. |
| Buku panduan memotong teks | Satu paragraf di `guide.yml` lebih dari sekitar 230 huruf. Pecah menjadi dua. |
| Structure tidak ditemukan | Masuk ke dunianya dulu, lalu `/burfinal structure locate <id>`. Yang langka bisa berjarak lebih dari 10.000 blok; lihat [KATALOG.md](KATALOG.md). |
| Integrasi `does not work` di `/burfinal status` | Versinya tidak cocok. BurFinal tetap berjalan tanpa plugin itu. |
| MSPT tinggi | `/burfinal status`, baris `Time per tick`: berapa milidetik yang dipakai BurFinal dan berapa seluruh server. Kalau bagian BurFinal kecil, penyebabnya yang lain: rekam dengan `/spark profiler start --timeout 60`. |
| Lag saat menjelajah | Pre-generate, perbesar `spacing`, atau pilih profil `DEFAULT`. |
| Lag saat bertarung | Turunkan `limits.*`, lalu rekam dengan `/spark profiler start --timeout 60`. |

Kalau melapor, sertakan `logs/latest.log` dan hasil `/burfinal status`.
