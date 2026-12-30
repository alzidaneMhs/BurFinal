# Panduan PoC World Generation

![Pratinjau](pratinjau-void-wastes.png)

*Gambar ini di-render dari chunk hasil engine Minecraft 1.21.11 (seed 3), **bukan** screenshot dari game. Langit, kabut,
cahaya, dan partikel tidak terlihat di sini. Warna magenta di potongan tanah hanya block yang tidak punya warna di alat render.*

## 1. Instalasi

Yang dibutuhkan: Java 21 atau lebih baru dan Paper **1.21.11**. Pemain tidak perlu mod atau resource pack.

1. Buat folder server **baru** khusus untuk tes. Jangan pakai server utama.
2. Taruh JAR Paper 1.21.11 di sana, jalankan sekali, lalu setujui EULA di `eula.txt`.
3. Isi `server.properties` sebelum dunianya dibuat:
   ```
   level-name=burfinal-test
   level-seed=3
   ```
   Seed 3 dipakai supaya koordinat di bawah bisa dicocokkan. Seed lain juga boleh.
4. Salin `BurFinal-0.1.0.jar` ke folder `plugins`. Tidak ada datapack yang perlu dipasang manual.
5. Hapus folder dunia yang sempat dibuat di langkah 2, lalu nyalakan server.
6. Jadikan dirimu operator dari console: `op NamaKamu`.

Biome ini ada di dunia terpisah, `burfinal:poc`, yang dibuat otomatis. Overworld, Nether, dan End tidak diubah.

## 2. Cek console

Setelah server selesai menyala, BurFinal menulis laporan seperti ini:

```
Found the embedded datapack BurFinal/worldgen (COMPATIBLE).
[OK] Server: Paper 1.21.11 build ...
[OK] Datapack found: BurFinal/worldgen
[OK] Datapack enabled
[OK] Biome registered: burfinal:void_wastes
[OK] Structure registered: burfinal:rift_obelisk
[OK] World burfinal:poc loaded: folder ...
```

`[OK]` berarti server mengenalnya. Itu belum membuktikan bahwa hasilnya muncul dan terlihat benar di game.

## 3. Command pengujian

Jalankan berurutan sebagai operator. Command `/locate` mencari di dunia tempat kamu berada, jadi masuk ke dunia uji dulu.

| Tujuan | Command |
|---|---|
| Laporan worldgen | `/burfinal worldgen status` |
| Daftar datapack aktif | `/datapack list enabled` |
| Terbang supaya aman | `/gamemode spectator` |
| Masuk ke dunia uji | `/execute in burfinal:poc run tp @s 0 150 0` |
| Cari biome | `/locate biome burfinal:void_wastes` |
| Cari structure | `/locate structure burfinal:rift_obelisk` |
| Pindah ke hasil `/locate` | klik koordinatnya di chat |
| Pastikan biome di posisimu | `/execute if biome ~ ~ ~ burfinal:void_wastes run say Ini Void Wastes` |
| Munculkan spire di dekatmu | `/place feature burfinal:void_spire ~20 ~ ~` |
| Munculkan obelisk di dekatmu | `/place structure burfinal:rift_obelisk ~40 ~ ~` |
| Beban server | `/mspt`, `/tps`, dan `/spark tps` |
| Kembali ke Overworld | `/execute in minecraft:overworld run tp @s 0 150 0` |

Tanpa membuka game, ini bisa dijalankan dari console:

```
execute in burfinal:poc run locate biome burfinal:void_wastes
execute in burfinal:poc run locate structure burfinal:rift_obelisk
```

Dengan seed 3, engine vanilla menaruh obelisk di sekitar **X 90, Z 58** dan **X 106, Z -122**. Di Paper seharusnya sama,
tapi ini belum diuji: `/execute in burfinal:poc run tp @s 90 110 58`

## 4. Checklist

Catat hasilnya di [HASIL-UJI-MANUAL.md](HASIL-UJI-MANUAL.md).

