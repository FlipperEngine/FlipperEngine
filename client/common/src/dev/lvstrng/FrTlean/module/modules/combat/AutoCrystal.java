package dev.lvstrng.FrTlean.module.modules.combat;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.boost.QuickCrystals;
import dev.lvstrng.FrTlean.event.events.ItemUseListener;
import dev.lvstrng.FrTlean.event.events.PacketSendListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.mixin.MinecraftClientAccessor$B;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.ActionSetting;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.KeybindSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.BlockUtils;
import dev.lvstrng.FrTlean.utils.CrystalUtils;
import dev.lvstrng.FrTlean.utils.DamageUtils;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Human;
import dev.lvstrng.FrTlean.utils.InventoryUtils;
import dev.lvstrng.FrTlean.utils.KeyUtils;
import dev.lvstrng.FrTlean.utils.MathUtils;
import dev.lvstrng.FrTlean.utils.MouseSimulation;
import dev.lvstrng.FrTlean.utils.TickDelay;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import net.minecraft.class_1268;
import net.minecraft.class_1297;
import net.minecraft.class_1511;
import net.minecraft.class_1621;
import net.minecraft.class_1657;
import net.minecraft.class_1802;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_2824;
import net.minecraft.class_3965;
import net.minecraft.class_3966;
import net.minecraft.class_1297.class_5529;
import net.minecraft.class_239.class_240;
import net.minecraft.class_2824.class_5908;

public final class AutoCrystal extends Module implements TickListener, ItemUseListener, PacketSendListener {
   private final KeybindSetting activateKey = new KeybindSetting(EncryptedString.of("Activate Key"), 1, false)
      .setDescription(EncryptedString.of("Key that does the crystalling"));
   private final NumberSetting speed = new NumberSetting(EncryptedString.of("Speed"), 1.0, 10.0, 10.0, 0.1)
      .setDescription(EncryptedString.of("10 = fastest: breaks a crystal the tick it shows up and puts the next one down in that same tick. Each step lower adds one tick (50ms) to both, 0.1 is 5ms on average"));
   private final NumberSetting placeChance = new NumberSetting(EncryptedString.of("Place Chance"), 0.0, 100.0, 100.0, 1.0)
      .setDescription(EncryptedString.of("Randomization"));
   private final NumberSetting breakChance = new NumberSetting(EncryptedString.of("Break Chance"), 0.0, 100.0, 100.0, 1.0)
      .setDescription(EncryptedString.of("Randomization"));
   private final BooleanSetting stopOnKill = new BooleanSetting(EncryptedString.of("Stop on Kill"), true)
      .setDescription(EncryptedString.of("Won't crystal over a dead player when nobody else is around to fight"));
   private final BooleanSetting fakePunch = new BooleanSetting(EncryptedString.of("Fake Punch"), false)
      .setDescription(EncryptedString.of("Will hit every entity and block if you miss a hitcrystal"));
   private final BooleanSetting damageTick = new BooleanSetting(EncryptedString.of("Damage Tick"), false)
      .setDescription(EncryptedString.of("Times your crystals for a perfect d-tap"));
   private final BooleanSetting antiWeakness = new BooleanSetting(EncryptedString.of("Anti-Weakness"), false)
      .setDescription(EncryptedString.of("Switches to a sword and then hits the crystal if you have weakness"));
   private final BooleanSetting safeHeight = new BooleanSetting(EncryptedString.of("Safe Height"), false)
      .setDescription(EncryptedString.of("Won't place or blow up a crystal that is level with you or below you, where it hurts you the most. A quick tap still places one yourself"));
   private final NumberSetting particleChance = new NumberSetting(EncryptedString.of("Particle Chance"), 0.0, 100.0, 20.0, 1.0)
      .setDescription(EncryptedString.of("Adds block breaking particles to make it seem more legit from your POV (Only works with fake punch)"));
   private final ActionSetting cpvpTbot = (ActionSetting)new ActionSetting(EncryptedString.of("Set the best tbot config for cpvp"), AutoCrystal::applyCpvpTbot)
      .setDescription(
         EncryptedString.of(
            "Press once: turns Trigger Bot on with a very fast sword response, the first hit lands the moment the sword is in your hand, and hits on a burning player are timed between the fire damage"
         )
      );
   private final BooleanSetting noSuicide = new BooleanSetting(EncryptedString.of("No Suicide"), true)
      .setDescription(EncryptedString.of("Won't place or blow up a crystal that would kill you while there is no totem in your off hand. A quick tap still places one yourself"));
   private static final int TAP_TICKS = 5;
   private static final double FASTEST = 10.0;
   private final TickDelay placeDelay = new TickDelay(() -> 10.0 - this.speed.getValue());
   private final TickDelay breakDelay = new TickDelay(() -> 10.0 - this.speed.getValue());
   private int placeClock;
   private int breakClock;
   /** Ticks since a click at an unsafe spot, 0 when there is none. */
   private int tap;
   public boolean crystalling;
   /** Hit Crystal works it right now, so its own key does not matter. */
   private boolean driven;

