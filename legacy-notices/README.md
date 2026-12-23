# 旧版に関する補足表示　Historical distribution notices

過去の Food Healing RPG のソースツリーに含まれた第三者の著作物について、入手元、著作者情報、個別の許諾条件をお知らせします。この補足は過去の配布物の権利を変更しません。4.0.0 の独自部分への MIT License を以下の第三者の著作物に適用するものでもありません。

These notices identify third-party works that appeared in earlier Food Healing RPG source trees. They preserve separate ownership and terms. They do not change the licenses of previous releases or extend the MIT grant for original FHR 4.0.0 work to third-party material. This notice does not include third-party software or game artwork.

旧版を取得した方向けの補足です。今後の推奨版は正式公開後の4.0.0です。旧版の再配布は推奨しません。互換性の検証用に取り込んだTaCZ本体とTrial Monolith由来のファイルが意図せず旧GitHubツリーに含まれました。対象ファイルと許諾条件を以下に示します。すべての配布経路について非営利性や追加許諾を確認済みとするものではありません。

This notice is for recipients of earlier versions. We recommend 4.0.0 once released and discourage redistribution of old versions. TaCZ and files derived from Trial Monolith were included unintentionally in earlier GitHub trees during compatibility testing. The terms below apply to the respective materials. We make no blanket claim of noncommercial use or additional permission across distribution channels.

## 対象となる旧参照 / Where these notices apply

| 旧参照 / Historical refs | 対象ファイル / Material at the reviewed tips |
|---|---|
| `v2.2.3`, `v2.2.4`, `v2.2.5`, `backup-pre-2.2.5`, `backup-v2.2.3` | TaCZ, The Trial Monolith, Gradle Wrapper, previous Guts texture |
| `backup-v1.9.0`, `v2.0.0`, `codex/release-v3.0.0`, `main` at `c4a3c45` | Gradle Wrapper, previous Guts texture |
| `master` at the time of review | Gradle Wrapper |

2026年12月22日の公開状態を基準に、当該ファイルが含まれる旧コミットの複製にも案内します。ひな形は各版の由来に応じて下記Forge欄を参照してください。既に取得したアーカイブや旧タグの内容は更新されません。旧版を保管する際はこの案内と `terms/` の原文を一緒に保管してください。権利条件を確認できない旧素材の再配布はお控えください。

The table describes the public snapshots reviewed on 22 December 2026. The notices also apply to earlier copies containing the listed material. See the Forge section for template-specific terms. Previously downloaded archives and old tags do not change. Keep these notices and the `terms/` files with the affected copy. Do not assume permission to redistribute historical assets.

[TaCZのソースとビルド用ファイル / TaCZ source and build files](SOURCE.md)

## Timeless and Classics Zero 1.1.7-hotfix2 for Minecraft 1.20.1

