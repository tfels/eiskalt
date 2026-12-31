"""
Creates the food icons of the app (item_*, group_*, list_bakery) in app/src/main/assets/icons.
The icons are taken from Noto Emoji, combined from several of them, or drawn here.

Usage: python icon-generation/embedded/create-food-icons.py

The app saves the file name of an icon in the database: don't rename existing icons.
"""

import re
import urllib.request
from pathlib import Path

NOTO_COMMIT = '3f09871afd5de7289104b2feb6192f5c196af32a'
NOTO_URL = f'https://raw.githubusercontent.com/googlefonts/noto-emoji/{NOTO_COMMIT}/2D/svg'
NOTO_LICENSE = 'Noto Emoji, Copyright 2013 Google, Inc., Apache License 2.0'

ROOT = Path(__file__).resolve().parents[2]
CACHE_DIR = ROOT / 'build' / 'noto-emoji'
ICON_DIR = ROOT / 'app' / 'src' / 'main' / 'assets' / 'icons'

NOTO = {
    'baguette': '1f956', 'bento': '1f371', 'blueberries': '1fad0', 'broccoli': '1f966', 'burrito': '1f32f',
    'butter': '1f9c8', 'cake': '1f370', 'carrot': '1f955', 'cheese': '1f9c0', 'cherries': '1f352',
    'cookie': '1f36a', 'corn': '1f33d', 'croissant': '1f950', 'fish': '1f41f', 'fries': '1f35f',
    'herb': '1f33f', 'ice': '1f9ca', 'meat': '1f969', 'peas': '1fadb', 'pizza': '1f355',
    'poultry': '1f357', 'pretzel': '1f968', 'shrimp': '1f990', 'strawberry': '1f353', 'takeout': '1f961',
}


# ---------- helpers ----------

def download():
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    for code in NOTO.values():
        file = CACHE_DIR / f'{code}.svg'
        if not file.exists():
            with urllib.request.urlopen(f'{NOTO_URL}/emoji_u{code}.svg') as response:
                file.write_bytes(response.read())


def place(body, transform=None):
    return f'<g transform="{transform}">{body}</g>\n' if transform else body


def noto(name, transform=None):
    """
    The drawing of a Noto icon without the data of the drawing program.
    The gradient ids get a prefix, so that several icons can be combined.
    """
    code = NOTO[name]
    body = (CACHE_DIR / f'{code}.svg').read_text(encoding='utf-8')
    body = re.sub(r'^.*?<svg[^>]*>', '', body, count=1, flags=re.S)
    body = re.sub(r'</svg>\s*\Z', '', body)
    body = re.sub(r'<!--.*?-->', '', body, flags=re.S)
    body = re.sub(r'<foreignObject.*?</foreignObject>', '', body, flags=re.S)
    body = re.sub(r'<i:\w+[^>]*/>', '', body)
    body = re.sub(r'<i:(\w+).*?</i:\1>', '', body, flags=re.S)
    body = re.sub(r'\si:\w+="[^"]*"', '', body)
    body = re.sub(r'</?switch>', '', body)
    body = body.replace('SVGID_', f'n{code}_')
    body = re.sub(r'\s*\n\s*', '\n', body).strip()
    return place(body + '\n', transform)


def save(names, body, comment=None):
    svg = ('<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" viewBox="0 0 128 128">\n'
           + (f'<!-- {comment} -->\n' if comment else '') + body.strip() + '\n</svg>\n')
    for name in names:
        (ICON_DIR / f'{name}.svg').write_text(svg, encoding='utf-8')


def save_noto(file, name):
    save([file], noto(name), NOTO_LICENSE)


def save_combined(names, body):
    save(names, body, f'Modified, based on {NOTO_LICENSE}')


def stops(colors):
    return ''.join(f'<stop offset="{offset}" stop-color="{color}"/>' for offset, color in colors)


def horizontal(name, *colors):
    return f'<linearGradient id="{name}" x1="0" y1="0" x2="1" y2="0">{stops(colors)}</linearGradient>'


