# BurFinal

Plugin boss encounter dan world generation untuk Paper 1.21.11.

**Status: Proof of Concept world generation.** Versi 0.1.0 hanya berisi satu biome, satu terrain feature, dan satu
structure untuk membuktikan bahwa worldgen bisa dikirim lewat satu JAR. Sistem boss, integrasi BurCore, loot, dan
katalog biome/terrain/structure lengkap **belum ada**.

| Isi | ID |
|---|---|
| Dunia uji | `burfinal:poc` |
| Biome The Void Wastes | `burfinal:void_wastes` |
| Terrain feature: pecahan batu miring | `burfinal:void_spire` |
| Structure Rift Obelisk | `burfinal:rift_obelisk` |

- [Panduan instalasi, pengujian, dan troubleshooting](docs/PANDUAN-POC-WORLDGEN.md)
- [Hasil automated testing](docs/HASIL-UJI-OTOMATIS.md)
- [Hasil pengujian manual](docs/HASIL-UJI-MANUAL.md) (diisi oleh pemilik proyek)

## Build

```
gradlew build                    # JAR ada di build/libs
python tools/check_worldgen.py   # generate chunk dengan engine Minecraft asli
python tools/build_structures.py # tulis ulang template .nbt setelah mengubah bentuknya
```
