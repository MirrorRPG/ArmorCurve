# Armor Curve

Minecraft **26.3** / NeoForge **26.3.0.115** / Java 25.

Vanilla clamps armor damage reduction at 20 points. Past that, armor is dead weight: a full set and
a hundred points of armor reduce the same damage by the same amount, and the armor attribute itself
stops at 30.

Armor Curve replaces the clamp with one curve over the whole range. It is a small server-side mod:
two mixins and a config file. No content, no dependencies, no worldgen.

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

Server config (`ModConfig.Type.SYNCED`), synced to clients so the preview matches the server:
the file is `armorcurve-server.toml`, and on a dedicated server it is edited server-side.

## Build

```bash
./gradlew test build
```

The build runs a dedicated-server safety audit: no server-loaded source file may reference a
client-only class, and the mixin config may not list client targets.

## License

All Rights Reserved. See `LICENSE`.
