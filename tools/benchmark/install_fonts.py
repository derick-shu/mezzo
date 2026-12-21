"""Install the music fonts that ship with Verovio so generated pages render metronome marks.

Verovio draws notes itself, but the text of a metronome mark (the note symbol in "= 120") is set
in the Leipzig/Bravura music fonts, which cairosvg can only use when they are installed.

Usage: pip install verovio fonttools brotli && python tools/benchmark/install_fonts.py
"""
import os
import platform
from pathlib import Path

import verovio
from fontTools.ttLib import TTFont

src = Path(verovio.__file__).parent / 'data' / 'fonts'
dest = Path.home() / ('Library/Fonts' if platform.system() == 'Darwin' else '.fonts')
dest.mkdir(parents=True, exist_ok=True)
for name in ('Leipzig', 'Bravura'):
    font = TTFont(src / f'{name}.woff2')
    font.flavor = None  # woff2 -> plain OpenType
    font.save(dest / f'{name}.ttf')
    print('installed', dest / f'{name}.ttf')
if platform.system() != 'Darwin':
    os.system('fc-cache -f >/dev/null 2>&1')
