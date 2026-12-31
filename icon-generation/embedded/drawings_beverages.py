"""Own drawings of beverages"""

from svg import horizontal, place, vertical


def ice_cube(x, y, angle):
    return (f'<g transform="translate({x} {y}) rotate({angle})"><rect x="-9" y="-9" width="18" height="18" rx="4" fill="#FFFFFF" opacity="0.4"/>'
            '<path d="M-5 4V-5H4" stroke="#FFFFFF" stroke-width="2.5" stroke-linecap="round" fill="none" opacity="0.75"/></g>')


def lemon_slice(x, y, r):
    return f'''<g transform="translate({x} {y}) scale({r / 20:g})">
<circle r="20" fill="#F2B90F"/><circle r="17.5" fill="#FFF8D2"/><circle r="15.5" fill="#FFD93B"/>
<path d="M0 -16V16M-16 0H16M-11.3 -11.3L11.3 11.3M-11.3 11.3L11.3 -11.3" stroke="#FFF8D2" stroke-width="2.2"/>
<circle r="2.5" fill="#FFF8D2"/></g>'''


def cola(transform=None):
    """A tall glass with ice cubes and a straw"""
    return place(f'''<defs>{vertical('cola', (0, '#8A4524'), (0.35, '#5B2811'), (1, '#321206'))}</defs>
<path d="M66 70L82 12L102 6" stroke="#E2483D" stroke-width="8" stroke-linejoin="round" stroke-linecap="round" fill="none"/>
<path d="M72 48L74 41M77 30L79 23M88 10L94 8" stroke="#FFFFFF" stroke-width="8" fill="none"/>
<path fill="#CFE6F0" opacity="0.75" d="M32 22H96L88 117C88 122 84 125 79 125H49C44 125 40 122 40 117Z"/>
<path fill="url(#cola)" d="M37 38H91L84 114C84 118 81 120 78 120H50C47 120 44 118 44 114Z"/>
<ellipse cx="64" cy="38" rx="27" ry="4.5" fill="#B06A3C"/>
{ice_cube(52, 52, 12)}{ice_cube(74, 58, -18)}{ice_cube(57, 76, 30)}
<g fill="#D9A27C" opacity="0.7"><circle cx="72" cy="84" r="2"/><circle cx="66" cy="98" r="1.8"/><circle cx="76" cy="104" r="1.6"/><circle cx="54" cy="104" r="2"/><circle cx="78" cy="76" r="1.5"/></g>
<path d="M44 46L49 108" stroke="#FFFFFF" stroke-width="4" stroke-linecap="round" opacity="0.4"/>
''', transform)


def ice_tea(transform=None):
    """A wide glass with ice cubes, a slice of lemon and mint"""
    return place(f'''<defs>{vertical('tea', (0, '#F7B548'), (0.5, '#DD8128'), (1, '#AE4F16'))}</defs>
<path fill="#CFE6F0" opacity="0.75" d="M18 34H98L90 116C90 121 86 125 80 125H36C30 125 26 121 26 116Z"/>
<path fill="url(#tea)" d="M23 50H93L86 113C86 117 83 120 79 120H37C33 120 30 117 30 113Z"/>
<ellipse cx="58" cy="50" rx="35" ry="5" fill="#FFD07A"/>
{ice_cube(42, 64, -14)}{ice_cube(66, 70, 20)}{ice_cube(46, 90, 28)}{ice_cube(72, 96, -8)}
<path d="M30 60L36 108" stroke="#FFFFFF" stroke-width="4.5" stroke-linecap="round" opacity="0.45"/>
<path fill="#3F8F35" d="M44 46C30 44 24 32 27 20C40 22 48 32 44 46Z"/><path fill="#5DB548" d="M46 46C42 32 50 20 62 16C68 30 60 42 46 46Z"/>
<path d="M45 45C41 38 36 31 31 26M47 44C50 36 54 28 59 22" stroke="#2F6F29" stroke-width="1.8" stroke-linecap="round" fill="none"/>
{lemon_slice(94, 38, 24)}
''', transform)


def lemonade(transform=None):
    """A bottle with a swing top"""
    return place(f'''<defs>{horizontal('lemonade', (0, '#FFF3A0'), (0.55, '#FFE25C'), (1, '#EDBE2B'))}</defs>
<path fill="#BFDCE6" d="M49 24H79V42C79 54 97 56 97 76V112C97 121 92 126 84 126H44C36 126 31 121 31 112V76C31 56 49 54 49 42Z"/>
<path fill="url(#lemonade)" d="M53 36H75V43C75 58 92 60 92 77V111C92 118 89 121 83 121H45C39 121 36 118 36 111V77C36 60 53 58 53 43Z"/>
<g fill="#FFFFFF" opacity="0.7"><circle cx="70" cy="54" r="2"/><circle cx="60" cy="62" r="2.2"/><circle cx="84" cy="72" r="2"/><circle cx="80" cy="114" r="1.8"/><circle cx="66" cy="45" r="1.6"/></g>
{lemon_slice(64, 91, 20)}
<path d="M42 78V108" stroke="#FFFFFF" stroke-width="5" stroke-linecap="round" opacity="0.6"/>
<path d="M50 38C41 32 42 14 54 11M78 38C87 32 86 14 74 11" stroke="#8D9AA3" stroke-width="3" stroke-linecap="round" fill="none"/>
<rect x="47" y="21" width="34" height="6" rx="3" fill="#D9402F"/>
<path fill="#F4F6F7" d="M52 21V11C52 6 56 3 64 3C72 3 76 6 76 11V21Z"/><path fill="#CBD3D8" d="M69 3.5C74 5 76 7 76 11V21H69Z"/>
''', transform)