def vertical(name, *colors):
    return f'<linearGradient id="{name}" x1="0" y1="0" x2="0" y2="1">{stops(colors)}</linearGradient>'


def radial(name, cx, cy, r, *colors):
    return f'<radialGradient id="{name}" cx="{cx}" cy="{cy}" r="{r}">{stops(colors)}</radialGradient>'


# ---------- own drawings ----------

LOAF_DEFS = f"<defs>{radial('loaf', 0.4, 0.25, 0.85, (0, '#D98A3A'), (0.55, '#B8651F'), (1, '#8A430F'))}</defs>"


def loaf(transform=None):
    return place('''
<path fill="#74380C" d="M5 82C5 100 24 106 64 106C104 106 123 100 123 82Z"/>
<path fill="url(#loaf)" d="M4 78C4 48 28 28 64 28C100 28 124 48 124 78C124 95 104 101 64 101C24 101 4 95 4 78Z"/>
<g fill="#8A430F"><path d="M26 76C24 60 32 44 46 37C44 52 40 66 34 79Z"/><path d="M54 80C52 62 58 44 71 34C71 50 68 68 63 82Z"/><path d="M83 80C82 64 86 50 96 40C98 54 97 68 92 80Z"/></g>
<g fill="#FBD8A9"><path d="M29 75C28 61 34 48 44 41C42 53 38 66 33 77Z"/><path d="M57 79C56 62 60 48 69 39C69 52 66 68 62 80Z"/><path d="M86 78C85 65 88 54 95 45C96 56 95 68 91 78Z"/></g>
<g fill="#FFF3DC" opacity="0.75"><circle cx="18" cy="66" r="2"/><circle cx="50" cy="60" r="2"/><circle cx="77" cy="58" r="2.2"/><circle cx="108" cy="66" r="2"/><circle cx="46" cy="84" r="1.6"/><circle cx="75" cy="86" r="1.6"/><circle cx="104" cy="80" r="1.6"/></g>
''', transform)


ROLL_DEFS = f"<defs>{radial('roll', 0.42, 0.3, 0.8, (0, '#F9C567'), (0.55, '#E99C2A'), (1, '#C96F16'))}</defs>"


def roll(transform=None):
    return place('''
<path fill="#B65F14" d="M6 76C6 98 30 109 64 109C98 109 122 98 122 76Z"/>
<path fill="url(#roll)" d="M5 73C5 45 30 25 64 25C98 25 123 45 123 73C123 93 98 103 64 103C30 103 5 93 5 73Z"/>
<path fill="#CE701B" d="M17 66C32 47 90 42 112 57C100 74 38 82 17 66Z"/>
<path fill="#FDE5BF" d="M22 66C40 52 88 48 107 58C92 70 44 76 22 66Z"/>
<path fill="#FBD8A9" d="M34 66C50 59 82 56 97 60C82 67 52 71 34 66Z"/>
<path fill="#FDE5BF" opacity="0.65" d="M30 43C40 34 56 31 68 32C58 36 44 39 34 47Z"/>
''', transform)


def pretzel_stick():
    salt = ''.join(
        f'<rect x="{x}" y="{y}" width="5" height="4" rx="1" transform="rotate({angle} {x} {y})" fill="#FFFFFF"/>'
        for x, y, angle in [(22, 68, 20), (34, 74, -15), (48, 74, 30), (61, 76, 5), (75, 74, -25), (89, 73, 15),
                            (102, 67, -10), (84, 48, 20), (99, 51, -20), (68, 47, 10)])
    return f'''<defs>{vertical('stick', (0, '#B5651D'), (0.55, '#8F4513'), (1, '#6B2F0C'))}</defs>
<g transform="rotate(-42 64 64)">
<path fill="url(#stick)" d="M2 65C2 50 16 45 34 44C54 42 76 42 94 44C112 45 126 50 126 65C126 79 112 84 94 85C76 87 54 87 34 85C16 84 2 79 2 65Z"/>
<path fill="#E9B872" d="M26 62C40 53 88 53 102 62C88 71 40 71 26 62Z"/>
<path fill="#F8DDAA" d="M34 62C48 57 80 57 94 62C80 66 48 66 34 62Z"/>
<path fill="#D98A45" opacity="0.7" d="M18 54C30 48 56 47 74 47.5C56 49 34 51 20 57Z"/>
{salt}
</g>'''