   public AutoCrystal() {
      super(EncryptedString.of("Crystal Macro"), EncryptedString.of("Crystals for you with real clicks and real hotbar keys"), -1, Category.COMBAT);
      this.addSettings(
         new Setting[]{
            this.activateKey,
            this.speed,
            this.placeChance,
            this.breakChance,
            this.stopOnKill,
            this.fakePunch,
            this.damageTick,
            this.antiWeakness,
            this.safeHeight,
            this.particleChance,
            this.cpvpTbot,
            this.noSuicide
         }
      );
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(ItemUseListener.class, this);
      this.eventManager.add(PacketSendListener.class, this);
      this.placeClock = 0;
      this.breakClock = 0;
      this.tap = 0;
      this.crystalling = false;
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(ItemUseListener.class, this);
      this.eventManager.remove(PacketSendListener.class, this);
      super.onDisable();
   }

   /** A new round of Hit Crystal: what is left of the waits of the last one would only hold it up. */
   void fresh() {
      this.placeClock = 0;
      this.breakClock = 0;
   }

   /** One tick of it for Hit Crystal, while it is off itself. */
   void drive() {
      this.driven = true;

      try {
         this.onTick();
      } finally {
         this.driven = false;
      }
   }

   private static void applyCpvpTbot() {
      TriggerBot var0 = FrTlean.INSTANCE.getModuleManager().getModule(TriggerBot.class);
      if (var0 != null) {
         var0.applyCpvpPreset();
         if (!var0.isEnabled()) {
            var0.setEnabled(true);
         }
      }
   }

   /** Whether a crystal whose foot is at this height would hit the player with nothing in between. */
   private boolean isTooLow(double foot) {
      return this.safeHeight.getValue() && Mc.pos(this.mc.field_1724).field_1351 > foot - 0.5;
   }

   private boolean isUnsafe(class_243 foot) {
      return this.isTooLow(foot.field_1351) || this.noSuicide.getValue() && DamageUtils.killsMe(foot, false, -1);
   }

   private static class_243 topOf(class_2338 block) {
      return class_243.method_24955(block.method_10084());
   }

   /** Holding the button is the macro's; letting go of it at once means the crystal is wanted here all the same. */
   private void placeTapped() {
      if (this.tap > 0) {
         if (KeyUtils.isKeyPressed(1)) {
            this.tap++;
         } else {
            if (this.tap <= TAP_TICKS
               && this.mc.field_1724.method_6047().method_7909() == class_1802.field_8301
               && this.mc.field_1765 instanceof class_3965 hit
               && hit.method_17783() == class_240.field_1332) {
               WorldUtils.placeBlock(hit, true);
            }

            this.tap = 0;
         }
      }
   }

   private void click(int var1) {
      MouseSimulation.mouseClick(var1);
   }

   private boolean fastest() {
      return this.speed.getValue() >= FASTEST;
   }

   /** Below the top speed a step comes a little late now and then. */
   private int slip(double chance) {
      return this.fastest() ? 0 : Human.slipTicks(chance);
   }

   private int placeWait() {
      return this.placeDelay.next() + this.slip(0.15);
   }

   private int breakWait() {
      return this.fastest() ? 0 : this.breakDelay.next() + 1 + this.slip(0.18);
   }

