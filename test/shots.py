#!/usr/bin/env python3
"""Screenshot regression check on the tablet (2048x1536, the app already installed).

    test/shots.py record    save the baseline to test/shots/base
    test/shots.py compare   capture to test/shots/new and report the screens that differ
    ... [scenario ...]      only those scenarios (table, menu, keypad, player, rotated)

WIPES the app's data on the device (game, names, colors): every scenario starts from a fresh app.
Coordinates are screen pixels of the current layout: update them when it moves, then record again.
"""
import shutil
import subprocess
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw

APP = "it.mtglauncher"
ROOT = Path(__file__).parent / "shots"
PLAYERS_X = {2: 288, 3: 496, 4: 704, 5: 912, 6: 1120}  # setup buttons, y=644
# x of a minus and a plus tap on seat 0 (bottom right), away from mini map and menu button, y=1000
SEAT0 = {2: (300, 1700), 3: (1100, 1950), 4: (1100, 1950), 5: (1450, 1950), 6: (1100, 1450)}
DICE_RESULTS = (1470, 200, 2048, 1536)  # random: blanked before comparing

out = ROOT  # set in main()


def adb(*args):
    return subprocess.run(("adb",) + args, check=True, capture_output=True, timeout=60).stdout


def do(*commands):
    """Device shell commands in one adb round trip, each followed by a settle pause."""
    adb("shell", "; ".join(f"{c}; sleep 0.4" for c in commands))


def tap(x, y):
    return f"input tap {x} {y}"


def hold(x, y):
    return f"input swipe {x} {y} {x} {y} 750"  # one long-press step (500 ms), not two (1000 ms)


DELTA_GONE = "sleep 2.2"  # the life delta on a tile clears after 2 s


def shot(name, mask=None):
    path = out / f"{name}.png"
    path.write_bytes(adb("exec-out", "screencap", "-p"))
    if mask:
        image = Image.open(path).convert("RGB")
        ImageDraw.Draw(image).rectangle(mask, fill=(255, 0, 255))
        image.save(path)
    print("  " + name, flush=True)


def fresh():
    adb("shell", "pm", "clear", APP)
    start()


def start():
    adb("shell", "am", "start", "-W", "-n", f"{APP}/.MainActivity")
    do("sleep 1")


def game(players):
    """New 40-life game; a -1/+1 on seat 0 removes the random starter's crown."""
    fresh()
    minus, plus = SEAT0[players]
    do(tap(PLAYERS_X[players], 644), tap(472, 1207), tap(plus, 1000), tap(minus, 1000), DELTA_GONE)


def table():
    fresh()
    shot("setup")
    for players in PLAYERS_X:
        game(players)
        shot(f"table{players}")


def menu():
    game(4)
    do(tap(1024, 768))
    shot("menu")
    do(tap(1172, 1127))  # reset all
    shot("confirm")
    do(tap(1220, 976), tap(1288, 815))  # cancel, d20
    shot("menu-d20", DICE_RESULTS)


def keypad():
    game(4)
    do(tap(1536, 1000))
    shot("keypad")
    do(tap(593, 440), tap(593, 875))  # 1, 7
    shot("keypad-typed")
    do(tap(1345, 1310), "sleep 0.3")  # ok
    shot("keypad-delta")
    do(DELTA_GONE)
    shot("keypad-applied")


def player():
    game(4)
    do(tap(1536, 1388))
    shot("player")
    # commander damage: +1 +1, hold +10, -1; then every marker
    do(tap(690, 555), tap(690, 555), hold(1425, 555), tap(235, 555))
    do(tap(1781, 370), tap(1781, 565), tap(1781, 760), tap(1781, 958), tap(1781, 1153), tap(1781, 1350))
    shot("player-counters")
    do(tap(1678, 130))  # kill
    shot("player-killed")
    do(tap(525, 155))
    shot("player-look")
    do(tap(1892, 130), DELTA_GONE)
    shot("table-counters")
    adb("shell", "am", "force-stop", APP)
    start()
    shot("table-restored")


def rotated():
    game(4)
    do(tap(512, 148))  # top left seat, 180 degrees
    shot("player-180")
    game(6)
    do(tap(110, 768))  # left short side, 90 degrees
    shot("player-90")
    game(6)
    do(tap(256, 768))
    shot("keypad-90")


SCENARIOS = {f.__name__: f for f in (table, menu, keypad, player, rotated)}


def differences(names):
    base, new = ROOT / "base", ROOT / "new"
    bad = []
    for name in names:
        reference = base / name
        if not reference.exists():
            bad.append(f"{name}: not in the baseline")
            continue
        a, b = Image.open(reference).convert("RGB"), Image.open(new / name).convert("RGB")
        box = ImageChops.difference(a, b).getbbox() if a.size == b.size else (a.size, b.size)
        if box:
            bad.append(f"{name}: differs in {box}")
    return bad


def main():
    global out
    mode, names = (sys.argv[1:2] or [""])[0], sys.argv[2:] or list(SCENARIOS)
    if mode not in ("record", "compare") or any(n not in SCENARIOS for n in names):
        sys.exit(__doc__)
    out = ROOT / ("base" if mode == "record" else "new")
    if mode == "compare" or not sys.argv[2:]:
        shutil.rmtree(out, ignore_errors=True)
    out.mkdir(parents=True, exist_ok=True)

    adb("logcat", "-c")
    for name in names:
        SCENARIOS[name]()
    crashes = adb("logcat", "-d", "-s", "AndroidRuntime:E").decode(errors="replace")

    bad = differences(sorted(p.name for p in out.glob("*.png"))) if mode == "compare" else []
    if "FATAL" in crashes:
        bad.append("crash in logcat:\n" + crashes)
    if bad:
        sys.exit("FAIL\n" + "\n".join(bad))
    print(f"OK: {len(list(out.glob('*.png')))} screens in {out}")


if __name__ == "__main__":
    main()
