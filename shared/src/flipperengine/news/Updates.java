package flipperengine.news;

import java.util.List;

/** What every version brought, newest first. The injector and the menu in the game both show this list. */
public record Updates(String version, List<String> added, List<String> changed) {
   public static final List<Updates> ALL = List.of(
      // Vfx Lite has a saying in the place of a list; both windows draw it as a picture, lite.png.
      new Updates("Vfx Lite", List.of(), List.of()),
      new Updates(
         "VFX 1.1.4",
         List.of(
            "Quick crystals, always on: a crystal you hit is gone at once, so the next one can go down whatever your ping is"
         ),
         List.of(
            "Hit Crystal is back to how it was in 1.0.18, Stay On Obsidian is gone",
            "Mouse Totem is back to how it was in 1.0.18"
         )
      ),
      new Updates(
         "VFX 1.1.3",
         List.of(
            "Every GUI Style has colors of its own: change the book and the phone stays as it is",
            "Blood Ink, Crypt, Bone Ash and Nightshade, four dark sets in Colors"
         ),
         List.of(
            "Eye Book is haunted now: claws hold it, an eye looks through its torn page, others watch from the dark",
            "Eye Book opens and turns its pages with bending leaves and real shadows",
            "Eye Phone has liquid metal behind the clock, reflections on its glass and light around its frame"
         )
      ),
      new Updates(
         "VFX 1.1.2",
         List.of(
            "Eye Phone, a new GUI Style in Menu: a phone beside the chrome eye, every section is an app",
            "Eye Book, a new GUI Style in Menu: a book that turns its pages, settings open in its pupil"
         ),
         List.of()
      ),
      new Updates(
         "VFX 1.1.1",
         List.of(
            "Colors is back in Client: your four colors, 16 ready sets, light and motion",
            "Hypergamy, a new picture for Cape"
         ),
         List.of(
            "Stay On Obsidian: the mouse moves freely on the block and slows down softly at its edge",
            "New Search, Community and Updates buttons, and an x that clears the search"
         )
      ),
      new Updates(
         "VFX 1.0.19",
         List.of(
            "Community: load configs other players shared, or send yours. It is up once the owner said yes",
            "Crystal Color, once White Crystals: any color in any shade",
            "Fake TierTagger, in Misc: HT1 beside your own name",
            "Stay On Obsidian, in Hit Crystal: your aim stays on the obsidian until you let go of right click"
         ),
         List.of(
            "Mouse Totem is much faster, and the mouse is yours the moment you move it",
            "Mouse Totem stops once both totems are in, and starts again when both of them popped",
            "Anchor Macro: quick, but you see every slot in your hotbar",
            "Theme and Menu Preview are gone, and the client is far smaller"
         )
      ),
      new Updates(
         "VFX 1.0.18+1",
         List.of(),
         List.of(
            "FPS Boost is gone. Your own video settings from Minecraft count again",
            "The menu, Keystrokes and the Space Shuttle take less time to draw"
         )
      ),
      new Updates(
         "VFX 1.0.18",
         List.of(
            "Kit Detect, in Client: with a crystal kit the sword and SpearMace modules rest, with a sword kit the crystal and SpearMace ones, and with a mace or spear the other two. They come back with their kit",
            "Three new kill effects: Space Shuttle, Golden Statue, and Doll And Eyes",
            "Swing Animation has a preview of its own: fighting, crystals and mining"
         ),
         List.of(
            "The old kill effects are gone",
            "Swing Animation: the hand stays up after a hit or a crystal, so the swing shows everywhere and not only while mining",
            "No fire is drawn on the Doll",
            "Anchor Macro and Safe Anchor together: after a quick turn the next block is the glowstone, not a second anchor"
         )
      ),
      new Updates(
         "VFX 1.0.17",
         List.of(
            "D-Tap Guard, in Hit Crystal: a stray right click with the sword in the middle of a double tap puts down no new obsidian. On obsidian that is there it still places the crystal, and after a sword hit of yours it works at once"
         ),
         List.of(
            "Target Marker: Souls are smaller and softer, and fade when they come close to your eyes"
         )
      ),
      new Updates(
         "VFX 1.0.16",
         List.of(
            "Eye Bloob goes with the Anime Flowers look: a pink iris, and flowers for switches in its pupil"
         ),
         List.of(
            "With Theme on and a light look, the settings in the pupil wear your color too"
         )
      ),
      new Updates(
         "VFX 1.0.15",
         List.of(
            "The menu is one large eye now: the modules stand along the iris and light up while they are on, and the pupil opens for their settings",
            "GUI Style, in the settings of Menu: Eye Bloob, Normal for the menu as it was, or Slide Down. Config codes carry it too",
            "After My Hit, in every Aim Assist and Trigger Bot: on, they go on with the player you hit yourself, off, they do not wait for your hit"
         ),
         List.of(
            "Hit Crystal leaves bedrock alone",
            "Spear Aim is part of Auto Stun Slam now, in its settings. Old config codes still work",
            "SlideDown is no module anymore, it is one of the choices of GUI Style. Old config codes still work"
         )
      ),
      new Updates(
         "VFX 1.0.14",
         List.of(
            "You see what other Flipper players wear, and they see yours: the doll, the cape, wings, halo, hat, aura, trail, jump circles, Jump Eye and Glowy, each in the style and colors its player chose. It works by itself, there is nothing to switch on",
            "Cape has a new picture, Cortisol: the gauge from low to high on your back"
         ),
         List.of(
            "PlayerShare is gone, and so is the mark next to names in TAB",
            "The client is lighter: a smaller download, and pictures no longer lie in the game's memory twice"
         )
      ),
      new Updates(
         "VFX 1.0.13",
         List.of(),
         List.of(
            "The game's log never shows Flipper. From the moment it goes in, at Inject and at Self Destruct, nothing of the client is written to the log, not even the note the game would otherwise print about a program joining it",
            "Lunge Swap is much faster: it lunges at once instead of waiting to reach the other slot first",
            "Self Destruct is stronger: it wipes every file and trace the client left on the disk, and clears what it set in the game"
         )
      ),
      new Updates(
         "VFX 1.0.12",
         List.of(
            "Self Destruct, WaxedPanic before: every module goes off, the game gets its own code back, the downloaded client is wiped from the disk and nothing of the client keeps running. Remove in the program does the same, and Inject brings it back with the same modules",
            "SlideDown, in the Client section: every section of the menu at once, in columns that slide down",
            "Spear Aim, in SpearMace: helps you aim while you fall, at the last player you hit"
         ),
         List.of(
            "Hit Crystal hits as soon as your crosshair is on the crystal",
            "Pearl Catch throws the wind charge at the point where it meets the pearl, and no longer gets in the way of Key Pearl",
            "Aim Assist and Trigger Bot in Combats go on with the player you hit yourself. Sneak and hit him, and they rest",
            "Double Anchor switches itself off when you have no anchor left, without a message",
            "Aurora, Galaxy, Meteors, Big Moon, Sky Lanterns and Sky Color are one module now: Sky. Old config codes still work"
         )
      ),
      new Updates(
         "VFX 1.0.11",
         List.of(
            "SpearMace, a new section: Auto Stun Slam breaks the shield and smashes with the mace, Pearl Catch throws your pearl up with a wind charge, and Lunge Swap does the spear lunge and goes back (1.21.11)",
            "Always inject: open it once, and every Minecraft you start gets Flipper with the settings behind your code. It opens from the left of this window, and Hide puts it away while it keeps working",
            "New in VFX: Wings, Cone Hat, Aurora, Sky Lanterns, Galaxy, Meteors, Big Moon, and Sky Color: the whole sky in your own colors, also over the sky of a resource pack",
            "Target Marker has six more styles: Triangle, Star, Scan, Cage, Arrows and Souls",
            "Also new in VFX: Hit Bubbles and Totem Burst. Jump Circles have a Portal, Trail has a Veil, and Particles have Links, Hearts and Shapes",
            "FPS Boost is new from the ground up: lighter forests, far chests and items left out, calmer fights, and soft haze at the far edge only when your frames drop. Players and mobs are always drawn. Works with Sodium too",
            "Sprint, in Misc: you always sprint when you walk forward",
            "Reset Config at the end of every module's settings",
            "Swing Animation in Render: seven ways for your hand to hit. Only you see it",
            "W tap has an Uppercut mode: it jumps so your hit lands on the way up",
            "Water Key and Lava Key: one press pours the bucket where you look, takes it back and returns to your slot",
            "Web Assist: look at the block a player stands in, and one web goes there. It never turns your view, takes the web from your hotbar and goes back to your slot",
            "Auto Elytra: jump and you fly. It uses your strongest firework, goes back to your slot if you want that, and takes the next one when it burns out",
            "Shield Macro in Combats: one key hits with the axe and goes back to your slot",
            "Theme, in the Client section: 16 sets of colors, a light behind the menu, three kinds of switches, and four ways for the menu to open",
            "Colors: one button, and you pick four colors of your own. The whole menu wears them at once, and the eye with it. White Eye, Anime Flowers, White Lily, Late Night and Behind Glass take the colors too",
            "Sword Bot has a card on your screen: both healths, how many hits each side has left, how good every hit was, and the next move",
            "Sword Bot can fight in four styles, eats a golden apple when it is low, and opens shields with your axe"
         ),
         List.of(
            "Trigger Bot in Combats waits for the crit when you jump, hits fully on the ground, reaches players on an elytra, and skips raised shields",
            "Ctrl Stops All is now Stop Key: you choose the key, and it stops every combat module while you hold it",
            "The crystal section is called Crystal, and the Sword section is called Combats",
            "Every VFX effect is lighter: with all of them on, the work for each frame dropped by a third",
            "Starred and the Angry Eye are gone",
            "Sword Bot thinks anew: it measures every hit it deals and takes, weighs your health against theirs, and picks the move that wins the most for its risk",
            "Ground that a crystal blows up is built again once instead of many times, so a fight drops fewer frames",
            "Auto Stun Slam always takes the axe first when the shield is up, also from right above him and when he looks down",
            "Pearl Catch throws only the wind charge when you look at the ground",
            "Aim Assist lets go the moment you turn away yourself, and while you break a cobweb",
            "Aim Assist and Trigger Bot in Crystal work while you carry end crystals. Without any, the ones in Combats take over",
            "Lunge Swap, Pearl Catch and Double Anchor leave their key alone when you do not carry the item for it",
            "Sword Bot shows what it does in a small preview",
            "The menu moves softer: cards slide in, rise under the mouse and sink when you press them",
            "Options of the Menu module that did nothing are gone"
         )
      ),
      new Updates(
         "VFX 1.0.10",
         List.of(
            "Our Discord is one click away: Join our Discord, under the credits"
         ),
         List.of(
            "The credits belong to TrueEdgyy"
         )
      ),
      new Updates(
         "VFX 1.0.9",
         List.of(
            "Every update and every client is signed. Your computer runs nothing that is not",
            "Your account belongs to your computer for real: it has a key of its own that never leaves it, and the client is encrypted for that key alone"
         ),
         List.of(
            "After too many wrong passwords you have to wait 15 minutes",
            "A new account needs a password of 8 characters or more. Yours stays as it is"
         )
      ),
      new Updates(
         "VFX 1.0.8",
         List.of(
            "The owner sees your Minecraft name and your skin in the members panel. Nothing else is sent"
         ),
         List.of(
            "The program brings itself up to date every time you open it, before you can start the client. You stay signed in"
         )
      ),
      new Updates(
         "VFX 1.0.7",
         List.of(),
         List.of(
            "Double Anchor only works where you look, like Anchor Macro: look away and it waits, look back and it goes on. Press the key somewhere else and it starts there",
            "The Christmas style and its module are gone"
         )
      ),
      new Updates(
         "VFX 1.0.4",
         List.of(
            "Double Anchor, in the Combat section: one key press places an anchor, charges and blows it, then does it all again in the same block, even in the air",
            "Sign in once: this computer remembers you",
            "The program updates itself, and every injection brings the newest client",
            "Messages from the owner show up in the game"
         ),
         List.of(
            "Config Share codes have six letters now",
            "Key Pearl has a Speed bar"
         )
      ),
      new Updates(
         "VFX 1.0.3",
         List.of(
            "Accounts: sign in with a name and a password. Once the owner approves you, your copy belongs to you and your computer",
            "Sound HUD works with YouTube and browser videos, not only Spotify"
         ),
         List.of("When something stops an injection, the injector now says exactly what it was")
      ),
      new Updates(
         "VFX 1.0.2",
         List.of("The eye greets you in the terminal: while installing on Linux, and when you open FlipperEngine.bat on Windows"),
         List.of()
      ),
      new Updates(
         "VFX 1.0.0",
         List.of(
            "Behind Glass and Late Night, two new Menu Preview styles with ordinary switches",
            "A live preview for every module in the VFX section, with the settings it has right now"
         ),
         List.of(
            "White Lily is drawn much sharper, and all backgrounds now fit your screen pixel by pixel",
            "The icon of the Combat section looks like a real end crystal",
            "Versions are now counted like this one: the next is VFX 1.0.1"
         )
      ),
      new Updates(
         "VFX9",
         List.of(
            "No Suicide, in Anchor Macro and Crystal Macro: they wait while the blast would kill you and there is no totem in your off hand, and go on once you hold one"
         ),
         List.of(
            "Anchor Macro no longer puts an obsidian into the crater after the blast, even when you keep right click held",
            "Hit Crystal places one obsidian for each crystal instead of a row of them",
            "Hit Crystal no longer pulls you back to obsidian after you pick another slot yourself",
            "Hit Crystal stays on the sword when somebody stands where the block would go",
            "Crystal Macro stops over a dead player when nobody else is close. Turn off Stop on Kill to keep the old way"
         )
      ),
      new Updates(
         "VFX8",
         List.of(
            "Doll, in the VFX section: play as a porcelain doll with a pale frilled dress and long hair. She walks, runs, sits and fights in her own way. Only you see her",
            "Sound HUD, in the VFX section: shows the song or video that plays on your computer, in the colors of its cover",
            "Pause, skip and seek from the Sound HUD while the chat or the pause menu is open, or with keys you choose",
            "A live preview of the doll in her settings"
         ),
         List.of()
      ),
      new Updates(
         "VFX7",
         List.of(
            "Mouse Totem: after a pop your inventory stays open until the totem is in, then it closes by itself",
            "Fullbright, in the VFX section",
            "Cape: the lily picture on a real Minecraft cape, with the same shape and the same swing. Only you see it",
            "White Lily, a new Menu Preview style with falling white flowers",
            "A live preview in the settings of the player effects. Drag it to turn"
         ),
         List.of(
            "Your player walks onto the title screen from the right and stops",
            "Search shows names that start with your text first"
         )
      ),
      new Updates(
         "VFX6",
         List.of(
            "This page, in the injector and in the menu in the game",
            "Anchor Macro: Speed goes up to 25. At 25 the anchor blows up in the same tick you place it"
         ),
         List.of(
            "Anchor Macro starts at Speed 20 instead of 16",
            "Anchor Macro no longer clicks once more after the anchor is gone",
            "Injecting hardly interrupts the game any more",
            "The injector opens faster and needs far less memory and processor"
         )
      ),
      new Updates(
         "VFX5",
         List.of(
            "FPS Boost: Smart Drawing, Skip Hidden, Light Ticks, No FPS Limit, Light Packets and Free Memory"
         ),
         List.of(
            "Effects also show up next to Sodium, Iris and other performance mods",
            "Jump Eye is a see-through eye inside a circle",
            "Glowy shines stronger, by day and by night"
         )
      ),
      new Updates(
         "VFX4",
         List.of("A crystal as the sign of the Combat section"),
         List.of(
            "Trigger Bot reacts much faster",
            "Aim Assist stays on its target",
            "Hit Crystal and Mouse Totem were reworked",
            "AutoWTap is only in the Sword section now"
         )
      ),
      new Updates(
         "VFX3",
         List.of("The menu as a ring around the chrome eye", "Black glass buttons on the title screen"),
         List.of("Mouse Totem is faster and makes smarter moves")
      ),
      new Updates(
         "VFX2",
         List.of("13 effects in the VFX section", "A title screen that matches the menu"),
         List.of("D TAP no longer ends up in the wrong slot")
      )
   );

   /** The name everybody sees, with the version that runs. */
   public static final String NAME = "FlipperEngine " + ALL.get(0).version();

   /** Whether it shows its saying and no list. */
   public boolean isSaying() {
      return this.added.isEmpty() && this.changed.isEmpty();
   }
}