def popsicle(transform=None):
    return place(f'''<defs>{horizontal('popsicle', (0, '#FF7A8A'), (0.6, '#F0425B'), (1, '#C92745'))}{horizontal('wood', (0, '#F3D2A0'), (1, '#C9975A'))}</defs>
<g transform="rotate(20 64 64)">
<path fill="url(#wood)" d="M56 84H72V117C72 128 56 128 56 117Z"/>
<path fill="#A87440" opacity="0.6" d="M56 90H72V96H56Z"/>
<path fill="url(#popsicle)" d="M34 34C34 14 47 3 64 3C81 3 94 14 94 34V84C94 89 91 92 86 92H42C37 92 34 89 34 84Z"/>
<path fill="#FFC94D" d="M34 62C44 57 54 67 64 62C74 57 84 67 94 62V84C94 89 91 92 86 92H42C37 92 34 89 34 84Z"/>
<rect x="49" y="24" width="8" height="54" rx="4" fill="#A81C38" opacity="0.35"/><rect x="71" y="24" width="8" height="54" rx="4" fill="#A81C38" opacity="0.35"/>
<path fill="#FFFFFF" opacity="0.55" d="M40 36C40 24 46 15 54 12C49 19 46 27 46 38V50C46 54 40 54 40 50Z"/>
</g>''', transform)


def scoop(x, y, scale, color):
    return place(f'''
<path fill="url(#{color})" d="M-25 4C-25 -14 -14 -25 0 -25C14 -25 25 -14 25 4C29 6 29 14 23 15C19 16 17 13 14 14C10 15 9 20 4 19C0 18 -1 14 -5 14C-9 14 -10 18 -15 17C-18 16 -18 14 -22 14C-29 13 -29 6 -25 4Z"/>
<path fill="#FFFFFF" opacity="0.45" d="M-17 -4C-16 -13 -10 -19 -3 -20C-8 -15 -12 -10 -13 -3C-14 0 -17 0 -17 -4Z"/>
''', f'translate({x} {y}) scale({scale})')


def ice_cream(transform=None):
    return place(f'''<defs>{horizontal('cone', (0, '#F6B959'), (0.55, '#E99C2A'), (1, '#C9761A'))}
{radial('strawberry', 0.35, 0.3, 0.8, (0, '#FFB3C4'), (0.6, '#F77F9B'), (1, '#DB5479'))}
{radial('vanilla', 0.35, 0.3, 0.8, (0, '#FFF6D8'), (0.6, '#FCE3A1'), (1, '#E8BE62'))}
{radial('chocolate', 0.35, 0.3, 0.8, (0, '#A9704A'), (0.6, '#7F4A2A'), (1, '#5A2F17'))}
<clipPath id="coneclip"><path d="M35 68H93L67 124C66 127 62 127 61 124Z"/></clipPath></defs>
<path fill="url(#cone)" d="M35 68H93L67 124C66 127 62 127 61 124Z"/>
<g clip-path="url(#coneclip)" stroke="#B5651D" stroke-width="2.5" fill="none"><path d="M30 80L70 130M42 66L86 121M60 66L96 111M78 66L100 94M98 80L58 130M86 66L42 121M68 66L32 111M50 66L28 94"/></g>
<path fill="#B5651D" opacity="0.45" d="M35 68H93L89 77H39Z"/>
{scoop(64, 26, 0.96, 'chocolate')}{scoop(46, 55, 0.92, 'strawberry')}{scoop(82, 55, 0.92, 'vanilla')}''', transform)


