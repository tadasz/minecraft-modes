#!/usr/bin/env python3
"""Sukuria visus "Juros parko" modelius, tekstūras, animacijas ir garsų WAV failus.

Viskas originalu ir sugeneruota šiuo failu (licencija – kaip viso projekto, žr. README); jokių išorinių šaltinių.
Paleidimas: python3 mod/jura/assets-src/generate_assets.py [aplankas WAV failams]
Užtenka standartinės Python bibliotekos.
"""
import json, math, os, random, struct, sys, wave, zlib

# LENGVAI KEIČIAMOS SPALVOS: (raudona, žalia, mėlyna), kiekviena nuo 0 iki 255.
# base – pagrindinė oda, dark – dryžiai ir nugara, belly – pilvas.
COLORS = {
    "tyrannosaurus": {"base": (112, 84, 54), "dark": (48, 36, 28), "belly": (176, 150, 108), "eye": (238, 170, 40)},
    "velociraptor": {"base": (74, 104, 98), "dark": (26, 40, 48), "belly": (198, 188, 152), "eye": (240, 214, 60), "feather": (196, 84, 40)},
    "triceratops": {"base": (120, 122, 92), "dark": (62, 66, 54), "belly": (186, 176, 140), "eye": (90, 60, 30)},
}

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "jura")


def path(*parts):
    p = os.path.join(ROOT, *parts)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    return p


def write_json(data, *parts):
    with open(path(*parts), "w") as f:
        json.dump(data, f, indent=1)
        f.write("\n")


def write_png(pixels, w, h, *parts):
    raw = b"".join(b"\0" + b"".join(bytes(pixels.get((x, y), (0, 0, 0, 0))) for x in range(w)) for y in range(h))
    def chunk(kind, body):
        return struct.pack(">I", len(body)) + kind + body + struct.pack(">I", zlib.crc32(kind + body))
    with open(path(*parts), "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def shade(color, k):
    return tuple(max(0, min(255, round(c * k))) for c in color[:3]) + (255,)


def mix(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a[:3], b[:3])) + (255,)


# ---------------------------------------------------------------- modeliai

