# API for other plugins

`BurFinal-api-1.0.0.jar` only contains interfaces, snapshots, and events. Use it for compiling. **Do not** put it into the JAR of your plugin.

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

## Example

```java
package example;

import io.github.azenenen.burfinal.api.ApiException;
import io.github.azenenen.burfinal.api.BurFinalApi;
import io.github.azenenen.burfinal.api.event.BossDefeatEvent;
import io.github.azenenen.burfinal.api.event.BossRewardEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public final class Example implements Listener {

    /** Null if BurFinal is not installed or is shutting down. */
    private final BurFinalApi bosses = Bukkit.getServicesManager().load(BurFinalApi.class);

    public void spawn(Player player, Location place) {
        try {
            var fight = bosses.spawnBoss("burfinal:null_herald", place);
            player.sendMessage("Fight " + fight.id() + " has started");
        } catch (ApiException reason) {
            player.sendMessage(reason.getMessage());
        }
    }

    @EventHandler
    public void onDefeat(BossDefeatEvent event) {
        event.encounter().participants().forEach((player, contribution) ->
                Bukkit.getLogger().info(player + " contributed " + Math.round(contribution.share() * 100) + "%"));
    }

    @EventHandler
    public void onReward(BossRewardEvent event) {
        event.shares().keySet().removeIf(player -> Bukkit.getPlayer(player) == null);
    }
}
```

## Rules

- Call every method on the main thread. All events are called there as well.
- IDs always include the namespace, for example `burfinal:null_herald`.
- You get snapshots. They never change afterwards and are safe to keep.
- `spawnBoss` uses the same limits and checks as the command. `ApiException` holds a reason that you can show to the player.
- Within the same major version, nothing is removed or changed in a way that breaks other plugins. `version()` returns the version that is really on the server.

## Methods

| Method | What it does |
|---|---|
| `bosses()`, `boss(id)` | All bosses, including those that are not alive right now |
| `activeBosses()`, `activeBoss(uuid)`, `bossOf(entity)` | Bosses that are alive |
| `encounters()`, `activeEncounters()`, `activeEncounter(uuid)`, `encounterOf(player)` | Fights |
| `structures()`, `structure(id)`, `structureAt(location)`, `hasDiscovered(player, id)` | Structures and discoveries |
| `spawnBoss(id, location)` | Spawns a boss |
| `cancelEncounter(uuid)` | Ends a fight without a winner and without rewards |
| `triggerEvent(uuid, name)` | Tells a fight that something has happened, for phases with `CUSTOM_ENCOUNTER_EVENT` |

## Events

| Event | When | Can be cancelled |
|---|---|---|
| `BossSpawnEvent` | Before a boss appears | yes |
| `EncounterStartEvent` | Before a fight starts. `player()` is null if it was not started by a player | yes |
| `BossSkillEvent` | Before a skill is used | yes |
| `BossPhaseEvent` | A new phase has started | - |
| `BossDefeatEvent` | A boss has been defeated, once per boss | - |
| `BossRewardEvent` | Before rewards are given. `shares()` may be changed | yes |
| `EncounterEndEvent` | A fight is over, whatever the result | - |
| `StructureDiscoverEvent`, `BiomeDiscoverEvent` | A player's first discovery | - |
