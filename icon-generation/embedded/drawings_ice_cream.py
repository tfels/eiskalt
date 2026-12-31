"""Own drawings of ice cream"""

from svg import horizontal, place, radial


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