class Model:
    """Bedrock geometrija su automatiškai supakuotu „box UV“. Gyvūnas žiūri į -Z, kairė pusė yra +X."""

    def __init__(self, name, tex, seed):
        self.name, self.tw, self.th = name, tex[0], tex[1]
        self.bones, self.cubes, self.pixels = [], [], {}
        self.rng = random.Random(seed)

    def bone(self, name, parent, pivot, rotation=None):
        b = {"name": name, "pivot": list(pivot)}
        if parent:
            b["parent"] = parent
        if rotation:
            b["rotation"] = list(rotation)
        b["cubes"] = []
        self.bones.append(b)
        return b

    def cube(self, bone, origin, size, paint, inflate=0):
        c = {"origin": list(origin), "size": list(size)}
        if inflate:
            c["inflate"] = inflate
        bone["cubes"].append(c)
        self.cubes.append((c, paint))

    def mirrored(self, name, parent, pivot, cubes, rotation=None, child=None):
        """Kairė ir dešinė galūnė: name_left / name_right."""
        for side, s in (("left", 1), ("right", -1)):
            par = parent + "_" + side if child else parent
            rot = rotation and (rotation[0], rotation[1] * s, rotation[2] * s)
            b = self.bone(f"{name}_{side}", par, (pivot[0] * s, pivot[1], pivot[2]), rot)
            for origin, size, paint in cubes:
                x = origin[0] if s == 1 else -origin[0] - size[0]
                self.cube(b, (x, origin[1], origin[2]), size, paint)

    def pack(self):
        """Lentyninis pakavimas: aukščiausi kubai pirmi."""
        x = y = shelf = 0
        for c, paint in sorted(self.cubes, key=lambda e: -(e[0]["size"][1] + e[0]["size"][2])):
            w, h, d = c["size"]
            fw, fh = 2 * (w + d), h + d
            if x + fw > self.tw:
                x, y, shelf = 0, y + shelf, 0
            if y + fh > self.th:
                raise SystemExit(f"{self.name}: tekstūra per maža")
            c["uv"] = [x, y]
            self.paint(c, paint)
            x, shelf = x + fw, max(shelf, fh)

    def paint(self, c, paint):
        (u, v), (w, h, d), o = c["uv"], c["size"], c["origin"]
        def put(px, py, face, X, Y, Z):
            self.pixels[(px, py)] = paint(self.rng, face, X, Y, Z, (w, h, d))
        # X, Y, Z yra modelio koordinatės, todėl raštas tęsiasi per visas kubo puses
        for a in range(w):
            for b in range(d):
                put(u + d + a, v + b, "up", o[0] + w - 1 - a, o[1] + h, o[2] + d - 1 - b)
                put(u + d + w + a, v + b, "down", o[0] + w - 1 - a, o[1], o[2] + d - 1 - b)
        for b in range(h):
            Y = o[1] + h - 1 - b
            for a in range(d):
                put(u + a, v + d + b, "side", o[0] + w, Y, o[2] + d - 1 - a)
                put(u + d + w + a, v + d + b, "side", o[0], Y, o[2] + a)
            for a in range(w):
                put(u + d + a, v + d + b, "front", o[0] + w - 1 - a, Y, o[2])
                put(u + 2 * d + w + a, v + d + b, "back", o[0] + a, Y, o[2] + d)

    def save(self, bounds):
        self.pack()
        write_json({"format_version": "1.12.0", "minecraft:geometry": [{
            "description": {"identifier": f"geometry.jura.{self.name}", "texture_width": self.tw, "texture_height": self.th,
                            "visible_bounds_width": bounds[0], "visible_bounds_height": bounds[1], "visible_bounds_offset": [0, bounds[1] / 2, 0]},
            "bones": self.bones}]}, "geckolib", "models", "entity", self.name + ".geo.json")
        write_png(self.pixels, self.tw, self.th, "textures", "entity", self.name + ".png")


def skin(base, dark, belly, low, high, stripe=0, width=2, only=("up", "side", "back", "front")):
    """Žvynuota oda: tamsesnė nugara, šviesesnis pilvas, skersiniai dryžiai palei Z ašį."""
    def paint(rng, face, X, Y, Z, size):
        t = max(0.0, min(1.0, (Y - low) / max(1, high - low)))
        color = mix(belly, base, min(1, t * 2.2)) if face != "down" else belly + (255,)
        if stripe and face in only and t > 0.35:
            wave_ = math.sin(Y * 0.55) * 1.6
            if (Z + wave_) % stripe < width:
                color = mix(color, dark, 0.75)
        if t > 0.9 or face == "up":
            color = mix(color, dark, 0.3)
        k = 1 + rng.uniform(-0.07, 0.07) - (0.10 if (X + Y * 3 + Z * 2) % 5 == 0 else 0)
        return shade(color, k)
    return paint


def plain(color, noise=0.06):
    return lambda rng, face, X, Y, Z, size: shade(color, 1 + rng.uniform(-noise, noise))


def eye(iris):
    def paint(rng, face, X, Y, Z, size):
        return (15, 12, 10, 255) if int(Z) % 2 == 0 else iris + (255,)
    return paint


def teeth():
    def paint(rng, face, X, Y, Z, size):
        return shade((236, 228, 200), 1 if (int(X) + int(Z)) % 2 else 0.78)
    return paint


