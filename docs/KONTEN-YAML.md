# Mengubah dan menambah konten

Semua file ada di `plugins/BurFinal/`. Setelah mengubah sesuatu, jalankan `/burfinal reload`. Kalau ada yang salah, console dan chat menyebut file, kunci, dan
alasannya, dan **semua** pengaturan lama tetap dipakai sampai diperbaiki. Pertarungan yang sedang berjalan selesai dengan aturan saat dimulai.

Folder `worldgen/`, bagian `placement` di `structures/`, dan bagian `worldgen` di `config.yml` hanya dibaca saat server menyala, dan hanya berlaku untuk chunk baru.

File bawaan yang kamu ubah atau hapus tidak akan ditimpa. File yang belum pernah kamu ubah ikut diperbarui saat kamu memasang versi BurFinal yang lebih baru. Versi
aslinya selalu ada di folder `content/` di dalam JAR.

## Penulisan yang sama di semua file

| Isi | Contoh |
|---|---|
| ID | `burfinal:null_herald`. Tanpa awalan berarti `burfinal:` |
| Waktu | `10t` (tick, 20 per detik), `4s`, `5m`, `6h`, `2d` |
| Rentang | `"4-7"` atau `3` |
| Teks | [MiniMessage](https://docs.papermc.io/adventure/minimessage/format/), misalnya `"<red>Awas!"` |
| Warna | `"#8A2BE2"` |

## Boss: `bosses/`

```yaml
id: burfinal:penjaga_batu
name: Penjaga Batu
display-name: "<gray><bold>Penjaga Batu"
category: MINI_BOSS                 # MINI_BOSS, DUNGEON_BOSS, RAID_BOSS, WORLD_BOSS, CUSTOM_BOSS
entity: {type: IRON_GOLEM, scale: 1.3}
attributes: {max-health: 400, attack-damage: 8, armor: 6, movement-speed: 0.27}
combat:
  mode: HYBRID
  damage-cap: {enabled: true, max-per-hit: 60, max-per-second: 150}
  resistances: {PROJECTILE: 0.3, MAGIC: -0.2}
  factors: {burpath:storm: 1.2}
ai: {profile: AGGRESSIVE_GUARDIAN}
skills: [penjaga_batu/hentakan]
phases:
  - {id: awal, trigger: {type: HEALTH_PERCENT, value: 100}}
  - {id: marah, trigger: {type: HEALTH_PERCENT, value: 40}, modifiers: {speed-multiplier: 1.2}}
rewards: {table: burfinal:penjaga_batu}
messages: {appears: "<gray>Batu di depanmu berdiri."}
```

- `combat.mode`: `VANILLA_ENHANCED` membiarkan makhluknya bertarung sendiri dan menambah skill. `HYBRID` memakai gerakan Minecraft dengan serangan BurFinal.
  `FULLY_CUSTOM` mengatur semuanya sendiri.
- `resistances`: 0,3 berarti 30% lebih kebal, -0,2 berarti 20% lebih lemah, 1 berarti kebal. Yang tersedia: `MELEE`, `PROJECTILE`, `MAGIC`, `FIRE`, `FROST`,
  `SOUND`, `VOID`, `EXPLOSION`, `ENVIRONMENT`, dan lainnya di pesan error kalau salah ketik.
- `factors`: pengali untuk penyerang dengan path, senjata, atau enchantment tertentu: `burpath:<path>`, `akashic:<senjata>`, `burenchant:<enchantment>`.
- `ai.profile`: `AGGRESSIVE_GUARDIAN`, `BERSERKER`, `CASTER`, `SKIRMISHER`, `SENTINEL` (diam), `FLYER`. Setiap angka bisa diganti sendiri: `speed`,
  `preferred-range`, `melee-reach`, `melee-interval`, `skill-interval`, `decision-interval`, `defend-below`, `reposition-chance`, `hover-height`, dan `threat`.
- `phases[].trigger.type`: `HEALTH_PERCENT`, `ELAPSED_TIME`, `PLAYER_COUNT`, `ADD_DEFEATED`, `SKILL_COMPLETED`, `CUSTOM_ENCOUNTER_EVENT`. Kalau beberapa fase
  memenuhi syarat sekaligus, `priority` yang lebih tinggi menang.
- `phases[]` juga punya `skills` (menggantikan daftar boss), `transition`, `actions`, `state` (untuk part model), dan `ai`.
- `scaling`: `health-per-player` dan `damage-per-player` untuk setiap pemain setelah yang pertama, sampai `most-players`.
- `limit`: paling banyak sekian boss ini hidup bersamaan.

## Skill: `skills/`

```yaml
skills:
  penjaga_batu/hentakan:
    name: Hentakan
    avoid: Mundur dari lingkaran.         # wajib untuk skill yang melukai
    cooldown: 8s
    cast: 25t                             # waktu antara peringatan dan serangan, minimal 10t
    recover: 15t
    target: AREA_AROUND_BOSS
    area: {shape: CIRCLE, radius: 5}
    distance: "0-6"
    telegraph: {color: "#8a8a8a", sound: minecraft:block.stone.break}
    actions:
      - {type: DAMAGE, amount: 9, kind: [MELEE]}
      - {type: KNOCKBACK, strength: 1.1, lift: 0.4}
```

- `target`: `SELF`, `CURRENT_TARGET`, `NEAREST_PLAYER`, `FARTHEST_PLAYER`, `HIGHEST_THREAT`, `LOWEST_HEALTH_PLAYER`, `RANDOM_VALID_PLAYER`, `AREA_AROUND_BOSS`,
  `AREA_AT_TARGET`, `FIXED_LOCATION`, `ENCOUNTER_PARTICIPANTS`.
- `area.shape`: `CIRCLE`, `RING` (tengahnya aman, `inner-radius`), `CONE` (`angle`), `LINE` (`width`), `CROSS` (`width`). Garis peringatan digambar persis di batasnya.
- `condition`: `health-below`, `health-above`, `players-min`, `players-max`, `adds-min`, `adds-max`. `interrupt-damage` membuat skill bisa digagalkan.
- Setiap aksi boleh punya `delay`, `times`, `every`, dan `chance`.

| Aksi | Kunci penting |
|---|---|
| `DAMAGE` | `amount`, `kind`, `percent-of-health`, `ignore-armor`, `at-edge`, `fire`, `freeze`, `on` |
| `EXPLOSION` | `amount`, `radius`, `at-edge`, `knockback`. Tidak pernah merusak balok |
| `HEAL`, `SHIELD` | `amount` atau `percent`, `duration` |
| `APPLY_POTION_EFFECT`, `REMOVE_POTION_EFFECT` | `effect`, `duration`, `level`, `on` |
| `KNOCKBACK`, `LEAP`, `TELEPORT` | `strength`, `lift`, `pull` / `speed`, `back` / `to`, `distance` |
| `PROJECTILE` | `count`, `spread`, `speed`, `range`, `homing`, `gravity`, `pierce`, dan `actions` saat kena |
| `CREATE_TEMPORARY_HAZARD` | `radius`, `arm`, `duration`, `every`, `at`, `count`, `follows-boss`, dan `actions` |
| `SUMMON_ENTITY` | `entity`, `count`, `health`, `damage`, `equipment`, `most-alive`, atau `boss` |
| `SET_BLOCK_WITH_REVERT` | `block`, `at`, `height`, `duration`, `most`. Balok aslinya selalu kembali, juga setelah server mati mendadak |
| `MODIFY_BOSS_ATTRIBUTE` | `attribute`, `operation`, `value`, `duration` |
| `ADD_THREAT`, `REMOVE_THREAT` | `amount`, `force` |
| `PARTICLE`, `PLAY_SOUND`, `MESSAGE`, `TITLE`, `ACTION_BAR`, `LIGHTNING`, `ANIMATION`, `ENCOUNTER_EVENT` | Tampilan dan kejadian |

Tidak ada aksi yang menjalankan command atau kode.

## Encounter: `encounters/`

Menentukan bagaimana sebuah pertarungan dimulai dan berakhir.

- `trigger`: `DUNGEON_ENTRY`, `STRUCTURE_DISCOVERY`, `ROOM_CLEAR` (cukup mendekat), `STRUCTURE_INTERACTION`, `BOSS_SUMMON` (klik balok di tahap pertama),
  `WORLD_EVENT`, `WORLD_REGION`, `SCRIPTED`.
- `stages`: langkah sebelum boss, dikerjakan berurutan: `TOUCH`, `SEQUENCE`, `WAVES`, `BOSS`, `OPEN`, `WAIT`. `marker` memilih baloknya: `altar`, `seal`, `relic`,
  `bell`, `key`, `gate`, `pylon`, `room`, `guard`. `/burfinal structure info <id>` menampilkan marker yang ada.
- `rules.on-empty`: `PAUSE` (nyawa boss tetap), `DESPAWN`, `RESET`, atau `CONTINUE`.
- `rules`: `least-players`, `party-required` (party adalah tim scoreboard), `time-limit`, `cooldown`, `failure-cooldown`, `late-join-above`, `reconnect-grace`,
  `difficulty` (`EASY`, `NORMAL`, `HARD`, `NIGHTMARE`), `locks-loot`.
- `wards`: boss kebal sampai semua pylon dihancurkan.

## Arena: `arenas/`

Arena bawaan mengikuti ukuran bangunannya. Arena di tempat tetap, misalnya di lobi, ditulis begini:

```yaml
id: burfinal:kolosseum
world: minecraft:overworld
bounds: {from: [100, 60, 100], to: [150, 90, 150]}
spawn: [125, 64, 125]
edge: PUSH                # IGNORE, WARN, PUSH, atau LEAVE
edge-after: 5s
closed: true              # yang datang setelah mulai tidak ikut dihitung
building: false
cooldown: 30m
```

Lalu buat encounter yang memakainya, dan mulai dengan `/burfinal encounter start burfinal:duel_kolosseum`:

```yaml
id: burfinal:duel_kolosseum
boss: burfinal:penjaga_batu
trigger: SCRIPTED
arena: burfinal:kolosseum
delay: 5s
rules: {on-empty: RESET, time-limit: 10m, cooldown: 0s}
```

## Hadiah: `rewards/`

```yaml
id: burfinal:penjaga_batu
guaranteed:
  - {experience: "100-200"}
  - {item: minecraft:diamond, amount: "1-3"}
bonus-rolls: "1-2"
bonus:
  - {item: minecraft:golden_apple, weight: 10}
  - {item: akashic:echo_saber, weight: 1}                       # senjata Akashic
  - {item: burenchant:lifesteal, enchant-level: 2, weight: 2}   # buku BurEnchant
first-clear:
  - {command: coins, chance: 0.5}                               # nama dari rewards.commands di config.yml
cooldown: 0s
```

Setiap pemain yang cukup membantu mendapat undian sendiri. `minimum-share` membatasi hadiah untuk yang membantu paling sedikit sekian bagian, `per-encounter` membatasi
jumlahnya untuk semua orang.

Senjata Akashic dan buku BurEnchant **sengaja tidak ada** di hadiah boss bawaan, supaya kamu sendiri yang menentukan seberapa langka mereka.

## Loot peti: `loot/tables/` dan `loot/profiles/`

- `mode`: `PER_PLAYER` (setiap orang punya isi sendiri), `PER_PARTY`, atau `SHARED`.
- `reset.mode`: `INSTANCE` (tiap bangunan punya waktu sendiri), `GLOBAL_PROFILE` (semua bangunan dengan profil ini bersamaan), atau `DAILY_WINDOW` (setiap hari pada `time`).

Buku BurEnchant bisa dipilih satu per satu, atau acak dari satu rarity (`COMMON`, `RARE`, `EPIC`, `SAINT`, `SUPREME`):

```yaml
id: burfinal:perpustakaan
entries:
  - {item: minecraft:book, weight: 10, amount: 1-3}
  - {item: burenchant:random, rarity: EPIC, weight: 3}         # buku EPIC apa saja, level acak
  - {item: burenchant:random, weight: 1}                       # buku apa saja, termasuk SUPREME
  - {item: burenchant:lifesteal, enchant-level: 2, weight: 1}  # tepat buku ini
```

Untuk peti bawaan tidak perlu mengubah tabel: `enchantment-books: RARE` di `loot/profiles/` berarti "satu buku tambahan dengan peluang `rare` dari `config.yml` >
`loot.enchantment-books`", dan bukunya diambil dari `loot/tables/books_rare.yml`. Hapus baris itu di sebuah profil kalau petinya tidak boleh berisi buku.

`burenchant:random` juga bisa dipakai di `rewards/`. Tanpa BurEnchant, peti mengambil isi yang lain sebagai gantinya.

Reset hanya mengisi ulang peti milik structure. Peti yang ditaruh pemain tidak pernah disentuh.

## Structure, terrain, dungeon, jadwal, item

- `structures/`: nama, pesan penemuan, profil loot, dan `placement` (`enabled`, `weight`, `biomes`). Bentuk bangunannya ada di dalam JAR.
  **Awas:** kalau `placement.biomes` berisi biome vanilla, misalnya `minecraft:plains`, structure itu juga muncul di dunia biasa.
- `terrains/`: pesan, XP kunjungan pertama, bahaya (`hazards`), dan boss yang berkeliaran (`roaming-bosses`).
- `dungeons/`: menghubungkan structure dengan encounter, teks masuk, dan `lockout` (jeda hadiah per pemain).
- `spawns/`: boss pada jam tertentu (`times`, `days`), setiap sekian waktu (`every`), atau saat pemain ada di suatu area (`trigger: WORLD_REGION`).
- `items.yml`: item buatan sendiri, dipakai sebagai `burfinal:<nama>`. `guide` adalah buku panduan pemain.

## Buku panduan dan cerita: `guide.yml`

- `first-steps` dan `tale`: satu baris per paragraf.
- `stories`: cerita per biome. Baru terbuka di buku setelah pemain menemukan biome itu.
- `inscriptions`: teks batu prasasti per structure. Hanya structure yang punya marker `relic` (lihat `/burfinal structure info <id>`) yang punya batunya.
- `inscription-experience`: XP untuk prasasti yang dibaca pertama kali.

Satu paragraf harus muat di satu halaman buku, sekitar 230 huruf. Halamannya terang, jadi pakai warna gelap. Judul bab dan papan altar ada di `messages.yml` > `guide`.