**Serene Wave Studio | Timeless Squad** · [Original release](https://modrinth.com/mod/timeless-and-classics-zero/version/1.1.7-hotfix2) · [License split](https://github.com/MCModderAnchor/TACZ/blob/1be4e921f49ed6bd1832359d50e0d428b221bebb/readme.md) · **[コードとビルド手順の入手先 / Source and build files](SOURCE.md)**

旧 `libs/tacz-1.20.1.jar` は公式配布ファイルと同一です。過去の v2.2.3、v2.2.4、v2.2.5 と同時期の一部バックアップ参照で確認しました。コードは [GNU GPL v3](terms/TaCZ-GPL-3.0.txt)、素材は [CC BY-NC-ND 4.0](https://creativecommons.org/licenses/by-nc-nd/4.0/legalcode.ja) の別条件です。素材を変更していません。素材の共有には非営利、帰属表示、改変素材の共有禁止などが適用されます。各許諾文にある免責、権利表示、配布条件を保持してください。

The historic file `libs/tacz-1.20.1.jar` matched the original distribution byte for byte. It appeared in the v2.2.3, v2.2.4 and v2.2.5 trees and related backups. Code is under the [GNU GPL v3](terms/TaCZ-GPL-3.0.txt). The assets are unmodified and separately licensed under [CC BY-NC-ND 4.0](https://creativecommons.org/licenses/by-nc-nd/4.0/legalcode.en). Credit the authors, retain the notices and disclaimers, use the assets only for noncommercial purposes under that license and do not share adapted assets. See the linked legal terms for the full conditions.

**コードの通知 / Code notice.** コードの複製・再配布には同梱のGPLv3本文を参照し、原著作権、ライセンス、無保証の表示を保持してください。旧ファイルと一致する上流版への変更はありません。ソース提供の案内は [SOURCE.md](SOURCE.md) にあります。

Retain the original copyright, licensing and no-warranty notices for the code. The code was distributed without modification in the identified copy. See the [full license, including sections 15 and 16](terms/TaCZ-GPL-3.0.txt) for the warranty disclaimer and limitation of liability and [SOURCE.md](SOURCE.md) for the source.

**素材について / Assets.** 当時の各配布経路の収益・対価等は全件確認できていません。素材の商用利用や改変物の共有を許可する追加の権利をFHRから付与することはありません。

The commercial context of each historical distribution has not been established. FHR grants no additional rights to commercial use or sharing of adaptations of the assets.

### 内包ライブラリ / Libraries within that file

| Component | Attribution | License and notices |
|---|---|---|
| Apache Commons Math 3.6.1 | Copyright 2001-2016 The Apache Software Foundation | [License](terms/commons-math3-3.6.1-LICENSE.txt) · [NOTICE](terms/commons-math3-3.6.1-NOTICE.txt) |
| Apache Commons BCEL 6.6.1 | Copyright 2004-2022 The Apache Software Foundation | [License](terms/bcel-6.6.1-LICENSE.txt) · [NOTICE](terms/bcel-6.6.1-NOTICE.txt) |
| MixinExtras Forge and MixinExtras 0.3.6 | Copyright (c) 2022-present LlamaLad7 | [MIT](terms/MixinExtras-0.3.6-MIT.txt) · [Upstream](https://github.com/LlamaLad7/MixinExtras/tree/0.3.6) |
| LuaJ core and jse 3.0.8-figura | Copyright (c) 2007 LuaJ. All rights reserved. | [MIT](terms/LuaJ-3.0.8-figura-MIT.txt) · [Upstream](https://github.com/FiguraMC/luaj/tree/3.0.8-figura) |

## The Trial Monolith 1.20.1-Forge-1.2.8

**Copyright (c) 2026 粉みかん** · [MIT License and disclaimer](terms/Trial-Monolith-MIT.txt) · [Release](https://github.com/kosianodanngoo/TheTrialMonolith/releases/tag/1.20.1-Forge-1.2.8) · [Source](https://github.com/kosianodanngoo/TheTrialMonolith/tree/4f786e827e12e7a6b969bd5ad6cda4f8acfc4fab)

上記の旧参照で `tmp_monolith/` に含まれた展開ファイル、および解析テキスト中の同作由来の部分について、原著作者の表示と許諾文を補足します。マニフェストの改行に差があります。複製または重要な部分には上記の著作権表示と許諾文を保持してください。

This attribution covers the extracted files in the historical `tmp_monolith/` directory and any material from the work reproduced in the analysis files there. The manifest has different line endings. Retain the copyright and permission notices in copies or substantial portions of the software.

## Gradle and Forge

- **Gradle Wrapper 7.1.1** · Copyright 2007 the original author or authors. [Original header](https://github.com/gradle/gradle/blob/v7.1.1/subprojects/wrapper/src/main/java/org/gradle/wrapper/GradleWrapperMain.java) · [Gradle license and component notices](terms/Gradle-7.1.1.txt) · [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0)
- **Gradle launcher `gradlew.bat`** · Copyright 2015 the original author or authors. The script retains its Apache License 2.0 notice. The former Wrapper JAR matched the published [7.1.1 checksum](https://services.gradle.org/distributions/gradle-7.1.1-wrapper.jar.sha256). This is distinct from the version of Gradle it launches.
- **Minecraft Forge** · [Forge 1.20.1](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html) · [MDK license and exceptions](terms/Forge-MDK-LICENSE.txt) · [Credits](terms/Forge-MDK-CREDITS.txt). FHR adapted build settings, dependencies, resource expansion and packaging. These 47.4.20 references apply where that template is used. Earlier revisions retain the terms applicable to their actual inputs.

旧Wrapperと起動スクリプトの表示年は異なります。Gradle配布物の前提条件を全てWrapper単体に帰属させるものではありません。Forgeのビルドひな形については依存関係、設定、資源展開、梱包をFHR向けに変更しました。旧版の由来が違う箇所にはその版の条件が適用されます。

**旧ビルド部品の取得先 / Historical build components**

- `gradle/wrapper/gradle-wrapper.jar` · [Gradle 7.1.1 original](https://github.com/gradle/gradle/blob/v7.1.1/gradle/wrapper/gradle-wrapper.jar) · [Upstream distribution terms](https://github.com/gradle/gradle/blob/v7.1.1/LICENSE) · [Apache 2.0 text and original notices](terms/Gradle-7.1.1.txt). SHA-256 `33ad4583fd7ee156f533778736fa1b4940bd83b433934d1cc4e9f608e99a6a89`.
- 旧Wrapper単体に独立したNOTICEは見当たりません。適用のある表示は保持してください。Forgeの条件は各版で用いたMDKに従います。4.0.0の参照版は47.4.20です。過去の全版にこの版の条件を一律適用しません。
- No standalone NOTICE was identified inside the historical Wrapper JAR. Preserve any applicable notices. For Forge templates, use the terms of the actual MDK revision in each case. The accompanying 47.4.20 texts identify the FHR 4.0.0 reference version.

## Minecraft

一部旧版の `assets/foodhealing/textures/mob_effect/guts.png` は Minecraft Java Edition 1.20.1 の `instant_health.png` と同じ内容でした。旧画像にFHRのMIT許諾は及びません。4.0.0では独自制作のハートと盾を使用します。

The Guts icon in certain historical files was identical to the Instant Health texture in Minecraft Java Edition 1.20.1. No rights to that game artwork are granted under FHR's MIT License. FHR 4.0.0 uses original heart-and-shield artwork. [Minecraft EULA](https://www.minecraft.net/en-us/eula) · [Minecraft Usage Guidelines](https://www.minecraft.net/en-us/usage-guidelines)

旧版の `guts.png` はゲーム内の `assets/minecraft/textures/mob_effect/instant_health.png` と全210バイトが一致します。この画像はMojang／Microsoft側のゲーム素材であり、FHRによる旧画像の再許諾はありません。旧画像の使用・再共有の権利が確認できなければ、旧画像を含む複製の公開を控えてください。4.0.0の独自の絵は別の作品です。

The historical 210-byte file matched `assets/minecraft/textures/mob_effect/instant_health.png` from Minecraft Java Edition 1.20.1. The game artwork is subject to Mojang/Microsoft's terms. Do not republish copies containing that image without a basis for doing so. The original FHR heart-and-shield artwork in 4.0.0 is separate.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
