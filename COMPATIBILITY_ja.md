# 4.0.0の連携と制約

[English](COMPATIBILITY.md)

[プレイヤーガイド](README_ja.md) · [ビルド時の参照版](BUILD_ja.md)

プレイに必要なのはMinecraft 1.20.1、対応ForgeとJava 17です。表は4.0.0の開発中と従来版からの継承試験で確認した組み合わせです。各MODは任意で、全レシピ、全武器、全パック版の互換性は未確認です。更新前にセーブを複製し、各MODに必要な依存関係をそろえてください。

### セーブ保護のため、この2操作は動作保証対象外です

**Infinity Tridentを投げないでください。World Destroyerで攻撃しないでください。** Re-Avaritia 1.3.9.8、Apothic Attributes 1.3.7、No-Sugar 1.9.1を含む構成で、外部MODの被弾処理からダメージが無限大になり、プレイヤーやモブの吸収体力が無効な値（`NaN`）のまま保存されました。トーテム発動直後にも起きます。FHRなし、闘覇OFF、闘覇ONのすべてで再現しました。

- **開始前**にワールドを保存して終了し、サーバーなら正常停止します。ワールド全体（プレイヤーデータを含む）、設定、使用中のMOD一式を別の場所へ複製し、元のバックアップを保管します。
- **異常が疑われたら**プレイを止め、問題のデータを別に保全してください。攻撃前の正常なバックアップ一式を新しい場所へ復元し、同じ構成で体力・吸収体力・所持品を確認してから再開します。

FHRは異常値を追撃と吸血の計算に使わないよう対策しています。保存済みの異常値や失われた吸収体力は自動修復できません。今回の除外はこの構成での2操作に限ります。

投擲ではRe-Avaritiaの極めて大きな有限値が、Apothic Attributesの耐性計算の途中で上限を超えました。World DestroyerではNo-Sugarの被弾処理が無限大を設定しました。Infinity Tridentの近接対照ではこの症状を観測していません。各MODを単独で導入した場合や、別の版の安全性は判定していません。

[導入・更新手順](INSTALL_ja.md) · [既知の問題と復元](KNOWN_ISSUES_ja.md)

## 対応版と代表経路

| 確認版 | 範囲と制限 |
| --- | --- |
| Minecraft 1.20.1 · Forge 47.4.20 · Java 17 | クライアント、専用サーバー、参加、セーブ複製、食事と取得。FHRは両端で同じファイルを使用。 |
| Overflowing Bars 8.0.1 + Puzzles Lib 8.1.33 · Colorful Hearts 4.3.16 | SPとHPの代表表示。HP数値とハートは別々に調整可能。 |
| FastWorkbench 8.0.4 · Fuel Goes Here 1.0.1 | 個人と作業台の食料生産、支払い、残り容器。かまどの追加分は実際の移動数に従い、レシピ経験値は1回。 |
| ATM9 · Forge 47.4.0 · Mekanism 10.4.15.75 | 参加、食事、移動、精錬、保存、再参加の代表条件。言語・リソース再読込時のネイティブ停止はFHRなしでも再現。事前保存とプレイ中の再読込回避を推奨。 |
| ATM9 Expert · Forge 47.4.10 · Mekanism 10.4.16.80 | 起動、かまど、クラフト、保存、参加、回避。最初の回避で位置補正が起きる場合あり。通常版とレシピが異なる。 |
| TaCZ 1.1.8 / 1.2.0-hotfix · TACZ Turrets 4.2.0 / 4.3.0 / 4.4.1 | 先頭2組は順に対応し、4.4.1は1.2.0-hotfixでの該当経路。頭部判定を維持。節弾、分割ダメージ、所有権は版別の代表条件。 |
| Apotheosis Modern Ragnarok 8.0.0 · GunsmithLib 7.0.1 | 通常弾と魔法弾の代表経路。古い資源・戦利品定義の移行には未解決事項あり。 |
| Apotheosis 7.4.8 · Apothic Attributes 1.3.7 · Placebo 8.6.3 · Patchouli 85 · Curios 5.14.1 | 独自会心とFHR会心は重なり得る。防具と火事場の代表条件を確認。追加ダメージタグが反映されない例はFHRなしでも発生。 |
| Fantasy Ending 2.7.20 · EndingLibrary 2.1.19fix · The Trial Monolith 1.4.9 | 個別の特殊攻撃と防御経路。強制死亡、HP直接変更、対象側の無敵は個別対応が必要。 |
| Draconic Evolution 3.1.2.621 · Twilight Forest 4.3.2508 · Hyperlink 1201.2.4 | ボス、リッチの盾、死亡処理の代表経路。制御した突進は確認済み。カオスガーディアンの自然AIによる同一次元での接触成立は未確認。 |
| L2 Hostility 2.5.19 · L2 Library 2.5.3 · L2 Complements 2.6.1 · Sophisticated Core 1.3.37.1868 | 任意連携の参照版。導入版と元MODが通る処理によって適用可否が変わる。 |
| Botany Pots 13.0.43 · Tiers 6.0.2 · Ore Planting 7.22.0 · Botany Trees 9.0.20 · Bookshelf 20.2.13 | 通常・ホッパー・上位鉢の代表作物。Tiersの検証ファイルは6.0.2で内部表示6.0.1。連携先の鉱石がなければレシピが登録されない場合あり。 |
| Easy Mob Farm 10.10.0 · Pam’s HarvestCraft 2 Trees 1.0.2 | フィルター適用後の確定ドロップと対応樹木・果実の経路。任意の戦利品定義は連携先の導入に依存。 |
| Farmer’s Delight 1.3.4 · Corn Delight 1.1.6 · Delightful 3.7.1 · Mekanism Delight 1.1.3 | 代表レシピ、取り分、容器、保留数。必要な容器は1食ごとに消費。 |

## 料理

次の各版では、共通鍋または固有の完成・取り分け経路で代表的な増産を確認しました。

Pineapple Delight 1.1.4 · Cuisine Delight 1.1.20 · Mexican’s Delight 1.3.0 · Casualness Delight 0.4n · Coffee Delight 1.5-Fix · Cultural Delights 0.16.7 · Brewin’ and Chewin’ 3.2.1 · Extra Delight (unofficial) 1.1.6 · Fast Food Delight (unofficial) 1.0.4 · Barbeque’s Delight 1.0.6 · Farmer’s Respite 2.1.2 · Lycanite Delight 0.4.0

Some Assembly Required 4.2.3の具材を戻せる独自組立は、具材の複製を防ぐため元の個数を維持します。液体1杯の量や必要容器を判別できない経路では増産を見送ります。

## 工業設備

下表は出力処理を調べた版です。登録ID数には生産しない設備や構造の一部も含みます。独立した生産単位は構造をまとめて数えます。元の生産結果がない場合、倍率は出力を作りません。

| MOD ID | 検証ファイル版 | 登録ID | 生産単位 |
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

追加供給は別に調べた468組中166組で数量増加を確認し、302組では元の供給が成立しませんでした。任意の工場を全レシピで運転した試験ではありません。表示、貯蔵、搬出、模擬処理、廃熱は対象外です。構造の形成状態や容量、版による出力順の変更にも注意してください。

残高のある機械では、元の登録順、所有メンバー、列を照合します。一意に決まらない場合は保留し、別の空き枠へ振り替えません。過去にすでに移った品の逆移送も行いません。搬送を止めて機械と各列の中身を記録し、同じ構成の複製で空きを作って再起動後も確認してください。

[各MODと参照データの権利](THIRD_PARTY_NOTICES.md)
