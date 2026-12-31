package dev.lvstrng.FrTlean.module.modules.client;

import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.ColorSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import java.awt.Color;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

/**
 * Four colours for the menu and everything the client marks in the world. Off: the chrome look. Its settings have a page of their own in the menu, and every
 * GUI Style has a set of them for itself.
 */
public final class Colors extends Module {
   /** The colour of what is on, the one it runs into, the light behind the menu, and the menu itself. */
   public static final ColorSetting colors = new ColorSetting(EncryptedString.of("My Four Colors"), 0xFF7A1A, 0xFFB347, 0x7A2E12, 0x0B0807)
      .setDescription(EncryptedString.of("Pick your own four: main, second, glow and background"));
   public static final ModeSetting<Colors.Toggle> toggle = new ModeSetting<>(EncryptedString.of("Toggle Style"), Colors.Toggle.Eye, Colors.Toggle.class)
      .setDescription(EncryptedString.of("What the on and off switches look like"));
   public static final NumberSetting seeThrough = new NumberSetting(EncryptedString.of("See Through"), 0.0, 90.0, 35.0, 1.0)
      .setDescription(EncryptedString.of("How much of the game you see behind the menu"));
   public static final BooleanSetting cardGlow = new BooleanSetting(EncryptedString.of("Card Glow"), true)
      .setDescription(EncryptedString.of("A module that is on shines around its edge"));
   public static final BooleanSetting breathing = new BooleanSetting(EncryptedString.of("Breathing Colors"), false)
      .setDescription(EncryptedString.of("Main and second color flow into each other"));
   public static final BooleanSetting ambient = new BooleanSetting(EncryptedString.of("Ambient Light"), true)
      .setDescription(EncryptedString.of("A soft light behind the menu"));
   public static final ModeSetting<Colors.Source> source = new ModeSetting<>(EncryptedString.of("Light Color"), Colors.Source.My_Colors, Colors.Source.class)
      .setDescription(EncryptedString.of("Where the light takes its color from"));
   public static final ColorSetting first = new ColorSetting(EncryptedString.of("First Light"), 0x2F5BFF).setDescription(EncryptedString.of("Used by Custom and Two Colors"));
   public static final ColorSetting second = new ColorSetting(EncryptedString.of("Second Light"), 0xA04DFF).setDescription(EncryptedString.of("Used by Two Colors"));
   public static final NumberSetting intensity = new NumberSetting(EncryptedString.of("Light Strength"), 0.0, 100.0, 60.0, 1.0)
      .setDescription(EncryptedString.of("How strong the light is"));
   public static final NumberSetting radius = new NumberSetting(EncryptedString.of("Light Size"), 0.5, 2.0, 1.2, 0.05).setDescription(EncryptedString.of("How far the light reaches"));
   public static final BooleanSetting drift = new BooleanSetting(EncryptedString.of("Moving Light"), true)
      .setDescription(EncryptedString.of("The light wanders slowly behind the menu"));
   public static final NumberSetting speed = new NumberSetting(EncryptedString.of("Light Speed"), 0.2, 4.0, 1.0, 0.1).setDescription(EncryptedString.of("How fast the light wanders"));
   public static final ModeSetting<Colors.Opening> opening = new ModeSetting<>(EncryptedString.of("Opening"), Colors.Opening.Rise, Colors.Opening.class)
      .setDescription(EncryptedString.of("How the menu comes in"));
   /** Blood on old paper, which the book starts with */
   private static final int[] BLOOD = {0xC4161F, 0xFF5240, 0x5E0A10, 0x080405};
   private static final int[] EMBER = {0xFF7A1A, 0xFFB347, 0x7A2E12, 0x0B0807};
   /** What the other styles wear: on or off, then every setting as text. */
   private static final Map<ClickGUI.GuiStyle, String[]> WORN = new EnumMap<>(ClickGUI.GuiStyle.class);
   private static ClickGUI.GuiStyle wearer = ClickGUI.guiStyle.getMode();
   private static String[] plain;
   private static final String LINE = "Colors of ";
   private static Colors instance;

   /** Whether this colour belongs to the page of the colours, which has a picker of its own. */
   public static boolean owns(ColorSetting setting) {
      return setting == colors || setting == first || setting == second;
   }

   public Colors() {
      super(EncryptedString.of("Colors"), EncryptedString.of("Your colors, light and motion. Right click opens the page"), -1, Category.CLIENT);
      this.addSettings(
         colors, toggle, seeThrough, cardGlow, breathing, ClickGUI.background, ClickGUI.stars, ambient, source, first, second, intensity, radius, drift, speed, opening, ClickGUI.animationMode
      );
      instance = this;
      plain = this.pack();
   }

