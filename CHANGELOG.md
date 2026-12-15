# Changelog

## 1.0.0

First release.

- Multi-version NeoForge builds: Minecraft 26.4, 26.3, 26.2, 26.1.2 and 1.21.1.

- Replaces the vanilla armor reduction clamp with a configurable curve over the whole armor range.
- Raises the armor attribute ceiling while enabled, so armor above 30 can exist.
- Presets: `VANILLA`, `RPG`, `CUSTOM`. Disabled by default.
- Curve editor screen (F8, and the mod list's Config button): preset, enabled switch and sliders
  for knee, reduction at knee, asymptote and softness with a live graph; writes on Apply.
- Enchantment armor effectiveness (Breach) is preserved by carrying the vanilla ratio over.
- Dedicated-server safety audit in the build.
