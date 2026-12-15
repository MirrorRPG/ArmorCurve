# Modrinth listing

**Name:** `Armor Curve`
**Slug:** `armorcurve`
**Summary (max 256 chars):**

```
Makes armor past the vanilla cap matter. Replaces the flat reduction clamp with a configurable curve, an in-game editor and a live graph. Disabled by default; works on any pack.
```

**Project type:** Mod
**License:** All Rights Reserved
**Environment:** Server required, Client optional (the curve runs on the server; the editor is a client convenience)
**Loaders:** NeoForge
**Game versions:** 26.4, 26.3, 26.2, 26.1.2, 1.21.1
**Categories:** Utility, Game Mechanics

---

## Description (Markdown — paste as-is)

```markdown
![Armor Curve]({{GALLERY_1}})

## Armor past the cap should still matter

Vanilla armor damage reduction stops at a flat clamp: once armor reaches the vanilla ceiling, extra points change nothing. Armor Curve replaces that clamp with one smooth curve over the whole armor range — linear up to a knee you choose, then a soft tail toward a ceiling below 100%.

## Tune the whole progression

The curve covers the whole range, including the vanilla segment. Pick the knee, the reduction at the knee, the ceiling the tail approaches and how soft the tail is. Presets give you vanilla-equivalent behavior or a ready RPG shape; custom mode exposes every number.

![Presets and custom curves]({{GALLERY_2}})

## In-game editor with a live graph

Open the editor from the mod list's Config button or its keybind. The graph draws your draft curve over the vanilla reference and reports the reduction and the per-point gain at the hovered armor value. Nothing is written until you press Apply.

## Safe to drop into an existing pack

The mod is disabled by default: until you switch it on, vanilla math is untouched. Enchantment armor effectiveness (Breach and similar) still applies — the mod carries the vanilla ratio over instead of reimplementing enchantments. The armor attribute ceiling is raised only while the curve is enabled.

## Server-side logic, optional client editor

The damage formula runs on the server, and the config is synced to clients so the preview matches what the server applies. Singleplayer edits save directly. On a remote server only operators or creative-mode players can apply changes, and the server re-checks permission itself. Players without the mod do not need the editor; the server still applies the curve.

## Compatibility

Separate files are published for supported Minecraft versions on NeoForge. Pick the file that matches your game version. The mod is server-side and does not replace vanilla content.

## Links

- [Issue tracker](https://github.com/MirrorRPG/ArmorCurve/issues)
- [Discord](https://discord.gg/gF8QAPNmrK)
- [YouTube](https://www.youtube.com/@MirrorRPG)

*Armor Curve is a standalone utility from Mirror RPG, a co-op RPG mod in development.*
```

---

## Project links tab

| Slot | Value |
|---|---|
| Issues | `https://github.com/MirrorRPG/ArmorCurve/issues` |
| Source | leave empty (closed source) |
| Wiki | leave empty |
| Discord | `https://discord.gg/gF8QAPNmrK` |

Do not put Telegram links in the Modrinth body — `t.me` is on Modrinth's link blocklist.

## Environment (dashboard)

Modrinth's API rejects non-null `client_side` / `server_side` on `PATCH /project` with
`401 invalid_credentials`. Set these by hand in **Settings → General → Environment**:

- Client = **Optional**
- Server = **Required**

Version files are uploaded with environment `server_only_client_optional`.

## Gallery

Upload `release/assets/out/gallery_1_hero_1920x1080.png` and
`release/assets/out/gallery_2_presets_1920x1080.png`, and use
`release/assets/out/icon_512.png` as the project icon.
