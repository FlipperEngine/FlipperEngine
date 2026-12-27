package dev.lvstrng.FrTlean.module.modules.client;

import dev.lvstrng.FrTlean.boost.Boost;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import flipperv2.rt.Mc;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.class_1297;
import net.minecraft.class_1303;
import net.minecraft.class_1542;
import net.minecraft.class_1665;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2388;
import net.minecraft.class_2392;
import net.minecraft.class_2394;
import net.minecraft.class_2398;
import net.minecraft.class_315;
import net.minecraft.class_4063;
import net.minecraft.class_4066;
import net.minecraft.class_6597;
import net.minecraft.class_7172;
import net.minecraft.class_727;

/**
 * More frames. The upper half changes nothing that can be seen: the game does less work for the same picture.
 * Thinner effects and lower video settings are choices of their own, and the player's values come back when they go off.
 */
public final class FpsBoost extends Module implements TickListener {
   private static FpsBoost instance;
   private final BooleanSetting clouds = option("No Clouds", false, "Clouds are not drawn");
   private final BooleanSetting shadows = option("No Entity Shadows", false, "The round shadow under players and mobs is not drawn");
   private final BooleanSetting particles = option("Fewer Particles", false, "Explosions and crystals throw fewer particles");
   private final BooleanSetting blend = option("No Biome Blend", false, "Grass and water colors change sharply between biomes. Chunks build faster");
   private final BooleanSetting extras = option("No Screen Extras", false, "No vignette and no chunk fade-in where the game has them");
   private final BooleanSetting far = option("Hide Far Entities", false, "Mobs, items and players far away disappear sooner");
   private final BooleanSetting draws = option("Smart Drawing", true, "Entities, items and chests are drawn in far fewer steps. Nothing looks different");
   private final BooleanSetting sight = option("Skip Hidden", true, "Mobs, items and chests fully behind walls are not drawn. Players, crystals and name tags always are");
   private final BooleanSetting ticks = option("Light Ticks", true, "Items that lie still and empty air cost next to nothing, so the game stutters less");
   private final BooleanSetting unlimited = option("No FPS Limit", true, "VSync off and Max Framerate unlimited while this is on");
   private final BooleanSetting together = option("Light Packets", true, "Packets you send in the same moment leave together. Nothing waits");
   private final BooleanSetting clean = option("Free Memory", true, "Lets go of the old world when you leave a server and gives unused memory back");
   private final NumberSetting kept = new NumberSetting(EncryptedString.of("Effects Kept"), 0.0, 100.0, 20.0, 5.0)
      .setDescription(EncryptedString.of("How much of the effects below is still shown, in percent. 0 hides them completely"));
   private final BooleanSetting totem = effect("Totem", "The burst of a totem");
   private final BooleanSetting food = effect("Eating", "Crumbs from eating and drops from drinking");
   private final BooleanSetting explosions = effect("Explosions", "Crystals, anchors and TNT");
   private final BooleanSetting potions = effect("Potions", "Splashes and the swirls around players");
   private final BooleanSetting hits = effect("Hits", "Crits, sweeps and damage hearts");
   private final BooleanSetting blocks = effect("Block Dust", "Dust from breaking and blowing up blocks");
   private final NumberSetting limit = new NumberSetting(EncryptedString.of("Effects Per Tick"), 10.0, 500.0, 80.0, 10.0)
      .setDescription(EncryptedString.of("The most new particles of any kind in one tick, so a big fight cannot flood the screen"));
   private final BooleanSetting totemScreen = new BooleanSetting(EncryptedString.of("No Totem On Screen"), false)
      .setDescription(EncryptedString.of("The big spinning totem is not shown when yours pops"));
   private final NumberSetting itemRange = new NumberSetting(EncryptedString.of("Dropped Items Range"), 4.0, 64.0, 64.0, 1.0)
      .setDescription(EncryptedString.of("Dropped items, experience orbs and arrows further away than this are not drawn. 64 leaves it to the game"));
   private final ModeSetting<FpsBoost.Level> level = new ModeSetting<>(EncryptedString.of("Level"), FpsBoost.Level.Normal, FpsBoost.Level.class)
      .setDescription(EncryptedString.of("Normal keeps the look, only repeated particles get fewer. Balanced drops small effects. Max FPS drops everything a fight does not need"));
   private final BooleanSetting view = option("Only Your View", true, "Chests, particles and ground behind your back or off the screen are not drawn. They are back in the same frame you turn. Players are never touched");
   private final BooleanSetting ground = option("Smooth Explosions", true, "Ground that blows up is built again once instead of many times, so crystals do not drop your frames");
   private final BooleanSetting pixels = option("Pixel Far Blocks", true, "Ground far away is drawn in big, coarse blocks without plants and small details. Near you nothing changes. Rests while a shader is on");
   private final NumberSetting pixelsFrom = new NumberSetting(EncryptedString.of("Pixel Distance"), 2.0, 16.0, 4.0, 1.0)
      .setDescription(EncryptedString.of("How many chunks around you keep every detail. Less gives more frames"));
   private final Map<Object, BooleanSetting> groups = new IdentityHashMap<>();
   private final Map<BooleanSetting, Integer> owed = new IdentityHashMap<>();
   private int newThisTick;
   private final Map<class_7172<Object>, Object> before = new LinkedHashMap<>();

