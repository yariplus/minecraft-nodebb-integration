#!/usr/bin/env python3
"""Types into the focused window through a virtual keyboard (/dev/uinput).

    type.py chat <text>     opens Minecraft's chat with T, types the text, presses Enter
    type.py keys <key>...   presses keys by evdev name without KEY_, such as ESC or ENTER

Works on Wayland and X11 alike, as the keyboard is a kernel device. It needs
write access to /dev/uinput, and a US keyboard layout.
"""
import sys
import time

from evdev import UInput, ecodes as e

# Characters that need Shift, mapped to the key that types them.
SHIFTED = {
    '!': '1', '@': '2', '#': '3', '$': '4', '%': '5', '^': '6', '&': '7', '*': '8', '(': '9', ')': '0',
    '_': 'MINUS', '+': 'EQUAL', '{': 'LEFTBRACE', '}': 'RIGHTBRACE', '|': 'BACKSLASH', ':': 'SEMICOLON',
    '"': 'APOSTROPHE', '<': 'COMMA', '>': 'DOT', '?': 'SLASH', '~': 'GRAVE',
}
PLAIN = {
    ' ': 'SPACE', '-': 'MINUS', '=': 'EQUAL', '[': 'LEFTBRACE', ']': 'RIGHTBRACE', '\\': 'BACKSLASH',
    ';': 'SEMICOLON', "'": 'APOSTROPHE', ',': 'COMMA', '.': 'DOT', '/': 'SLASH', '`': 'GRAVE',
}


def key_for(ch):
    if ch.isalpha() and ch.isascii():
        return ch.upper(), ch.isupper()
    if ch.isdigit():
        return ch, False
    if ch in PLAIN:
        return PLAIN[ch], False
    if ch in SHIFTED:
        return SHIFTED[ch], True
    raise SystemExit(f"Can't type {ch!r}")


def press(ui, name, shift=False, hold=0.03):
    code = getattr(e, 'KEY_' + name)
    if shift:
        ui.write(e.EV_KEY, e.KEY_LEFTSHIFT, 1)
        ui.syn()
    ui.write(e.EV_KEY, code, 1)
    ui.syn()
    time.sleep(hold)
    ui.write(e.EV_KEY, code, 0)
    if shift:
        ui.write(e.EV_KEY, e.KEY_LEFTSHIFT, 0)
    ui.syn()
    time.sleep(0.02)


def main():
    if len(sys.argv) < 3 or sys.argv[1] not in ('chat', 'keys'):
        raise SystemExit(__doc__)
    keys = list(range(e.KEY_ESC, e.KEY_MICMUTE + 1))
    with UInput({e.EV_KEY: keys}, name='nodebb-integration-test-keyboard') as ui:
        # The compositor needs a moment to pick up a new keyboard.
        time.sleep(0.8)
        if sys.argv[1] == 'keys':
            for name in sys.argv[2:]:
                press(ui, name)
                time.sleep(0.2)
        else:
            press(ui, 'T')
            time.sleep(0.4)
            for ch in ' '.join(sys.argv[2:]):
                press(ui, *key_for(ch))
            time.sleep(0.1)
            press(ui, 'ENTER')
        time.sleep(0.2)


main()
