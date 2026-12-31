package dev.lvstrng.FrTlean.module.modules.vfx;

import dev.lvstrng.FrTlean.cosmetics.Lights;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.ColorSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;

/** An effect with styles and colours. Only you see them; {@link Lights} and the crosshair screen draw them. */
public final class Light extends Module {
   private static final Map<Light.Kind, Light> ALL = new EnumMap<>(Light.Kind.class);
   private final Light.Kind kind;
   private ModeSetting<?> style;
   private NumberSetting size;
   private NumberSetting time;
   private NumberSetting glow;
   private BooleanSetting flag;
   private BooleanSetting night;
   private ColorSetting high;
   private ColorSetting low;
   private final ModeSetting<Light.Tint> tint;
   /** For a part of the sky: the module it is in, and its switch there. */
   private Module home;
   private BooleanSetting part;

   public enum Kind {
      TRAIL("Trail", "Leaves light behind you as you move"),
      AURA("Aura", "Quiet lights that live around you"),
      HALO("Halo", "A halo floats over your head and tilts with it. Seen from outside (F5)"),
      JUMP_CIRCLE("Jump Circles", "Rings open on the ground where you jump and where you land"),
      TARGET("Target Marker", "Marks the one you are fighting"),
      SPLASH("Hit Splash", "Your hits throw ink that lands on the ground"),
      SHOCKWAVE("Shockwave", "A ring of light rolls over the ground when you hit"),
      CRITICAL("Critical Stars", "A burst of stars where you land a critical hit"),
      PILLAR("Light Pillar", "A pillar of light stands where someone you fought falls"),
      BLOCKS("Block Flash", "A flash on blocks you place, a ripple where you break one"),
      PARTICLES("Particles", "Small things drift through the air around you"),
      HIT_MARKER("Hit Marker", "A flick round the crosshair with every hit"),
      CROSSHAIR("Custom Crosshair", "Your own crosshair in place of the game's"),
      WINGS("Wings", "Wings of light on your back that beat as you move. Seen from outside (F5)"),
      HAT("Cone Hat", "A wide hat of light on your head. Seen from outside (F5)"),
      AURORA("Aurora", "Curtains of light wave across the sky"),
      LANTERNS("Sky Lanterns", "Paper lanterns rise slowly around you"),
      SKY("Sky Color", "The whole sky in your own colors, also over the sky of a resource pack"),
      GALAXY("Galaxy", "A milky way full of stars turns slowly over your head"),
      METEORS("Meteors", "Shooting stars fall over the whole sky"),
      MOON("Big Moon", "A huge moon stands in the sky"),
      BUBBLES("Hit Bubbles", "A soap bubble grows where you hit somebody, and bursts"),
      TOTEM("Totem Burst", "Rings and sparks shoot up around everybody whose totem pops");

      final String title;
      final String about;

      Kind(String title, String about) {
         this.title = title;
         this.about = about;
      }
   }

   public enum Tint {
      White(0xFFFFFF, 0xFFFFFF), Ice(0x9FE3FF, 0xE9FAFF), Violet(0x9A5CFF, 0xE0A8FF), Pink(0xFF5FA8, 0xFFC2DE), Red(0xFF2F3E, 0xFF8A70), Gold(0xFFB02E, 0xFFF0B0),
      Green(0x36E48A, 0xC9FFD6), Rainbow(0, 0);

      private final int from;
      private final int to;

      Tint(int from, int to) {
         this.from = from;
         this.to = to;
      }

      /** The colour at a place along the effect; it runs from one shade to the other and back once per whole number. */
      public int at(double phase) {
         if (this == Rainbow) {
            return Color.HSBtoRGB((float)(phase - Math.floor(phase)), 0.62F, 1.0F) & 0xFFFFFF;
         }

         double t = 0.5 - 0.5 * Math.cos(phase * Math.PI * 2.0);
         int rgb = 0;

         for (int shift = 0; shift <= 16; shift += 8) {
            int a = this.from >> shift & 0xFF;
            rgb |= (int)Math.round(a + ((this.to >> shift & 0xFF) - a) * t) << shift;
         }

         return rgb;
      }
   }

   public enum Trail { Line, Path, Helix, Motes, Veil }
   public enum Aura { Orbit, Fireflies, Constellation, Rising }
   public enum Halo { Ring, Double, Crown, Stars, Eclipse, Broken }
   public enum Jump { Ring, Ripple, Dashes, Star, Portal }
   public enum Marker { Ring, Orbit, Helix, Crystals, Brackets, Triangle, Star, Scan, Cage, Arrows, Souls }
   public enum Paint { Fade, Plain, My_Colors, Rainbow }
   public enum Moon { Full, Crescent, Eclipse, Ringed }
   public enum Burst { Hits, Kills, Both }
   public enum Drift { Fireflies, Snow, Petals, Glints, Links, Hearts, Shapes }
   public enum Wing { Feather, Butterfly, Bone }
   public enum Cross { Cross, Dot, Circle, Arrow, Eye }

   public Light(Light.Kind kind) {
      this(kind, true);
   }

