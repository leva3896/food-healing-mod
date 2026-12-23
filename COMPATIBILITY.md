# Compatibility and limitations in 4.0.0

[日本語](COMPATIBILITY_ja.md)

[Player guide](README.md) · [Build references](BUILD.md)

Playing requires Minecraft 1.20.1, the matching Forge loader and Java 17. The table covers selected checks during 4.0.0 development and earlier tests carried forward. Other mods are optional. Coverage varies by recipe, weapon and pack version. Back up your save and install each optional mod's own dependencies.

### Protect your save — two attacks are outside support

**Do not throw Infinity Trident or attack with World Destroyer.** In a pack with Re-Avaritia 1.3.9.8, Apothic Attributes 1.3.7 and No-Sugar 1.9.1, external damage processing produced infinite damage. Players and mobs could save invalid absorption (`NaN`), even just after a totem activated. This happened without FHR and with Supremacy both off and on.

- **Before playing**, save and exit. Shut down a dedicated server cleanly. Back up the whole world, including player data, plus the configuration and matching mods. Keep that backup separate.
- **If affected**, stop playing and keep the suspect save separate. Restore a known-good backup from before the hit into a fresh location. Check health, absorption and inventory with the same mod versions before resuming.

FHR prevents invalid values from feeding Pursuit and Life Steal. It cannot automatically repair saved values or recover lost absorption. This exclusion covers only these two actions in the tested setup.

For the throw, a very large finite value from Re-Avaritia overflowed during resistance calculations in Apothic Attributes. For World Destroyer, No-Sugar set damage to infinity during hurt processing. Melee hits with Infinity Trident did not show this symptom in the comparison. The tests do not establish safety for other versions or for individual mods in isolation.

[Install and upgrade](INSTALL.md) · [Known issues and recovery](KNOWN_ISSUES.md)

## Versions and selected paths

| Version | Scope and limits |
| --- | --- |
| Minecraft 1.20.1 · Forge 47.4.20 · Java 17 | Client, dedicated server, joins, world copies, food and skills. Use identical FHR files on all endpoints. |
| Overflowing Bars 8.0.1 + Puzzles Lib 8.1.33 · Colorful Hearts 4.3.16 | Selected SP and HP displays. Change numeric HP separately from hearts. |
| FastWorkbench 8.0.4 · Fuel Goes Here 1.0.1 | Personal and workbench food output, payment and remainders. Furnace bonuses follow actual transfers. Recipe XP is awarded once. |
| ATM9 · Forge 47.4.0 · Mekanism 10.4.15.75 | Selected joins, food, motion, smelting, saves and re-entry. A native failure during language or resource reload also occurred without FHR. Back up first and avoid in-session reloads. |
| ATM9 Expert · Forge 47.4.10 · Mekanism 10.4.16.80 | Startup, furnace, crafting, save, join and dodge paths. The server can correct position on the first dodge. Pack recipes differ. |
| TaCZ 1.1.8 / 1.2.0-hotfix · TACZ Turrets 4.2.0 / 4.3.0 / 4.4.1 | The first two pairs use the corresponding gun version. Turrets 4.4.1 uses 1.2.0-hotfix in the tested path. Headshot detection stays intact. Representative ammo, split damage and ownership checks vary by version. |
| Apotheosis Modern Ragnarok 8.0.0 · GunsmithLib 7.0.1 | Selected normal and magic projectiles. Old resources and loot definitions remain a migration risk. |
| Apotheosis 7.4.8 · Apothic Attributes 1.3.7 · Placebo 8.6.3 · Patchouli 85 · Curios 5.14.1 | Independent criticals can multiply with FHR. Armor and Heroics cases were sampled. Extra damage-source tags did not always apply, even without FHR. |
| Fantasy Ending 2.7.20 · EndingLibrary 2.1.19fix · The Trial Monolith 1.4.9 | Selected special hits and defensive paths only. Scripted death, direct HP changes and target immunity need individual handling. |
| Draconic Evolution 3.1.2.621 · Twilight Forest 4.3.2508 · Hyperlink 1201.2.4 | Selected boss, Lich shield and terminal damage paths. A controlled Chaos Guardian charge is distinct from natural AI contact, which is unconfirmed. |
| L2 Hostility 2.5.19 · L2 Library 2.5.3 · L2 Complements 2.6.1 · Sophisticated Core 1.3.37.1868 | Optional integration APIs. Eligibility depends on loaded versions and native hooks. |
| Botany Pots 13.0.43 · Tiers 6.0.2 · Ore Planting 7.22.0 · Botany Trees 9.0.20 · Bookshelf 20.2.13 | Selected plain, hopper and higher-tier pots. Tiers reports 6.0.1 internally on the tested 6.0.2 file. Missing companion ores can prevent recipe registration. |
| Easy Mob Farm 10.10.0 · Pam’s HarvestCraft 2 Trees 1.0.2 | Accepted drops after filtering and supported tree or fruit paths. Optional loot definitions depend on their source mods. |
| Farmer’s Delight 1.3.4 · Corn Delight 1.1.6 · Delightful 3.7.1 · Mekanism Delight 1.1.3 | Selected recipes, servings, containers and pending quantities. Each served portion needs its own required container. |

