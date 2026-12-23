# Build 4.0.0 from source

[日本語](BUILD_ja.md)

[Player installation](README.md)

Verified on Windows. Use JDK 17 (tested with 17.0.7), Python 3.10 or later (tested with 3.12, standard library only), free disk space for Gradle and room for a 4 GiB Gradle heap. Set `JAVA_HOME` to the JDK root. Run the PowerShell commands from the directory containing `build.gradle`. Use a fresh copy if a previous build already exists.

## 1. Check the wrapper

If your checkout includes `gradle/wrapper/gradle-wrapper.jar`, the verifier can check it in place. For a source archive without binaries, open the [matching Gradle wrapper](https://github.com/gradle/gradle/blob/v7.1.1/gradle/wrapper/gradle-wrapper.jar), use **Download raw file** and save it as `incoming/gradle-wrapper.jar` under the project root. Avoid downloading the HTML page.

The launcher JAR comes from 7.1.1. Its properties select **Gradle 8.1.1** for the build. See the [official checksums](https://gradle.org/release-checksums/) and [wrapper guide](https://docs.gradle.org/current/userguide/gradle_wrapper.html).

| Artifact | SHA-256 |
| --- | --- |
| Wrapper JAR 7.1.1 | `33ad4583fd7ee156f533778736fa1b4940bd83b433934d1cc4e9f608e99a6a89` |
| Gradle 8.1.1 bin ZIP | `e111cb9948407e26351227dabce49822fb88c37ee72f1d1582a69c68af2e702f` |

## 2. Collect the compile references

Create `libs` in the project root. Obtain these 11 files from their distribution pages under the respective terms, retaining the exact names. Check them against [the hash list](build-inputs.sha256). All stay outside the product. TaCZ 1.1.7-hotfix2 is the compilation reference. See [runtime compatibility](COMPATIBILITY.md) for the versions exercised in the game.

| Distribution page and exact filename | File ID |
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

## 3. Verify and build

Only if the wrapper is missing, run the following first. The helper works locally and preserves any existing wrapper.

```powershell
python -B restore_inputs.py --wrapper ".\incoming\gradle-wrapper.jar"
```

Stop on a mismatch and obtain the exact input. Proceed only after the input check succeeds.

```powershell
python -B restore_inputs.py
if ($LASTEXITCODE -ne 0) { throw "Check build inputs" }
.\gradlew.bat --no-daemon build stageFormalJar --no-build-cache --console=plain --max-workers=4
if ($LASTEXITCODE -ne 0) { throw "Build failed" }
python -B verify_release.py ".\build\formal\Food-Healing-RPG v4.0.0.jar"
if ($LASTEXITCODE -ne 0) { throw "Review payload differences" }
```

The build uses ForgeGradle 6.0.54, MixinGradle 0.7.38, Forge 47.4.20 and official Minecraft 1.20.1 mappings. The build extracts and checks nested Fantasy Ending and L2 APIs locally. Respect the respective licenses and Mojang terms. A first build needs network access for plugins, Gradle, mappings and other dependencies. Verification used a clean project directory, pre-existing external dependency caches and the command above with `--offline` added. A complete cold network fetch remains untested.

## 4. Verify the output

`stageFormalJar` copies the reobfuscated JAR from `reobfJar` to `build/formal/`. Look for `Matching product payload True`. The check covers 634 classes and 80 non-class files, including the four notices. It hashes the sorted sequence of each filename's UTF-8 length (four bytes, big-endian), filename and raw content SHA-256 digest. Directory entries and ZIP metadata are excluded. Only `Implementation-Title` and `Implementation-Timestamp` values are normalized in the manifest because they vary with the project directory and build time.

Use `--exact` for the actual distribution file. Even a payload-equivalent rebuild fails this strict check when its bytes differ.

```powershell
python -B verify_release.py --exact ".\Food-Healing-RPG v4.0.0.jar"
```

`Food-Healing-RPG v4.0.0.jar` · 1,265,387 bytes · SHA-256 `2c9b31abc1293fa7763998536cb01780e778d7d54902990513e2708a0c2cd3c0`

The source build compiles the mod, processes resources and reobfuscates the JAR. Development fixtures and test worlds are excluded.

There are 714 files and 67 directories in 781 entries. Directory names are checked separately. The normalized file digest is `32107b19069b2e26ea91b566e6c650e6dc0903d133c7161da127e70a062b1919`. Inputs comprise 446 Java sources and 74 resources. The build generates the manifest and refmap, then includes the MIT grant, scope and two Forge notices. Keep the original line endings for `LICENSE`, `LICENSE-NOTICE.md` and `LICENSES/Forge-MDK-*.txt`. Use the exact source archive if local checkout settings translate text automatically.

[Licensing and upstream notices](THIRD_PARTY_NOTICES.md) · [Protect saves and check exclusions](KNOWN_ISSUES.md)
