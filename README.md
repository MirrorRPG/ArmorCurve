# Armor Curve

Minecraft **26.4 / 26.3 / 26.2 / 26.1.2 / 1.21.1** on NeoForge.

Vanilla clamps armor damage reduction at 20 points. Past that, armor is dead weight: a full set and
a hundred points of armor reduce the same damage by the same amount, and the armor attribute itself
stops at 30.

Armor Curve replaces the clamp with one curve over the whole range. It is a small server-side mod:
two mixins and a config file. No content, no worldgen.

## What it does

- `CombatRules.getDamageAfterAbsorb` keeps its vanilla body; the final clamp is replaced by a curve
  that is configurable from `knee` onward. Enchantment armor effectiveness (Breach and friends)
  still applies — it is carried over as a ratio instead of being reimplemented.
- The armor attribute ceiling is raised while the mod is enabled, so values above 30 can exist.
- An in-game curve editor (default **F8**, also the mod list's Config button) draws the draft
  curve against the vanilla reference, reports the reduction and the per-point gain at the
  hovered armor value, and edits the master switch, preset, knee, reduction at knee, asymptote
  and softness with sliders. Changes are written to the config only when Apply is pressed; the
  screen is read-only when a remote server owns the config.

## Curve

```
armor <= knee:  dr = drAtKnee * armor / knee
armor >  knee:  dr = drAtKnee + (asymptote - drAtKnee) * (armor - knee) / ((armor - knee) + softness)
```

`softness = 0` means auto: the tail starts with the slope the linear segment ends with, so there is
no visible kink at the knee.

## Presets

| Preset | Shape |
|---|---|
| `VANILLA` | Linear to 20 points, then flat. Identical to vanilla. |
| `RPG` | Linear to the vanilla attribute ceiling (30), then a smooth tail toward 95%. |
| `CUSTOM` | Whatever `knee`, `drAtKnee`, `asymptote` and `softness` say. |

`enabled` is `false` by default, so the mod is a no-op until it is switched on. A utility that
silently rebalances an existing pack is a bug, not a feature.

## Config

Server config, synced to clients so the preview matches the server: the file is
`armorcurve-server.toml`, and on a dedicated server it is edited server-side. On 26.3+ it is
registered as `ModConfig.Type.SYNCED`; on 1.21.1/26.1.2/26.2 the equivalent synced type is
`ModConfig.Type.SERVER`.

## Build

```bash
./gradlew chiseledBuild                       # build and test every node
./gradlew :26.3-neoforge:runClient            # dev client for one node
./gradlew :26.3-neoforge:build                # one node
./gradlew publishAll -Ppublish.dryRun=true    # preview store uploads
```

Shared sources live in `src/main/java`; version-specific shims live in `src/compat/<set>/java`.
The build runs a dedicated-server safety audit on every node: no server-loaded source file may
reference a client-only class, and the mixin config may not list client targets.

See `release/README.md` for the store kit and publishing checklist.

## License

All Rights Reserved. See `LICENSE`.
