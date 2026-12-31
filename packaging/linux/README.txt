FlipperEngine VFX for Linux (x86_64)

1) Extract this folder. (FlipperEngine.jar does steps 1 and 3 by itself when you open it.)
2) Open Minecraft 1.21.1 or 1.21.11 with Fabric Loader and wait for the title screen.
3) Run ./start.sh as the same user that runs Minecraft.
4) Choose a name and a password (8 characters or more) and press Sign in. The first time, your request goes to the owner, and the eye opens once you are approved. After that this computer remembers you.
5) Pick the game and press Inject.
6) In game: Right Shift opens the menu (left click: on or off, right click: settings, or just type to search). No key in the game's Controls may use Right Shift, or the client stays off.

Always inject: press "Always inject" on the left of the window. Hide puts it away and it keeps working; press "Always inject" again to get it back. Every Minecraft you start gets Flipper by itself. For your own settings, type your code of six letters into it: in the game Right Shift, Client, Config Share, Include Keybinds, Copy Share Code. No code means the usual settings, a friend's code works too, and a code lasts one year. Stop ends it. It does not start with the computer.
Keystrokes: press T in game to drag the keyboard and the mouse, and pull their corner to resize them.
An account works on one computer. The owner can reset that for you. While you play, the game asks the FlipperEngine server every half minute whether your account is still open. If the owner blocks it, the game says so, saves and closes. If your time runs out, the client leaves the game.
FlipperEngine updates itself. It keeps its newest version and your sign-in in ~/.flipperengine; Sign out forgets you.
Java is included. Settings are not saved when Minecraft closes. To keep them, copy a code in Config Share.
To load a new build: close Minecraft, open it again, inject again.
Flatpak launchers work too.
Discord Presence needs your own Discord application (free, 2 minutes), and Discord open on the same computer:
   a) Open https://discord.com/developers/applications and press New Application. Its name is what your profile shows: FlipperEngine
   b) General Information: save https://flipperengine.pages.dev/img/eye.png and use it as the App Icon, then copy the Application ID.
   c) Rich Presence > Art Assets: add the same picture and name it exactly: eye
   d) Make a file discord.txt next to this one with nothing but the Application ID in it. Inject, then turn on Client > Discord Presence.
