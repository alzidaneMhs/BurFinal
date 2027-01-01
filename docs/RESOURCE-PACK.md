# Model boss dan resource pack

Semua boss punya tampilan sendiri: 52 dengan model dan texture di resource pack, dan 7 yang badannya disusun dari balok Minecraft (Prism Golem memakai keduanya).

![Ke-52 boss dengan model di resource pack](pratinjau-boss.png)

Gambar ini dibuat oleh `tools/preview_models.py`, bukan diambil dari game.

Resource pack itu opsional. Tanpa pack, semua boss tetap terlihat, bisa dilawan, dan memberi hadiah yang sama. Yang berubah hanya tampilannya.

## 1. Siapa melihat apa

| Situasi | Yang terlihat |
|---|---|
| Tidak ada pemain ber-pack di dekat boss | Makhluk Minecraft dengan perlengkapan atau hiasannya, seperti versi sebelumnya |
| Ada pemain ber-pack dalam jarak 128 blok | Pemain itu melihat model barunya. Pemain lain di sana melihat bentuk sederhana dari balok |
| 7 boss yang disusun dari balok | Selalu badan dari balok |

Kenapa pemain tanpa pack tidak tetap melihat makhluknya: Paper hanya bisa menyembunyikan makhluk dari **semua** pemain sekaligus. Kalau makhluknya tetap terlihat,
pemain ber-pack melihat dua boss yang bertumpuk. Tampilan boss tidak kembali di tengah pertarungan.

Diatur di file boss, bagian `visual`:

| `mode` | Yang terlihat | Contoh bawaan |
|---|---|---|
| `VANILLA` | Makhluk Minecraft biasa, boleh dengan ukuran dan perlengkapan sendiri | `bosses/mini/pale_huntress.yml` |
| `HYBRID` | Makhluk Minecraft, ditambah hiasan yang menempel di badannya | `bosses/mini/null_herald.yml` |
| `RESOURCE_PACK_MODEL` | Makhluknya tidak terlihat, diganti badan yang disusun dari part | `bosses/dungeon/prism_golem.yml` |

```yaml
visual:
  mode: HYBRID                             # tanpa pack
  model: burfinal:null_herald              # file di folder models/, tidak perlu untuk VANILLA
  with-pack: burfinal:null_herald_pack     # file di folder models/pack/, dipakai begitu ada pemain ber-pack di dekatnya
```

Hapus baris `with-pack` kalau satu boss mau tetap seperti makhluk Minecraft untuk semua orang.

Part dibuat dari item display. Pemain tidak bisa memukul, mengambil, atau menabraknya. Yang menentukan kena atau tidaknya serangan selalu makhluk aslinya
(`entity.width` dan `entity.height`). Armor dan senjata makhluknya disembunyikan selama model dari pack dipakai, tetapi tetap bekerja.

Kalau model tidak bisa dipasang, misalnya karena part-nya melebihi `limits.model-parts-per-boss`, boss muncul sebagai makhluk aslinya dan console mencatat
alasannya. Tidak ada boss yang menjadi tak terlihat.

## 2. Memasang pack

`BurFinal-ResourcePack.zip` (1,4 MB) muncul sendiri di `plugins/BurFinal/` saat server menyala. Pilih **satu** cara.

### Dengan ResourcePackManager

1. Salin `plugins/BurFinal/BurFinal-ResourcePack.zip` ke `plugins/ResourcePackManager/mixer/`.
2. `/rspm reload`, lalu keluar dan masuk lagi ke server.
3. `/burfinal status`. Baris `Boss models` harus menghitung kamu, misalnya `1 of 1 players have the resource pack`.
4. `/burfinal spawn pale_huntress`.

`packs.yml` tidak perlu diubah (`policy: DISABLED`). BurFinal mengenali pack gabungan dan memeriksa apakah model BurFinal ada di dalamnya. **Ulangi langkah 1 dan 2
setiap kali BurFinal di-update.**

### Dengan alamat sendiri

1. Upload ZIP ke tempat yang bisa diunduh langsung, tanpa login dan tanpa halaman perantara. BurFinal tidak menyediakan hosting.
2. Isi `plugins/BurFinal/resourcepacks/packs.yml`:
   ```yaml
   burfinal:visuals:
     policy: OPTIONAL
     version: 2
     url: "https://alamat-kamu/BurFinal-ResourcePack.zip"
     sha1: ""        # kosong = file bawaan yang tidak diubah
     prompt: "<gray>The bosses of BurFinal have their own models. Do you want to see them?"
   ```