def tyrannosaurus():
    m = Model("tyrannosaurus", (256, 256), 1)
    colors = COLORS["tyrannosaurus"]
    base, dark, belly = colors["base"], colors["dark"], colors["belly"]
    body_skin = skin(base, dark, belly, 28, 52, 7, 3)
    leg = skin(base, dark, (120, 94, 62), 0, 40, 6, 2)
    claw, tooth = plain((40, 34, 30)), teeth()
    root = m.bone("root", None, (0, 0, 0))
    body = m.bone("body", "root", (0, 40, 4))
    m.cube(body, (-9, 30, -12), (18, 20, 28), body_skin)
    m.cube(body, (-7, 33, -17), (14, 16, 5), body_skin)
    m.cube(body, (-2, 50, -8), (4, 2, 22), plain(dark))
    neck = m.bone("neck", "body", (0, 44, -15), (-18, 0, 0))
    m.cube(neck, (-6, 37, -27), (12, 14, 14), body_skin)
    head = m.bone("head", "neck", (0, 45, -26), (18, 0, 0))
    hs = skin(base, dark, belly, 40, 58, 6, 2)
    m.cube(head, (-7, 45, -40), (14, 12, 15), hs)
    m.cube(head, (-5, 45, -53), (10, 9, 13), hs)
    m.cube(head, (5, 55, -38), (3, 3, 8), plain(dark))
    m.cube(head, (-8, 55, -38), (3, 3, 8), plain(dark))
    m.cube(head, (7, 52, -36), (1, 2, 3), eye(colors["eye"]))
    m.cube(head, (-8, 52, -36), (1, 2, 3), eye(colors["eye"]))
    m.cube(head, (-4, 43, -52), (8, 2, 20), tooth)
    jaw = m.bone("jaw", "head", (0, 44, -28))
    m.cube(jaw, (-5, 39, -50), (10, 4, 23), skin(belly, dark, belly, 36, 44))
    m.cube(jaw, (-4, 43, -49), (8, 1, 16), tooth)
    m.mirrored("arm", "body", (8, 37, -13), [((7, 29, -15), (3, 9, 4), leg), ((7, 28, -20), (3, 3, 6), leg), ((7, 28, -22), (3, 2, 2), claw)])
    m.mirrored("leg", "body", (8, 38, 5), [((5, 19, -2), (8, 22, 13), leg)])
    m.mirrored("shin", "leg", (9, 21, 8), [((6, 5, 4), (6, 17, 7), leg)], child=True)
    m.mirrored("foot", "shin", (9, 6, 7), [((5, 0, -5), (8, 6, 14), leg), ((5, 0, -9), (2, 3, 4), claw), ((8, 0, -9), (2, 3, 4), claw), ((11, 0, -9), (2, 3, 4), claw)], child=True)
    tail = m.bone("tail1", "body", (0, 43, 15))
    m.cube(tail, (-7, 33, 15), (14, 15, 16), body_skin)
    tail = m.bone("tail2", "tail1", (0, 42, 30))
    m.cube(tail, (-5, 36, 30), (10, 10, 18), body_skin)
    tail = m.bone("tail3", "tail2", (0, 41, 47))
    m.cube(tail, (-3, 38, 47), (6, 6, 20), body_skin)
    m.save((9, 5))


