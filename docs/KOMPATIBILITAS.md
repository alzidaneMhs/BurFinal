# Kompatibilitas

## Server

| Server | Status |
|---|---|
| Paper 1.21.11 | Didukung. Versi 0.1.0 lulus uji di build 133. Versi 0.9.0 dan 0.10.0 menyala di build yang sama. Versi 0.12.0 belum dicoba di sana, lihat [hasilnya](HASIL-UJI-MANUAL.md) |
| Purpur 1.21.11 | Belum diuji. `/burfinal worldgen status` menampilkan peringatan |
| Versi Minecraft lain | Tidak didukung. World generation sengaja tidak dimuat |
| Spigot, Folia | Tidak didukung |

Java 21 atau lebih baru. Dibuat dengan Paper API `1.21.11-R0.1-20261212.192922-92`.

## Plugin

Semuanya opsional. Kalau versinya tidak cocok, bagian itu dimatikan, alasannya muncul di `/burfinal status`, dan sisanya tetap berjalan.

| Plugin | Yang dipakai BurFinal | Yang sudah dibuktikan |
|---|---|---|
| BurCore (API 1.0.0) | Urutan damage dan siklus boss bersama | JAR asli di server tiruan: sendirian dan bersama yang lain. Damage sama dengan dan tanpa BurCore |
| BurPath | Pengali damage per path (`burpath:<path>`) | Sama |
| BurEnchant | Pengali damage per enchantment, buku di peti structure dan sebagai hadiah | Sama. BurEnchant sendiri mengabaikan sebagian `rarity-weights`-nya |
| Akashic | Pengali damage per senjata, senjata sebagai hadiah | Sama |
| WorldGuard | Tiga flag region | Hanya compile terhadap API asli. **Belum pernah dijalankan bersama WorldGuard** |
| PlaceholderAPI | Placeholder `%burfinal_...%` | Isi setiap placeholder diuji. Pendaftarannya ke PlaceholderAPI asli belum |
| Vault | - | **Tidak ada.** Uang bisa diberikan lewat `rewards.commands` |
| ResourcePackManager | Mengenali pack gabungan yang berisi model BurFinal ([caranya](RESOURCE-PACK.md#2-memasang-pack)) | Dengan file tiruan. **Belum pernah dijalankan bersama ResourcePackManager** |

"Server tiruan" adalah MockBukkit: plugin dan JAR-nya asli, tetapi Minecraft-nya disimulasikan. Itu membuktikan bahwa plugin saling memanggil dengan benar, bukan
bahwa semuanya terasa benar di game.

## World generation

- Dunia BurFinal terpisah dari dunia lain, jadi tidak bertabrakan dengan Terralith, Terra, atau datapack lain untuk Overworld vanilla.
- Semua nama memakai `burfinal:`. Tidak ada file Minecraft yang diganti.
- Structure Minecraft (desa, stronghold, dan lainnya) tidak muncul di dunia BurFinal.