   @Override
   public void onTick() {
      if (this.mc.field_1755 == null && this.mc.field_1724 != null) {
         this.placeTapped();
         boolean var1 = this.placeClock != 0;
         boolean var2 = this.breakClock != 0;
         if (!this.stopOnKill.getValue() || !WorldUtils.isFightOver()) {
            int var3 = MathUtils.randomInt(1, 100);
            if (var1) {
               this.placeClock--;
            }

            if (var2) {
               this.breakClock--;
            }

            if (!this.mc.field_1724.method_6115() && (!this.damageTick.getValue() || !this.damageTickCheck())) {
               if (!this.driven && this.activateKey.getKey() != -1 && !KeyUtils.isKeyPressed(this.activateKey.getKey())) {
                  this.placeClock = 0;
                  this.breakClock = 0;
                  this.crystalling = false;
               } else {
                  this.crystalling = true;
                  if (this.mc.field_1724.method_6047().method_7909() == class_1802.field_8301) {
                     // Where the crosshair is in this very tick: the last picture may still show it without the new crystal.
                     this.mc.field_1773.method_3190(1.0F);
                     if (this.mc.field_1765 instanceof class_3965 var4) {
                        if (this.mc.field_1765.method_17783() == class_240.field_1332) {
                           if (!var1
                              && var3 <= this.placeChance.getValueInt()
                              && (
                                 BlockUtils.isBlock(var4.method_17777(), class_2246.field_10540)
                                    || BlockUtils.isBlock(var4.method_17777(), class_2246.field_9987)
                                       && CrystalUtils.canPlaceCrystalClientAssumeObsidian(var4.method_17777())
                              )
                              && !this.isUnsafe(topOf(var4.method_17777()))) {
                              this.click(1);
                              WorldUtils.placeBlock(var4, true);
                              if (this.fakePunch.getValue()
                                 && var3 <= this.particleChance.getValue()
                                 && CrystalUtils.canPlaceCrystalClientAssumeObsidian(var4.method_17777())
                                 && var4.method_17780() == class_2350.field_11036) {
                                 Mc.breakParticles(var4.method_17777(), var4.method_17780());
                              }

                              this.placeClock = this.placeWait();
                           }

                           if (this.fakePunch.getValue()) {
                              if (!var2 && var3 <= this.breakChance.getValueInt()) {
                                 if (BlockUtils.isBlock(var4.method_17777(), class_2246.field_10540)
                                    || BlockUtils.isBlock(var4.method_17777(), class_2246.field_9987)) {
                                    return;
                                 }

                                 this.click(0);
                                 this.mc.field_1761.method_2910(var4.method_17777(), var4.method_17780());
                                 this.mc.field_1724.method_6104(class_1268.field_5808);
                                 Mc.breakParticles(var4.method_17777(), var4.method_17780());
                                 this.mc.field_1761.method_2902(var4.method_17777(), var4.method_17780());
                                 this.breakClock = this.breakWait();
                              }

                              if (!var1 && var3 <= this.placeChance.getValueInt() && var2) {
                                 this.click(1);
                              }
                           }
                        }

                        if (this.mc.field_1765.method_17783() == class_240.field_1333 && this.fakePunch.getValue()) {
                           if (!var2 && var3 <= this.breakChance.getValueInt()) {
                              if (this.mc.field_1761.method_2924()) {
                                 MinecraftClientAccessor$B.setItemUseCooldown(this.mc, 10);
                              }

                              this.click(0);
                              this.mc.field_1724.method_7350();
                              this.mc.field_1724.method_6104(class_1268.field_5808);
                              this.breakClock = this.breakWait();
                           }

                           if (!var1 && var3 <= this.placeChance.getValueInt() && var2) {
                              this.click(1);
                           }
                        }
                     }

                     var3 = MathUtils.randomInt(1, 100);
                     if (this.mc.field_1765 instanceof class_3966 var9 && !var2 && var3 <= this.breakChance.getValueInt()) {
                        class_1297 var11 = var9.method_17782();
                        if (!this.fakePunch.getValue() && !(var11 instanceof class_1511) && !(var11 instanceof class_1621)) {
                           return;
                        }

                        if (var11 instanceof class_1511 && this.isUnsafe(Mc.pos(var11))) {
                           return;
                        }

                        int var6 = Mc.slot(this.mc.field_1724.method_31548());
                        boolean var7 = false;
                        if ((var11 instanceof class_1511 || var11 instanceof class_1621) && this.antiWeakness.getValue() && this.cantBreakCrystal()) {
                           var7 = InventoryUtils.selectSword();
                        }

                        this.click(0);
                        WorldUtils.hitEntity(var11, true);
                        if (this.driven && var11 instanceof class_1511) {
                           // While it is on, the packet listener does this.
                           this.vanish(var11);
                        }

                        this.breakClock = this.breakWait();
                        if (var7) {
                           InventoryUtils.setInvSlot(var6);
                        } else if (this.fastest() && var11 instanceof class_1511 && var11.method_31481()) {
                           this.again();
                        }
                     }
                  }
               }
            }
         }
      }
   }

