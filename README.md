# Stalker (Forge 1.20.1, GeckoLib 4)

Not yet compiled or tested. Expect to fix a few errors on the first build.

## Run it
1. Install JDK 17.
2. Download the Forge 1.20.1 MDK. Copy its `gradlew`, `gradlew.bat` and `gradle/` folder into this folder.
3. Run `gradlew runClient` (`./gradlew runClient` on Mac/Linux).
4. In a world with cheats on: `/stalker window`, `door`, `corner`, `crawl`, `ceiling` or `open`.

## Using other models
Replace these under `src/main/resources/assets/stalker/`, keeping the file names:
- `geo/entity/stalker.geo.json`
- `textures/entity/stalker.png`
- `animations/entity/stalker.animation.json`

Animation names must be: idle, peek_window, lean_window, peek_door, lean_corner, retreat, crawl, crawl_still, hang.
Only use LCrandom's files with LCrandom's permission.
