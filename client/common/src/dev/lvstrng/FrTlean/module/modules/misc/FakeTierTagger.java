package dev.lvstrng.FrTlean.module.modules.misc;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_408;
import net.minecraft.class_5250;
import net.minecraft.class_640;
import net.minecraft.class_8113;

/** The tag of a high tier in front of the player's own name. It is only put into what this game draws, so nobody else sees it. */
public final class FakeTierTagger extends Module {
   private static final int STAR = 0xFA55F5;
   private static final int TIER = 0xF7BE2D;
   private static final int LINE = 0xA8A8A8;
   private static final long SHOWN = 1000L;
   private static final Method REDRAW = redraw();
   private static FakeTierTagger instance;
   /** When a name tag made by the server, floating above him, was last seen with his name. */
   private long floating;

   public FakeTierTagger() {
      super(
         EncryptedString.of("Fake TierTagger"),
         EncryptedString.of("Puts HT1 in front of your own name: above your head in F5, in the player list and in the chat. Only you see it"),
         -1,
         Category.MISC
      );
      instance = this;
   }

   private static Method redraw() {
      try {
         Method method = class_8113.class.getDeclaredMethod("method_49776", boolean.class, float.class);
         method.setAccessible(true);
         return method;
      } catch (NoSuchMethodException e) {
         throw new IllegalStateException(e);
      }
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.redrawAll();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.redrawAll();
   }

   /** Floating texts keep what they show until the server changes it. */
   private void redrawAll() {
      if (this.mc.field_1687 == null) {
         return;
      }

      for (class_1297 entity : this.mc.field_1687.method_18112()) {
         if (entity instanceof class_8113.class_8123) {
            try {
               REDRAW.invoke(entity, false, 1.0F);
            } catch (ReflectiveOperationException e) {
               // It changes with the next word from the server.
            }
         }
      }
   }

   private static boolean on() {
      return instance != null && instance.isEnabled() && FrTlean.mc.field_1724 != null;
   }

   /** The name of a player, asked for by the name tag above the head. */
   public static class_2561 name(class_2561 name, class_1657 player) {
      return on() && player == FrTlean.mc.field_1724 ? tag(name, true) : name;
   }

   /** A line of the player list. */
   public static class_2561 listed(class_2561 name, Object list, class_640 entry) {
      return on() && FrTlean.mc.method_1562() != null && entry == FrTlean.mc.method_1562().method_2871(FrTlean.mc.field_1724.method_5667()) ? tag(name, true) : name;
   }

   /** A line of the chat, before it is shown. */
   public static class_2561 said(Object chat, class_2561 line) {
      return on() ? tag(line, false) : line;
   }

   /** A text floating in the world: many servers make their own name tags of these. */
   public static class_2561 floats(class_2561 text) {
      return on() ? tag(text, false) : text;
   }

   /** Whether the name tag above a head is drawn. The game never shows the player his own. */
   public static boolean shows(boolean shown, class_1297 entity) {
      if (shown || !on() || entity != FrTlean.mc.field_1724 || FrTlean.mc.field_1690.method_31044().method_31034()) {
         return shown;
      }

      // The doll in the inventory is him as well.
      boolean world = FrTlean.mc.field_1755 == null || FrTlean.mc.field_1755 instanceof class_408;
      return world && !FrTlean.mc.field_1690.field_1842 && !entity.method_5767() && !instance.hasFloating();
   }

   private boolean hasFloating() {
      long now = System.currentTimeMillis();
      if (now - this.floating < SHOWN) {
         return true;
      }

      class_1657 me = this.mc.field_1724;
      String name = me.method_5477().getString();
      for (class_1297 rider : me.method_5685()) {
         if (rider instanceof class_8113.class_8123 text && contains(text, name)) {
            this.floating = now;
            return true;
         }
      }

      return false;
   }

   private static boolean contains(class_8113.class_8123 text, String name) {
      class_8113.class_8123.class_8230 state = text.method_49784();
      return state != null && find(state.comp_1334().getString(), name, 0) >= 0;
   }

   private static boolean letter(char c) {
      return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '_';
   }

   /** Where the name stands as a word of its own, or -1. */
   private static int find(String text, String name, int from) {
      for (int at = text.indexOf(name, from); at >= 0; at = text.indexOf(name, at + 1)) {
         int end = at + name.length();
         // A colour code ends in a letter too, but that letter is not part of the word.
         boolean starts = at == 0 || !letter(text.charAt(at - 1)) || at >= 2 && text.charAt(at - 2) == '\u00a7';
         if (starts && (end == text.length() || !letter(text.charAt(end)))) {
            return at;
         }
      }

      return -1;
   }

   /**
    * Puts the tag right in front of the player's name, wherever it stands in a text.
    *
    * @param always in front of everything when the name is not in there, because the server gave him another one
    */
   private static class_2561 tag(class_2561 text, boolean always) {
      String name = FrTlean.mc.field_1724.method_5477().getString();
      String all = text.getString();
      int at = find(all, name, 0);
      if (at < 0) {
         return always ? class_2561.method_43473().method_10852(badge()).method_10852(text) : text;
      }

      List<Integer> places = new ArrayList<>();
      for (; at >= 0; at = find(all, name, at + name.length())) {
         places.add(at);
      }

      class_5250 made = class_2561.method_43473();
      int[] done = {0, 0};
      text.method_27658((style, part) -> {
         int from = 0;
         while (done[1] < places.size() && places.get(done[1]) < done[0] + part.length()) {
            int cut = places.get(done[1]++) - done[0];
            append(made, part.substring(from, cut), style);
            made.method_10852(badge());
            from = cut;
         }

         append(made, part.substring(from), style);
         done[0] += part.length();
         return Optional.empty();
      }, class_2583.field_24360);
      return made;
   }

   private static void append(class_5250 made, String part, class_2583 style) {
      if (!part.isEmpty()) {
         made.method_10852(class_2561.method_43470(part).method_10862(style));
      }
   }

   private static class_2561 badge() {
      return class_2561.method_43473()
         .method_10852(plain("\u2726 ", STAR))
         .method_10852(plain("HT1", TIER))
         .method_10852(plain(" | ", LINE));
   }

   private static class_5250 plain(String text, int color) {
      return class_2561.method_43470(text).method_10862(class_2583.field_24360.method_36139(color));
   }
}