   /** One that another player wears. It is in no menu and never switched on. */
   public static Light of(Light.Kind kind) {
      return new Light(kind, false);
   }

   private Light(Light.Kind kind, boolean own) {
      super(EncryptedString.of(kind.title), EncryptedString.of(kind.about), -1, Category.VFX);
      this.kind = kind;
      if (own) {
         ALL.put(kind, this);
      }

      switch (kind) {
         case TRAIL -> {
            this.style(Trail.Line, Trail.class);
            this.time("Length", 0.3, 5.0, 1.4, "Seconds until the light behind you is gone");
            this.size("Width", 0.2, 3.0, 1.0, "How wide the trail is");
            this.addGlow();
            this.flag("First Person", true, "Also while you look through your own eyes");
         }
         case AURA -> {
            this.style(Aura.Orbit, Aura.class);
            this.size("Reach", 0.5, 2.0, 1.0, "How far the lights stay from you");
            this.time("Speed", 0.2, 3.0, 1.0, "How lively they move");
            this.addGlow();
            this.flag("First Person", false, "Also while you look through your own eyes");
         }
         case HALO -> {
            this.style(Halo.Ring, Halo.class);
            this.size("Size", 0.5, 2.0, 1.0, "How wide the halo is");
            this.time("Height", 0.0, 1.0, 0.3, "How far it floats over your head");
            this.addGlow();
            this.flag("Float", true, "It bobs and sways softly");
         }
         case JUMP_CIRCLE -> {
            this.style(Jump.Ring, Jump.class);
            this.size("Size", 0.5, 4.0, 1.4, "How far the ring opens, in blocks");
            this.time("Time", 0.3, 3.0, 0.9, "Seconds until it is gone");
            this.addGlow();
            this.flag("Landing", false, "Also where you land");
         }
         case TARGET -> {
            this.style(Marker.Ring, Marker.class);
            this.size("Size", 0.5, 2.0, 1.0, "How wide the marker is");
            this.time("Time", 0.5, 10.0, 3.0, "Seconds it stays after your last hit");
            this.addGlow();
         }
         case SPLASH -> {
            this.size("Size", 0.3, 3.0, 1.0, "How big the splashes are");
            this.time("Time", 1.0, 20.0, 5.0, "Seconds a splash stays on the ground");
         }
         case SHOCKWAVE -> {
            this.style(Burst.Both, Burst.class);
            this.size("Size", 1.0, 10.0, 4.0, "How far the ring rolls, in blocks");
            this.time("Time", 0.2, 2.0, 0.6, "Seconds it takes");
            this.addGlow();
         }
         case CRITICAL -> {
            this.size("Amount", 4.0, 40.0, 16.0, "How many stars fly off");
            this.time("Time", 0.3, 3.0, 0.9, "Seconds until they are gone");
         }
         case PILLAR -> {
            this.size("Width", 0.3, 3.0, 1.0, "How wide the pillar is");
            this.time("Time", 0.5, 6.0, 2.2, "Seconds it stands");
            this.addGlow();
         }
         case BLOCKS -> {
            this.time("Time", 0.1, 1.5, 0.35, "Seconds until the flash is gone");
            this.addGlow();
            this.flag("Break Ripple", true, "Also a ripple where you break a block");
         }
         case PARTICLES -> {
            this.style(Drift.Fireflies, Drift.class);
            this.size("Amount", 20.0, 400.0, 120.0, "How many are in the air");
            this.time("Speed", 0.1, 3.0, 1.0, "How fast they drift");
         }
         case HIT_MARKER -> {
            this.size("Size", 0.5, 3.0, 1.0, "How big it is");
            this.time("Time", 0.1, 1.0, 0.25, "Seconds until it is gone");
         }
         case CROSSHAIR -> {
            this.style(Cross.Cross, Cross.class);
            this.size("Size", 0.5, 3.0, 1.0, "How big it is");
            this.time("Gap", 0.0, 10.0, 3.0, "The space in the middle");
            this.flag("Outline", true, "A thin dark edge, so it shows on bright ground too");
         }
         case WINGS -> {
            this.style(Wing.Feather, Wing.class);
            this.size("Size", 0.5, 2.0, 1.0, "How wide they open");
            this.time("Speed", 0.2, 3.0, 1.0, "How fast they beat");
            this.addGlow();
            this.flag("Side Effects", true, "Sparks, falling feathers and streams of air on both sides of you");
         }
         case HAT -> {
            this.size("Size", 0.5, 2.0, 1.0, "How wide the hat is");
            this.time("Height", 0.1, 1.0, 0.3, "How pointed it is");
            this.addGlow();
         }
         case AURORA -> {
            this.size("Strength", 0.1, 2.0, 1.0, "How bright it is");
            this.time("Speed", 0.1, 3.0, 1.0, "How fast it waves");
            this.flag("Stars", true, "More stars that twinkle, a pale band of haze, and shooting stars");
            this.night();
         }
         case LANTERNS -> {
            this.size("Amount", 4.0, 120.0, 70.0, "How many are in the sky");
            this.time("Speed", 0.1, 3.0, 1.0, "How fast they rise");
            this.addGlow();
         }
         case SKY -> {
            this.style(Paint.Fade, Paint.class);
            this.high = new ColorSetting(EncryptedString.of("Top Color"), 0x2A1B6B).setDescription(EncryptedString.of("The sky over your head"));
            this.low = new ColorSetting(EncryptedString.of("Horizon Color"), 0xFF7FA8).setDescription(EncryptedString.of("Where the sky meets the ground. Fade uses both, Plain only the top one"));
            this.addSettings(this.high, this.low);
            this.size("Cover", 0.1, 1.0, 1.0, "How much of the old sky it covers. 1 hides it, less lets its sun and clouds shine through");
         }
         case GALAXY -> {
            this.size("Strength", 0.1, 2.0, 1.0, "How bright it is");
            this.time("Speed", 0.0, 3.0, 1.0, "How fast it turns");
            this.night();
         }
         case METEORS -> {
            this.size("Amount", 1.0, 40.0, 12.0, "How many fall at the same time");
            this.time("Speed", 0.2, 3.0, 1.0, "How fast they fall");
            this.addGlow();
            this.night();
         }
         case MOON -> {
            this.style(Moon.Full, Moon.class);
            this.size("Size", 0.3, 3.0, 1.0, "How big it is");
            this.addGlow();
            this.night();
         }
         case BUBBLES -> {
            this.size("Size", 0.3, 3.0, 1.0, "How big the bubbles get");
            this.time("Time", 0.3, 3.0, 1.1, "Seconds until they burst");
            this.addGlow();
         }
         case TOTEM -> {
            this.size("Size", 0.5, 3.0, 1.0, "How far the burst reaches");
            this.time("Time", 0.5, 4.0, 1.8, "Seconds until it is gone");
            this.addGlow();
         }
      }

      this.tint = new ModeSetting<>(EncryptedString.of("Color"), kind == Kind.LANTERNS || kind == Kind.TOTEM ? Tint.Gold : kind == Kind.BUBBLES ? Tint.Ice : kind == Kind.AURORA ? Tint.Green : kind == Kind.GALAXY ? Tint.Violet : kind == Kind.METEORS ? Tint.Ice : Tint.White, Tint.class);
      if (kind != Kind.SKY) {
         this.addSettings(this.tint);
      }
   }

