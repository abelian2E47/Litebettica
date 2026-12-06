"""Generate a batch of test .litematic files for the Better Schematic Manager UI.

Needs litemapy:  pip install litemapy
Run:             python tools/gen_schematics.py [target-dir]
Default target is ./run/schematics (the dev client's schematic folder).
"""
import os
import sys
from litemapy import Region, BlockState

OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join("run", "schematics")

PALETTE = {
    "stone": BlockState("minecraft:stone"),
    "plank": BlockState("minecraft:oak_planks"),
    "glass": BlockState("minecraft:glass"),
    "red": BlockState("minecraft:redstone_block"),
    "copper": BlockState("minecraft:copper_block"),
    "brick": BlockState("minecraft:bricks"),
    "gold": BlockState("minecraft:gold_block"),
}


def hut(region, w, h, d):
    for x in range(w):
        for z in range(d):
            region[x, 0, z] = PALETTE["stone"]
            for y in range(1, h):
                edge = x in (0, w - 1) or z in (0, d - 1)
                if edge:
                    region[x, y, z] = PALETTE["glass"] if y in (2, 3) and (x + z) % 4 == 0 else PALETTE["brick"]
            region[x, h, z] = PALETTE["plank"]
    return region


def tower(region, w, h):
    for y in range(h):
        inset = y // 4
        for x in range(inset, w - inset):
            for z in range(inset, w - inset):
                region[x, y, z] = PALETTE["copper"] if y % 2 else PALETTE["brick"]
    return region


def pyramid(region, size):
    for y in range(size):
        for x in range(y, size - y):
            for z in range(y, size - y):
                region[x, y, z] = PALETTE["gold"] if y % 3 else PALETTE["stone"]
    return region


def checkers(region, size, height):
    for y in range(height):
        for x in range(size):
            for z in range(size):
                region[x, y, z] = PALETTE["red"] if (x + z + y) % 2 else PALETTE["plank"]
    return region


def save(region, name, path, description):
    os.makedirs(os.path.dirname(path) or ".", exist_ok=True)
    schem = region.as_schematic(name=name, author="BSM Test", description=description)
    schem.save(path)
    print(f"  {os.path.relpath(path, OUT)}  ({region.width}x{region.height}x{region.length}, {os.path.getsize(path)} B)")


def build(kind, name, path, description, *args):
    if kind == "hut":
        w, h, d = args
        region = Region(0, 0, 0, w, h + 1, d)
        hut(region, w, h, d)
    elif kind == "tower":
        w, h = args
        region = Region(0, 0, 0, w, h, w)
        tower(region, w, h)
    elif kind == "pyramid":
        (size,) = args
        region = Region(0, 0, 0, size, size, size)
        pyramid(region, size)
    else:
        size, height = args
        region = Region(0, 0, 0, size, height, size)
        checkers(region, size, height)
    save(region, name, path, description)


def main():
    os.makedirs(OUT, exist_ok=True)
    print("generating into", os.path.abspath(OUT))

    # version groups: only the trailing number differs, so the UI collapses them
    print("version groups:")
    for i, (w, h, d) in zip((1, 2, 3, 4), ((7, 4, 7), (8, 4, 8), (9, 5, 9), (10, 5, 10))):
        build("hut", f"炼药机v{i}", os.path.join(OUT, f"炼药机v{i}.litematic"), f"brewing machine iteration {i}", w, h, d)
    for i in (1, 2, 3):
        build("tower", f"storage_hall_mk{i}", os.path.join(OUT, f"storage_hall_mk{i}.litematic"), f"storage hall mk{i}", 9, 6 + i * 2)

    print("singles:")
    build("pyramid", "金字塔", os.path.join(OUT, "金字塔.litematic"), "gold pyramid", 15)
    build("checkers", "棋盘32", os.path.join(OUT, "棋盘32.litematic"), "checkerboard 32", 32, 3)
    build("tower", "大塔楼", os.path.join(OUT, "大塔楼.litematic"), "big tower", 13, 22)
    build("hut", "小木屋", os.path.join(OUT, "小木屋.litematic"), "tiny hut", 6, 3, 5)

    print("nested folder:")
    base = os.path.join(OUT, "机器库")
    for i in (1, 2, 3):
        build("hut", f"熔炉组v{i}", os.path.join(base, f"熔炉组v{i}.litematic"), f"furnace array v{i}", 6 + i, 4, 6 + i)
    build("checkers", "读卡器", os.path.join(base, "读卡器.litematic"), "card reader", 8, 2)
    build("tower", "时钟塔", os.path.join(base, "时钟塔.litematic"), "clock tower", 7, 12)

    # TEMP is where Ctrl+S quick saves land
    print("temp folder:")
    temp = os.path.join(OUT, "TEMP")
    for name in ("2026-12-05_19-40-12", "2026-12-05_20-05-33", "2026-12-05_20-41-07"):
        build("checkers", name, os.path.join(temp, f"{name}.litematic"), "quick save", 10, 2)

    print("done")


if __name__ == "__main__":
    main()
