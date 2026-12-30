package dev.lvstrng.FrTlean.module.modules.vfx;

import dev.lvstrng.FrTlean.cosmetics.Lights;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import java.util.EnumMap;
import java.util.Map;

/** Everything in the sky in one module: a switch for each part, and the settings of the parts that are on. */
public final class Skies extends Module {
   private static final Light.Kind[] KINDS = {Light.Kind.AURORA, Light.Kind.GALAXY, Light.Kind.METEORS, Light.Kind.MOON, Light.Kind.LANTERNS, Light.Kind.SKY};
   private static final String[] NAMES = {"Aurora", "Galaxy", "Meteor", "Moon", "Lantern", "Sky"};
   private final Map<Light.Kind, Light> parts = new EnumMap<>(Light.Kind.class);
   private final Map<Light.Kind, Boolean> seen = new EnumMap<>(Light.Kind.class);
   private Light.Kind latest = KINDS[0];

   public Skies() {
      super(EncryptedString.of("Sky"), EncryptedString.of("Aurora, galaxy, meteors, moon, lanterns and the color of the sky, all in one place"), -1, Category.VFX);

      for (int i = 0; i < KINDS.length; i++) {
         Light light = new Light(KINDS[i]);
         BooleanSetting part = new BooleanSetting(EncryptedString.of(light.getName().toString()), i == 0).setDescription(light.getDescription());
         light.join(this, part);
         this.parts.put(KINDS[i], light);
         this.addSetting(part);

         for (Setting<?> setting : light.getSettings()) {
            setting.setName(EncryptedString.of(NAMES[i] + " " + setting.getName()));
            setting.shownWhile(part::getValue);
            this.addSetting(setting);
         }
      }
   }

   /** Whether this part of the sky lives in here. */
   public static boolean has(Light.Kind kind) {
      for (Light.Kind one : KINDS) {
         if (one == kind) {
            return true;
         }
      }

      return false;
   }

   /** The part for the picture in the menu: the one that was switched on last. */
   public Light preview() {
      for (Light.Kind kind : KINDS) {
         boolean on = this.parts.get(kind).isPartOn();
         if (on && !this.seen.getOrDefault(kind, false)) {
            this.latest = kind;
         }

         this.seen.put(kind, on);
      }

      if (!this.seen.get(this.latest)) {
         for (Light.Kind kind : KINDS) {
            if (this.seen.get(kind)) {
               this.latest = kind;
               break;
            }
         }
      }

      return this.parts.get(this.latest);
   }

   /** A line of a config code from when each part was a module of its own, as it reads now. Anything else comes back as it is. */
   public static String[] renew(String[] line) {
      if (line.length >= 3) {
         for (int i = 0; i < KINDS.length; i++) {
            if (line[1].equals(Category.VFX.name() + "/" + KINDS[i].title)) {
               String home = Category.VFX.name() + "/Sky";
               return line[0].equals("M")
                  ? new String[]{"P", home, KINDS[i].title, line[2]}
                  : line.length < 4 ? line : new String[]{line[0], home, NAMES[i] + " " + line[2], line[3]};
            }
         }
      }

      return line;
   }

   @Override
   public void onEnable() {
      Lights.ensure();
      super.onEnable();
   }
}
