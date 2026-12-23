# Installing or upgrading to 4.0.0

[日本語](INSTALL_ja.md)

### Protect your save — two attacks are outside support

**Do not throw Infinity Trident or attack with World Destroyer.** In a pack with Re-Avaritia 1.3.9.8, Apothic Attributes 1.3.7 and No-Sugar 1.9.1, external damage processing produced infinite damage. Players and mobs could save invalid absorption (`NaN`), even just after a totem activated. This happened without FHR and with Supremacy both off and on.

- **Before playing**, save and exit. Shut down a dedicated server cleanly. Back up the whole world, including player data, plus the configuration and matching mods. Keep that backup separate.
- **If affected**, stop playing and keep the suspect save separate. Restore a known-good backup from before the hit into a fresh location. Check health, absorption and inventory with the same mod versions before resuming.

FHR prevents invalid values from feeding Pursuit and Life Steal. It cannot automatically repair saved values or recover lost absorption. This exclusion covers only these two actions in the tested setup.

## New installation

1. Use a dedicated Minecraft Java Edition 1.20.1 profile with Forge 47.4.20 and Java 17. Start with a new world.
2. Close the game and server. Place one copy of `Food-Healing-RPG v4.0.0.jar` in `mods`. Keep older versions out of that profile. Match the file and network protocol 17 on the client and server. Do not install a source archive or review ZIP.
3. Check for `foodhealing` 4.0.0 in the Mods screen. By default, press S in the inventory to open Shokugi, then check eating, HP and SP. In the world, S moves backward. Optional integrations remain optional.

## Upgrading from an earlier world

Keep a complete backup. On the copy, record SP, skill levels, settings and outstanding products before changing versions. Pause external transport. Join, inspect your balance, save, restart and compare again before moving equipment.

When migrating applicable 3.1.0 saves, **Immovable Mastery, Pursuit Mastery, Root, True Root, Heroics and True Heroics** move to Advanced Food Skills. Old ranks are reset and their old cost is refunded once when validated. Buy them again at the new prices after unlocking the tabs. Previously owned Purification skills and unrelated progress carry over. If migration is pending, preserve the copy and review the original data before making purchases. To roll back, restore the entire pre-upgrade backup.

**Keep older machines, their locations and output slots intact.** Pause transport, free space at the original destination, reload and check the balance. If the destination is unknown, preserve the copy and avoid dismantling or merging saves. Never open a converted save with an older version.

[Player guide](README.md) · [Known issues](KNOWN_ISSUES.md) · [Compatibility](COMPATIBILITY.md)

## Verify the file

`Food-Healing-RPG v4.0.0.jar` · 1,265,387 bytes · SHA-256 `2c9b31abc1293fa7763998536cb01780e778d7d54902990513e2708a0c2cd3c0`

Check for `foodhealing`, `4.0.0` and `MIT` in the Forge mod list. [License scope](LICENSE-NOTICE.md)
