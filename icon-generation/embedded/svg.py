"""Helpers to build and save the SVG icons"""

from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ICON_DIR = ROOT / 'app' / 'src' / 'main' / 'assets' / 'icons'


def place(body, transform=None):
    return f'<g transform="{transform}">{body}</g>\n' if transform else body


def save(names, body, comment=None):
    svg = ('<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" viewBox="0 0 128 128">\n'
           + (f'<!-- {comment} -->\n' if comment else '') + body.strip() + '\n</svg>\n')
    for name in names:
        (ICON_DIR / f'{name}.svg').write_text(svg, encoding='utf-8')


def stops(colors):
    return ''.join(f'<stop offset="{offset}" stop-color="{color}"/>' for offset, color in colors)


def horizontal(name, *colors):
    return f'<linearGradient id="{name}" x1="0" y1="0" x2="1" y2="0">{stops(colors)}</linearGradient>'


def vertical(name, *colors):
    return f'<linearGradient id="{name}" x1="0" y1="0" x2="0" y2="1">{stops(colors)}</linearGradient>'


def radial(name, cx, cy, r, *colors):
    return f'<radialGradient id="{name}" cx="{cx}" cy="{cy}" r="{r}">{stops(colors)}</radialGradient>'
