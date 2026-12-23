# Food Healing RPG 4.0.0

[日本語](README_ja.md)

Eat to heal, even at full hunger. Each meal also builds Shokugi experience. Spend the skill points you earn on better food, a stronger character, new ways to fight or more productive farms.

[All 62 upgrades](SKILLS.md) · [Tested versions and limits](COMPATIBILITY.md) · [Changes since 3.1.0](CHANGELOG.md) · [Build](BUILD.md) · [Install and upgrade](INSTALL.md) · [Known issues and recovery](KNOWN_ISSUES.md)

### Protect your save — two attacks are outside support

**Do not throw Infinity Trident or attack with World Destroyer.** In a pack with Re-Avaritia 1.3.9.8, Apothic Attributes 1.3.7 and No-Sugar 1.9.1, external damage processing produced infinite damage. Players and mobs could save invalid absorption (`NaN`), even just after a totem activated. This happened without FHR and with Supremacy both off and on.

- **Before playing**, save and exit. Shut down a dedicated server cleanly. Back up the whole world, including player data, plus the configuration and matching mods. Keep that backup separate.
- **If affected**, stop playing and keep the suspect save separate. Restore a known-good backup from before the hit into a fresh location. Check health, absorption and inventory with the same mod versions before resuming.

FHR prevents invalid values from feeding Pursuit and Life Steal. It cannot automatically repair saved values or recover lost absorption. This exclusion covers only these two actions in the tested setup.

## Get started

1. Use **Minecraft Java Edition 1.20.1**, **Forge 47.4.20** and **Java 17**. Back up the complete world, configuration and mod set while stopped. Try an existing world on a separate copy first.
2. Put one `Food-Healing-RPG v4.0.0.jar` in `mods`. Remove earlier FHR versions from this installation. For multiplayer, replace the mod on the dedicated server and **every** client together. Protocol 17 is required. Use the same file even when two builds show the same version.
3. Start the game and eat an apple. With default settings and no bonuses, 4 nutrition restores up to **8 HP** and adds **4 Shokugi XP**. Full hunger still permits eating. Health stops at your current cap.
4. Open your inventory and press **S** by default. In the world that key still moves you backwards. If necessary, rebind **Open skill screen** under Food Healing RPG in Controls.
5. Select **Skills** or **Status**. Hover the left side of a row to see its requirements and effect. Spend SP with the button on the right. Toggle a learned skill where the screen offers ON or OFF.

**Recommended starting settings.** Keep the default food and progression values for the first session. Leave Dodge Action ON to try evasive moves. In **Settings** choose which SP and numeric HP overlays to show. Those displays are local to the client. Turn off overlapping number displays if another HUD already provides them.

## Plan your first 90 SP

The default is **2,000 nutrition units per level and 1 SP per level**. Shokugi XP is separate from Minecraft experience. The server validates purchases and saves each player's progress.

| Tab | Entries | What to try |
| --- | --- | --- |
| Skills | 21 | Fast Eating I halves use time for 10 SP. A further 100 SP buys II, reducing a 32-tick meal to 8 ticks. |
| Status | 7 | Increase defense, maximum HP, recovery or damage. Some stats require an optional mod. |
| Advanced Stats | 11 | Improve critical chance or take Gluttony for +10% nutrition and food XP per rank. Fractional gains carry over separately. |
| Advanced Food Skills | 23 | Combine guard, evasion, ranged and on-hit skills. Supremacy boosts eligible damage and attack speed by 20% and charges one food point per 20 active ticks, saturation first. |

To unlock **both advanced tabs**, finish any save migration and own **Armor Mastery (20 SP), Kongo (50 SP) and Break Realm Mastery (20 SP)**. You can switch them off and keep access. Purification comes **after** this unlock for new purchases. If you spend SP on other upgrades first, allow for their cost too.

## Movement and combat

Hold a movement direction and tap your bound sprint key once. These distances assume level ground with a clear path. Diagonals are normalized. Forward takes priority, then sideways.

| Direction | Move | Blocks | Duration | Tap again to chain |
| --- | --- | --- | --- | --- |
| Forward | Roll | 4.5 | 24 ticks | 21–23 |
| Left or right | Sidestep | 2.5 | 16 ticks | 13–15 |
| Back | Backstep | 3.0 | 16 ticks | 13–15 |