   private String[] pack() {
      String[] all = new String[this.getSettings().size() + 1];
      all[0] = this.isEnabled() ? "1" : "0";

      for (int i = 1; i < all.length; i++) {
         all[i] = ConfigShare.value(this.getSettings().get(i - 1), false);
      }

      return all;
   }

   private void unpack(String[] all) {
      for (int i = 1; i < Math.min(all.length, this.getSettings().size() + 1); i++) {
         ConfigShare.apply(this.getSettings().get(i - 1), all[i]);
      }

      if (this.isEnabled() != all[0].equals("1")) {
         this.toggle();
      }
   }

   /** What a style wears before anybody has chosen something for it. */
   private static String[] first(ClickGUI.GuiStyle style) {
      String[] all = plain.clone();
      if (style == ClickGUI.GuiStyle.Eye_Book) {
         all[0] = "1";
         StringBuilder four = new StringBuilder();

         for (int color : BLOOD) {
            four.append(four.isEmpty() ? "" : "-").append(String.format("%06X", color));
         }

         all[1] = four.toString();
      }

      return all;
   }

   /** The four a style starts with. */
   public static int[] four() {
      return wearer == ClickGUI.GuiStyle.Eye_Book ? BLOOD : EMBER;
   }

   /** When the menu has changed its style, the colours of the old one are put away and those of the new one come out. */
   public static void follow() {
      ClickGUI.GuiStyle style = ClickGUI.guiStyle.getMode();
      if (style != wearer && instance != null) {
         WORN.put(wearer, instance.pack());
         wearer = style;
         String[] all = WORN.remove(style);
         instance.unpack(all != null ? all : first(style));
      }
   }

   /** A shared config is about to be read: what it says of the colours is meant for the style it names. */
   static void forget() {
      WORN.clear();
      wearer = ClickGUI.guiStyle.getMode();
   }

   static void settle() {
      wearer = ClickGUI.guiStyle.getMode();
      WORN.remove(wearer);
   }

   /** The colours of the styles that are not shown now, as lines of a shared config: a name and a value each. */
   static Map<String, String> others() {
      follow();
      Map<String, String> lines = new java.util.TreeMap<>();
      WORN.forEach((style, all) -> {
         if (!Arrays.equals(all, first(style))) {
            lines.put(LINE + style.name(), String.join("|", all));
         }
      });
      return lines;
   }

   /** @return whether this was such a line */
   static boolean other(String name, String value) {
      if (!name.startsWith(LINE)) {
         return false;
      }

      for (ClickGUI.GuiStyle style : ClickGUI.GuiStyle.values()) {
         if (style != wearer && name.equals(LINE + style.name())) {
            WORN.put(style, value.split("\\|", -1));
         }
      }

      return true;
   }

   public static boolean active() {
      follow();
      return instance != null && instance.isEnabled();
   }

   /** A finished set of four, or null for chrome. */
   public static void wear(int[] set) {
      if (set != null) {
         colors.set(set);
      }

      if (instance != null && instance.isEnabled() != (set != null)) {
         instance.toggle();
      }
   }

   public static Color main() {
      return breathe(0, 1);
   }

   public static Color other() {
      return breathe(1, 0);
   }

   private static Color breathe(int from, int to) {
      double t = breathing.getValue() ? 0.5 - 0.5 * Math.cos(System.nanoTime() / 1.0E9 * 1.4) : 0.0;
      int a = colors.get(from);
      int b = colors.get(to);
      int mixed = 0;

      for (int shift = 0; shift <= 16; shift += 8) {
         mixed |= (int)Math.round((a >> shift & 0xFF) + ((b >> shift & 0xFF) - (a >> shift & 0xFF)) * t) << shift;
      }

      return new Color(mixed);
   }

   public static Color light(int index) {
      return new Color(switch (source.getMode()) {
         case My_Colors -> index == 0 ? colors.get(2) : colors.get(0);
         case Custom -> first.get(0);
         case Two_Colors -> index == 0 ? first.get(0) : second.get(0);
      });
   }

   public enum Toggle {
      Eye,
      Modern,
      Classic
   }

   public enum Source {
      My_Colors,
      Custom,
      Two_Colors
   }

   public enum Opening {
      Rise,
      Zoom,
      Flip,
      Unfold
   }
}