   public FpsBoost() {
      super(
         EncryptedString.of("FPS Boost"),
         EncryptedString.of("The game does far less work for the same picture and works together with Sodium. Also thins out effects like totems and explosions"),
         -1,
         Category.CLIENT
      );
      instance = this;
      this.group(this.totem, class_2398.field_11220);
      this.group(this.explosions, class_2398.field_11221, class_2398.field_11236, class_2398.field_11203, class_2398.field_11251, class_2398.field_11237, class_2398.field_23190);
      this.group(this.potions, class_2398.field_11226, class_2398.field_11245, class_2398.field_11213, class_2398.field_11249);
      this.group(this.hits, class_2398.field_11205, class_2398.field_11208, class_2398.field_11209, class_2398.field_11227);
      this.addSettings(new Setting[]{
         this.kept, this.totem, this.food, this.explosions, this.potions, this.hits, this.blocks, this.limit, this.totemScreen, this.itemRange,
         this.clouds, this.shadows, this.particles, this.blend, this.extras, this.far, this.draws, this.sight, this.ticks, this.unlimited, this.together, this.clean, this.level, this.view, this.ground, this.pixels, this.pixelsFrom});
   }

   private static BooleanSetting option(String name, boolean value, String description) {
      return (BooleanSetting)new BooleanSetting(EncryptedString.of(name), value)
         .setDescription(EncryptedString.of(description));
   }

   private static BooleanSetting effect(String name, String description) {
      return (BooleanSetting)new BooleanSetting(EncryptedString.of("Fewer: " + name), true).setDescription(EncryptedString.of(description));
   }

   private void group(BooleanSetting setting, Object... types) {
      for (Object type : types) {
         this.groups.put(type, setting);
      }
   }

   private static boolean active() {
      return instance != null && instance.isEnabled();
   }

   /** Lets an even share of a group through instead of rolling dice, so a small burst never vanishes by bad luck. */
   private boolean allow(BooleanSetting group) {
      if (group != null && group.getValue()) {
         int share = this.level.isMode(Level.Max_FPS) ? Math.min(5, this.kept.getValueInt()) : this.kept.getValueInt();
         int sum = this.owed.getOrDefault(group, 100 - share) + share;
         this.owed.put(group, sum % 100);
         if (sum < 100) {
            return false;
         }
      }

      return ++this.newThisTick <= (this.level.isMode(Level.Max_FPS) ? Math.min(25, this.limit.getValueInt()) : this.limit.getValueInt());
   }

   /** Asked before a particle is made, which is what costs the most. */
   public static boolean allowParticle(class_2394 effect) {
      // Fireworks use the particle they get back without checking it. Block dust is counted when it is added.
      if (!active() || effect.method_10295() == class_2398.field_11248 || effect.method_10295() == (Object)class_2398.field_17909 || effect instanceof class_2388) {
         return true;
      }

      return instance.allow(effect instanceof class_2392 ? instance.food : instance.groups.get(effect.method_10295()));
   }

   public static boolean allowDust(Object particle) {
      return !active() || !(particle instanceof class_727) || instance.allow(instance.blocks);
   }

   public static boolean allowEntity(class_1297 entity, double x, double y, double z) {
      if (!active() || !(entity instanceof class_1542 || entity instanceof class_1303 || entity instanceof class_1665)) {
         return true;
      }

      double range = instance.level.isMode(Level.Max_FPS) ? Math.min(24.0, instance.itemRange.getValue()) : instance.itemRange.getValue();
      return range >= instance.itemRange.getMax() || entity.method_5649(x, y, z) <= range * range;
   }

   public static boolean hidesTotem(class_1799 item) {
      return active() && instance.totemScreen.getValue() && item.method_31574(class_1802.field_8288);
   }

   @Override
   public void onTick() {
      this.newThisTick = 0;
      this.apply();
   }

   /** Puts every switch into effect, also one that was flipped a moment ago. */
   private void apply() {
      class_315 options = this.mc.field_1690;
      boolean less = !this.level.isMode(Level.Normal);
      boolean least = this.level.isMode(Level.Max_FPS);
      this.change(this.clouds.getValue() || least, options.method_42528(), class_4063.field_18162);
      this.change(this.shadows.getValue() || less, options.method_42435(), false);
      this.change(this.particles.getValue() || less, options.method_42475(), class_4066.field_18198);
      this.change(this.blend.getValue() || less, options.method_41805(), 0);
      this.change(this.far.getValue() || least, options.method_42517(), 0.5);
      Mc.plainWorld(options).forEach((option, value) -> this.change(least, option, value));
      this.change(this.unlimited.getValue(), options.method_42433(), false);
      this.change(this.unlimited.getValue(), options.method_42524(), 260);
      Mc.screenExtras(options).forEach((option, value) -> this.change(this.extras.getValue() || less, option, value));
      Boost.use(this.draws.getValue(), this.sight.getValue(), this.ticks.getValue(), this.together.getValue(), this.clean.getValue(), this.view.getValue(), this.ground.getValue(), this.pixels.getValue() ? this.pixelsFrom.getValueInt() : 0);
      this.change(this.ground.getValue(), options.method_41798(), class_6597.field_34788);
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
      Boost.use(false, false, false, false, false, false, false, 0);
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

   public static enum Level {
      Normal,
      Balanced,
      Max_FPS;
   }
}
