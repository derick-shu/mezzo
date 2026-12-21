"""Make the music fonts from install_fonts.py usable right away on macOS."""
import ctypes
import os
import sys
from ctypes import c_bool, c_char_p, c_long, c_uint32, c_void_p


def load_music_fonts_on_mac():
    """macOS can take a logout to notice newly installed fonts, and draws every note symbol in a metronome
    mark as an empty box until then. Registering them for this process makes them work right away."""
    if sys.platform != 'darwin':
        return
    lib = '/System/Library/Frameworks/{0}.framework/{0}'
    cf, ct = ctypes.CDLL(lib.format('CoreFoundation')), ctypes.CDLL(lib.format('CoreText'))
    make_url = cf.CFURLCreateFromFileSystemRepresentation
    make_url.restype, make_url.argtypes = c_void_p, [c_void_p, c_char_p, c_long, c_bool]
    ct.CTFontManagerRegisterFontsForURL.restype = c_bool
    ct.CTFontManagerRegisterFontsForURL.argtypes = [c_void_p, c_uint32, c_void_p]
    for name in ('Leipzig', 'Bravura'):
        path = os.path.expanduser(f'~/Library/Fonts/{name}.ttf')
        if not os.path.exists(path):
            sys.exit(f'{path} is missing. Run tools/benchmark/install_fonts.py first.')
        path = os.fsencode(path)
        ct.CTFontManagerRegisterFontsForURL(make_url(None, path, len(path), False), 1, None)  # 1 = this process only