   /** Light only looks like light on a dark sky. */
   private void night() {
      this.night = new BooleanSetting(EncryptedString.of("Night Behind It"), true)
         .setDescription(EncryptedString.of("A clean night sky behind it, so its colors stay clear by day and over the sky of a resource pack"));
      this.addSettings(this.night);
   }

   private <T extends Enum<T>> void style(T value, Class<T> all) {
      this.style = new ModeSetting<>(EncryptedString.of(all == Burst.class ? "When" : "Style"), value, all);
      this.addSettings(this.style);
   }

   private static NumberSetting number(String name, double min, double max, double value, String about) {
      return new NumberSetting(EncryptedString.of(name), min, max, value, max >= 40.0 ? 1.0 : max <= 1.5 ? 0.05 : 0.1).setDescription(EncryptedString.of(about));
   }

   private void size(String name, double min, double max, double value, String about) {
      this.size = number(name, min, max, value, about);
      this.addSettings(this.size);
   }

   private void time(String name, double min, double max, double value, String about) {
      this.time = number(name, min, max, value, about);
      this.addSettings(this.time);
   }

   private void addGlow() {
      this.glow = new NumberSetting(EncryptedString.of("Glow"), 0.0, 10.0, 5.0, 1.0).setDescription(EncryptedString.of("The soft light around it"));
      this.addSettings(this.glow);
   }

   private void flag(String name, boolean value, String about) {
      this.flag = new BooleanSetting(EncryptedString.of(name), value).setDescription(EncryptedString.of(about));
      this.addSettings(this.flag);
   }

   /** The module of this kind while it is on, otherwise null. */
   public static Light on(Light.Kind kind) {
      Light light = ALL.get(kind);
      return light != null && (light.home == null ? light.isEnabled() : light.home.isEnabled() && light.isPartOn()) ? light : null;
   }

   void join(Module home, BooleanSetting part) {
      this.home = home;
      this.part = part;
   }

   boolean isPartOn() {
      return this.part.getValue();
   }

   public Light.Kind kind() {
      return this.kind;
   }

   @SuppressWarnings("unchecked")
   public <T> T style() {
      return (T)this.style.getMode();
   }

   public float size() {
      return this.size.getValueFloat();
   }

   public float time() {
      return this.time.getValueFloat();
   }

   /** From 0 to 1. */
   public float glow() {
      return this.glow.getValueFloat() / 10.0F;
   }

   public boolean flag() {
      return this.flag.getValue();
   }

   public boolean isNight() {
      return this.night != null && this.night.getValue();
   }

   public int high() {
      return this.high.get();
   }

   public int low() {
      return this.low.get();
   }

   public Light.Tint tint() {
      return this.tint.getMode();
   }

   @Override
   public void onEnable() {
      Lights.ensure();
      super.onEnable();
   }
}