def velociraptor():
    m = Model("velociraptor", (128, 128), 2)
    colors = COLORS["velociraptor"]
    base, dark, belly = colors["base"], colors["dark"], colors["belly"]
    s = skin(base, dark, belly, 11, 22, 4, 1)
    leg = skin(base, dark, (150, 144, 112), 0, 14, 4, 1)
    feather, claw = plain(colors["feather"], 0.15), plain((30, 26, 26))
    m.bone("root", None, (0, 0, 0))
    body = m.bone("body", "root", (0, 16, 1))
    m.cube(body, (-3, 12, -6), (6, 8, 13), s)
    neck = m.bone("neck", "body", (0, 18, -5), (-30, 0, 0))
    m.cube(neck, (-2, 16, -11), (4, 5, 8), s)
    head = m.bone("head", "neck", (0, 19, -10), (30, 0, 0))
    hs = skin(base, dark, belly, 17, 25, 4, 1)
    m.cube(head, (-3, 18, -15), (6, 6, 6), hs)
    m.cube(head, (-2, 18, -22), (4, 4, 7), hs)
    m.cube(head, (3, 21, -14), (1, 2, 2), eye(colors["eye"]))
    m.cube(head, (-4, 21, -14), (1, 2, 2), eye(colors["eye"]))
    m.cube(head, (-1, 24, -13), (2, 3, 6), feather)
    jaw = m.bone("jaw", "head", (0, 18, -11))
    m.cube(jaw, (-2, 16, -21), (4, 1, 10), skin(belly, dark, belly, 14, 18))
    m.cube(jaw, (-2, 17, -21), (4, 1, 8), teeth())
    m.mirrored("arm", "body", (3, 15, -4), [((3, 9, -6), (2, 7, 3), s), ((5, 8, -5), (1, 7, 6), feather), ((3, 8, -9), (2, 2, 3), claw)])
    m.mirrored("leg", "body", (3, 15, 2), [((2, 7, -1), (3, 9, 6), leg)])
    m.mirrored("shin", "leg", (3.5, 8, 3), [((2, 2, 2), (3, 6, 3), leg)], child=True)
    m.mirrored("foot", "shin", (3.5, 2, 3), [((2, 0, -3), (3, 2, 7), leg), ((2, 2, -3), (1, 3, 2), claw)], child=True)
    tail = m.bone("tail1", "body", (0, 17, 7))
    m.cube(tail, (-2, 14, 7), (4, 5, 9), s)
    tail = m.bone("tail2", "tail1", (0, 17, 16))
    m.cube(tail, (-1, 15, 16), (2, 3, 11), s)
    m.cube(tail, (-3, 16, 23), (6, 1, 6), feather)
    m.save((4, 2))


def triceratops():
    m = Model("triceratops", (256, 128), 3)
    colors = COLORS["triceratops"]
    base, dark, belly = colors["base"], colors["dark"], colors["belly"]
    s = skin(base, dark, belly, 10, 34, 9, 2)
    leg = skin(base, dark, (120, 114, 88), 0, 18)
    horn, hoof = plain((226, 214, 180)), plain((70, 62, 52))
    m.bone("root", None, (0, 0, 0))
    body = m.bone("body", "root", (0, 22, 2))
    m.cube(body, (-10, 12, -13), (20, 20, 30), s)
    m.cube(body, (-7, 32, -9), (14, 2, 22), s)
    head = m.bone("head", "body", (0, 21, -13))
    hs = skin(base, dark, belly, 8, 30)
    def frill(rng, face, X, Y, Z, size):
        r = math.hypot(X + 0.5, Y - 22)
        color = (166, 78, 50) if 7 < r < 10 else (212, 166, 96) if 10 <= r < 12 else dark if r >= 12 else base
        return shade(color, 1 + rng.uniform(-0.08, 0.08))
    m.cube(head, (-11, 18, -17), (22, 18, 3), frill)
    m.cube(head, (-6, 12, -28), (12, 13, 13), hs)
    m.cube(head, (-4, 12, -35), (8, 8, 7), hs)
    m.cube(head, (-3, 11, -38), (6, 7, 3), hoof)
    m.cube(head, (6, 20, -25), (1, 2, 3), eye(colors["eye"]))
    m.cube(head, (-7, 20, -25), (1, 2, 3), eye(colors["eye"]))
    nose = m.bone("nose_horn", "head", (0, 20, -32), (-15, 0, 0))
    m.cube(nose, (-1, 20, -34), (2, 5, 3), horn)
    m.mirrored("horn", "head", (4, 24, -25), [((3, 23, -36), (2, 3, 12), horn), ((3, 24, -43), (2, 2, 7), horn)], (-22, -8, 0))
    jaw = m.bone("jaw", "head", (0, 12, -20))
    m.cube(jaw, (-3, 9, -34), (6, 3, 14), skin(belly, dark, belly, 8, 14))
    m.mirrored("front_leg", "body", (7, 15, -8), [((4, 0, -11), (6, 16, 7), leg), ((4, 0, -12), (6, 2, 1), hoof)])
    m.mirrored("back_leg", "body", (7, 17, 11), [((3, 0, 7), (7, 18, 9), leg), ((3, 0, 6), (7, 2, 1), hoof)])
    tail = m.bone("tail1", "body", (0, 24, 16))
    m.cube(tail, (-6, 15, 16), (12, 13, 10), s)
    tail = m.bone("tail2", "tail1", (0, 22, 26))
    m.cube(tail, (-3, 16, 26), (6, 7, 14), s)
    m.save((5, 3))