3. `/burfinal reload`, lalu keluar dan masuk lagi ke server.
4. Terima pack-nya, lalu `/burfinal spawn pale_huntress`.

| `policy` | Akibatnya |
|---|---|
| `DISABLED` | Pack tidak ditawarkan (bawaan). Juga untuk ResourcePackManager |
| `OPTIONAL` | Pemain ditanya dan boleh menolak |
| `REQUIRED` | Pemain yang menolak dikeluarkan oleh Minecraft. Pakai ini hanya setelah alamatnya kamu coba sendiri |
| `EXTERNAL` | Pack dikirim oleh hal lain ke semua pemain, misalnya `resource-pack` di `server.properties`. BurFinal menganggap semua pemain punya pack-nya, dan yang ternyata tidak punya melihat kubus ungu-hitam |

Minecraft 1.21.11 bisa memuat beberapa pack sekaligus, dan nama file BurFinal tidak bertabrakan dengan Akashic atau BurEnchant.

Kalau kamu mengubah isi ZIP-nya, isi `sha1` yang baru setiap kali file di alamat itu berubah. `version` hanya naik kalau model baru membutuhkannya.

## 3. Membuat model sendiri dengan Blockbench

Contoh yang bisa ditiru ada di folder [`resourcepack/`](../resourcepack). File JSON di `models/item/` bisa langsung dibuka di Blockbench.

Model ke-52 boss bawaan dibuat oleh script: bentuk, warna, dan gerakannya ada di `tools/burgen/looks_*.py`. Setelah diubah, jalankan `python tools/build_fights.py`
dan `python tools/build_pack.py`. Pratinjaunya: `python tools/preview_models.py gambar.png null_herald --views front,back`.

1. Di Blockbench, buat model baru dengan jenis **Java Block/Item**. Jenis lain, misalnya *Modded Entity*, tidak bisa dipakai.
2. Aturan bentuk:
   - Semua kotak ada di antara -16 dan 32.
   - Titik tengah part adalah `8, 8, 8`. Di titik itulah part menempel dan berputar.
   - **North** adalah bagian depan boss.
   - Ukuran 16 di Blockbench sama dengan 1 blok, sebelum dikali `scale` di file model.
   - Bagian yang bergerak sendiri (kepala, lengan) harus menjadi model terpisah.
3. Texture berukuran kelipatan 16, format PNG.
4. **File > Export > Export Block/Item Model** ke `assets/burfinal/models/item/nama.json`, lalu simpan texture di `assets/burfinal/textures/item/`.
5. Periksa bagian `textures` di JSON. Isinya harus `burfinal:item/nama_texture`, bukan nama file di komputermu.
6. Buat `assets/burfinal/items/nama.json`:
   ```json
   {"model": {"type": "minecraft:model", "model": "burfinal:item/nama"}}
   ```
7. Pakai di file model BurFinal: `item-model: burfinal:nama`.
8. ZIP **isi** foldernya, sehingga `pack.mcmeta` ada di tingkat paling atas, bukan di dalam folder lain. `gradlew resourcePack` melakukan ini untuk folder `resourcepack/`.
9. Hitung hash-nya: `Get-FileHash BurFinal-ResourcePack.zip -Algorithm SHA1`.

`pack.mcmeta` untuk Minecraft 1.21.11 memakai format 75:

```json
{"pack": {"description": "Models of BurFinal bosses", "min_format": 75, "max_format": 75}}
```

File `.bbmodel` simpan saja untuk diedit lagi. Minecraft tidak membacanya.

## 4. File model

Satu file per model di `plugins/BurFinal/models/`.

```yaml
id: burfinal:contoh
resource-pack: {pack-id: burfinal:visuals, least-version: 2}   # hanya kalau ada item-model
view-range: 1.5
parts:
  - {id: body, item: minecraft:stone, position: [0, 1.5, 0], scale: [1, 1.2, 0.6]}
  - {id: head, parent: body, item: minecraft:gold_block, item-model: burfinal:kepala, position: [0, 1, 0], pivot: [0, -0.4, 0]}
animations:
  idle:
    length: 40t
    loop: true
    tracks:
      head:
        - {at: 0t, rotation: [0, 0, 0]}
        - {at: 20t, rotation: [0, 12, 0]}
        - {at: 40t, rotation: [0, 0, 0]}
```

