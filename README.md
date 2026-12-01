<p align="center">
    <a href="https://discord.gg/QxdMmgafV3">
        <img src="https://i.imgur.com/X9KpXIB.png" style="width: 20%">
    </a>
</p>

<h1 align="center">KeYZ Client 1.21.11 [Fabric]</h1>
<p align="center">A Minecraft Fabric Utility Mod</p>

<div align="center">
    
[![Discord Mine](https://img.shields.io/discord/1012747861819150456?label=discord&logo=discord&logoColor=white)](https://discord.gg/QxdMmgafV3)

</div>

## Information:
- Be aware `Fecurity Client` are both ratted and renames of this client.

## Download:
Ready-to-use jars are on [mckenziii/KeYZClient → Releases](https://github.com/mckenziii/KeYZClient/releases). Each release is built from the matching `v<version>` tag in this repository.

## Requires:
- Minecraft 1.21.11
- [Fabric Loader 0.16.9+](https://fabricmc.net/use/installer/) (built with 0.18.1)
- [Fabric API](https://modrinth.com/mod/fabric-api) for 1.21.11 (built with 0.141.4+1.21.11)
- Java 21+

## Installation:

### Client:
Move `KeYZClient<version>.jar` (for example `KeYZClient1.0.jar`) to the `mods` folder in your launcher directory. Press Right Shift in game to open the menu.

## Building in GitHub Codespaces:
1. Push this folder to a GitHub repository, then on GitHub open **Code → Codespaces → Create codespace**.
2. On first start the codespace runs `./gradlew build`. This takes a few minutes because Loom downloads and remaps Minecraft, and Gradle downloads JDK 23.
3. The mod jar is written to `build/libs/KeYZClient<version>.jar` (version from `mod_version` in `gradle.properties`). Right-click it in the Explorer and choose **Download** to get it.

Rebuild any time with `./gradlew build`. Minecraft itself can't run inside a codespace (it has no display or GPU), so test the jar on your own PC.


## Credits:
- [ThunderHack Recode](https://github.com/Pan4ur/ThunderHack-Recode)
- [Meteor Client](https://github.com/MeteorDevelopment/meteor-client)

## Licensing
KeYZ Client is a modified version of [Minced](https://github.com/tuskev1ch/minced-1.21.4) by etc1337 and tuskevich,
changed by mckenziii in 2026 (rebrand, fixes for the 1.21.11 port, new combat, crystal PvP, ESP and HUD modules).

This project is licensed under the [GNU General Public License v3.0](https://www.gnu.org/licenses/gpl-3.0.en.html) (see [LICENSE](LICENSE)).

If you use **ANY** code from the source:
- You must disclose the source code of your modified work and the source code you took from this project. This means you are not allowed to use code from this project (even partially) in a closed-source and/or obfuscated application.
- You must state clearly and obviously to all end users that you are using code from this project.
- Your application must also be licensed under the same license.

*If you have any other questions, check our [Discord](https://discord.gg/QxdMmgafV3) server.*