# ---------------------------------------------------------------- animacijos

def swing(length, amp, phase=0.0, offset=0.0, axis=0, steps=8):
    """Sinusinis judesys, kurio pradžia ir pabaiga sutampa."""
    keys = {}
    for i in range(steps + 1):
        v = [0, 0, 0]
        v[axis] = round(offset + amp * math.sin(2 * math.pi * (i / steps + phase)), 2)
        keys[f"{length * i / steps:.4f}"] = v
    return {"rotation": keys}


def keyed(*frames, axis=0):
    keys = {}
    for t, value in frames:
        v = [0, 0, 0]
        v[axis] = value
        keys[f"{t:.4f}"] = v
    return {"rotation": keys}


def anim(length, loop, bones):
    a = {"animation_length": length, "bones": bones}
    if loop:
        a["loop"] = True
    return a


def biped(name, step, run):
    def gait(length, amp, lean):
        bones = {"tail1": swing(length, 5, 0.1, axis=1), "tail2": swing(length, 8, 0.0, axis=1), "neck": swing(length, 3, 0.25),
                 "body": swing(length, 1.5, 0, lean, axis=0)}
        if name == "tyrannosaurus":
            bones["tail3"] = swing(length, 10, -0.1, axis=1)
        for side, ph in (("left", 0.0), ("right", 0.5)):
            bones[f"leg_{side}"] = swing(length, amp, ph)
            bones[f"shin_{side}"] = swing(length, amp * 0.6, ph + 0.25, amp * 0.4)
            bones[f"foot_{side}"] = swing(length, amp * 0.6, ph - 0.25, -amp * 0.4)
            bones[f"arm_{side}"] = swing(length, 6, ph)
        return anim(length, True, bones)
    idle = {"neck": swing(4, 2), "jaw": swing(4, 2, 0, 2), "tail1": swing(4, 4, 0, axis=1), "tail2": swing(4, 6, -0.12, axis=1),
            "arm_left": swing(4, 4), "arm_right": swing(4, 4, 0.1)}
    attack = {"neck": keyed((0, 0), (0.15, -14), (0.3, 22), (0.6, 0)), "head": keyed((0, 0), (0.15, -10), (0.3, 8), (0.6, 0)),
              "jaw": keyed((0, 0), (0.15, 32), (0.3, 0), (0.6, 0))}
    roar = {"neck": keyed((0, 0), (0.4, -20), (1.5, -16), (2, 0)), "head": keyed((0, 0), (0.4, -10), (1.5, -8), (2, 0)),
            "jaw": keyed((0, 0), (0.4, 34), (1.0, 28), (1.5, 34), (2, 0)), "tail1": keyed((0, 0), (0.5, 10), (1.0, -10), (1.5, 8), (2, 0), axis=1)}
    write_json({"format_version": "1.8.0", "animations": {"idle": anim(4, True, idle), "walk": gait(step, 24, 0), "run": gait(run, 38, 4),
                "attack": anim(0.6, False, attack), "roar": anim(2, False, roar)}}, "geckolib", "animations", "entity", name + ".animation.json")