| Kunci part | Arti | Bawaan |
|---|---|---|
| `id` | Nama, sekali saja per model | wajib |
| `parent` | Part yang diikuti. Part ikut bergerak dan berputar, tapi tidak ikut membesar | - |
| `item` | Item atau balok Minecraft. Kalau ada `item-model`, ini yang dilihat pemain tanpa pack | - |
| `item-model` | Model di resource pack, hanya untuk pemain yang sudah memuat pack | - |
| `without-pack` | `position` (dari titik tengah part) dan `scale` untuk `item`, kalau ukurannya berbeda dari `item-model` | sama dengan part |
| `position` | Dalam blok, dihitung dari tengah `parent`, atau dari kaki boss. Urutannya kiri, atas, depan. Paling jauh 32 | `[0, 0, 0]` |
| `rotation` | Dalam derajat | `[0, 0, 0]` |
| `scale` | 0 sampai 32 | `[1, 1, 1]` |
| `pivot` | Titik putar, dihitung dari tengah part | `[0, 0, 0]` |
| `looks` | `true`: part ini menoleh ke arah boss melihat, dan sisa badannya menyusul. Untuk kepala | `false` |
| `states` | Hanya terlihat di fase dengan `state` ini | semua fase |
| `light` | 0 sampai 15, supaya menyala dalam gelap | cahaya sekitar |
| `glowing`, `enchanted`, `color` | Garis tepi, kilau enchant, warna untuk item yang bisa diwarnai | - |

Setiap part butuh `item`, `item-model`, atau keduanya. Isi `item` di **setiap** part, supaya pemain tanpa pack tetap melihat boss yang utuh.

Animasi yang dimainkan otomatis: `idle`, `walk`, `attack`, `cast`, `hurt`, `phase-transition`, dan `death`. Nama lain bisa dimainkan lewat aksi skill `ANIMATION`.
`linear: true` membuat gerakan berkecepatan tetap, cocok untuk benda yang berputar terus. `smooth: true` membuat gerakan yang berulang tidak berhenti di setiap titik.
`tilts: true` di tingkat atas file membuat seluruh model ikut condong naik dan turun, untuk boss dari Phantom.

Nama yang salah, induk yang berputar-putar, ukuran di luar batas, dan salah ketik dilaporkan dengan nama file dan kuncinya saat `/burfinal reload`. Pengaturan lama
tetap dipakai sampai semuanya benar. Yang **tidak** bisa diperiksa server adalah isi resource pack: kalau `burfinal:nama` tidak ada di pack, client menampilkan
kubus ungu-hitam.

## 5. Kalau tidak berhasil

| Gejala | Penyebab dan solusi |
|---|---|
| Tidak ada tawaran pack | `policy` masih `DISABLED`, atau `/burfinal reload` menolak file-nya. Lihat console. |
| `url: must be a complete address` | Alamat harus diawali `https://` atau `http://`. |
| `could not be loaded by ...: FAILED_DOWNLOAD` | Alamat tidak bisa diunduh langsung, atau `sha1` tidak cocok dengan file-nya. Client tidak memberi tahu yang mana. Buka alamatnya di browser: file harus langsung terunduh. |
| `FAILED_RELOAD` | File terunduh, tapi isinya rusak. Biasanya `pack.mcmeta` ada di dalam folder lagi. |
| Kubus ungu-hitam | Nama di `items/`, `models/`, atau `textures/` tidak cocok. Semua nama harus huruf kecil. |
| Boss terlihat dari balok biasa | Kamu belum memuat pack, tetapi pemain lain di dekatmu sudah. |
| Boss terlihat sebagai makhluk Minecraft padahal pack sudah dipasang | Lihat baris `Boss models` di `/burfinal status`. Kalau kamu tidak terhitung: pack-nya belum dimuat, belum ada di `mixer/` dan `/rspm reload`, atau `version` di `packs.yml` masih 1. Kalau terhitung, baca console: `... looks like its creature, because ...`. |
| Kubus ungu-hitam setelah update BurFinal | Pack yang dikirim masih yang lama. Salin atau upload ulang ZIP dari `plugins/BurFinal/`. |
| Model menghadap ke belakang | Depannya harus di arah north di Blockbench. |

`/burfinal status` menampilkan berapa pemain yang memakai pack sekarang (`Boss models`), dan berapa kali pack diterima, ditolak, atau gagal sejak server menyala.
