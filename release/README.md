# Armor Curve — release kit

This folder holds the storefront copy and art for the standalone Armor Curve mod.

- `store/modrinth.md` — Modrinth summary, body, categories, links and environment notes.
- `store/curseforge.md` — CurseForge summary, BBCode body, categories and links.
- `assets/make_assets.py` — generates the store icon and gallery slides from the real curve math.
- `assets/out/` — generated PNGs ready for upload.

## Supported nodes

| Node | Minecraft | NeoForge | Java | Mixin config |
|---|---|---|---|---|
| `26.4-neoforge` | 26.4 | 26.4.0.33-beta | 25 | `armorcurve.mixins.json` |
| `26.3-neoforge` | 26.3 | 26.3.0.115 | 25 | `armorcurve.mixins.json` |
| `26.2-neoforge` | 26.2 | 26.2.0.95 | 25 | `armorcurve.mixins.json` |
| `26.1.2-neoforge` | 26.1.2 | 26.1.2.130 | 25 | `armorcurve.mixins.json` |
| `1.21.1-neoforge` | 1.21.1 | 21.1.268 | 21 | `armorcurve-legacy.mixins.json` |

All nodes share `src/main/java`; version-specific shims live in `src/compat/<set>/java`.

## Build and publish

```bash
./gradlew chiseledBuild                       # build and test every node
./gradlew publishAll -Ppublish.dryRun=true    # preview store payloads
./gradlew publishAll                          # upload every node to both stores
./gradlew publishModrinth                     # Modrinth only
./gradlew publishCurseForgeAll                # CurseForge only
```

Jars land in `versions/<node>/build/libs/armorcurve-<mc>-neoforge-1.0.0.jar`.

`publishAll` runs each node's tests first. Store project ids live in `gradle.properties`;
tokens come from `CURSEFORGE_TOKEN` / `MODRINTH_TOKEN` or from the Gradle user home's
`gradle.properties` (`curseforge_token` / `modrinth_token`).

## One-time setup before the first upload

1. **CurseForge:** create the project page in the dashboard (the API cannot create projects),
   then put its numeric project id into `curseforge_project=` in `gradle.properties`.
2. **Modrinth:** create the project with slug `armorcurve` (the `armor-curve` slug is taken by
   another mod). `modrinth_project=armorcurve` is already set in `gradle.properties`.
   Set Environment in the dashboard: Client = Optional, Server = Required.
3. Upload the listing text from `store/` and the art from `assets/out/`.
4. After the first upload, set the default file on CurseForge to the latest stable node.

## Verification notes

- `./gradlew chiseledBuild` passes on all five nodes (unit tests + dedicated-server safety audit).
- Dev dedicated-server smoke tests:
  - 26.3: config hot reload and damage values checked against the curve.
  - 26.4: dedicated-server startup and config creation checked.
  - 1.21.1: startup, config creation, mixin application, vanilla and RPG damage checked;
    armor attribute ceiling raise checked after enabling.
- Client editor was verified interactively on 26.3 before the multi-version split.