| # | Yang dicek | Caranya | Lulus jika |
|---|---|---|---|
| 1 | Plugin dimuat | `/plugins` | BurFinal hijau |
| 2 | Datapack ditemukan | console | ada `Found the embedded datapack BurFinal/worldgen` |
| 3 | Datapack enabled | `/datapack list enabled` | ada `BurFinal/worldgen` |
| 4 | Biome terdaftar | `/burfinal worldgen status` | baris Biome `[OK]` |
| 5 | Biome ada di dunia baru | `/locate biome ...`, lalu F3 | F3 menulis `burfinal:void_wastes`, tanah dari blackstone, langit ungu gelap, air ungu |
| 6 | Terrain feature muncul | terbang di dalam biome | ada batu miring dengan retakan ungu yang **tidak** kamu munculkan dengan `/place` |
| 7 | Structure muncul | `/locate structure ...` | obelisk utuh dengan 4 pilar, menapak di tanah |
| 8 | Console bersih | baca `logs/latest.log` | tidak ada `ERROR` dari BurFinal atau worldgen |
| 9 | Tahan restart | `stop`, nyalakan lagi, ulangi 2-4 | hasil sama, bangunan di `burfinal:poc` masih ada |
| 10 | Performa wajar | terbang 3-5 menit ke area baru, lalu `/mspt` | MSPT kembali di bawah 50 setelah berhenti, mirip dengan terbang di Overworld |

Pakai `stop` dan nyalakan ulang, bukan `/reload`. Biome hanya bisa didaftarkan saat server menyala.

## 5. Keterbatasan

- **Hanya Minecraft 1.21.11.** Di versi lain datapack sengaja tidak dimuat, karena format yang salah bisa membuat server gagal menyala.
- **Purpur belum diuji.** Laporan menampilkan `[WARNING]` di sana. Spigot tidak didukung.
- **Datapack Discovery API masih experimental** di Paper, jadi bisa berubah di versi berikutnya.
- **Plugin tidak bisa menangkap JSON worldgen yang rusak.** Minecraft menghentikan seluruh server dalam kasus itu, sebelum plugin
  aktif. Karena itu file-nya diuji sebelum rilis, dan ada `worldgen.enabled` sebagai jalan keluar.
- **Chunk lama tidak berubah.** Setelah JAR diperbarui, hanya chunk baru yang memakai bentuk baru.
- **Jangan lepas plugin dari dunia yang penting.** Tanpa plugin, `burfinal:poc` tidak dimuat lagi. Backup dulu.
- Plugin tidak bisa mengecek terrain feature lewat API, jadi tidak ada barisnya di laporan. Pakai `/place feature`.
- Obelisk belum punya chest, loot, pesan penemuan, atau boss. Spire kadang tumbuh dekat obelisk.
- Bentuk tanah dasarnya masih mengikuti Overworld vanilla. Yang baru adalah permukaan, spire, dan structure.

## 6. Troubleshooting

| Gejala | Penyebab dan solusi |
|---|---|
| Server berhenti dengan `Registry loading errors` atau `Failed to load datapacks` | Ada data worldgen yang ditolak. Simpan `logs/latest.log`. Di server tes, set `worldgen.enabled: false` di `plugins/BurFinal/config.yml` supaya bisa menyala, lalu kirim log-nya. |
| `The world generation is not loaded: it is made for Minecraft 1.21.11` | Versi server salah. Pakai Paper 1.21.11. |
| `the folder /burfinal_worldgen is missing` | JAR rusak atau diubah. Pakai JAR hasil `gradlew build`. |
| `[PROBLEM] Datapack disabled` | `/datapack enable "BurFinal/worldgen"`, lalu restart. |
| `[PROBLEM] World burfinal:poc not loaded` | Restart sekali lagi. Jika tetap sama, coba dengan folder dunia baru. |
| `Unknown dimension` di `/execute in` | Dunia uji belum dimuat, lihat baris di atas. |
| `/locate` tidak menemukan apa-apa | Kamu masih di Overworld. Masuk ke `burfinal:poc` dulu. |
| `/place` bilang posisinya belum dimuat | Mendekat dulu, atau pakai koordinat yang lebih dekat. |
| `/burfinal` tidak dikenal | Kamu bukan operator, atau plugin gagal dimuat. Cek `/plugins`. |
| Tidak ada obelisk di dekatmu | Memang jarang, rata-rata satu per area 224 x 224 block dan hanya di biome ini. |
| MSPT tinggi terus | Rekam dengan `/spark profiler start --timeout 60`, lalu kirim link hasilnya. |