   /** The crystal is gone, so the next one goes down on the same block in the same tick. */
   private void again() {
      this.mc.field_1773.method_3190(1.0F);
      if (this.mc.field_1765 instanceof class_3965 under
         && under.method_17783() == class_240.field_1332
         && (BlockUtils.isBlock(under.method_17777(), class_2246.field_10540) || BlockUtils.isBlock(under.method_17777(), class_2246.field_9987))
         && CrystalUtils.canPlaceCrystalClientAssumeObsidian(under.method_17777())
         && MathUtils.randomInt(1, 100) <= this.placeChance.getValueInt()
         && !this.isUnsafe(topOf(under.method_17777()))) {
         this.click(1);
         WorldUtils.placeBlock(under, true);
         this.placeClock = 1;
      }
   }

   @Override
   public void onPacketSend(PacketSendListener.PacketSendEvent var1) {
      if (var1.packet instanceof class_2824 var3) {
         var3.method_34209(
            new class_5908() {
               public void method_34219(class_1268 var1) {
               }

               public void method_34220(class_1268 var1, class_243 var2) {
               }

               public void method_34218() {
                  class_239 var1x = AutoCrystal.this.mc.field_1765;
                  if (var1x != null
                     && var1x.method_17783() == class_240.field_1331
                     && var1x instanceof class_3966 var2
                     && var2.method_17782() instanceof class_1511) {
                     AutoCrystal.this.vanish(var2.method_17782());
                  }
               }
            }
         );
      }
   }

   @Override
   public void onItemUse(ItemUseListener.ItemUseEvent var1) {
      if (this.mc.field_1724 != null
         && this.mc.field_1724.method_6047().method_7909() == class_1802.field_8301
         && this.mc.field_1765 instanceof class_3965 var2
         && this.mc.field_1765.method_17783() == class_240.field_1332
         && (BlockUtils.isBlock(var2.method_17777(), class_2246.field_10540) || BlockUtils.isBlock(var2.method_17777(), class_2246.field_9987))) {
         if (this.isUnsafe(topOf(var2.method_17777()))) {
            if (this.activateKey.getKey() != 1) {
               return;
            }

            if (this.tap == 0) {
               this.tap = 1;
            }
         }

         var1.cancel();
      }
   }

   /** The crystal is as good as gone, so the place is free before the server says so. */
   private void vanish(class_1297 crystal) {
      if (!crystal.method_31481() && !this.cantBreakCrystal()) {
         Mc.kill(crystal);
         crystal.method_31745(class_5529.field_26998);
         crystal.method_36209();
      }
   }

   private boolean cantBreakCrystal() {
      return QuickCrystals.tooWeak(this.mc.field_1724);
   }

   private boolean damageTickCheck() {
      return this.mc
            .field_1687
            .method_18456()
            .parallelStream()
            .filter(var1 -> var1 != this.mc.field_1724)
            .filter(var1 -> var1.method_5858(this.mc.field_1724) < 36.0)
            .filter(var0 -> var0.method_49107() == null)
            .filter(var0 -> !var0.method_24828())
            .anyMatch(var0 -> var0.field_6235 >= 2)
         && !(this.mc.field_1724.method_6052() instanceof class_1657);
   }
}
