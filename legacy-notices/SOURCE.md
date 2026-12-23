# 旧TaCZのソース入手先 / Source for the historical TaCZ binary

**[上流の対応版ソースツリー / Versioned source tree](https://github.com/MCModderAnchor/TACZ/tree/1be4e921f49ed6bd1832359d50e0d428b221bebb)** · **[上流のソースZIP / Source tree ZIP](https://github.com/MCModderAnchor/TACZ/archive/1be4e921f49ed6bd1832359d50e0d428b221bebb.zip)** · [公式ソースJARの配布ページ / Sources JAR](https://www.curseforge.com/minecraft/mc-mods/timeless-and-classics-zero/files/7745491)

| 項目 / Item | 対象 / Reference |
|---|---|
| 旧パス / Former path | `libs/tacz-1.20.1.jar` |
| 元ファイル / Original | [tacz-1.20.1-1.1.7-hotfix2.jar](https://www.curseforge.com/minecraft/mc-mods/timeless-and-classics-zero/files/7745481) · 52,426,062 bytes |
| SHA-256 | `fc5f1dab09afd5399604db0f60845d41d46cf015c158cbc12e7ef716cf6bdb46` |
| 上流リビジョン / Revision | `1be4e921f49ed6bd1832359d50e0d428b221bebb` |
| 許諾 / Terms | [GPLv3](terms/TaCZ-GPL-3.0.txt) for code · [Assets and third-party components](README.md) |

当時のJARを入手した方は、上記の固定リビジョンからソースとビルド用ファイルを入手できます。ツリーでは [Java](https://github.com/MCModderAnchor/TACZ/tree/1be4e921f49ed6bd1832359d50e0d428b221bebb/src/main/java) と [資源](https://github.com/MCModderAnchor/TACZ/tree/1be4e921f49ed6bd1832359d50e0d428b221bebb/src/main/resources) のほか、以下のファイルを参照してください。上流のソースJARにはツリー側のビルド用ファイルが含まれない場合があります。FHR側での当該JARの改変は確認されていません。上記ソースはFHRへの追加の支払いなしで参照できます。

If you received the historical JAR, use the pinned upstream revision above for the source and build files. The separately listed sources JAR may omit build files. The FHR copy matched the upstream release. FHR charges no additional fee for access to the linked source.

- [Build tasks and dependencies](https://github.com/MCModderAnchor/TACZ/blob/1be4e921f49ed6bd1832359d50e0d428b221bebb/build.gradle) · [Settings](https://github.com/MCModderAnchor/TACZ/blob/1be4e921f49ed6bd1832359d50e0d428b221bebb/settings.gradle) · [Version properties](https://github.com/MCModderAnchor/TACZ/blob/1be4e921f49ed6bd1832359d50e0d428b221bebb/gradle.properties)
- [Gradle wrapper configuration](https://github.com/MCModderAnchor/TACZ/blob/1be4e921f49ed6bd1832359d50e0d428b221bebb/gradle/wrapper/gradle-wrapper.properties) · [Launcher](https://github.com/MCModderAnchor/TACZ/blob/1be4e921f49ed6bd1832359d50e0d428b221bebb/gradlew) · [Windows launcher](https://github.com/MCModderAnchor/TACZ/blob/1be4e921f49ed6bd1832359d50e0d428b221bebb/gradlew.bat)
- [Upstream instructions and license split](https://github.com/MCModderAnchor/TACZ/blob/1be4e921f49ed6bd1832359d50e0d428b221bebb/readme.md)

この版のTaCZはForge 1.20.1-47.3.19を指定しています。上流ツリーにある別途のコンパイル参照や素材には個別の許諾条件が適用されます。

This TaCZ revision targets Forge 1.20.1-47.3.19. Separate terms apply to assets and other inputs referenced by the upstream build.

## 入手手順と入手できない場合 / Getting the files and reporting problems

1. 上の固定リビジョンのソースツリーまたはZIPを開き、リビジョンと `build.gradle` の版 `1.1.7-hotfix2` を確認してください。通常のJavaソース、資源、ビルド用スクリプト、設定、ランチャーを含むツリーを参照してください。ソースJARだけで必要な内容を網羅するとは限りません。
2. [当該リビジョンの条件](https://github.com/MCModderAnchor/TACZ/blob/1be4e921f49ed6bd1832359d50e0d428b221bebb/readme.md)と[内包物の個別表示](README.md)をご確認ください。第三者製ビルド入力への権利をFHRが付与するものではありません。
3. 提供先の消失、版の相違、生成・導入に必要なファイルの不足に気付いた場合は、[Food Healing RPGのIssues](https://github.com/leva3896/food-healing-mod/issues)で対象版、旧パス、問題のあるリンク、不足するファイル名だけをお知らせください。アカウント情報、個人データ、ワールド、JARの添付は不要です。

1. Open the pinned source tree or ZIP above. Check the revision and version `1.1.7-hotfix2` in `build.gradle`. Use the tree for Java sources, resources, build scripts, settings and launchers. The separate sources JAR may omit required files.
2. Review the [notices for bundled libraries and assets](README.md). FHR does not grant rights to separate third-party build inputs.
3. If links fail, versions differ or required generation or installation files are missing, report the version, former path, link and missing filenames in [Food Healing RPG Issues](https://github.com/leva3896/food-healing-mod/issues). Please do not attach account information, personal data, worlds or JARs.

案内先の更新は [mainの本ページ](https://github.com/leva3896/food-healing-mod/blob/main/legacy-notices/SOURCE.md) にまとめます。旧版や上流のデフォルトブランチが変わっても版の指定は維持します。

The [current copy of this notice](https://github.com/leva3896/food-healing-mod/blob/main/legacy-notices/SOURCE.md) is the place for updated access instructions. The target revision remains fixed even if the upstream default branch changes.
