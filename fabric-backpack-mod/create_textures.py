from pathlib import Path
from PIL import Image

def hex_to_rgba(h):
    if h is None:
        return (0, 0, 0, 0)
    h = h.lstrip('#')
    if len(h) == 6:
        r, g, b = int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16)
        return (r, g, b, 255)
    elif len(h) == 8:
        r, g, b, a = int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), int(h[6:8], 16)
        return (r, g, b, a)
    return (0, 0, 0, 0)

def create_tactical_item_icon(filename, p):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    pixels = img.load()
    
    # 16x16 tactical assault pack design
    # . : Transparent
    # O : Dark Tactical Outline
    # H : Top Carry Handle
    # T : Top Zipper / Cap
    # B : Cordura Base Fabric
    # L : Fabric Highlight
    # S : Fabric Shadow
    # V : Velcro Morale Patch
    # M : MOLLE Webbing Strip
    # F : Fastex Buckle / Tactical D-Ring
    # C : Compression Side Straps
    
    grid = [
        "................",
        ".....OHHHO......",
        "....OBTTTBO.....",
        "...OTTTTTTTO....",
        "..OBBLLLLLBSO...",
        "..OBVVVVVVVSO...",
        "..OBFMMMMMFSO...",
        "..OBBLLLLLBSO...",
        "..OCBMMMMMCOSO..",
        "..OCBLLLLLCOSO..",
        "..OCFMMMMFCOSO..",
        "..OCBLLLLLCOSO..",
        "..OBBBBBBBBBSO..",
        "..OSSSSSSSSSSO..",
        "...OOOOOOOOOO...",
        "................"
    ]
    
    color_map = {
        '.': None,
        'O': p['outline'],
        'H': p['handle'],
        'T': p['top'],
        'B': p['body'],
        'L': p['highlight'],
        'S': p['shadow'],
        'V': p['velcro'],
        'M': p['molle'],
        'F': p['buckle'],
        'C': p['strap']
    }
    
    for y in range(16):
        for x in range(16):
            char = grid[y][x]
            c = color_map.get(char)
            if c:
                pixels[x, y] = hex_to_rgba(c)
                
    img.save(filename)
    print(f"Saved {filename}")