def whole_pizza():
    salami = ''.join(
        f'<circle cx="{x}" cy="{y + 1.5:g}" r="8" fill="#B3261E"/><circle cx="{x}" cy="{y}" r="8" fill="#E5483A"/>'
        f'<circle cx="{x - 2.4:g}" cy="{y - 2.4:g}" r="2.8" fill="#F47C68"/>'
        for x, y in [(49, 36), (82, 34), (97, 63), (79, 91), (46, 91), (31, 62), (64, 63)])
    basil = ''.join(
        f'<path transform="translate({x} {y}) rotate({angle})" d="M-7 0C-4 -5 4 -5 7 0C4 5 -4 5 -7 0Z" fill="#4C9A3A"/>'
        for x, y, angle in [(65, 42, 30), (83, 56, -40), (47, 71, 60), (65, 88, -15), (39, 48, -20)])
    return f'''<defs>{radial('crust', 0.45, 0.4, 0.6, (0.7, '#F0A848'), (1, '#C9721F'))}{radial('cheese', 0.4, 0.35, 0.75, (0, '#FFE27A'), (1, '#FBBF3B'))}</defs>
<circle cx="64" cy="66" r="60" fill="#A9591A"/><circle cx="64" cy="63" r="60" fill="url(#crust)"/>
<circle cx="64" cy="63" r="49" fill="#D8432F"/><circle cx="64" cy="63" r="46.5" fill="url(#cheese)"/>
<path stroke="#DB8E2A" stroke-width="2.5" stroke-linecap="round" fill="none" d="M64 17V109M24 40L104 86M24 86L104 40"/>
{salami}
{basil}'''


POTATO_DEFS = f"<defs>{vertical('croquette', (0, '#F3B04A'), (0.6, '#D9862A'), (1, '#A85A17'))}{vertical('wedge', (0, '#FFE08A'), (1, '#F2AE3C'))}</defs>"


def croquette(x, y, angle):
    return place('''<rect x="-26" y="-12" width="52" height="25" rx="12" fill="url(#croquette)"/>
<path d="M-17 -7H10" stroke="#FBD596" stroke-width="4" stroke-linecap="round" opacity="0.8"/>
<g fill="#A85A17" opacity="0.6"><circle cx="-14" cy="3" r="1.6"/><circle cx="-4" cy="6" r="1.6"/><circle cx="6" cy="2" r="1.6"/><circle cx="15" cy="5" r="1.6"/><circle cx="17" cy="-4" r="1.6"/></g>
''', f'translate({x} {y}) rotate({angle}) scale(0.95)')


def wedge(x, y, angle):
    return place('''<path d="M-30 -6C-22 18 22 18 30 -6C20 2 -20 2 -30 -6Z" fill="#A5672B"/>
<path d="M-30 -6C-20 -14 20 -14 30 -6C22 11 -22 11 -30 -6Z" fill="url(#wedge)"/>
<path d="M-20 -6C-8 -10 8 -10 18 -7" stroke="#FFF1C2" stroke-width="2.5" stroke-linecap="round" fill="none"/>
''', f'translate({x} {y}) rotate({angle}) scale(0.95)')


def bakery():
    """A shop with an awning, bread and pretzel in the window"""
    awning = []
    for i in range(6):
        x = 4 + i * 20
        top = 18 + i * 15.4
        color = '#FFF6E5' if i % 2 else '#E2483D'
        awning.append(f'<path fill="{color}" d="M{top:g} 10H{top + 15.4:g}L{x + 20} 42V46C{x + 20} 59 {x} 59 {x} 46V42Z"/>')
    stripes = '\n'.join(awning)
    return f'''<defs>{vertical('wall', (0, '#F7DDB0'), (1, '#E9BE7C'))}{vertical('window', (0, '#CFEBF7'), (1, '#A5D5EA'))}</defs>
<rect x="12" y="38" width="104" height="82" fill="url(#wall)"/>
<rect x="6" y="114" width="116" height="9" rx="3" fill="#8A5A34"/>
<rect x="20" y="60" width="88" height="48" rx="4" fill="#8A5A34"/><rect x="25" y="65" width="78" height="38" rx="2" fill="url(#window)"/>
{LOAF_DEFS}{loaf('translate(23 61) scale(0.38)')}{noto('pretzel', 'translate(65 65) scale(0.29)')}
<rect x="16" y="102" width="96" height="7" rx="2" fill="#A8713F"/>
<path fill="#7A2A20" opacity="0.25" d="M12 56H116V62H12Z"/>
{stripes}
<rect x="16" y="6" width="96" height="7" rx="3" fill="#B3332A"/>'''


