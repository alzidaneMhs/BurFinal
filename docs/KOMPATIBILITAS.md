# Compatibility

## Servers

| Server | Status |
|---|---|
| Paper 1.21.11 | Supported. Version 0.1.0 passed its tests on build 133. Versions 0.9.0 and 0.10.0 started on the same build. Version 0.12.0 has not been tried there yet, see the [results](HASIL-UJI-MANUAL.md) |
| Purpur 1.21.11 | Not tested yet. `/burfinal worldgen status` shows a warning |
| Other Minecraft versions | Not supported. World generation is deliberately not loaded |
| Spigot, Folia | Not supported |

Java 21 or newer. Built with Paper API `1.21.11-R0.1-20261212.192922-92`.

## Plugins

All of them are optional. If a version does not match, that part is switched off, the reason appears in `/burfinal status`, and everything else keeps working.

| Plugin | What BurFinal uses | What has been proven |
|---|---|---|
| BurCore (API 1.0.0) | The order of damage and the shared boss lifecycle | Original JAR on a simulated server: alone and together with the others. Damage is the same with and without BurCore |
| BurPath | Damage multipliers per path (`burpath:<path>`) | Same |
| BurEnchant | Damage multipliers per enchantment, books in structure chests and as rewards | Same. BurEnchant itself ignores some of its `rarity-weights` |
| Akashic | Damage multipliers per weapon, weapons as rewards | Same |
| WorldGuard | Three region flags | Only compiled against the original API. **Never run together with WorldGuard** |
| PlaceholderAPI | Placeholders `%burfinal_...%` | The content of every placeholder is tested. Registering them with the original PlaceholderAPI is not |
| Vault | - | **Not available.** Money can be given through `rewards.commands` |
| ResourcePackManager | Recognizes a merged pack that contains the models of BurFinal ([how to set it up](RESOURCE-PACK.md#2-installing-the-pack)) | With simulated files. **Never run together with ResourcePackManager** |

"Simulated server" means MockBukkit: the plugin and the JARs are real, but Minecraft is simulated. That proves that the plugins call each other correctly, not
that everything feels right in the game.

## World generation

- The BurFinal worlds are separate from all others, so they do not clash with Terralith, Terra, or other datapacks for the vanilla Overworld.
- All names use `burfinal:`. No Minecraft file is replaced.
- Minecraft's own structures (villages, strongholds, and so on) do not appear in the BurFinal worlds.