def quadruped(name):
    def gait(length, amp):
        bones = {"tail1": swing(length, 5, axis=1), "tail2": swing(length, 7, -0.1, axis=1), "head": swing(length, 2, 0.2)}
        for leg, ph in (("front_leg_left", 0), ("back_leg_right", 0.1), ("front_leg_right", 0.5), ("back_leg_left", 0.6)):
            bones[leg] = swing(length, amp, ph)
        return anim(length, True, bones)
    idle = {"head": swing(5, 3, 0, 2), "jaw": swing(5, 2, 0, 2), "tail1": swing(5, 5, axis=1), "tail2": swing(5, 8, -0.1, axis=1)}
    attack = {"head": keyed((0, 0), (0.2, 24), (0.4, -26), (0.7, 0)), "body": keyed((0, 0), (0.2, 3), (0.4, -4), (0.7, 0))}
    roar = {"head": keyed((0, 0), (0.4, -16), (1.4, -12), (1.8, 0)), "jaw": keyed((0, 0), (0.4, 22), (1.4, 18), (1.8, 0))}
    write_json({"format_version": "1.8.0", "animations": {"idle": anim(5, True, idle), "walk": gait(1.2, 20), "run": gait(0.6, 32),
                "attack": anim(0.7, False, attack), "roar": anim(1.8, False, roar)}}, "geckolib", "animations", "entity", name + ".animation.json")


# ---------------------------------------------------------------- blokai ir daiktai (16x16)

def canvas(fn, *parts):
    write_png({(x, y): fn(x, y) for x in range(16) for y in range(16)}, 16, 16, "textures", *parts)


def noise(rng, color, amount):
    return shade(color, 1 + rng.uniform(-amount, amount))


FOSSIL_ART = ["................", "....####........", "..##....##......", ".#..####..#.....", ".#.#....#.#.....", ".#.#.##.#..#....",
              ".#.#..#.#..#....", ".#..##..#..#....", "..#....#..#.....", "...####..#......", ".......##...##..", "......#....#..#.",
              ".........##.#.#.", "........#..#..#.", ".........##..#..", "................"]
VIAL_ART = ["................", "......cccc......", "......cccc......", "......g..g......", "......g..g......", "......g..g......", ".....g....g.....",
            ".....gLLLLg.....", ".....gLlLLg.....", ".....gLLLLg.....", ".....gLLlLg.....", ".....gLLLLg.....", ".....gLLLLg.....", "......gggg......",
            "................", "................"]
EGG_ART = ["................", "................", "......####......", ".....######.....", "....########....", "....########....", "...##########...",
           "...##########...", "...##########...", "...##########...", "...##########...", "....########....", "....########....", ".....######.....",
           "................", "................"]


