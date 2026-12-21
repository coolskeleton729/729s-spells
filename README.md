# 729's Spells

**729's Spells** is a magic mod for Minecraft **1.20.1** (Forge). It is built around assembling your own spells from **spell cores** and **spell parts**, attaching the finished spell to a staff, and casting it in the world.

## Features

- **Spell cores** — ten spell cores to build around: Fireball, Arrow, Explosion, Potion, Blizzard, Barrier, Heal, Lightning, Flight, and Levitation.
- **Spell parts** — seven categories of parts that shape a spell, including cast position, launch direction, count, arrangement, initial velocity, strength, and target entity.
- **Spell Assembly Table** — place a spell core in the center slot to open the matching part slots, supply the required parts, and take out a finished spell.
- **Spell Table** — surrounding blocks influence the result. Place a blank template in the table and choose from the offered spell cores and parts.
- **Apprentice Staff** — combine a finished spell with the staff on a crafting table, then right-click to cast it. Each assembled spell is cast using the parts fixed into it.
- **In-game guidebook** — a Patchouli guidebook is included and is recommended for learning the core, part, and table interactions.

## Supported Versions

### 1.20.1

- **Minecraft:** 1.20.1
- **Forge:** 47.4.28
- **Java:** 17

## Installation

1. Install **Minecraft 1.20.1** with **Forge 47.4.28**.
2. Install **Patchouli** for the in-game guidebook (optional, but recommended).
3. Put the built mod jar into your `mods` folder.
4. Launch the game. The items are available in the creative tab **729's Spells**.

> No prebuilt release is published yet. Build the mod from source for now (see below).

## Building from Source

Requirements: **JDK 17** and a working internet connection for the first Gradle dependency download.

On Windows:

```powershell
.\gradlew.bat build
```

On macOS / Linux:

```bash
./gradlew build
```

The built jar will be in `build/libs/` (for example `spells729-0.1.0.jar`).

## Project Status

This is an early development version (**0.1.0**). Spell assembly, spell casting, the spell table, and the guidebook are functional prototypes; balance values, rules, and features may change in future versions.

## License

All Rights Reserved. A final license has not been chosen yet.