def create_tactical_entity_texture(filename, p):
    img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    pixels = img.load()
    
    c_base = hex_to_rgba(p['body'])
    c_shadow = hex_to_rgba(p['shadow'])
    c_hi = hex_to_rgba(p['highlight'])
    c_top = hex_to_rgba(p['top'])
    c_molle = hex_to_rgba(p['molle'])
    c_strap = hex_to_rgba(p['strap'])
    c_buckle = hex_to_rgba(p['buckle'])
    c_velcro = hex_to_rgba(p['velcro'])
    c_handle = hex_to_rgba(p['handle'])
    
    # Main Box (8x10x4) at texOffs(0, 0)
    # Fill main body base
    for y in range(0, 14):
        for x in range(0, 24):
            pixels[x, y] = c_base
            
    # Top face (4..12, 0..4) - Top lid/zipper and handle
    for y in range(0, 4):
        for x in range(4, 12):
            pixels[x, y] = c_top
    # Tactical handle on top
    for x in range(6, 10):
        pixels[x, 1] = c_handle
        pixels[x, 2] = c_shadow
        
    # Right side face (0..4, 4..14) - Compression straps & shadow
    for y in range(4, 14):
        for x in range(0, 4):
            pixels[x, y] = c_shadow
    # Side compression straps (horizontal)
    for x in range(0, 4):
        pixels[x, 6] = c_strap
        pixels[x, 10] = c_strap
    pixels[1, 6] = c_buckle
    pixels[1, 10] = c_buckle

    # Left side face (12..16, 4..14) - Compression straps & shadow
    for y in range(4, 14):
        for x in range(12, 16):
            pixels[x, y] = c_shadow
    for x in range(12, 16):
        pixels[x, 8] = c_strap
        pixels[x, 12] = c_strap
    pixels[14, 8] = c_buckle
    pixels[14, 12] = c_buckle

    # Back face (4..12, 4..14) - Outward facing main pack surface
    for y in range(4, 14):
        for x in range(4, 12):
            pixels[x, y] = c_base
    # Top flap zipper line
    for x in range(4, 12):
        pixels[x, 4] = c_top
        pixels[x, 5] = c_shadow
    # Velcro patch on top section (x=5..11, y=6..7)
    for y in range(6, 8):
        for x in range(5, 11):
            pixels[x, y] = c_velcro
    # MOLLE row above pocket (y=8)
    for x in range(5, 11):
        pixels[x, 8] = c_molle

    # Bottom face (12..20, 0..4) - Reinforced heavy base
    for y in range(0, 4):
        for x in range(12, 20):
            pixels[x, y] = c_shadow
            
    # Front face (16..24, 4..14) - Facing player back (harness pads)
    for y in range(4, 14):
        for x in range(16, 24):
            pixels[x, y] = c_shadow
    # Shoulder harness strap connection points
    for y in range(4, 14):
        pixels[17, y] = c_strap
        pixels[22, y] = c_strap

    # Pocket Box (6x5x1) at texOffs(0, 15)
    # Pocket base fill
    for y in range(15, 21):
        for x in range(0, 14):
            pixels[x, y] = c_base
            
    # Pocket Top (1..7, 15..16)
    for x in range(1, 7):
        pixels[x, 15] = c_top
        
    # Pocket Back face (1..7, 16..21) - Outermost visible front of backpack!
    for y in range(16, 21):
        for x in range(1, 7):
            pixels[x, y] = c_base
    # MOLLE Webbing rows on outer pocket! (y=17, y=19)
    for x in range(1, 7):
        pixels[x, 17] = c_molle
        pixels[x, 19] = c_molle
    # Tactical clip/buckle in center
    pixels[3, 17] = c_buckle
    pixels[4, 17] = c_buckle
    # Bottom reinforcement seam
    for x in range(1, 7):
        pixels[x, 20] = c_shadow

    # Pocket sides
    pixels[0, 17] = c_shadow
    pixels[0, 19] = c_shadow
    pixels[7, 17] = c_shadow
    pixels[7, 19] = c_shadow

    img.save(filename)
    print(f"Saved {filename}")

res_base = Path(__file__).resolve().parent / "src" / "main" / "resources" / "assets" / "backpack"
items_dir = res_base / "textures" / "item"
entity_dir = res_base / "textures" / "entity"
items_dir.mkdir(parents=True, exist_ok=True)
entity_dir.mkdir(parents=True, exist_ok=True)

p_small = {
    'outline': '#171E10',
    'handle': '#28351D',
    'top': '#3F4E2E',
    'body': '#4D5E39',
    'highlight': '#5E7445',
    'shadow': '#364227',
    'velcro': '#786C4C',
    'molle': '#28331A',
    'buckle': '#30362E',
    'strap': '#202915'
}

p_medium = {
    'outline': '#231B12',
    'handle': '#423321',
    'top': '#685237',
    'body': '#7D6444',
    'highlight': '#967954',
    'shadow': '#56432C',
    'velcro': '#555C42',
    'molle': '#3F3221',
    'buckle': '#3A3631',
    'strap': '#322718'
}

p_large = {
    'outline': '#0E1013',
    'handle': '#1F2328',
    'top': '#2D333A',
    'body': '#363E47',
    'highlight': '#47515D',
    'shadow': '#23282E',
    'velcro': '#58626E',
    'molle': '#181C20',
    'buckle': '#6E7C8D',
    'strap': '#15191C'
}

create_tactical_item_icon(items_dir / "small_backpack.png", p_small)
create_tactical_item_icon(items_dir / "medium_backpack.png", p_medium)
create_tactical_item_icon(items_dir / "large_backpack.png", p_large)

create_tactical_entity_texture(entity_dir / "backpack_small.png", p_small)
create_tactical_entity_texture(entity_dir / "backpack_medium.png", p_medium)
create_tactical_entity_texture(entity_dir / "backpack_large.png", p_large)

