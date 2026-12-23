# 4.0.0をソースからビルドする

[English](BUILD.md)

[プレイヤー向け導入手順](README_ja.md)

Windowsで検証しました。JDK 17（検証版17.0.7）、Python 3.10以上（検証版3.12、標準ライブラリのみ）、Gradle用の空き容量と4 GiBのヒープを用意します。`JAVA_HOME` はJDKのルートを指します。以下は `build.gradle` のあるディレクトリでPowerShellから実行します。生成先が既にある場合は新しい作業コピーを使ってください。

## 1. Wrapperを確認

Gitの取得物に `gradle/wrapper/gradle-wrapper.jar` があればそのまま検査できます。JARを含まないソース一式では、[Gradle公式の同一Wrapper](https://github.com/gradle/gradle/blob/v7.1.1/gradle/wrapper/gradle-wrapper.jar) の **Download raw file** を使い、プロジェクト直下の `incoming/gradle-wrapper.jar` として保存します。HTMLを保存しないでください。

起動用JARは7.1.1由来で、実行するGradleは設定ファイルが指定する **8.1.1** です。[公式チェックサム](https://gradle.org/release-checksums/)と[Wrapperの仕組み](https://docs.gradle.org/current/userguide/gradle_wrapper.html)を参照してください。

| Artifact | SHA-256 |
| --- | --- |
| Wrapper JAR 7.1.1 | `33ad4583fd7ee156f533778736fa1b4940bd83b433934d1cc4e9f608e99a6a89` |
| Gradle 8.1.1 bin ZIP | `e111cb9948407e26351227dabce49822fb88c37ee72f1d1582a69c68af2e702f` |

## 2. コンパイル参照をそろえる

直下に `libs` を作成し、下の配布ページから利用条件に従って指定の11ファイルを元の名前で入れます。[参照ハッシュ](build-inputs.sha256)と照合します。いずれも製品には含めません。TaCZのコンパイル参照は1.1.7-hotfix2です。ゲームでの[連携確認版](COMPATIBILITY_ja.md)とは用途が異なります。

| 配布元と必要なファイル名 | ファイルID |
| --- | --- |
| [`Draconic-Evolution-1.20.1-3.1.2.621-universal.jar`](https://www.curseforge.com/minecraft/mc-mods/draconic-evolution/files/6793843) | 6793843 |
| [`EndingLibrary-1.20.1-2.1.19fix-all.jar`](https://www.curseforge.com/minecraft/mc-mods/endinglibrary/files/8292038) | 8292038 |
| [`Mekanism-1.20.1-10.4.16.80.jar`](https://www.curseforge.com/minecraft/mc-mods/mekanism/files/6552911) | 6552911 |
| [`TheTrialMonolith-1.20.1-Forge-1.4.9.jar`](https://www.curseforge.com/minecraft/mc-mods/the-trial-monolith/files/8561617) | 8561617 |
| [`curios-forge-5.14.1+1.20.1.jar`](https://www.curseforge.com/minecraft/mc-mods/curios/files/6418456) | 6418456 |
| [`fantasy_ending-1.20.1-2.7.20-all.jar`](https://www.curseforge.com/minecraft/mc-mods/fantasy-ending/files/7642083) | 7642083 |
| [`l2complements-2.6.1.jar`](https://www.curseforge.com/minecraft/mc-mods/l2-complements/files/7606338) | 7606338 |
| [`l2hostility-2.5.19.jar`](https://www.curseforge.com/minecraft/mc-mods/l2hostility/files/7815389) | 7815389 |
| [`l2library-2.5.3.jar`](https://www.curseforge.com/minecraft/mc-mods/l2library/files/6806000) | 6806000 |
| [`sophisticatedcore-1.20.1-1.3.37.1868.jar`](https://www.curseforge.com/minecraft/mc-mods/sophisticated-core/files/8127149) | 8127149 |
| [`tacz-1.20.1-1.1.7-hotfix2.jar`](https://www.curseforge.com/minecraft/mc-mods/timeless-and-classics-zero/files/7745481) | 7745481 |

## 3. 検査とビルド

Wrapperが未配置の場合だけ次を実行します。補助スクリプトはネットワークを使わず、既存JARを上書きしません。

```powershell
python -B restore_inputs.py --wrapper ".\incoming\gradle-wrapper.jar"
```

一致しないファイルがあれば停止し、正しい版を用意します。検査成功後にビルドしてください。

```powershell
python -B restore_inputs.py
if ($LASTEXITCODE -ne 0) { throw "Check build inputs" }
.\gradlew.bat --no-daemon build stageFormalJar --no-build-cache --console=plain --max-workers=4
if ($LASTEXITCODE -ne 0) { throw "Build failed" }
python -B verify_release.py ".\build\formal\Food-Healing-RPG v4.0.0.jar"
if ($LASTEXITCODE -ne 0) { throw "Review payload differences" }
```

ForgeGradle 6.0.54、MixinGradle 0.7.38、Forge 47.4.20、Minecraft 1.20.1の公式マッピングを使用します。Fantasy EndingとL2の入れ子APIはハッシュ検証後にビルド先で参照します。各ライセンスとMojangの利用条件を守ってください。初回はプラグイン、Gradle、マッピング等の取得にネットワークが必要です。検証では空のプロジェクト、準備済みの外部依存キャッシュ、上のコマンドに `--offline` を追加した条件を使いました。ネットワークからすべて新規取得するビルドは未確認です。

## 4. 出力を確認

`stageFormalJar` は `reobfJar` 後のJARを `build/formal/` に置きます。`Matching product payload True` は634クラスと80件のクラス以外のファイルを含むファイル内容の照合結果です。ファイル名順の各エントリーに対し、名前のUTF-8バイト長（4バイト、ビッグエンディアン）、名前、内容のSHA-256バイト列を連結して再度SHA-256を取ります。ディレクトリエントリーとZIPメタデータを除き、マニフェストは `Implementation-Title` と `Implementation-Timestamp` だけ値を正規化します。親フォルダ名と時刻で変わるためです。

配布ファイル自体の確認には `--exact` を使います。再ビルドで内容が等価でも、バイト単位で異なれば、この厳密検査は失敗します。

```powershell
python -B verify_release.py --exact ".\Food-Healing-RPG v4.0.0.jar"
```

`Food-Healing-RPG v4.0.0.jar` · 1,265,387 bytes · SHA-256 `2c9b31abc1293fa7763998536cb01780e778d7d54902990513e2708a0c2cd3c0`

公開ソースのビルドは製品のコンパイル、リソース処理、難読化変換を行います。開発用の検証コードやワールドは含みません。

全781エントリーのうち714件がファイルで、67件がディレクトリです。検査器はディレクトリ名の集合も別途検証します。正規化したファイル内容のSHA-256は `32107b19069b2e26ea91b566e6c650e6dc0903d133c7161da127e70a062b1919` です。製品入力はJava 446件と資源74件です。JAR生成時にマニフェストとRefmapが作成され、MIT原文・適用範囲・Forgeの原文2件が追加されます。 `LICENSE`、`LICENSE-NOTICE.md`、`LICENSES/Forge-MDK-*.txt` の改行も保持してください。改行の自動変換がある環境では、取得したソースアーカイブのまま照合してください。

[ライセンスと第三者文書](THIRD_PARTY_NOTICES.md) · [ワールドの保護と保証範囲](KNOWN_ISSUES_ja.md)
