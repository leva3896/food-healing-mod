# Known issues and recovery in 4.0.0

[日本語](KNOWN_ISSUES_ja.md)

### Protect your save — two attacks are outside support

**Do not throw Infinity Trident or attack with World Destroyer.** In a pack with Re-Avaritia 1.3.9.8, Apothic Attributes 1.3.7 and No-Sugar 1.9.1, external damage processing produced infinite damage. Players and mobs could save invalid absorption (`NaN`), even just after a totem activated. This happened without FHR and with Supremacy both off and on.

- **Before playing**, save and exit. Shut down a dedicated server cleanly. Back up the whole world, including player data, plus the configuration and matching mods. Keep that backup separate.
- **If affected**, stop playing and keep the suspect save separate. Restore a known-good backup from before the hit into a fresh location. Check health, absorption and inventory with the same mod versions before resuming.

FHR prevents invalid values from feeding Pursuit and Life Steal. It cannot automatically repair saved values or recover lost absorption. This exclusion covers only these two actions in the tested setup.

For the throw, a very large finite value from Re-Avaritia overflowed during resistance calculations in Apothic Attributes. For World Destroyer, No-Sugar set damage to infinity during hurt processing. Melee hits with Infinity Trident did not show this symptom in the comparison. The tests do not establish safety for other versions or for individual mods in isolation.

Reloading a save sometimes reset absorption to zero. That did not restore the original amount. The frequency of these saves is unknown. Avoid removing FHR, editing NBT or overwriting individual files as recovery methods. If there is no clean backup, preserve the original and consult the world administrator.

## Other limits

| Condition | Symptom and guidance |
|---|---|
| Roll and ATM9 Expert | A roll can slow for about 0.4 seconds. The server may correct the first dodge in ATM9 Expert. Try it somewhere safe. |
| Standard ATM9 | A native failure during language or resource reload was also reproduced without FHR. The cause remains open. Avoid reloading in an important world. Save and quit first. |
| Older machines | Bonus output with an unknown destination stays pending. Preserve the original layout and output slots. Check a backup copy. |
| Display | Some English status text is truncated on locked rows at 960×540 and GUI scale 2. Hover the row to see details. |
| Packs and integrations | The tested S3 configuration has not been matched to the latest active pack. Coverage is limited for recipes, bosses, capacities and rendering setups. |

[Installation](INSTALL.md) · [Compatibility](COMPATIBILITY.md) · [Player guide and issue reports](README.md)

[Scope of the license and third-party terms](LICENSE-NOTICE.md)
