"""Own drawings of bread and rolls, and the bakery shop"""

from noto import noto
from svg import place, radial, vertical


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
