"""Icons from Noto Emoji, https://github.com/googlefonts/noto-emoji"""

import re
import urllib.request

from svg import ROOT, place, save

NOTO_COMMIT = '3f09871afd5de7289104b2feb6192f5c196af32a'
NOTO_URL = f'https://raw.githubusercontent.com/googlefonts/noto-emoji/{NOTO_COMMIT}/2D/svg'
NOTO_LICENSE = 'Noto Emoji, Copyright 2013 Google, Inc., Apache License 2.0'

CACHE_DIR = ROOT / 'build' / 'noto-emoji'

NOTO = {
    'baguette': '1f956', 'beer': '1f37a', 'bento': '1f371', 'blueberries': '1fad0', 'broccoli': '1f966', 'burrito': '1f32f',
    'butter': '1f9c8', 'cake': '1f370', 'carrot': '1f955', 'cheese': '1f9c0', 'cherries': '1f352',
    'cookie': '1f36a', 'corn': '1f33d', 'croissant': '1f950', 'fish': '1f41f', 'fries': '1f35f',
    'herb': '1f33f', 'ice': '1f9ca', 'juice_box': '1f9c3', 'meat': '1f969', 'peas': '1fadb', 'pizza': '1f355',
    'poultry': '1f357', 'pretzel': '1f968', 'shrimp': '1f990', 'strawberry': '1f353', 'takeout': '1f961',
}


def download():
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    for code in NOTO.values():
        file = CACHE_DIR / f'{code}.svg'
        if not file.exists():
            with urllib.request.urlopen(f'{NOTO_URL}/emoji_u{code}.svg') as response:
                file.write_bytes(response.read())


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


def save_noto(file, name):
    save([file], noto(name), NOTO_LICENSE)


def save_combined(names, body):
    save(names, body, f'Modified, based on {NOTO_LICENSE}')
