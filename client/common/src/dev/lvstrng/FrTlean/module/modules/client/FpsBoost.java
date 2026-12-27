package dev.lvstrng.FrTlean.module.modules.client;

import dev.lvstrng.FrTlean.boost.Ground;
import dev.lvstrng.FrTlean.boost.Horizon;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.class_2394;
import net.minecraft.class_2398;
import net.minecraft.class_315;
import net.minecraft.class_6597;
import net.minecraft.class_7172;
import net.minecraft.class_727;

/**
 * The player says how many frames he wants, and gets them. As long as they are there the game looks exactly as it always does. Only when they are not, the
 * haze at the edge of the world comes closer until they are.
 */
public final class FpsBoost extends Module implements TickListener {
   private static FpsBoost instance;
   /** What a fight throws around: totems, explosions, potions and hits. */
   private static final Set<Object> FIGHT = Set.of(
      class_2398.field_11220, class_2398.field_11221, class_2398.field_11236, class_2398.field_11203, class_2398.field_11251, class_2398.field_11237,
      class_2398.field_23190, class_2398.field_11226, class_2398.field_11245, class_2398.field_11213, class_2398.field_11249, class_2398.field_11205,
      class_2398.field_11208, class_2398.field_11209, class_2398.field_11227
   );
   private final BooleanSetting distance = (BooleanSetting)new BooleanSetting(EncryptedString.of("Smart Distance"), true)
      .setDescription(EncryptedString.of("When your frames drop below the target, the far edge of the world moves into soft haze, and comes back when they are fine. Blocks keep their look"));
   private final NumberSetting target = new NumberSetting(EncryptedString.of("Target FPS"), 30.0, 300.0, 60.0, 5.0)
      .setDescription(EncryptedString.of("While you have this many frames, nothing changes. Higher = more frames, and the haze comes sooner"));
   private final NumberSetting nearest = new NumberSetting(EncryptedString.of("Nearest View"), 4.0, 16.0, 6.0, 1.0)
      .setDescription(EncryptedString.of("The haze never comes closer than this many chunks"));
   private final NumberSetting effects = new NumberSetting(EncryptedString.of("Fight Effects"), 0.0, 100.0, 100.0, 5.0)
      .setDescription(EncryptedString.of("How much of totems, explosions, potions, hits and block dust you see, in percent. 100 = all of it"));
   private final BooleanSetting unlimited = (BooleanSetting)new BooleanSetting(EncryptedString.of("No FPS Limit"), true)
      .setDescription(EncryptedString.of("VSync off and Max Framerate unlimited while this is on"));
   private int owed;
   private final Map<class_7172<Object>, Object> before = new LinkedHashMap<>();

   public FpsBoost() {
      super(
         EncryptedString.of("FPS Boost"),
         EncryptedString.of("Pick your frames and it holds them. While they are fine, nothing looks different. Works with Sodium, and rests while a shader is on"),
         -1,
         Category.CLIENT
      );
      instance = this;
      this.addSettings(new Setting[]{this.distance, this.target, this.nearest, this.effects, this.unlimited});
   }

   /** Lets an even share through instead of rolling dice, so a small burst never vanishes by bad luck. */
   private boolean allow() {
      int share = this.effects.getValueInt();
      if (share >= 100) {
         return true;
      }

      this.owed += share;
      if (this.owed < 100) {
         return false;
      }

      this.owed -= 100;
      return true;
   }

   /** Asked before a particle is made, which is what costs the most. */
   public static boolean allowParticle(class_2394 effect) {
      return instance == null || !instance.isEnabled() || !FIGHT.contains(effect.method_10295()) || instance.allow();
   }

   public static boolean allowDust(Object particle) {
      return instance == null || !instance.isEnabled() || !(particle instanceof class_727) || instance.allow();
   }

   @Override
   public void onTick() {
      this.apply();
   }

   /** Puts every switch into effect, also one that was flipped a moment ago. */
   private void apply() {
      class_315 options = this.mc.field_1690;
      this.change(this.unlimited.getValue(), options.method_42433(), false);
      this.change(this.unlimited.getValue(), options.method_42524(), 260);
      // Pieces of the world are built beside the game instead of holding a frame up.
      this.change(true, options.method_41798(), class_6597.field_34788);
      Ground.on = true;
      Horizon.use(this.distance.getValue(), this.target.getValueInt(), this.nearest.getValueInt());
   }

   @SuppressWarnings("unchecked")
   private void change(boolean wanted, class_7172<?> option, Object value) {
      class_7172<Object> target = (class_7172<Object>)option;
      if (wanted) {
         if (!this.before.containsKey(target) && !target.method_41753().equals(value)) {
            this.before.put(target, target.method_41753());
            target.method_41748(value);
         }
      } else if (this.before.containsKey(target)) {
         target.method_41748(this.before.remove(target));
      }
   }

   @Override
   public void onEnable() {
      // The window's own switches belong to the thread that draws.
      if (this.mc.method_18854()) {
         this.apply();
      }

      this.eventManager.add(TickListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.restore();
      Ground.on = false;
      Horizon.use(false, 0, 0);
      this.eventManager.remove(TickListener.class, this);
      super.onDisable();
   }

   private void restore() {
      this.before.forEach(class_7172::method_41748);
      this.before.clear();
   }

   /** The game saves its options while closing, so it must see the player's own values. */
   public static void onGameClose() {
      if (instance != null) {
         instance.restore();
      }
   }
}
