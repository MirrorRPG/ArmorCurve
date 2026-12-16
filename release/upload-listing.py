#!/usr/bin/env python3
"""Publish the Armor Curve store listing to Modrinth through the API.

Sets the summary, the long body, categories, links and license, uploads the icon and
the gallery images, and (with --submit) sends the project to moderation.

    python release/upload-listing.py --dry-run
    python release/upload-listing.py
    python release/upload-listing.py --submit

The token is read from MODRINTH_TOKEN, then from $GRADLE_USER_HOME/gradle.properties
or ~/.gradle/gradle.properties (modrinth_token). It needs the PROJECT_WRITE scope.
"""
from __future__ import annotations

import json
import os
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

HERE = Path(__file__).resolve().parent
API = "https://api.modrinth.com/v2"

PROJECT_ID = os.environ.get("MODRINTH_PROJECT_ID", "armorcurve")

SUMMARY = "Configurable armor damage reduction curve with an in-game editor."

CATEGORIES = ["game-mechanics"]
ADDITIONAL_CATEGORIES = ["utility", "equipment"]
# The tracker itself, not the repo root: Modrinth flags a repo root as
# "not correct for issue tracker links".
ISSUES_URL = "https://github.com/MirrorRPG/ArmorCurve/issues"
DISCORD_URL = "https://discord.gg/gF8QAPNmrK"

# Modrinth stores custom licenses under a LicenseRef id. This is the one the dashboard
# writes when "All Rights Reserved" is picked, so re-running the script keeps it.
LICENSE_ID = "LicenseRef-All-Rights-Reserved"

# file name, title, description, ordering
GALLERY = [
    ("gallery_1_hero_1920x1080.png", "Armor Curve — overview",
     "One configurable curve over the whole armor range: vanilla-equivalent or RPG-style presets, a live graph, and an in-game editor. Off by default.", 1),
    ("gallery_2_presets_1920x1080.png", "Presets and custom curves",
     "VANILLA matches vanilla, RPG goes linear to 30 with a soft tail toward 95%, and CUSTOM exposes knee, reduction at knee, asymptote and softness.", 2),
]


def read_token() -> str:
    token = os.environ.get("MODRINTH_TOKEN")
    if token:
        return token.strip()
    candidates = []
    gradle_home = os.environ.get("GRADLE_USER_HOME")
    if gradle_home:
        candidates.append(Path(gradle_home) / "gradle.properties")
    candidates.append(Path.home() / ".gradle" / "gradle.properties")
    for props in candidates:
        if props.is_file():
            for line in props.read_text(encoding="utf-8").splitlines():
                if line.startswith("modrinth_token="):
                    return line.split("=", 1)[1].strip()
    sys.exit("No token: set MODRINTH_TOKEN or modrinth_token in gradle.properties")


def read_body() -> str:
    """Long description: the markdown block in store/modrinth.md, minus image placeholders."""
    text = (HERE / "store" / "modrinth.md").read_text(encoding="utf-8")
    match = re.search(r"```markdown\n(.*?)```", text, re.S)
    if not match:
        sys.exit("No ```markdown block found in store/modrinth.md")
    body = re.sub(r"!\[[^\]]*]\(\{\{GALLERY_\d+\}\}\)\n\n", "", match.group(1))
    return body.strip()


def request(method: str, path: str, token: str, data: bytes | None = None,
            content_type: str = "application/json") -> tuple[int, bytes]:
    req = urllib.request.Request(API + path, data=data, method=method)
    req.add_header("Authorization", token)
    req.add_header("User-Agent", "armorcurve-release-kit/1.0 (mirrorrpg)")
    if data is not None:
        req.add_header("Content-Type", content_type)
    try:
        with urllib.request.urlopen(req) as response:
            return response.status, response.read()
    except urllib.error.HTTPError as error:
        return error.code, error.read()


def main() -> None:
    dry_run = "--dry-run" in sys.argv
    submit = "--submit" in sys.argv
    force_icon = "--force-icon" in sys.argv
    token = read_token()
    body = read_body()

    project = {
        "description": SUMMARY,
        "body": body,
        "categories": CATEGORIES,
        "additional_categories": ADDITIONAL_CATEGORIES,
        "license_id": LICENSE_ID,
        "issues_url": ISSUES_URL,
        "discord_url": DISCORD_URL,
    }

    print(f"project  {PROJECT_ID}")
    print(f"summary  {len(SUMMARY)} chars (limit 256)")
    print(f"body     {len(body)} chars")
    print(f"gallery  {len(GALLERY)} images")
    if dry_run:
        print("\n--- project payload ---")
        print(json.dumps({**project, "body": body[:200] + "..."}, indent=2, ensure_ascii=False))
        print("\ndry run: nothing uploaded")
        return

    current = request("GET", f"/project/{PROJECT_ID}", token)
    if current[0] != 200:
        sys.exit(f"GET project -> {current[0]}: {current[1][:300].decode('utf-8', 'replace')}")
    state = json.loads(current[1])
    existing_titles = {item.get("title") for item in state.get("gallery") or []}

    status, payload = request("PATCH", f"/project/{PROJECT_ID}", token,
                              json.dumps(project).encode("utf-8"))
    if status != 204:
        sys.exit(f"PATCH project -> {status}: {payload[:300].decode('utf-8', 'replace')}")
    print("project  ok")

    if state.get("icon_url") and not force_icon:
        print("icon     already set (use --force-icon to replace)")
    else:
        icon = HERE / "assets" / "out" / "icon_512.png"
        status, payload = request("PATCH", f"/project/{PROJECT_ID}/icon?ext=png", token,
                                  icon.read_bytes(), "image/png")
        if status != 204:
            sys.exit(f"PATCH icon -> {status}: {payload[:300].decode('utf-8', 'replace')}")
        print("icon     ok")

    for name, title, description, ordering in GALLERY:
        if title in existing_titles:
            print(f"gallery  {ordering}. {title} (already there)")
            continue
        path = HERE / "assets" / "out" / name
        query = urllib.parse.urlencode({
            "ext": "png",
            "featured": "true" if ordering == 1 else "false",
            "title": title,
            "description": description,
            "ordering": ordering,
        })
        status, payload = request("POST", f"/project/{PROJECT_ID}/gallery?{query}", token,
                                  path.read_bytes(), "image/png")
        if status != 204:
            sys.exit(f"gallery {name} -> {status}: {payload[:300].decode('utf-8', 'replace')}")
        print(f"gallery  {ordering}. {title}")

    if submit and state.get("requested_status") != "approved":
        status, payload = request("PATCH", f"/project/{PROJECT_ID}", token,
                                  json.dumps({"requested_status": "approved"}).encode("utf-8"))
        if status != 204:
            sys.exit(f"submit -> {status}: {payload[:300].decode('utf-8', 'replace')}")
        print("submitted for review")
    elif submit:
        print("already submitted for review")

    sides = (state.get("client_side"), state.get("server_side"))
    if "unknown" in sides:
        print("\nmanual step: Settings -> General -> Environment, set Client=Optional, "
              "Server=Required (the API refuses those two fields)")


if __name__ == "__main__":
    main()
