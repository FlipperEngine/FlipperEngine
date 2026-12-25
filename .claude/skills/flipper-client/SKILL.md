---
name: flipper-client
description: How the FlipperEngine Minecraft client works inside the game - injection, hooks, drawing, menus, inventory clicks and the mouse. Use before changing any module, the click GUI, the eye, the injector or a hook.
---

# How the client gets in
- The injector attaches a Java agent to a running Fabric game. The game is already running, so there are no mixins: classes are patched from `client/<version>/resources/flipperv2/hooks.txt` (HEAD, RETURN, INVOKE, MODIFY_ARGS).
- Only intermediary names (`class_310`, `method_1507`) exist at run time. What differs between 1.21.1 and 1.21.11 goes through `flipperv2.rt.Mc` and `Draw`.
- Patching a loaded class cannot add fields or methods to it. Keep state in our own classes.

# Drawing
- Everything on screen goes between `Draw.begin` and `Draw.end`, in real window pixels. Textures need ordinary alpha; `vfx/glow.png` is for additive layers and shows a dark square in a menu, use `gui/halo.png` there.
- 1.21.11 allows one blur per frame and throws on a second.
- Open screens with `method_1507`. `method_29970` draws one frame without the world, a black flash.
- `ClickGui` works in 1440x810 design units. Motion is a value that glides or a `Spring`, so it can be turned round at any moment; never a timeline that has to finish.
- Looks live in `MenuStyle`. The angry and the white eye are painted on their paper and need an opaque room; the chrome eye has nothing around it.

# Acting like a player
- Ticks are 50 ms apart. What must feel instant (the mouse, the first frame of a screen) runs in `FrameHook`, not in `onTick`.
- Inventory changes are one swap click (`class_1713.field_7791`, button 40 is the off hand) and slot changes go through `SlotGuard`, so modules do not fight over the slot.
- Packets arrive on the network thread: only set a volatile there. A popped totem is entity status 35.
- Before a module takes something over, ask whether the player is doing that himself (item on the cursor, mouse button down, another item put there on purpose).

# Rules of this project
- Settings are never saved. New modules, settings and enum values go at the end of their lists, because Config Share counts positions.
- Nothing reads or sends accounts, tokens or files of the player.

# Pictures
- `tools/eye/chrome.py assets-eye-chrome`, then `tools/eye/export_chrome.py`: the eye, its icons and the window icons.
- `tools/gui/icons.py`: section icons, switch, orbs, metal card, halo.
