package dev.lvstrng.FrTlean.module.modules.vfx;

import dev.lvstrng.FrTlean.cosmetics.Vfx;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.ColorSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import java.util.EnumMap;
import java.util.Map;

/** One of the clear effects. They are only pictures on your own screen; {@link Vfx} draws them. */
public final class Effect extends Module {
   private static final Map<Effect.Kind, Effect> ALL = new EnumMap<>(Effect.Kind.class);
   private final Effect.Kind kind;
   private final NumberSetting amount;
   private final NumberSetting second;
   private final BooleanSetting first;
   private final BooleanSetting other;
   private final ModeSetting<Light.Tint> tint;
   private final ColorSetting color;

   public enum Kind {
      CRYSTAL, JUMP_EYE, GLOWY, HIT_COLOR, OUTLINE
   }

   public Effect(Effect.Kind kind) {
      this(kind, true);
   }

   /** One that another player wears. It is in no menu and never switched on. */
   public static Effect of(Effect.Kind kind) {
      return new Effect(kind, false);
   }

   private Effect(Effect.Kind kind, boolean own) {
      super(EncryptedString.of(name(kind)), EncryptedString.of(about(kind)), -1, Category.VFX);
      this.kind = kind;
      if (own) {
         ALL.put(kind, this);
      }

      switch (kind) {
         case CRYSTAL -> {
            this.amount = number("Sparkle", 0.0, 10.0, 5.0, 1.0, "How many glints play around each crystal, 0 = none");
            this.second = number("Glow", 0.0, 10.0, 4.0, 1.0, "The soft light around each crystal");
            this.first = null;
            this.other = null;
         }
         case JUMP_EYE -> {
            this.amount = number("Size", 0.5, 4.0, 1.7, 0.1, "Width of the eye in blocks");
            this.second = number("Time", 0.4, 4.0, 1.3, 0.1, "Seconds until it shuts again");
            this.first = null;
            this.other = null;
         }
         case GLOWY -> {
            this.amount = number("Strength", 1.0, 10.0, 5.0, 1.0, "How bright the light around you is");
            this.second = number("Width", 1.0, 5.0, 2.0, 0.1, "How far the light reaches");
            this.first = flag("Hand", false, "Also a faint light around your empty hand, as you see it yourself");
            this.other = flag("Body", true, "Your whole body, for when you look at yourself from outside (F5)");
         }
         case HIT_COLOR -> {
            this.amount = number("Strength", 1.0, 10.0, 8.0, 1.0, "How white it gets");
            this.second = number("Time", 0.2, 2.0, 0.7, 0.1, "Seconds from the hit until the white is gone");
            this.first = null;
            this.other = null;
         }
         default -> {
            this.amount = number("Width", 1.0, 6.0, 2.5, 0.1, "Width of the lines in pixels");
            this.second = number("Glow", 0.0, 10.0, 6.0, 1.0, "The light around the lines");
            this.first = flag("Animation", true, "The outline glides over to the next block and flashes");
            this.other = flag("Fill", false, "Also a faint white over the sides of the block");
         }
      }

      this.addSettings(this.amount, this.second);
      if (this.first != null) {
         this.addSettings(this.first, this.other);
      }

      this.tint = kind == Kind.GLOWY || kind == Kind.OUTLINE ? new ModeSetting<>(EncryptedString.of("Color"), Light.Tint.White, Light.Tint.class) : null;
      if (this.tint != null) {
         this.addSettings(this.tint);
      }

      this.color = kind == Kind.CRYSTAL ? new ColorSetting(EncryptedString.of("Color"), 0xFFFFFF).setDescription(EncryptedString.of("Any color in any shade")) : null;
      if (this.color != null) {
         this.addSettings(this.color);
      }
   }

   private static NumberSetting number(String name, double min, double max, double value, double step, String about) {
      return new NumberSetting(EncryptedString.of(name), min, max, value, step).setDescription(EncryptedString.of(about));
   }

   private static BooleanSetting flag(String name, boolean value, String about) {
      return new BooleanSetting(EncryptedString.of(name), value).setDescription(EncryptedString.of(about));
   }

   private static String name(Effect.Kind kind) {
      return switch (kind) {
         case CRYSTAL -> "Crystal Color";
         case JUMP_EYE -> "Jump Eye";
         case GLOWY -> "Glowy";
         case HIT_COLOR -> "Hit Color";
         case OUTLINE -> "Block Outline";
      };
   }

   private static String about(Effect.Kind kind) {
      return switch (kind) {
         case CRYSTAL -> "End crystals turn into clear, sparkling glass in any color you pick";
         case JUMP_EYE -> "The eye opens on the ground where you jumped off";
         case GLOWY -> "Soft light around your whole body, seen from outside (F5)";
         case HIT_COLOR -> "Every hit pours white over the player you hit, from head to feet, armor included";
         case OUTLINE -> "A shining white outline that moves to each block you look at";
      };
   }

   /** The module of this kind while it is on, otherwise null. */
   public static Effect on(Effect.Kind kind) {
      Effect effect = ALL.get(kind);
      return effect != null && effect.isEnabled() ? effect : null;
   }

   public Effect.Kind kind() {
      return this.kind;
   }

   public Light.Tint tint() {
      return this.tint == null ? Light.Tint.White : this.tint.getMode();
   }

   /** The colour of the crystals. */
   public int color() {
      return this.color.get();
   }

   public float amount() {
      return this.amount.getValueFloat();
   }

   public float second() {
      return this.second.getValueFloat();
   }

   public boolean first() {
      return this.first.getValue();
   }

   public boolean other() {
      return this.other.getValue();
   }

   @Override
   public void onEnable() {
      Vfx.ensure();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      if (this.kind == Effect.Kind.CRYSTAL) {
         Vfx.restoreCrystals();
      }

      super.onDisable();
   }
}