def textures():
    rng = random.Random(7)
    bone, bone_dark, clear = (226, 214, 180, 255), (150, 134, 100, 255), (0, 0, 0, 0)
    for name, stone in (("fossil_ore", (126, 126, 126)), ("deepslate_fossil_ore", (78, 78, 84))):
        def ore(x, y):
            if FOSSIL_ART[y][x] == "#":
                return noise(rng, bone, 0.08)
            if y and FOSSIL_ART[y - 1][x] == "#":
                return shade(stone, 0.6)
            return noise(rng, stone, 0.1)
        canvas(ore, "block", name + ".png")
    def fossil(x, y):
        edge = math.hypot(x - 7.5, y - 7.5)
        if edge > 7.3 + rng.uniform(-0.5, 0.3):
            return clear
        return noise(rng, bone, 0.06) if FOSSIL_ART[y][x] == "#" else noise(rng, (134, 116, 92), 0.1)
    canvas(fossil, "item", "fossil.png")
    species = {"triceratops": ((120, 160, 80), (212, 166, 96)), "velociraptor": ((60, 140, 150), (226, 110, 50)), "tyrannosaurus": ((170, 60, 44), (70, 44, 30))}
    for name, (main, spot) in species.items():
        def vial(x, y):
            return {".": clear, "c": noise(rng, (120, 84, 56), 0.08), "g": (206, 226, 232, 255), "L": noise(rng, main, 0.1), "l": shade(main, 1.5)}[VIAL_ART[y][x]]
        canvas(vial, "item", name + "_dna.png")
        spots = [(rng.randrange(3, 13), rng.randrange(3, 13)) for _ in range(7)]
        def egg(x, y):
            if EGG_ART[y][x] == ".":
                return clear
            near = any(abs(x - a) + abs(y - b) <= 1 for a, b in spots)
            return noise(rng, shade(spot if near else main, 1.15 - (x + y) * 0.018), 0.04)
        canvas(egg, "item", name + "_spawn_egg.png")
    steel = (150, 156, 164)
    canvas(lambda x, y: noise(rng, shade(steel, 1.15 if x % 8 == 1 else 0.72 if x % 8 == 7 else 1), 0.04) if (x % 8, y % 8) != (4, 3) else (90, 94, 100, 255), "block", "steel.png")
    def panel(x, y):
        if x in (0, 15) or y in (0, 15):
            return noise(rng, (92, 98, 106), 0.05)
        return (70, 74, 80, 255) if (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)) else noise(rng, (176, 182, 186), 0.03)
    canvas(panel, "block", "machine_side.png")
    def analyzer_front(on):
        def f(x, y):
            if 3 <= x <= 12 and 3 <= y <= 9:  # ekranas su DNR spirale
                a = 6 + round(2.4 * math.sin((x - 3) * 0.75))
                b = 6 - round(2.4 * math.sin((x - 3) * 0.75))
                if y in (a, b):
                    return (120, 255, 170, 255) if on else (50, 110, 80, 255)
                return (14, 44, 36, 255) if on else (18, 24, 26, 255)
            if y == 12 and x in (4, 6, 8):
                return ((230, 70, 50), (240, 190, 60), (80, 210, 90))[(x - 4) // 2] + (255,)
            return panel(x, y)
        return f
    def incubator_front(on):
        def f(x, y):
            if 2 <= x <= 13 and 2 <= y <= 12:  # langas, viduje kiaušinis
                if math.hypot((x - 7.5) / 3.2, (y - 8) / 4) < 1:
                    return noise(rng, (236, 226, 196), 0.04)
                return noise(rng, (232, 140, 50) if on else (62, 52, 48), 0.05)
            return panel(x, y)
        return f
    for on, suffix in ((False, ""), (True, "_on")):
        canvas(analyzer_front(on), "block", f"dna_analyzer_front{suffix}.png")
        canvas(incubator_front(on), "block", f"incubator_front{suffix}.png")
    canvas(lambda x, y: panel(x, y) if min(x, y, 15 - x, 15 - y) < 3 else noise(rng, (60, 66, 72), 0.06) if (x + y) % 3 else (110, 118, 126, 255), "block", "machine_top.png")


def block_models():
    cube = lambda name: write_json({"parent": "minecraft:block/cube_all", "textures": {"all": f"jura:block/{name}"}}, "models", "block", name + ".json")
    item = lambda name, model: write_json({"model": {"type": "minecraft:model", "model": f"jura:{model}"}}, "items", name + ".json")
    for ore in ("fossil_ore", "deepslate_fossil_ore"):
        cube(ore)
        write_json({"variants": {"": {"model": f"jura:block/{ore}"}}}, "blockstates", ore + ".json")
        item(ore, "block/" + ore)
    turns = {"north": 0, "east": 90, "south": 180, "west": 270}
    for machine in ("dna_analyzer", "incubator"):
        variants = {}
        for on, suffix in (("false", ""), ("true", "_on")):
            write_json({"parent": "minecraft:block/orientable", "textures": {"front": f"jura:block/{machine}_front{suffix}", "side": "jura:block/machine_side",
                        "top": "jura:block/machine_top"}}, "models", "block", f"{machine}{suffix}.json")
            for facing, y in turns.items():
                variants[f"facing={facing},working={on}"] = {"model": f"jura:block/{machine}{suffix}"} | ({"y": y} if y else {})
        write_json({"variants": variants}, "blockstates", machine + ".json")
        item(machine, "block/" + machine)
    steel = {"textures": {"texture": "jura:block/steel"}}
    for model, parent in (("steel_fence_post", "fence_post"), ("steel_fence_side", "fence_side"), ("steel_fence_inventory", "fence_inventory"),
                          ("steel_gate", "template_fence_gate"), ("steel_gate_open", "template_fence_gate_open"),
                          ("steel_gate_wall", "template_fence_gate_wall"), ("steel_gate_wall_open", "template_fence_gate_wall_open")):
        write_json({"parent": f"minecraft:block/{parent}"} | steel, "models", "block", model + ".json")
    write_json({"multipart": [{"apply": {"model": "jura:block/steel_fence_post"}}] + [
        {"apply": {"model": "jura:block/steel_fence_side", "uvlock": True} | ({"y": y} if y else {}), "when": {side: "true"}} for side, y in turns.items()]},
        "blockstates", "steel_fence.json")
    gate = {}
    for facing, y in {"south": 0, "west": 90, "north": 180, "east": 270}.items():
        for wall in ("false", "true"):
            for opened in ("false", "true"):
                model = "jura:block/steel_gate" + ("_wall" if wall == "true" else "") + ("_open" if opened == "true" else "")
                gate[f"facing={facing},in_wall={wall},open={opened}"] = {"model": model, "uvlock": True} | ({"y": y} if y else {})
    write_json({"variants": gate}, "blockstates", "steel_gate.json")
    item("steel_fence", "block/steel_fence_inventory")
    item("steel_gate", "block/steel_gate")
    for name in ["fossil"] + [f"{s}_{k}" for s in ("triceratops", "velociraptor", "tyrannosaurus") for k in ("dna", "spawn_egg")]:
        write_json({"parent": "minecraft:item/generated", "textures": {"layer0": f"jura:item/{name}"}}, "models", "item", name + ".json")
        item(name, "item/" + name)


# ---------------------------------------------------------------- garsai (sintezuoti, mono)

RATE = 44100


def synth(length, pitch, growl, breath, harmonics, seed):
    """Balsas: pitch(t) Hz pagrindas su obertonais, virpesiu (growl) ir filtruotu triukšmu (breath)."""
    rng, out, phase, low = random.Random(seed), [], 0.0, 0.0
    n = int(RATE * length)
    for i in range(n):
        t = i / n
        phase += pitch(t) / RATE
        tone = sum(math.sin(2 * math.pi * phase * h) / h ** 0.8 for h in range(1, harmonics + 1))
        low += 0.12 * (rng.uniform(-1, 1) - low)
        rough = 1 - growl * (0.5 + 0.5 * math.sin(2 * math.pi * 27 * i / RATE + 2 * math.sin(2 * math.pi * 5 * i / RATE)))
        envelope = min(1, t / 0.08) * min(1, (1 - t) / 0.35)
        out.append((tone * rough * 0.4 + low * breath * 4) * envelope)
    peak = max(map(abs, out))
    return [math.tanh(1.6 * v / peak) * 0.9 for v in out]


def sounds(folder):
    os.makedirs(folder, exist_ok=True)
    clips = {
        "tyrannosaurus_roar": synth(2.4, lambda t: 62 + 46 * math.sin(math.pi * min(1, t * 1.5)) - 18 * t, 0.65, 0.9, 14, 11),
        "velociraptor_call": synth(0.55, lambda t: 620 + 520 * math.sin(math.pi * t) + 60 * math.sin(60 * t), 0.5, 0.35, 5, 12),
        "triceratops_call": synth(1.5, lambda t: 118 - 34 * t + 6 * math.sin(26 * t), 0.35, 0.45, 9, 13),
    }
    for name, data in clips.items():
        with wave.open(os.path.join(folder, name + ".wav"), "wb") as w:
            w.setnchannels(1), w.setsampwidth(2), w.setframerate(RATE)
            w.writeframes(b"".join(struct.pack("<h", int(v * 32767)) for v in data))
    write_json({name: {"subtitle": f"subtitles.jura.{name}", "sounds": [f"jura:{name}"]} for name in clips}, "sounds.json")


if __name__ == "__main__":
    tyrannosaurus(), velociraptor(), triceratops()
    biped("tyrannosaurus", 1.4, 0.8), biped("velociraptor", 0.8, 0.45), quadruped("triceratops")
    textures(), block_models()
    if len(sys.argv) > 1:
        sounds(sys.argv[1])
