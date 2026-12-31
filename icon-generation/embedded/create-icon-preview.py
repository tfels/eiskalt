"""
Creates the overview images of the embedded icons shown in the README.

Usage: python icon-generation/embedded/create-icon-preview.py
Needs Microsoft Edge (or another Chromium browser, set its path in the environment variable BROWSER).
"""

import math
import os
import subprocess
from pathlib import Path

BROWSER = os.environ.get('BROWSER', 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe')
COLUMNS = 7
CELL_WIDTH = 116
CELL_HEIGHT = 104
MARGIN = 8

ROOT = Path(__file__).resolve().parents[2]
ICON_DIR = ROOT / 'app' / 'src' / 'main' / 'assets' / 'icons'
WORK_DIR = ROOT / 'build' / 'icon-preview-html'
OUT_DIR = Path(__file__).resolve().parent / 'preview'

STYLE = f'''
body {{ margin: {MARGIN}px; background: white; font: 13px "Segoe UI", sans-serif; color: #333; overflow: hidden;
       display: grid; grid-template-columns: repeat({COLUMNS}, {CELL_WIDTH}px); grid-auto-rows: {CELL_HEIGHT}px; }}
div {{ display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px; }}
img {{ width: 64px; height: 64px; object-fit: contain; }}
'''


def create_preview(prefix: str, name: str) -> None:
    icons = sorted(ICON_DIR.glob(f'{prefix}*'))
    cells = ''.join(
        f'<div><img src="{icon.as_uri()}"><span>{icon.stem.removeprefix(prefix).replace("_", " ")}</span></div>\n'
        for icon in icons)
    html = WORK_DIR / f'{name}.html'
    html.write_text(f'<!DOCTYPE html><meta charset="utf-8"><style>{STYLE}</style>{cells}', encoding='utf-8')

    width = COLUMNS * CELL_WIDTH + 2 * MARGIN
    height = math.ceil(len(icons) / COLUMNS) * CELL_HEIGHT + 2 * MARGIN
    subprocess.run([BROWSER, '--headless', '--disable-gpu', '--allow-file-access-from-files',
                    '--force-device-scale-factor=2', f'--window-size={width},{height}',
                    f'--screenshot={OUT_DIR / f"{name}.png"}', html.as_uri()],
                   check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=60)
    print(f'{name}: {len(icons)} icons')


if __name__ == '__main__':
    WORK_DIR.mkdir(parents=True, exist_ok=True)
    OUT_DIR.mkdir(exist_ok=True)
    create_preview('list_', 'lists')
    create_preview('group_', 'groups')
    create_preview('item_', 'items')
