"""
Creates the icons for food and beverages (item_*, group_*, list_bakery) in app/src/main/assets/icons.
The icons are taken from Noto Emoji, combined from several of them, or drawn here (drawings_*.py).

Usage: python icon-generation/embedded/create-food-icons.py

The app saves the file name of an icon in the database: don't rename existing icons.
"""

from drawings_bakery import LOAF_DEFS, ROLL_DEFS, bakery, loaf, pretzel_stick, roll
from drawings_beverages import cola, ice_tea, lemonade
from drawings_convenience import POTATO_DEFS, croquette, wedge, whole_pizza
from drawings_ice_cream import ice_cream, popsicle
from noto import download, noto, save_combined, save_noto
from svg import save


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


def create_beverages():
    save_noto('item_beer', 'beer')
    save_noto('item_juice', 'juice_box')
    save(['item_cola'], cola())
    save(['item_ice_tea'], ice_tea())
    save(['item_lemonade'], lemonade())
    save_combined(['group_beverages'],
                  lemonade('translate(-6 -2) scale(0.72)') + noto('beer', 'translate(46 -2) scale(0.66)')
                  + cola('translate(0 46) scale(0.65)') + noto('juice_box', 'translate(54 52) scale(0.6)'))


if __name__ == '__main__':
    download()
    create_items()
    create_groups()
    create_beverages()
    save_combined(['list_bakery'], bakery())
