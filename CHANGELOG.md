# Change history

[日本語](CHANGELOG_ja.md)

[Player guide](README.md) · [Tested versions](COMPATIBILITY.md)

## 4.0.0 · Monster Hunter Update

### Protect your save — two attacks are outside support

**Do not throw Infinity Trident or attack with World Destroyer.** In a pack with Re-Avaritia 1.3.9.8, Apothic Attributes 1.3.7 and No-Sugar 1.9.1, external damage processing produced infinite damage. Players and mobs could save invalid absorption (`NaN`), even just after a totem activated. This happened without FHR and with Supremacy both off and on.

- **Before playing**, save and exit. Shut down a dedicated server cleanly. Back up the whole world, including player data, plus the configuration and matching mods. Keep that backup separate.
- **If affected**, stop playing and keep the suspect save separate. Restore a known-good backup from before the hit into a fresh location. Check health, absorption and inventory with the same mod versions before resuming.

FHR prevents invalid values from feeding Pursuit and Life Steal. It cannot automatically repair saved values or recover lost absorption. This exclusion covers only these two actions in the tested setup.

### Added

- Tap sprint while moving for a roll or directional step. Link a second dodge in the final three ticks or keep moving to sprint. Switch Dodge Action off in Settings to use ordinary sprint input.
- Shields block from their first tick. A timely, valid block starts sustained just guards, including protection against standard axe disabling on that hit.
- The skill screen now offers 21 regular skills, 7 base stats, 11 advanced stats and 23 advanced food skills. Fast Eating II, Gluttony, Supremacy, Evade Window and Mass Production Mastery expand meal, attack, dodge and output options.
- Supported pots, farms, cooking stations and industrial machines can benefit from shared upgrades. Check personal pending food with `/foodhealing food` and collect it with `/foodhealing food claim`.

### Changed

- Armor Mastery, Kongo and Break Realm Mastery unlock both advanced tabs for a combined 90 SP. Purification and its upgrades require this unlock for new purchases.
- Head hits provide weak-point information. FHR criticals start at 0% chance and 1.25× on success. Bonuses beyond 100 points multiply critical damage. Removed the vanilla falling melee bonus and the native headshot multiplier on supported TaCZ paths. Separate effects such as bow criticals remain.
- Rolls and steps use joint animation, skin and equipment handling, and a gradual return to movement. Personal dodge preferences survive a reconnect.

### Fixes and compatibility

- Furnace results keep the native payment and XP sequence with Fuel Goes Here. FastWorkbench 8.0.4 grants supported food bonuses once on a paid transfer, including personal crafting.
- Preserved version checks for optional integrations. Adjusted combat callbacks and boss-specific protection. Supported split gun hits share the critical decision. Invalid damage cannot start the affected extra-hit and recovery calculations.
- Improved pending product recovery after reload. Ambiguous old lanes retain their quantities. This does not reverse past deliveries.

### Save impact and limits

- Update server and clients together to protocol 17. The save schema remains 6 with AdvancedSkillsVersion 1. Keep a stopped backup and test a copy.
- Eligible older saves receive a one-time refund at old prices for Immovable Mastery, Pursuit Mastery, Root, True Root, Heroics and True Heroics. Repurchase the reset ranks after unlocking Advanced Food Skills. Previously acquired Purification skills carry over.
- A brief slowdown during a roll, server correction on the first ATM9 Expert dodge and a native reload failure in standard ATM9 remain open. [Install and upgrade](INSTALL.md) · [Known issues and recovery](KNOWN_ISSUES.md)

## 3.1.0 · Changes carried into this source update

The following work from the 3.1.0 development line is included in this source update. Its historical unlock rules and prices do not apply to 4.0.0.

- Added first-join key guidance, independent SP and numeric HP displays and settings for the Prototype Machine Crossbow. Improved full-auto behavior, ammunition and projectile ownership checks.
- Server-side purchase and toggle handling verifies connection, sender and request format. Stale requests from an earlier connection are rejected. Progress and tutorial state are kept per player.
- Extended Break Realm Mastery and supported boss defenses with per-attack and ownership checks. Kept TaCZ turret owner eligibility separate from permission to operate. Corrected the startup path for the Fumetsu integration.
- Preserved optional HUD and combat integrations, including Overflowing Bars and selected Apotheosis paths. Extra damage-source tags and some older Ragnarok data remain limited. Back up saves before migrating to the newer skill categories.

## License and distribution

The [MIT License](LICENSE) covers the original work. The Guts effect now has an original red heart with a gold shield. This visual update leaves the activation conditions, duration and protection unchanged. Forge shows MIT in the mod list. See [third-party terms](THIRD_PARTY_NOTICES.md) and the [license scope](LICENSE-NOTICE.md).
