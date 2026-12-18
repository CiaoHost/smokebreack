"""Generates the car + Gallone models (Java), all their textures, and the lighter item textures/models.

Usage: python3 -I gen_v2.py <project root>
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw

root = sys.argv[1]
res = os.path.join(root, "src/main/resources")
cdir = os.path.join(root, "src/main/java/com/smokebreak/client")
M = "smokebreak"
tex_entity = os.path.join(res, f"assets/{M}/textures/entity")
tex_item = os.path.join(res, f"assets/{M}/textures/item")
mdl_item = os.path.join(res, f"assets/{M}/models/item")
os.makedirs(tex_entity, exist_ok=True)


def write_json(path, obj):
    with open(path, "w") as f:
        json.dump(obj, f, indent=2)


# ======================================================================= palette
BLUE = (30, 86, 200, 255)
BLUE_D = (20, 58, 148, 255)
BLUE_L = (74, 134, 238, 255)
NAVY = (12, 30, 80, 255)
BLACK = (24, 24, 28, 255)
TREAD = (38, 38, 42, 255)
UNDER = (36, 36, 40, 255)
FLOOR = (58, 58, 64, 255)
BUMPER = (52, 54, 60, 255)
BUMPER_L = (78, 80, 88, 255)
CHROME = (186, 192, 202, 255)
RIM = (196, 201, 211, 255)
RIM_D = (128, 133, 145, 255)
SEAT = (70, 78, 94, 255)
SEAT_L = (98, 108, 126, 255)
DASH = (44, 46, 52, 255)
DASH_L = (66, 68, 76, 255)
HEADLINER = (206, 205, 198, 255)
LENS = (252, 250, 222, 255)
LAMP_BODY = (196, 202, 210, 255)
AMBER = (255, 170, 40, 255)
RED = (205, 30, 30, 255)
RED_L = (255, 60, 50, 255)
WHITE = (242, 242, 240, 255)
PLATE_BLUE = (30, 70, 170, 255)
EXH = (112, 114, 120, 255)


# ======================================================================= helpers
def regions(u, v, w, h, d):
    """Where each face of a box lives in the texture (same layout as vanilla's Cube)."""
    return {
        "up": (u + d, v, w, d),
        "down": (u + d + w, v, w, d),
        "west": (u, v + d, d, h),
        "north": (u + d, v + d, w, h),
        "east": (u + d + w, v + d, d, h),
        "south": (u + 2 * d + w, v + d, w, h),
    }


def pack(parts, tw, th):
    placed = {}
    cx = cy = rowh = 0
    for p in parts:
        for i, c in enumerate(p["cubes"]):
            w, h, d = int(c[3]), int(c[4]), int(c[5])
            W, H = 2 * d + 2 * w, d + h
            if cx + W > tw:
                cx, cy, rowh = 0, cy + rowh, 0
            placed[(p["name"], i)] = (cx, cy)
            cx += W
            rowh = max(rowh, H)
    assert cy + rowh <= th, f"texture too small: needs {cy + rowh} rows, has {th}"
    return placed


def fl(n):
    return f"{float(n)}F"


def gen_layer(parts, placed, tw, th, method):
    out = [f"    public static LayerDefinition {method}() {{",
           "        MeshDefinition mesh = new MeshDefinition();",
           "        PartDefinition root = mesh.getRoot();"]
    for p in parts:
        parent = "root" if p["parent"] == "root" else "p_" + p["parent"]
        cube = "CubeListBuilder.create()"
        for i, c in enumerate(p["cubes"]):
            u, v = placed[(p["name"], i)]
            x, y, z, w, h, d = c[:6]
            cube += f".texOffs({u}, {v}).addBox({fl(x)}, {fl(y)}, {fl(z)}, {fl(w)}, {fl(h)}, {fl(d)})"
        ox, oy, oz = p["off"]
        rot = p.get("rot", (0, 0, 0))
        if any(rot):
            pose = f"PartPose.offsetAndRotation({fl(ox)}, {fl(oy)}, {fl(oz)}, {fl(rot[0])}, {fl(rot[1])}, {fl(rot[2])})"
        else:
            pose = f"PartPose.offset({fl(ox)}, {fl(oy)}, {fl(oz)})"
        out.append(f'        PartDefinition p_{p["name"]} = {parent}.addOrReplaceChild("{p["name"]}", {cube}, {pose});')
    out.append(f"        return LayerDefinition.create(mesh, {tw}, {th});")
    out.append("    }")
    return "\n".join(out)


class Canvas:
    def __init__(self, tw, th):
        self.img = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
        self.dr = ImageDraw.Draw(self.img)

    def rect(self, x, y, w, h, c):
        x, y, w, h = int(x), int(y), int(w), int(h)
        if w > 0 and h > 0:
            self.dr.rectangle([x, y, x + w - 1, y + h - 1], fill=c)

    def save(self, path):
        self.img.save(path)


def paint_all(parts, placed, painters, canvas, mode):
    for p in parts:
        for i, c in enumerate(p["cubes"]):
            u, v = placed[(p["name"], i)]
            w, h, d = int(c[3]), int(c[4]), int(c[5])
            R = regions(u, v, w, h, d)
            painters[c[6]](canvas, R, w, h, d, mode)


def fill_all(cv, R, color):
    for rx, ry, rw, rh in R.values():
        cv.rect(rx, ry, rw, rh, color)


# ======================================================================= CAR: painters
def p_chassis(cv, R, w, h, d, mode):
    if mode != "main":
        return
    for k, (rx, ry, rw, rh) in R.items():
        cv.rect(rx, ry, rw, rh, FLOOR if k == "up" else (UNDER if k == "down" else BLUE))
    for k in ("west", "east"):
        rx, ry, rw, rh = R[k]
        cv.rect(rx, ry, rw, 1, BLUE_L)                   # shoulder highlight
        cv.rect(rx, ry + int(rh * 0.45), rw, 1, BLUE_D)  # character line
        cv.rect(rx, ry + rh - 2, rw, 2, BLUE_D)          # lower shade
    for k in ("north", "south"):
        rx, ry, rw, rh = R[k]
        cv.rect(rx, ry, rw, 1, BLUE_L)
        cv.rect(rx, ry + rh - 2, rw, 2, BLUE_D)


def p_hood(cv, R, w, h, d, mode):
    if mode != "main":
        return
    fill_all(cv, R, BLUE)
    rx, ry, rw, rh = R["up"]
    cv.rect(rx, ry, rw, rh, BLUE_L)
    cv.rect(rx + rw // 2, ry, 1, rh, BLUE)               # centre crease
    cv.rect(rx + 3, ry, 1, rh, BLUE)
    cv.rect(rx + rw - 4, ry, 1, rh, BLUE)


def p_flat(color, light=None):
    def f(cv, R, w, h, d, mode):
        if mode != "main":
            return
        fill_all(cv, R, color)
        if light:
            rx, ry, rw, rh = R["up"]
            cv.rect(rx, ry, rw, rh, light)
    return f


def p_bumper_f(cv, R, w, h, d, mode):
    if mode != "main":
        return
    fill_all(cv, R, BUMPER)
    rx, ry, rw, rh = R["up"]
    cv.rect(rx, ry, rw, rh, BUMPER_L)
    rx, ry, rw, rh = R["north"]
    cv.rect(rx + 8, ry + 1, rw - 16, rh - 1, BLACK)       # lower air intake
    for i in range(2, rh, 2):
        cv.rect(rx + 8, ry + i, rw - 16, 1, BUMPER)
    cv.rect(rx + 2, ry + 2, 4, 2, BLACK)                  # fog light recesses
    cv.rect(rx + rw - 6, ry + 2, 4, 2, BLACK)
    cv.rect(rx + 3, ry + 2, 2, 2, LENS)
    cv.rect(rx + rw - 5, ry + 2, 2, 2, LENS)


def p_bumper_r(cv, R, w, h, d, mode):
    if mode != "main":
        return
    fill_all(cv, R, BUMPER)
    rx, ry, rw, rh = R["up"]
    cv.rect(rx, ry, rw, rh, BUMPER_L)
    rx, ry, rw, rh = R["south"]
    cv.rect(rx + 1, ry + 1, 4, 2, RED)                    # reflectors
    cv.rect(rx + rw - 5, ry + 1, 4, 2, RED)


def p_lamp(cv, R, w, h, d, mode):
    if mode == "main":
        fill_all(cv, R, LAMP_BODY)
        rx, ry, rw, rh = R["north"]
        cv.rect(rx + 1, ry + 1, rw - 2, rh - 2, LENS)
        cv.rect(rx + 2, ry + 1, 2, rh - 2, (225, 228, 232, 255))   # reflector
        cv.rect(rx + 1, ry + rh - 1, rw - 2, 1, AMBER)             # indicator
    else:
        fill_all(cv, R, (255, 250, 215, 255))


def p_grille(cv, R, w, h, d, mode):
    if mode != "main":
        return
    fill_all(cv, R, BLACK)
    rx, ry, rw, rh = R["north"]
    for i in range(0, rh, 2):
        cv.rect(rx + 1, ry + i, rw - 2, 1, BUMPER_L)
    cv.rect(rx, ry, rw, 1, CHROME)


def p_plate(cv, R, w, h, d, mode):
    if mode != "main":
        return
    fill_all(cv, R, (200, 200, 205, 255))
    for k in ("north", "south"):
        rx, ry, rw, rh = R[k]
        cv.rect(rx, ry, rw, rh, (30, 30, 34, 255))
        cv.rect(rx + 1, ry + 1, rw - 2, rh - 2, WHITE)
        cv.rect(rx + 1, ry + 1, 1, rh - 2, PLATE_BLUE)
        for i in range(3, rw - 2, 2):                       # a hint of characters
            cv.rect(rx + i, ry + 1, 1, rh - 2, (50, 50, 56, 255))


def p_taillight(cv, R, w, h, d, mode):
    if mode == "main":
        fill_all(cv, R, RED)
        rx, ry, rw, rh = R["south"]
        cv.rect(rx, ry, rw, rh, RED)
        cv.rect(rx, ry, rw, 2, (150, 20, 20, 255))
        cv.rect(rx, ry + 5, rw, 2, AMBER)
        cv.rect(rx, ry + rh - 2, rw, 2, WHITE)
    else:
        rx, ry, rw, rh = R["south"]
        fill_all(cv, R, (255, 50, 45, 255))
        cv.rect(rx, ry + 5, rw, 2, (255, 190, 60, 255))
        cv.rect(rx, ry + rh - 2, rw, 2, (255, 255, 255, 255))


def p_roof(cv, R, w, h, d, mode):
    if mode != "main":
        return
    fill_all(cv, R, BLUE)
    rx, ry, rw, rh = R["up"]
    cv.rect(rx, ry, rw, rh, BLUE_L)
    rx, ry, rw, rh = R["down"]
    cv.rect(rx, ry, rw, rh, HEADLINER)


def p_wheel(cv, R, w, h, d, mode):
    if mode != "main":
        return
    fill_all(cv, R, TREAD)
    for k in ("north", "south", "up", "down"):
        rx, ry, rw, rh = R[k]
        for i in range(0, max(rw, rh), 2):
            cv.rect(rx, ry + i, rw, 1, BLACK)
    for k in ("west", "east"):
        rx, ry, rw, rh = R[k]
        cv.rect(rx, ry, rw, rh, BLACK)
        cxp, cyp = rx + rw / 2.0, ry + rh / 2.0
        cv.dr.ellipse([cxp - 4.6, cyp - 4.6, cxp + 4.6, cyp + 4.6], fill=RIM_D)
        cv.dr.ellipse([cxp - 4.0, cyp - 4.0, cxp + 4.0, cyp + 4.0], fill=RIM)
        for a in range(5):                                     # five spokes: you can see it spin
            ang = a * 2 * math.pi / 5 + math.pi / 2
            for t in range(1, 5):
                cv.rect(cxp + math.cos(ang) * t - 0.5, cyp + math.sin(ang) * t - 0.5, 1, 1, RIM_D)
        cv.dr.ellipse([cxp - 1.5, cyp - 1.5, cxp + 1.5, cyp + 1.5], fill=RIM_D)


def p_steer(cv, R, w, h, d, mode):
    if mode != "main":
        return
    fill_all(cv, R, BLACK)
    for k in ("north", "south"):
        rx, ry, rw, rh = R[k]
        cv.rect(rx, ry, rw, rh, BLACK)
        cv.rect(rx + 1, ry + 1, rw - 2, rh - 2, (0, 0, 0, 0))
        cv.rect(rx + 2, ry + rh // 2, rw - 4, 1, BLACK)
        cv.rect(rx + rw // 2 - 1, ry + rh // 2 - 1, 2, 2, DASH_L)


def p_dash(cv, R, w, h, d, mode):
    if mode != "main":
        return
    fill_all(cv, R, DASH)
    rx, ry, rw, rh = R["up"]
    cv.rect(rx, ry, rw, rh, DASH_L)
    rx, ry, rw, rh = R["south"]                                # faces the seats
    cv.rect(rx, ry, rw, rh, DASH)
    cv.rect(rx + 2, ry + 1, 7, 3, (20, 20, 24, 255))           # instrument cluster
    cv.rect(rx + 3, ry + 2, 2, 1, (120, 220, 255, 255))
    cv.rect(rx + rw // 2 - 3, ry + 2, 6, 3, (16, 16, 20, 255)) # radio
    cv.rect(rx + rw - 6, ry + 1, 4, 3, DASH_L)                 # glovebox


PAINTERS_CAR = {
    "chassis": p_chassis,
    "hood": p_hood,
    "bumper_f": p_bumper_f,
    "bumper_r": p_bumper_r,
    "lamp": p_lamp,
    "grille": p_grille,
    "plate": p_plate,
    "taillight": p_taillight,
    "roof": p_roof,
    "wheel": p_wheel,
    "steer": p_steer,
    "dash": p_dash,
    "pillar": p_flat(BLUE_D),
    "pillar_b": p_flat(BLACK),
    "rail": p_flat(BUMPER),
    "mirror": p_flat(BLUE, BLUE_L),
    "handle": p_flat(CHROME),
    "seam": p_flat(NAVY),
    "sill": p_flat(BUMPER),
    "arch": p_flat(BLACK),
    "wiper": p_flat(BLACK),
    "antenna": p_flat(BLACK),
    "exhaust": p_flat(EXH),
    "seat": p_flat(SEAT, SEAT_L),
}


def p_glass(cv, R, w, h, d, mode):
    fill_all(cv, R, (150, 198, 228, 82))
    for k in ("north", "south"):
        rx, ry, rw, rh = R[k]
        cv.rect(rx, ry, rw, max(2, rh // 8), (40, 70, 100, 130))      # sun strip
    for k in ("west", "east"):
        rx, ry, rw, rh = R[k]
        cv.rect(rx, ry, rw, rh, (150, 198, 228, 82))


# ======================================================================= CAR: geometry
# Boxy blue city hatchback, front = -Z, 1 px = 1/16 block, y negative = up.
CAR_PARTS = [
    {"name": "chassis", "parent": "root", "off": (0, 24, 0), "cubes": [
        (-14, -13, -23, 28, 10, 46, "chassis"),
        (-14, -12, -24, 28, 9, 1, "chassis"),            # front fascia
    ]},
    {"name": "hood", "parent": "root", "off": (0, 11, -9), "rot": (0.10, 0, 0), "cubes": [
        (-13.5, -2, -15, 27, 2, 15, "hood"),
    ]},
    {"name": "trim", "parent": "root", "off": (0, 24, 0), "cubes": [
        (-14.6, -6, -20, 1, 3, 40, "sill"),
        (13.6, -6, -20, 1, 3, 40, "sill"),
        (-14.5, -13, -8, 1, 10, 1, "seam"),
        (13.5, -13, -8, 1, 10, 1, "seam"),
        (-14.5, -13, 6, 1, 10, 1, "seam"),
        (13.5, -13, 6, 1, 10, 1, "seam"),
        (-14.5, -13, 19, 1, 10, 1, "seam"),
        (13.5, -13, 19, 1, 10, 1, "seam"),
        (-14.7, -11, 1, 1, 1, 3, "handle"),
        (13.7, -11, 1, 1, 1, 3, "handle"),
        (-14.7, -11, 9, 1, 1, 3, "handle"),
        (13.7, -11, 9, 1, 1, 3, "handle"),
        (-14.8, -14, -21, 1, 3, 14, "arch"),
        (13.8, -14, -21, 1, 3, 14, "arch"),
        (-14.8, -14, 6, 1, 3, 14, "arch"),
        (13.8, -14, 6, 1, 3, 14, "arch"),
    ]},
    {"name": "front_end", "parent": "root", "off": (0, 24, 0), "cubes": [
        (-14.5, -8, -26, 29, 5, 3, "bumper_f"),
        (-6, -11, -24.8, 12, 3, 1, "grille"),
        (-13.5, -12, -24.8, 7, 4, 1, "lamp"),
        (6.5, -12, -24.8, 7, 4, 1, "lamp"),
        (-5, -7, -26.6, 10, 3, 1, "plate"),
    ]},
    {"name": "rear_end", "parent": "root", "off": (0, 24, 0), "cubes": [
        (-14.5, -8, 23, 29, 5, 3, "bumper_r"),
        (-14, -20, 23, 3, 10, 1, "taillight"),
        (11, -20, 23, 3, 10, 1, "taillight"),
        (-5, -7, 26, 10, 3, 1, "plate"),
        (7, -3, 22, 3, 2, 5, "exhaust"),
    ]},
    {"name": "windshield_frame", "parent": "root", "off": (0, 11, -9), "rot": (-0.30, 0, 0), "cubes": [
        (-14, -20, -1, 2, 20, 2, "pillar"),
        (12, -20, -1, 2, 20, 2, "pillar"),
        (-10, -3.5, -2, 9, 1, 1, "wiper"),
        (1, -3.5, -2, 9, 1, 1, "wiper"),
    ]},
    {"name": "tailgate_frame", "parent": "root", "off": (0, 11, 22), "rot": (0.12, 0, 0), "cubes": [
        (-14, -20, -1, 3, 20, 3, "pillar"),
        (11, -20, -1, 3, 20, 3, "pillar"),
    ]},
    {"name": "cabin", "parent": "root", "off": (0, 24, 0), "cubes": [
        (-13.5, -34, -4.5, 27, 2, 26, "roof"),
        (-11, -35, -3, 1, 1, 24, "rail"),
        (10, -35, -3, 1, 1, 24, "rail"),
        (-14, -32, 5, 2, 19, 3, "pillar_b"),
        (12, -32, 5, 2, 19, 3, "pillar_b"),
        (-18, -26, -3, 4, 3, 2, "mirror"),
        (14, -26, -3, 4, 3, 2, "mirror"),
        (-11.5, -40, 17, 1, 6, 1, "antenna"),
    ]},
    {"name": "interior", "parent": "root", "off": (0, 24, 0), "cubes": [
        (-12.5, -15, -1, 10, 2, 10, "seat"),
        (2.5, -15, -1, 10, 2, 10, "seat"),
        (-12.5, -27, 9, 10, 12, 2, "seat"),
        (2.5, -27, 9, 10, 12, 2, "seat"),
        (-10.5, -31, 9, 6, 4, 2, "seat"),
        (4.5, -31, 9, 6, 4, 2, "seat"),
        (-12, -15, 13, 24, 2, 6, "seat"),
        (-12, -26, 19, 24, 11, 2, "seat"),
        (-10, -30, 19, 5, 4, 2, "seat"),
        (-2.5, -30, 19, 5, 4, 2, "seat"),
        (5, -30, 19, 5, 4, 2, "seat"),
        (-13, -20, -9, 26, 7, 6, "dash"),
    ]},
    {"name": "steer", "parent": "root", "off": (-7.5, 3, -4), "rot": (-0.9, 0, 0), "cubes": [
        (-3, -3, -0.5, 6, 6, 1, "steer"),
    ]},
    {"name": "wheel_fl", "parent": "root", "off": (-12, 18, -14), "cubes": [(-2.5, -6, -6, 5, 12, 12, "wheel")]},
    {"name": "wheel_fr", "parent": "root", "off": (12, 18, -14), "cubes": [(-2.5, -6, -6, 5, 12, 12, "wheel")]},
    {"name": "wheel_rl", "parent": "root", "off": (-12, 18, 13), "cubes": [(-2.5, -6, -6, 5, 12, 12, "wheel")]},
    {"name": "wheel_rr", "parent": "root", "off": (12, 18, 13), "cubes": [(-2.5, -6, -6, 5, 12, 12, "wheel")]},
]

GLASS_PARTS = [
    {"name": "windshield", "parent": "root", "off": (0, 11, -9), "rot": (-0.30, 0, 0), "cubes": [
        (-12, -20, -0.5, 24, 20, 1, "glass"),
    ]},
    {"name": "rear_glass", "parent": "root", "off": (0, 11, 22), "rot": (0.12, 0, 0), "cubes": [
        (-11, -20, -0.5, 22, 20, 1, "glass"),
    ]},
    {"name": "side_glass", "parent": "root", "off": (0, 24, 0), "cubes": [
        (-13.5, -32, -5, 1, 19, 10, "glass"),
        (-13.5, -32, 8, 1, 19, 11, "glass"),
        (12.5, -32, -5, 1, 19, 10, "glass"),
        (12.5, -32, 8, 1, 19, 11, "glass"),
    ]},
]

# ----------------------------------------------------------------------- CAR: textures
CAR_W, CAR_H = 256, 256
car_placed = pack(CAR_PARTS, CAR_W, CAR_H)

main = Canvas(CAR_W, CAR_H)
paint_all(CAR_PARTS, car_placed, PAINTERS_CAR, main, "main")
main.save(os.path.join(tex_entity, "car.png"))

lights = Canvas(CAR_W, CAR_H)
paint_all(CAR_PARTS, car_placed, {k: (v if k in ("lamp", "taillight") else (lambda *a: None))
                                  for k, v in PAINTERS_CAR.items()}, lights, "light")
lights.save(os.path.join(tex_entity, "car_lights.png"))

GL_W, GL_H = 128, 64
glass_placed = pack(GLASS_PARTS, GL_W, GL_H)
glass = Canvas(GL_W, GL_H)
paint_all(GLASS_PARTS, glass_placed, {"glass": p_glass}, glass, "main")
glass.save(os.path.join(tex_entity, "car_glass.png"))

car_java = f'''package com.smokebreak.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.smokebreak.SmokeBreak;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * GENERATED by tools/gen_v2.py. Used twice: once for the opaque body, once for the translucent glass.
 * The four wheels (body only) spin while the car moves.
 */
public class CarModel<T extends Entity> extends EntityModel<T> {{
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation(SmokeBreak.MODID, "car"), "main");
    public static final ModelLayerLocation GLASS_LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation(SmokeBreak.MODID, "car"), "glass");

    private final ModelPart root;
    private final ModelPart[] wheels;

    public CarModel(ModelPart root) {{
        this.root = root;
        if (root.hasChild("wheel_fl")) {{
            this.wheels = new ModelPart[] {{
                    root.getChild("wheel_fl"), root.getChild("wheel_fr"),
                    root.getChild("wheel_rl"), root.getChild("wheel_rr")
            }};
        }} else {{
            this.wheels = new ModelPart[0];
        }}
    }}

{gen_layer(CAR_PARTS, car_placed, CAR_W, CAR_H, "createBodyLayer")}

{gen_layer(GLASS_PARTS, glass_placed, GL_W, GL_H, "createGlassLayer")}

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {{
        float spin = limbSwing * 1.3F;
        for (ModelPart wheel : wheels) {{
            wheel.xRot = spin;
        }}
    }}

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {{
        root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }}
}}
'''
open(os.path.join(cdir, "CarModel.java"), "w").write(car_java)

# ======================================================================= GALLONE (the mouse)
FUR = (150, 148, 156, 255)
FUR_D = (122, 120, 130, 255)
FUR_L = (178, 176, 184, 255)
BELLY = (222, 219, 222, 255)
PINK = (238, 150, 168, 255)
PINK_D = (214, 122, 142, 255)


def g_body(cv, R, w, h, d, mode):
    fill_all(cv, R, FUR)
    rx, ry, rw, rh = R["up"]
    cv.rect(rx, ry, rw, rh, FUR_D)
    cv.rect(rx + 1, ry, rw - 2, rh, FUR)
    cv.rect(rx + rw // 2, ry, 1, rh, FUR_D)                 # dorsal stripe
    rx, ry, rw, rh = R["down"]
    cv.rect(rx, ry, rw, rh, BELLY)
    for k in ("west", "east"):
        rx, ry, rw, rh = R[k]
        cv.rect(rx, ry + rh - 2, rw, 2, BELLY)
        cv.rect(rx, ry, rw, 1, FUR_D)


def g_head(cv, R, w, h, d, mode):
    fill_all(cv, R, FUR)
    rx, ry, rw, rh = R["up"]
    cv.rect(rx, ry, rw, rh, FUR_D)
    rx, ry, rw, rh = R["down"]
    cv.rect(rx, ry, rw, rh, BELLY)
    rx, ry, rw, rh = R["north"]
    cv.rect(rx, ry + rh - 2, rw, 2, BELLY)                  # chin
    cv.rect(rx, ry + 1, 1, 2, (10, 10, 12, 255))            # eyes
    cv.rect(rx + rw - 1, ry + 1, 1, 2, (10, 10, 12, 255))
    cv.rect(rx, ry + 1, 1, 1, (255, 255, 255, 255))
    cv.rect(rx + rw - 1, ry + 1, 1, 1, (255, 255, 255, 255))
    for k in ("west", "east"):
        rx, ry, rw, rh = R[k]
        cv.rect(rx, ry + rh - 2, rw, 2, BELLY)


def g_snout(cv, R, w, h, d, mode):
    fill_all(cv, R, FUR_L)
    rx, ry, rw, rh = R["north"]
    cv.rect(rx, ry, rw, rh, FUR_L)
    cv.rect(rx + rw // 2 - 1, ry, 2, 1, PINK_D)             # nose
    cv.rect(rx + rw // 2 - 1, ry, 2, 1, PINK_D)
    rx, ry, rw, rh = R["down"]
    cv.rect(rx, ry, rw, rh, BELLY)


def g_ear(cv, R, w, h, d, mode):
    fill_all(cv, R, FUR_D)
    for k in ("north", "south"):
        rx, ry, rw, rh = R[k]
        cv.rect(rx, ry, rw, rh, FUR_D)
        cv.rect(rx + 1, ry + 1, max(rw - 2, 1), max(rh - 2, 1), PINK)


def g_tail(cv, R, w, h, d, mode):
    fill_all(cv, R, PINK_D)
    rx, ry, rw, rh = R["up"]
    cv.rect(rx, ry, rw, rh, PINK)


def g_paw(cv, R, w, h, d, mode):
    fill_all(cv, R, FUR)
    rx, ry, rw, rh = R["down"]
    cv.rect(rx, ry, rw, rh, PINK)
    for k in ("north", "west", "east", "south"):
        rx, ry, rw, rh = R[k]
        cv.rect(rx, ry + rh - 1, rw, 1, PINK)


def g_whisker(cv, R, w, h, d, mode):
    fill_all(cv, R, (232, 232, 238, 255))


PAINTERS_G = {"g_body": g_body, "g_head": g_head, "g_snout": g_snout, "g_ear": g_ear,
              "g_tail": g_tail, "g_paw": g_paw, "g_whisker": g_whisker}

G_PARTS = [
    {"name": "upper", "parent": "root", "off": (0, 20, 3), "cubes": [(-3, -3, -9, 6, 5, 10, "g_body")]},
    {"name": "head", "parent": "upper", "off": (0, -0.5, -9), "cubes": [
        (-2.5, -2.5, -5, 5, 5, 5, "g_head"),
        (-1.5, -0.5, -7, 3, 2, 2, "g_snout"),
    ]},
    {"name": "earL", "parent": "head", "off": (-2.5, -2.5, -2), "rot": (0, 0.2, -0.2),
     "cubes": [(-3, -3, -0.5, 3, 3, 1, "g_ear")]},
    {"name": "earR", "parent": "head", "off": (2.5, -2.5, -2), "rot": (0, -0.2, 0.2),
     "cubes": [(0, -3, -0.5, 3, 3, 1, "g_ear")]},
    {"name": "whiskerL", "parent": "head", "off": (-1.5, 0.5, -6), "rot": (0, 0.15, 0),
     "cubes": [(-4, 0, -0.5, 4, 1, 1, "g_whisker")]},
    {"name": "whiskerR", "parent": "head", "off": (1.5, 0.5, -6), "rot": (0, -0.15, 0),
     "cubes": [(0, 0, -0.5, 4, 1, 1, "g_whisker")]},
    {"name": "tail1", "parent": "upper", "off": (0, -0.5, 1), "cubes": [(-0.5, -0.5, 0, 1, 1, 5, "g_tail")]},
    {"name": "tail2", "parent": "tail1", "off": (0, 0, 5), "cubes": [(-0.5, -0.5, 0, 1, 1, 5, "g_tail")]},
    {"name": "tail3", "parent": "tail2", "off": (0, 0, 5), "cubes": [(-0.5, -0.5, 0, 1, 1, 4, "g_tail")]},
    {"name": "legFL", "parent": "upper", "off": (-2, 2, -7), "cubes": [(-1, 0, -1, 2, 2, 2, "g_paw")]},
    {"name": "legFR", "parent": "upper", "off": (2, 2, -7), "cubes": [(-1, 0, -1, 2, 2, 2, "g_paw")]},
    {"name": "legHL", "parent": "root", "off": (-2.5, 22, 2), "cubes": [(-1, 0, -2, 2, 2, 3, "g_paw")]},
    {"name": "legHR", "parent": "root", "off": (2.5, 22, 2), "cubes": [(-1, 0, -2, 2, 2, 3, "g_paw")]},
]
G_W, G_H = 64, 64
g_placed = pack(G_PARTS, G_W, G_H)
gc = Canvas(G_W, G_H)
paint_all(G_PARTS, g_placed, PAINTERS_G, gc, "main")
gc.save(os.path.join(tex_entity, "gallone.png"))

g_java = f'''package com.smokebreak.client;

import com.smokebreak.GalloneEntity;
import com.smokebreak.SmokeBreak;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;

/**
 * GENERATED geometry by tools/gen_v2.py, hand-written animation.
 * Walking: scurrying legs, swaying tail. Eating: sits up on its hind legs, paws to the mouth, nibbles.
 */
public class GalloneModel extends EntityModel<GalloneEntity> {{
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation(SmokeBreak.MODID, "gallone"), "main");

    private final ModelPart root;
    private final ModelPart upper;
    private final ModelPart head;
    private final ModelPart earL;
    private final ModelPart earR;
    private final ModelPart whiskerL;
    private final ModelPart whiskerR;
    private final ModelPart tail1;
    private final ModelPart tail2;
    private final ModelPart tail3;
    private final ModelPart legFL;
    private final ModelPart legFR;
    private final ModelPart legHL;
    private final ModelPart legHR;

    public GalloneModel(ModelPart root) {{
        this.root = root;
        this.upper = root.getChild("upper");
        this.head = upper.getChild("head");
        this.earL = head.getChild("earL");
        this.earR = head.getChild("earR");
        this.whiskerL = head.getChild("whiskerL");
        this.whiskerR = head.getChild("whiskerR");
        this.tail1 = upper.getChild("tail1");
        this.tail2 = tail1.getChild("tail2");
        this.tail3 = tail2.getChild("tail3");
        this.legFL = upper.getChild("legFL");
        this.legFR = upper.getChild("legFR");
        this.legHL = root.getChild("legHL");
        this.legHR = root.getChild("legHR");
    }}

{gen_layer(G_PARTS, g_placed, G_W, G_H, "createBodyLayer")}

    @Override
    public void setupAnim(GalloneEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {{
        float partial = ageInTicks - entity.tickCount;
        float eat = entity.getEatBlend(partial);
        float swing = limbSwing * 1.6F;
        float amt = Math.min(limbSwingAmount * 1.4F, 1.0F);

        // Scurrying: diagonal pairs of legs, with a little bounce in the body.
        legHL.xRot = Mth.cos(swing) * 1.3F * amt;
        legHR.xRot = Mth.cos(swing + Mth.PI) * 1.3F * amt;
        legFL.xRot = Mth.cos(swing + Mth.PI) * 1.1F * amt;
        legFR.xRot = Mth.cos(swing) * 1.1F * amt;
        upper.xRot = Mth.sin(swing * 2.0F) * 0.05F * amt;
        upper.y = 20.0F - Math.abs(Mth.sin(swing)) * 0.5F * amt;

        // Head follows where it looks, with a constant little nose twitch.
        float twitch = Mth.sin(ageInTicks * 2.3F) * 0.05F;
        head.xRot = headPitch * Mth.DEG_TO_RAD + twitch;
        head.yRot = Mth.clamp(netHeadYaw, -40.0F, 40.0F) * Mth.DEG_TO_RAD;

        // Eating: sit up, paws in front of the mouth, nibble nibble.
        if (eat > 0.001F) {{
            float nibble = Mth.sin(ageInTicks * 1.9F);
            upper.xRot = Mth.lerp(eat, upper.xRot, -0.95F);
            upper.y = Mth.lerp(eat, upper.y, 20.5F);
            head.xRot = Mth.lerp(eat, head.xRot, 0.75F + nibble * 0.16F);
            head.yRot = Mth.lerp(eat, head.yRot, 0.0F);
            legFL.xRot = Mth.lerp(eat, legFL.xRot, -1.15F + Mth.sin(ageInTicks * 1.9F + 1.0F) * 0.12F);
            legFR.xRot = Mth.lerp(eat, legFR.xRot, -1.15F + Mth.sin(ageInTicks * 1.9F + 2.2F) * 0.12F);
            legHL.xRot = Mth.lerp(eat, legHL.xRot, -0.5F);
            legHR.xRot = Mth.lerp(eat, legHR.xRot, -0.5F);
        }}

        // Ears and whiskers twitch, the tail swishes.
        earL.zRot = -0.2F + Mth.sin(ageInTicks * 0.33F) * 0.06F;
        earR.zRot = 0.2F - Mth.sin(ageInTicks * 0.33F + 1.4F) * 0.06F;
        whiskerL.yRot = 0.15F + Mth.sin(ageInTicks * 2.3F) * 0.08F;
        whiskerR.yRot = -0.15F - Mth.sin(ageInTicks * 2.3F) * 0.08F;

        float sway = Mth.sin(ageInTicks * 0.14F) * 0.22F + Mth.cos(swing) * 0.4F * amt;
        tail1.yRot = sway;
        tail2.yRot = sway * 0.9F + Mth.sin(ageInTicks * 0.14F - 0.8F) * 0.15F;
        tail3.yRot = sway * 0.8F + Mth.sin(ageInTicks * 0.14F - 1.6F) * 0.2F;
        tail1.xRot = -0.25F + eat * 0.5F;
    }}

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {{
        root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }}
}}
'''
open(os.path.join(cdir, "GalloneModel.java"), "w").write(g_java)

# ======================================================================= LIGHTER textures + models
STEEL = (178, 184, 196, 255)
STEEL_D = (112, 118, 130, 255)
STEEL_L = (226, 230, 238, 255)
HOLE = (40, 40, 46, 255)


def lighter_base(open_lid):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    if not open_lid:
        d.rectangle([5, 4, 10, 14], fill=STEEL)
        d.rectangle([5, 4, 10, 7], fill=STEEL_D)          # closed lid
        d.rectangle([5, 7, 10, 7], fill=(80, 84, 94, 255))  # lid seam
        d.rectangle([5, 4, 5, 14], fill=STEEL_L)
        d.rectangle([5, 14, 10, 14], fill=(120, 125, 136, 255))
    else:
        d.rectangle([5, 8, 10, 14], fill=STEEL)
        d.rectangle([5, 8, 5, 14], fill=STEEL_L)
        d.rectangle([5, 14, 10, 14], fill=(120, 125, 136, 255))
        d.rectangle([5, 8, 10, 8], fill=STEEL_D)
        d.rectangle([6, 4, 9, 8], fill=STEEL_D)            # chimney with holes
        for (x, y) in [(6, 5), (9, 5), (6, 7), (9, 7)]:
            im.putpixel((x, y), HOLE)
        d.rectangle([7, 3, 8, 3], fill=(60, 50, 40, 255))  # wick
        d.rectangle([9, 1, 12, 5], fill=STEEL_D)           # lid flipped back
        d.rectangle([9, 1, 9, 5], fill=STEEL)
        d.rectangle([10, 9, 11, 10], fill=STEEL_D)         # striker wheel
    return im


lighter_base(False).save(os.path.join(tex_item, "lighter.png"))
lighter_base(True).save(os.path.join(tex_item, "lighter_open.png"))

FLAME_FRAMES = [
    [(8, 2, (255, 200, 80, 255)), (8, 1, (255, 140, 40, 255)), (7, 2, (255, 150, 40, 255)), (9, 2, (255, 150, 40, 255))],
    [(8, 2, (255, 210, 90, 255)), (8, 1, (255, 150, 50, 255)), (8, 0, (255, 110, 30, 255)), (7, 2, (255, 150, 40, 255))],
    [(8, 2, (255, 205, 85, 255)), (8, 1, (255, 145, 45, 255)), (9, 1, (255, 120, 35, 255)), (9, 2, (255, 150, 40, 255)), (7, 2, (255, 150, 40, 255))],
    [(8, 2, (255, 215, 95, 255)), (8, 1, (255, 155, 55, 255)), (8, 0, (255, 120, 40, 255)), (9, 2, (255, 150, 40, 255))],
]
strip = Image.new("RGBA", (16, 16 * len(FLAME_FRAMES)), (0, 0, 0, 0))
for i, fr in enumerate(FLAME_FRAMES):
    base = lighter_base(True)
    for (x, y, c) in fr:
        base.putpixel((x, y), c)
    strip.paste(base, (0, 16 * i))
strip.save(os.path.join(tex_item, "lighter_flame.png"))
write_json(os.path.join(tex_item, "lighter_flame.png.mcmeta"),
           {"animation": {"frametime": 2, "interpolate": False}})

gen = lambda t: {"parent": "minecraft:item/generated", "textures": {"layer0": f"{M}:item/{t}"}}
write_json(os.path.join(mdl_item, "lighter_open.json"), gen("lighter_open"))
write_json(os.path.join(mdl_item, "lighter_flame.json"), gen("lighter_flame"))
lm = gen("lighter")
lm["overrides"] = [
    {"predicate": {f"{M}:anim": 1}, "model": f"{M}:item/lighter_open"},
    {"predicate": {f"{M}:anim": 2}, "model": f"{M}:item/lighter_flame"},
]
write_json(os.path.join(mdl_item, "lighter.json"), lm)

# gallone item icon: keep the old mouse sprite, it is used as the "spawner" item
print("ok", "car", car_placed[("chassis", 0)], "glass", len(glass_placed), "gallone", len(g_placed))
