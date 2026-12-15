# CurseForge listing

**Project name:** `Armor Curve`
**Summary (max 300 chars):**

```
Makes armor past the vanilla cap matter. Replaces the flat reduction clamp with a configurable curve, an in-game editor and a live graph. Disabled by default; works on any pack.
```

**Categories:** Utility & QoL, Game Mechanics
**Environment:** Client and Server
**License:** All Rights Reserved
**Game versions:** 26.4, 26.3, 26.2, 26.1.2, 1.21.1
**Loaders:** NeoForge

---

## Description (BBCode — paste as-is)

Replace `{{GALLERY_1}}` and `{{GALLERY_2}}` with the image URLs CurseForge gives you
after uploading `gallery_1_hero_1920x1080.png` and `gallery_2_presets_1920x1080.png`.

```bbcode
[center][img]{{GALLERY_1}}[/img][/center]

[center][size=5][b]Armor past the cap should still matter.[/b][/size][/center]

[size=4][b]What it does[/b][/size]
Vanilla armor damage reduction stops at a flat clamp: once armor reaches the vanilla ceiling, extra points change nothing. Armor Curve replaces that clamp with one smooth curve over the whole armor range — linear up to a knee you choose, then a soft tail toward a ceiling below 100%.

[size=4][b]Tune the whole progression[/b][/size]
The curve covers the whole range, including the vanilla segment. Pick the knee, the reduction at the knee, the ceiling the tail approaches and how soft the tail is. Presets give you vanilla-equivalent behavior or a ready RPG shape; custom mode exposes every number.

[center][img]{{GALLERY_2}}[/img][/center]

[size=4][b]In-game editor with a live graph[/b][/size]
Open the editor from the mod list's Config button or its keybind. The graph draws your draft curve over the vanilla reference and reports the reduction and the per-point gain at the hovered armor value. Nothing is written until you press Apply.

[size=4][b]Safe to drop into an existing pack[/b][/size]
The mod is disabled by default: until you switch it on, vanilla math is untouched. Enchantment armor effectiveness (Breach and similar) still applies — the mod carries the vanilla ratio over instead of reimplementing enchantments. The armor attribute ceiling is raised only while the curve is enabled.

[size=4][b]Server-side logic, optional client editor[/b][/size]
The damage formula runs on the server, and the config is synced to clients so the preview matches what the server applies. Singleplayer edits save directly. On a remote server only operators or creative-mode players can apply changes, and the server re-checks permission itself. Players without the mod do not need the editor; the server still applies the curve.

[hr]

[size=4][b]Compatibility[/b][/size]
[list]
[*]Separate files are published for supported Minecraft versions on NeoForge. Pick the file that matches your game version.
[*]Server-side logic with an optional client editor.
[*]Does not replace vanilla content.
[/list]

[hr]

[size=4][b]Links[/b][/size]
[list]
[*][url=https://t.me/MirrorRPG]Telegram[/url] — dev logs and release notes
[*][url=https://discord.gg/gF8QAPNmrK]Discord[/url] — support and feedback
[*][url=https://www.youtube.com/@MirrorRPG]YouTube[/url]
[*][url=https://github.com/MirrorRPG/ArmorCurve/issues]Issue tracker[/url]
[/list]

[center][size=3][i]Armor Curve is a standalone utility from Mirror RPG, a co-op RPG mod in development.[/i][/size][/center]
```

---

## Social links tab

| Field | Value |
|---|---|
| Website | `https://t.me/MirrorRPG` |
| GitHub | `https://github.com/MirrorRPG/ArmorCurve/issues` |
| Discord | `https://discord.gg/gF8QAPNmrK` |
| YouTube | `https://www.youtube.com/@MirrorRPG` |
| Reddit | `https://www.reddit.com/user/Living_Ad9683/` |
| TikTok | `https://www.tiktok.com/@mirrorrpg` |

After the first upload, set the latest stable file as the project's default file in the
CurseForge dashboard.
