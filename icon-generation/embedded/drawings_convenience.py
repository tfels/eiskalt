"""Own drawings of pizza and potato products"""

from svg import place, radial, vertical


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