- Count the first tick as 0. Keep moving to sprint at the end, even after releasing sprint. A fresh press in the last three ticks queues one dodge instead. Release movement before the transition to cancel the follow-up. Holding sprint never repeats a dodge. There is no added cooldown.
- Each successful dodge costs one food point, saturation first. Rush II and III waive the applicable sprint and dodge costs. **Settings → Dodge Action → OFF** restores ordinary sprint input without a new FHR dodge. It costs no SP. An accepted move finishes within its existing window.
- Base dodge protection covers ticks 0–5. Evade Window adds six ticks per rank, through tick 35 at rank 5. Protection can outlast the move. Overlapping windows use the later end time.
- **Use** a ready shield to block immediately. A valid block on ticks 0–15 starts a just guard. Keep the shield up for continued just guards. They prevent shield wear, residual damage, knockback and standard axe disabling from that hit. A first block at tick 16 is ordinary without Guard Performance. Direction, available shield and blockability still matter. Guard Performance extends the opening to 20 ticks. Special attacks have individual limits.
- Head hits supply weak-point information. A head hit alone gives no damage bonus. Vanilla falling melee criticals and the extra TaCZ headshot multiplier on supported paths are disabled. Bow criticals and independent mod effects can still apply. FHR starts at **0%** critical chance and **1.25×** damage when a critical occurs. At 100 points it is guaranteed. At 150 points the base critical becomes 1.25 × 1.50 = 1.875×. Weakness Exploit grants 50 points on an eligible weak point.
- Pursuit Mastery adds hits equal to its rank. Latent Beast (Hungry Wolf) doubles the resulting hit count. Life Steal uses actual eligible mob health and absorption loss. Enemy defenses still matter.

## Which production skill do I need?

| Upgrade | What changes |
| --- | --- |
| Food Production Mastery | Doubles eligible food outputs from crafting and cooking. |
| Mass Food Production Mastery | Adds your rank **after** doubling in supported crafting. Adds servings in supported cooking. Pot and mob farm progress scales by `1 + 4 × rank` within processing and output limits. |
| Mass Production Mastery | Multiplies accepted output in supported pots, farms and industrial machines by `1 + rank`. The original recipe, roll and resource costs still apply. |

For example, a one-pie craft gives **4 pies** with doubling and Mass Food Production Mastery rank 2. The preview can still show one. Shared machines use the highest eligible online rank on the server. Ranks from multiple players do not add up. Processing speed and final quantity are separate.

- Check personal prepared food with `/foodhealing food`. Free inventory space, supply any required containers and use `/foodhealing food claim`. Collect the pending batch before requesting another large one.
- For machine overflow, free space in the original output lane and load the machine. Leave old machines, their contents and their configuration intact while migrating. The personal claim command cannot redirect machine balances. An ambiguous old balance can stay on hold indefinitely.
- [Supported integrations](COMPATIBILITY.md) include selected Botany Pots, Easy Mob Farm, Mekanism and cooking paths. Coverage depends on versions, recipes and the actual output handler.

## Upgrading from an earlier world

Keep a complete backup. On the copy, record SP, skill levels, settings and outstanding products before changing versions. Pause external transport. Join, inspect your balance, save, restart and compare again before moving equipment.

When migrating applicable 3.1.0 saves, **Immovable Mastery, Pursuit Mastery, Root, True Root, Heroics and True Heroics** move to Advanced Food Skills. Old ranks are reset and their old cost is refunded once when validated. Buy them again at the new prices after unlocking the tabs. Previously owned Purification skills and unrelated progress carry over. If migration is pending, preserve the copy and review the original data before making purchases. To roll back, restore the entire pre-upgrade backup.

## Known issues and troubleshooting

- [Install and upgrade](INSTALL.md) · [Known issues and recovery](KNOWN_ISSUES.md)
- A roll can slow for around 0.4 seconds. The first dodge in ATM9 Expert can be corrected by the server. A native failure during resource or language reload in regular ATM9 remains under investigation.
- If a client cannot join, check Minecraft, Forge, duplicate files and matching JAR hashes. If a button is disabled, check the prerequisite tooltip, unspent SP, optional mods and migration. At smaller GUI widths, hover the left side to read the full status.
- When reporting an issue, include versions, a minimal reproduction and expected and actual counts. Remove identifiers, local paths and private data. Please keep worlds and unfiltered logs private.

## Source and license

Follow the [build guide](BUILD.md) for the wrapper, compile references, Java 17 and `gradlew.bat --no-daemon build stageFormalJar`. Players only need the mod JAR and its runtime requirements.

`Food-Healing-RPG v4.0.0.jar` · 1,265,387 bytes · SHA-256 `2c9b31abc1293fa7763998536cb01780e778d7d54902990513e2708a0c2cd3c0`

[MIT License](LICENSE) · [Scope](LICENSE-NOTICE.md) · [Third-party terms](THIRD_PARTY_NOTICES.md) · Copyright (c) 2026 Leva

Applies to original work that Leva can license. Third-party material retains its own terms. The new Guts icon, a red heart protected by a gold shield, is original FHR artwork covered by MIT. The skill works as before. Read `META-INF/LICENSE` and `META-INF/LICENSE-NOTICE.md` in the JAR before redistribution.

**Earlier versions** · [Licenses, credits and the former icon](legacy-notices/README.md) · [TaCZ 1.1.7-hotfix2 source and build files](legacy-notices/SOURCE.md)

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
