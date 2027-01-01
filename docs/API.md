# API untuk plugin lain

`BurFinal-api-1.0.0.jar` hanya berisi interface, snapshot, dan event. Pakai saat compile, **jangan** dimasukkan ke dalam JAR plugin kamu.

```groovy
dependencies {
    compileOnly files('libs/BurFinal-api-1.0.0.jar')
}
```

```yaml
# paper-plugin.yml
dependencies:
  server:
    BurFinal: {load: BEFORE, required: false, join-classpath: true}
```

## Contoh

```java
package contoh;

import io.github.azenenen.burfinal.api.ApiException;
import io.github.azenenen.burfinal.api.BurFinalApi;
import io.github.azenenen.burfinal.api.event.BossDefeatEvent;
import io.github.azenenen.burfinal.api.event.BossRewardEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public final class Contoh implements Listener {

    /** Null kalau BurFinal tidak terpasang atau sedang dimatikan. */
    private final BurFinalApi bosses = Bukkit.getServicesManager().load(BurFinalApi.class);

    public void munculkan(Player player, Location tempat) {
        try {
            var fight = bosses.spawnBoss("burfinal:null_herald", tempat);
            player.sendMessage("Pertarungan " + fight.id() + " dimulai");
        } catch (ApiException alasan) {
            player.sendMessage(alasan.getMessage());
        }
    }

    @EventHandler
    public void menang(BossDefeatEvent event) {
        event.encounter().participants().forEach((player, bantuan) ->
                Bukkit.getLogger().info(player + " membantu " + Math.round(bantuan.share() * 100) + "%"));
    }

    @EventHandler
    public void hadiah(BossRewardEvent event) {
        event.shares().keySet().removeIf(player -> Bukkit.getPlayer(player) == null);
    }
}
```

## Aturan

- Panggil semua method di main thread. Semua event juga dipanggil di sana.
- ID selalu ditulis dengan namespace, misalnya `burfinal:null_herald`.
- Yang dikembalikan adalah snapshot. Isinya tidak berubah lagi dan aman disimpan.
- `spawnBoss` memakai batas dan pemeriksaan yang sama dengan command. `ApiException` berisi alasan yang bisa ditampilkan ke pemain.
- Selama versi mayornya sama, tidak ada yang dihapus atau diubah sampai merusak plugin lain. `version()` memberi versi yang benar-benar ada di server.

## Method

| Method | Fungsi |
|---|---|
| `bosses()`, `boss(id)` | Semua boss, juga yang sedang tidak hidup |
| `activeBosses()`, `activeBoss(uuid)`, `bossOf(entity)` | Boss yang sedang hidup |
| `encounters()`, `activeEncounters()`, `activeEncounter(uuid)`, `encounterOf(player)` | Pertarungan |
| `structures()`, `structure(id)`, `structureAt(location)`, `hasDiscovered(player, id)` | Structure dan penemuan |
| `spawnBoss(id, location)` | Munculkan boss |
| `cancelEncounter(uuid)` | Akhiri tanpa pemenang dan tanpa hadiah |
| `triggerEvent(uuid, nama)` | Beri tahu pertarungan bahwa sesuatu terjadi, untuk fase dengan `CUSTOM_ENCOUNTER_EVENT` |

## Event

| Event | Kapan | Bisa dibatalkan |
|---|---|---|
| `BossSpawnEvent` | Sebelum boss muncul | ya |
| `EncounterStartEvent` | Sebelum pertarungan dimulai. `player()` null kalau bukan pemain yang memulai | ya |
| `BossSkillEvent` | Sebelum skill dipakai | ya |
| `BossPhaseEvent` | Fase baru dimulai | - |
| `BossDefeatEvent` | Boss dikalahkan, sekali per boss | - |
| `BossRewardEvent` | Sebelum hadiah diberikan. `shares()` boleh diubah | ya |
| `EncounterEndEvent` | Pertarungan selesai, apa pun hasilnya | - |
| `StructureDiscoverEvent`, `BiomeDiscoverEvent` | Penemuan pertama seorang pemain | - |