# ---------- icons ----------

def create_items():
    """The single foods"""
    for file, name in {
        'baguette': 'baguette', 'broccoli': 'broccoli', 'butter': 'butter', 'cake': 'cake', 'cheese': 'cheese',
        'cookie': 'cookie', 'corn': 'corn', 'croissant': 'croissant', 'fish': 'fish', 'fries': 'fries',
        'frozen_meal': 'bento', 'herbs': 'herb', 'ice_bag': 'ice', 'peas': 'peas', 'pizza': 'pizza',
        'pretzel': 'pretzel', 'shrimp': 'shrimp', 'springroll': 'burrito', 'steak': 'meat', 'takeout': 'takeout',
    }.items():
        save_noto(f'item_{file}', name)
    save(['item_bread'], LOAF_DEFS + loaf())
    save(['item_bread_rolls'], ROLL_DEFS + roll('translate(29 0) scale(0.56)')
         + roll('translate(-1 46) scale(0.58)') + roll('translate(53 52) scale(0.58)'))
    save(['item_ice_cream'], ice_cream())
    save(['item_popsicle'], popsicle())
    save(['item_pretzel_stick'], pretzel_stick())


def create_groups():
    """One icon per category; fruits and vegetables are used for items as well"""
    save_combined(['item_fruits', 'group_fruits'],
                  noto('blueberries', 'translate(2 56) scale(0.56)')
                  + noto('strawberry', 'translate(50 0) scale(0.62)')
                  + noto('cherries', 'translate(38 44) scale(0.66)'))
    save_combined(['item_vegetables', 'group_vegetable'],
                  noto('corn', 'translate(101 1) scale(-0.76 0.76)')
                  + noto('peas', 'translate(54 46) scale(0.6)')
                  + noto('carrot', 'translate(4 26) scale(0.8)'))
    save_combined(['group_bread'],
                  LOAF_DEFS + ROLL_DEFS + loaf('translate(10 -14) scale(0.84)')
                  + roll('translate(0 62) scale(0.52)') + noto('pretzel', 'translate(56 54) scale(0.56)'))
    save_combined(['group_dairy'],
                  noto('cheese', 'translate(32 -8) scale(0.74)') + noto('butter', 'translate(-2 34) scale(0.86)'))
    save_combined(['group_fish'],
                  noto('fish', 'translate(4 -8) scale(0.88)') + noto('shrimp', 'translate(50 58) scale(0.54)'))
    save_combined(['group_fries'],
                  POTATO_DEFS + noto('fries', 'translate(20 -1) scale(0.76)')
                  + wedge(92, 88, -24) + wedge(84, 108, -8) + croquette(32, 84, 24) + croquette(36, 108, -6))
    save_combined(['group_ready_meal'],
                  noto('takeout', 'translate(46 0) scale(0.68)') + noto('bento', 'translate(0 42) scale(0.7)'))
    save_combined(['group_steak'],
                  noto('poultry', 'translate(44 0) scale(0.66)') + noto('meat', 'translate(0 38) scale(0.7)'))
    save_combined(['group_sweets'],
                  noto('cake', 'translate(28 1) scale(0.76)') + noto('cookie', 'translate(2 60) scale(0.52)'))
    save(['group_ice_cream'],
         popsicle('translate(48 6) scale(0.72)') + ice_cream('translate(-14 24) rotate(-8 64 64) scale(0.84)'))
    save(['group_pizza'], whole_pizza())


if __name__ == '__main__':
    download()
    create_items()
    create_groups()
    save_combined(['list_bakery'], bakery())