## Cooking

Representative recipes used either a shared pot or a mod-specific completion or serving path in these versions.

Pineapple Delight 1.1.4 · Cuisine Delight 1.1.20 · Mexican’s Delight 1.3.0 · Casualness Delight 0.4n · Coffee Delight 1.5-Fix · Cultural Delights 0.16.7 · Brewin’ and Chewin’ 3.2.1 · Extra Delight (unofficial) 1.1.6 · Fast Food Delight (unofficial) 1.0.4 · Barbeque’s Delight 1.0.6 · Farmer’s Respite 2.1.2 · Lycanite Delight 0.4.0

Some Assembly Required 4.2.3 keeps the native count on assemblies with removable ingredients to prevent duplication. Unresolved serving size or container requirements can prevent extra portions.

## Industrial machines

These versions were examined at the output-handler level. Registered IDs include non-producing blocks and parts of larger structures. Production units group members of one structure together. A multiplier cannot create output without an original result.

| Mod ID | File version | IDs | Production units |
| --- | --- | --- | --- |
| `ame_cognition` | 1.0.1 | 3 | 3 |
| `ame_dynamics` | 1.0.2 | 6 | 6 |
| `ame_the_valine` | 1.0.0 | 1 | 1 |
| `astral_mekanism` | 1.7.17 | 208 | 172 |
| `compactmekanismmachines` | 0.1.9 | 13 | 13 |
| `compactmekanismmachinesplus` | 0.4.1 | 3 | 3 |
| `emextras` | 1.3.8 | 52 | 44 |
| `evolvedmekanism` | 1.2.1-fix4 | 132 | 63 |
| `heavy_water_separator` | 1.0.0 | 1 | 1 |
| `mekanism` | 10.4.16.80 | 158 | 74 |
| `mekanism_extras` | 1.20.1-1.4.6 | 90 | 38 |
| `mekanismelements` | 2.3 | 4 | 4 |
| `mekanismgenerators` | 10.4.16.80 | 24 | 9 |
| `morethermalevaporation` | 2.8.1 | 20 | 10 |
| `mwgr` | 1201-1.1.7 | 2 | 2 |

Among 468 separate supplementary-supply cases, 166 increased output and 302 had no original supply. This was a handler survey with selected live recipes. Displays, storage, transfers, simulation and waste heat are excluded. Check formation, capacity and changes in port order before upgrading.

For old machine balances, the original registration order, owning member and lane must agree. Ambiguous balances stay pending. FHR cannot undo past deliveries to another lane. Stop transport, record the machine and its lanes, free space on an identical copy and compare again after a restart.

[Licenses for mods and referenced data](THIRD_PARTY_NOTICES.md)
