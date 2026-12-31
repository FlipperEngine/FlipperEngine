package dev.lvstrng.FrTlean.module.modules.combat;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.AttackListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.client.Friends;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.MinMaxSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.ClientKeyGuard;
import dev.lvstrng.FrTlean.utils.CtrlHold;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Fight;
import dev.lvstrng.FrTlean.utils.FrameHook;
import dev.lvstrng.FrTlean.utils.Have;
import dev.lvstrng.FrTlean.utils.Human;
import dev.lvstrng.FrTlean.utils.MouseSimulation;
import dev.lvstrng.FrTlean.utils.SwordExclude;
import dev.lvstrng.FrTlean.utils.SwordGuard;
import dev.lvstrng.FrTlean.utils.TimerUtils;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import java.util.Random;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1642;
import net.minecraft.class_1657;
import net.minecraft.class_1743;
import net.minecraft.class_1792;
import net.minecraft.class_1802;
import net.minecraft.class_1819;
import net.minecraft.class_239;
import net.minecraft.class_3966;
import net.minecraft.class_9334;
import net.minecraft.class_239.class_240;

public final class TriggerBot extends Module implements AttackListener {
   private final BooleanSetting inScreen = new BooleanSetting(EncryptedString.of("Work In Screen"), false)
      .setDescription(EncryptedString.of("Will trigger even if youre inside a screen"));
   private final BooleanSetting whileUse = new BooleanSetting(EncryptedString.of("While Use"), false)
      .setDescription(EncryptedString.of("Will hit the player no matter if you're eating or blocking with a shield"));
   private final BooleanSetting onLeftClick = new BooleanSetting(EncryptedString.of("On Left Click"), false)
      .setDescription(EncryptedString.of("Only gets triggered if holding down left click"));
   private final BooleanSetting allItems = new BooleanSetting(EncryptedString.of("All Items"), false)
      .setDescription(EncryptedString.of("Works with all Items /THIS USES SWORD DELAY AS THE DELAY/"));
   private final MinMaxSetting swordDelay = new MinMaxSetting(EncryptedString.of("Sword Delay"), 0.0, 1000.0, 1.0, 540.0, 550.0)
      .setDescription(EncryptedString.of("Delay for swords"));
   private final MinMaxSetting axeDelay = new MinMaxSetting(EncryptedString.of("Axe Delay"), 0.0, 1000.0, 1.0, 780.0, 800.0)
      .setDescription(EncryptedString.of("Delay for axes"));
   private final BooleanSetting checkShield = new BooleanSetting(EncryptedString.of("Check Shield"), false)
      .setDescription(EncryptedString.of("Checks if the player is blocking your hits with a shield (Recommended with Shield Disabler)"));
   private final BooleanSetting onlyCritSword = new BooleanSetting(EncryptedString.of("Only Crit Sword"), false)
      .setDescription(EncryptedString.of("Only does critical hits with a sword"));
   private final BooleanSetting onlyCritAxe = new BooleanSetting(EncryptedString.of("Only Crit Axe"), false)
      .setDescription(EncryptedString.of("Only does critical hits with an axe"));
   private final BooleanSetting swing = new BooleanSetting(EncryptedString.of("Swing Hand"), true)
      .setDescription(EncryptedString.of("Whether to swing the hand or not"));
   private final BooleanSetting whileAscend = new BooleanSetting(EncryptedString.of("While Ascending"), false)
      .setDescription(
         EncryptedString.of(
            "When disabled, the bot holds your hit while jumping until you start falling so every hit is a critical+perfect hit. Enable it to allow hitting while still ascending"
         )
      );
   private final BooleanSetting clickSimulation = new BooleanSetting(EncryptedString.of("Click Simulation"), false)
      .setDescription(EncryptedString.of("Makes the CPS hud think you're legit"));
   private final BooleanSetting strayBypass = new BooleanSetting(EncryptedString.of("Stray Bypass"), false)
      .setDescription(EncryptedString.of("Bypasses stray's Anti-TriggerBot"));
   private final BooleanSetting allEntities = new BooleanSetting(EncryptedString.of("All Entities"), false)
      .setDescription(EncryptedString.of("Will attack all entities"));
   private final BooleanSetting useShield = new BooleanSetting(EncryptedString.of("Use Shield"), false)
      .setDescription(EncryptedString.of("Uses shield if it's in your offhand"));
   private final NumberSetting shieldTime = new NumberSetting(EncryptedString.of("Shield Time"), 100.0, 1000.0, 350.0, 1.0);
   private final BooleanSetting sticky = new BooleanSetting(EncryptedString.of("Same Player"), false)
      .setDescription(EncryptedString.of("Hits the player that was recently attacked, good for FFA"));
   private final BooleanSetting humanize = new BooleanSetting(EncryptedString.of("Humanize"), false)
      .setDescription(EncryptedString.of("Simulates human-like clicking to bypass anti-cheat detection"));
   private final MinMaxSetting reactionTime = new MinMaxSetting(EncryptedString.of("Reaction Time"), 0.0, 1000.0, 1.0, 19.0, 44.0)
      .setDescription(EncryptedString.of("Human reaction delay before the first hit on a target (ms)"));
   private final NumberSetting missChance = new NumberSetting(EncryptedString.of("Miss Chance"), 0.0, 100.0, 5.0, 1.0)
      .setDescription(EncryptedString.of("Chance to skip a hit on purpose, simulating human error (0-100%)"));
   private final NumberSetting clickJitter = new NumberSetting(EncryptedString.of("Click Jitter"), 0.0, 300.0, 80.0, 1.0)
      .setDescription(EncryptedString.of("Random delay variation added to every hit (ms)"));
   private final NumberSetting burstLimit = new NumberSetting(EncryptedString.of("Burst Limit"), 0.0, 50.0, 12.0, 1.0)
      .setDescription(EncryptedString.of("Max consecutive hits before pausing (0 = disabled)"));
   private final MinMaxSetting burstPause = new MinMaxSetting(EncryptedString.of("Burst Pause"), 0.0, 3000.0, 1.0, 300.0, 800.0)
      .setDescription(EncryptedString.of("Pause time after reaching the burst limit (ms)"));
   private final BooleanSetting fireBypass = new BooleanSetting(EncryptedString.of("Fire Bypass"), true)
      .setDescription(EncryptedString.of("Removes the hit delay while your target is burning (fire or lava) so you can finish it before it gets away"));
   private final NumberSetting fireDelay = new NumberSetting(EncryptedString.of("Fire Delay"), 0.0, 500.0, 0.0, 1.0)
      .setDescription(EncryptedString.of("Delay used instead of the normal one while the target is burning (0 = hit as fast as possible)"));
   private final NumberSetting fireWindow = new NumberSetting(EncryptedString.of("Fire Window"), 0.0, 5000.0, 1000.0, 50.0)
      .setDescription(EncryptedString.of("How long the bypass stays active after the target is first seen burning, in ms (0 = unlimited)"));
   private final BooleanSetting fastResponse = new BooleanSetting(EncryptedString.of("Fast Response"), true)
      .setDescription(
         EncryptedString.of(
            "Hits the very instant your crosshair lands on the target: no reaction delay, no random jitter and never a purposely missed hit. The only wait between hits is Fast Delay"
         )
      );
   private final NumberSetting fastDelay = new NumberSetting(EncryptedString.of("Fast Delay"), 0.0, 1000.0, 500.0, 1.0)
      .setDescription(
         EncryptedString.of("Milliseconds between hits while Fast Response is on. Above 0 it also waits until the weapon is charged enough to throw him back; only the first hit after you take the sword goes out at once. 0 swings every single tick")
      );
   private final BooleanSetting skipLowSwords = new BooleanSetting(EncryptedString.of("No Weak Swords"), false)
      .setDescription(
         EncryptedString.of("Won't trigger while you are holding a wooden, stone, iron or golden sword. Diamond, netherite and every other weapon still work")
      );
   private final BooleanSetting cpvpTiming = new BooleanSetting(EncryptedString.of("CPVP Timing"), false)
      .setDescription(
         EncryptedString.of(
            "Set by Crystal Macro's cpvp button. Sword hits the moment you take it out, then at full charge, and on a burning player waits for the gap between fire damage"
         )
      );
   private final BooleanSetting afterHit = new BooleanSetting(EncryptedString.of("After My Hit"), true)
      .setDescription(EncryptedString.of("On: it only goes on with the player you hit yourself, and rests once you sneak and hit him. Off: it hits everybody under your crosshair"));
   private final Runnable frame = this::onFrame;
   private long shieldAt;
   private class_1792 lastHeld;
   private boolean swordReady;
   private final TimerUtils fireWindowTimer = new TimerUtils();
   private class_1297 burningTarget = null;
   private final TimerUtils timer = new TimerUtils();
   private int currentSwordDelay;
   private int currentAxeDelay;
   private final Random humanizeRandom = new Random();
   private final TimerUtils reactionTimer = new TimerUtils();
   private final TimerUtils burstTimer = new TimerUtils();
   private boolean firstHitPassed = false;
   private boolean burstPausing = false;
   private int burstPauseDuration = 0;
   private int hitCount = 0;
   private Friends friendsModule = null;
   private class_1297 cpvpTarget;
   private long cpvpSeenAt;
   private long cpvpReaction;
   private float cpvpCharge = 0.95F;

   public TriggerBot() {
      super(EncryptedString.of("Trigger Bot"), EncryptedString.of("Hit a player yourself and it goes on with him. Sneak and hit him: it rests until your next hit"), -1, Category.COMBAT);
      this.addSettings(
         new Setting[]{
            this.inScreen,
            this.whileUse,
            this.onLeftClick,
            this.allItems,
            this.swordDelay,
            this.axeDelay,
            this.checkShield,
            this.whileAscend,
            this.sticky,
            this.humanize,
            this.reactionTime,
            this.missChance,
            this.clickJitter,
            this.burstLimit,
            this.burstPause,
            this.onlyCritSword,
            this.onlyCritAxe,
            this.swing,
            this.clickSimulation,
            this.strayBypass,
            this.allEntities,
            this.useShield,
            this.shieldTime,
            this.fireBypass,
            this.fireDelay,
            this.fireWindow,
            this.fastResponse,
            this.fastDelay,
            this.skipLowSwords,
            this.cpvpTiming
         }
      );
      ModeSetting var1 = new ModeSetting<>(EncryptedString.of("Exclude Sword"), SwordExclude.NONE, SwordExclude.class);
      var1.setDescription(EncryptedString.of("Skip one sword type only. All other swords work normally. NONE = every sword works."));
      SwordGuard.triggerExclude = var1;
      this.addSettings(SwordGuard.triggerExclude, this.afterHit);
   }

   @Override
   public void onEnable() {
      this.currentSwordDelay = this.swordDelay.getRandomValueInt();
      this.currentAxeDelay = this.axeDelay.getRandomValueInt();
      this.friendsModule = FrTlean.INSTANCE.getModuleManager().getModule(Friends.class);
      this.resetHumanization();
      Fight.rest();
      FrameHook.add(this.frame);
      this.eventManager.add(AttackListener.class, this);
      super.onEnable();
   }

   private void resetHumanization() {
      this.firstHitPassed = false;
      this.burstPausing = false;
      this.burstPauseDuration = 0;
      this.hitCount = 0;
      this.reactionTimer.reset();
      this.burstTimer.reset();
      this.fireWindowTimer.reset();
      this.burningTarget = null;
   }

   private boolean canHumanizeAttack() {
      if (!this.humanize.getValue()) {
         return true;
      } else {
         if (!this.firstHitPassed) {
            if (!this.reactionTimer.delay(this.reactionTime.getRandomValueInt())) {
               return false;
            }

            this.firstHitPassed = true;
         }

         if (this.burstLimit.getValueInt() > 0 && this.hitCount >= this.burstLimit.getValueInt()) {
            if (!this.burstPausing) {
               this.burstPausing = true;
               this.burstPauseDuration = this.burstPause.getRandomValueInt();
               this.burstTimer.reset();
            }

            if (!this.burstTimer.delay(this.burstPauseDuration)) {
               return false;
            }

            this.burstPausing = false;
            this.hitCount = 0;
            this.firstHitPassed = false;
         }

         return true;
      }
   }

   private boolean shouldHumanizeMiss() {
      return this.fastResponse.getValue()
         ? false
         : this.humanize.getValue() && this.missChance.getValueInt() > 0 && this.humanizeRandom.nextInt(100) < this.missChance.getValueInt();
   }

   /** From this charge on a hit keeps its strength and throws him back; anything below only tickles. */
   private static final float FULL = 0.91F;

   private boolean canAttack(class_1297 var1, int var2) {
      return this.fastResponse.getValue()
         ? this.timer.delay(this.fastDelay.getValueInt()) && (this.swordReady || this.fastDelay.getValue() <= 0.0 || this.mc.field_1724.method_7261(0.5F) >= FULL)
         : this.canHumanizeAttack() && this.timer.delay(Math.max(0, this.getEffectiveDelay(var1, var2) + this.getHumanizeJitter()));
   }

   private int getHumanizeJitter() {
      return this.humanize.getValue() && this.clickJitter.getValueInt() > 0
         ? this.humanizeRandom.nextInt(this.clickJitter.getValueInt() * 2 + 1) - this.clickJitter.getValueInt()
         : 0;
   }

   private boolean isBurning(class_1297 var1) {
      return var1 != null && var1.method_20802() > 0;
   }

   private int getEffectiveDelay(class_1297 var1, int var2) {
      if (this.fireBypass.getValue() && this.isBurning(var1)) {
         if (this.burningTarget != var1) {
            this.burningTarget = var1;
            this.fireWindowTimer.reset();
         }

         int var3;
         return (var3 = this.fireWindow.getValueInt()) > 0 && !this.fireWindowTimer.delay(var3) ? this.fireDelay.getValueInt() : var2;
      } else {
         this.burningTarget = null;
         this.fireWindowTimer.reset();
         return var2;
      }
   }

   @Override
   public void onDisable() {
      FrameHook.remove(this.frame);
      this.eventManager.remove(AttackListener.class, this);
      super.onDisable();
   }

   private void raiseShield() {
      long now = System.currentTimeMillis();
      if (now - this.shieldAt >= 50L) {
         this.shieldAt = now;
         MouseSimulation.mouseClick(1, this.shieldTime.getValueInt());
      }
   }

   /** Every frame and not only twenty times a second, so the hit goes out with the first frame that shows the crosshair on him. */
   private void onFrame() {
      if (CtrlHold.held() || ClientKeyGuard.isDisabled()) {
         return;
      }

      try {
         if (this.mc.field_1724 == null || this.mc.field_1687 == null) {
            return;
         }

         if (!Have.crystals()) {
            // The one in Combats takes over.
            return;
         }

         if (!this.inScreen.getValue() && this.mc.field_1755 != null) {
            return;
         }

         if (this.friendsModule == null) {
            this.friendsModule = FrTlean.INSTANCE.getModuleManager().getModule(Friends.class);
         }

         if (this.friendsModule != null && this.friendsModule.antiAttack.getValue() && FrTlean.INSTANCE.getFriendManager().isAimingOverFriend()) {
            return;
         }

         if (this.humanize.getValue() && !(this.mc.field_1765 instanceof class_3966)) {
            this.resetHumanization();
         }

         class_1792 var1 = this.mc.field_1724.method_6047().method_7909();
         if (var1 != this.lastHeld) {
            this.lastHeld = var1;
            this.swordReady = Mc.isSword(var1);
         }

         if (SwordGuard.isExcludedTrigger(this.mc.field_1724.method_6047())) {
            return;
         }

         if (!(this.mc.field_1765 instanceof class_3966 aimed) || this.afterHit.getValue() && !Fight.goesOn(aimed.method_17782())) {
            return;
         }

         if (this.onLeftClick.getValue() && !this.mc.field_1690.field_1886.method_1434() && !MouseSimulation.isMouseButtonPressed(0)) {
            return;
         }

         if ((
               this.mc.field_1724.method_6079().method_7909().method_57347().method_57832(class_9334.field_50075)
                  || this.mc.field_1724.method_6079().method_7909() instanceof class_1819
            )
            && this.mc.field_1690.field_1904.method_1434()
            && !this.whileUse.getValue()) {
            return;
         }

         if (!this.whileAscend.getValue()
            && !this.mc.field_1724.method_24828()
            && (this.mc.field_1724.method_18798().field_1351 >= 0.0 || this.mc.field_1724.field_6017 <= 0.0F)) {
            return;
         }

         if (!this.allItems.getValue()) {
            if (Mc.isSword(var1)) {
               if (this.mc.field_1765 instanceof class_3966 var2) {
                  class_1297 var9 = var2.method_17782();

                  assert this.mc.field_1724.method_6052() != null;

                  if (this.sticky.getValue() && var9 != this.mc.field_1724.method_6052()) {
                     return;
                  }

                  if (var9 instanceof class_1657 || this.strayBypass.getValue() && var9 instanceof class_1642 || this.allEntities.getValue() && var9 != null) {
                     if (var9 instanceof class_1657 var4 && this.checkShield.getValue() && var4.method_6039() && !WorldUtils.isShieldFacingAway(var4)) {
                        return;
                     }

                     if (this.onlyCritSword.getValue() && this.mc.field_1724.field_6017 <= 0.0F) {
                        return;
                     }

                     if (this.cpvpTiming.getValue()) {
                        this.cpvpHit(var9);
                        return;
                     }

                     if (this.canAttack(var9, this.currentSwordDelay)) {
                        if (!this.shouldHumanizeMiss()) {
                           if (this.useShield.getValue()
                              && this.mc.field_1724.method_6079().method_7909() == class_1802.field_8255
                              && this.mc.field_1724.method_6039()) {
                              MouseSimulation.mouseRelease(1);
                           }

                           this.swordReady = false;
                           WorldUtils.hitEntity(var9, this.swing.getValue());
                           if (this.clickSimulation.getValue()) {
                              MouseSimulation.mouseClick(0);
                           }

                           this.hitCount++;
                        }

                        this.currentSwordDelay = this.swordDelay.getRandomValueInt();
                        this.timer.reset();
                     } else if (this.useShield.getValue() && this.mc.field_1724.method_6079().method_7909() == class_1802.field_8255) {
                        this.raiseShield();
                     }
                  }
               }
            } else {
               class_3966 var7;
               class_1297 var10;
               if (var1 instanceof class_1743
                  && this.mc.field_1765 instanceof class_3966
                  && (
                     (var10 = (var7 = (class_3966)this.mc.field_1765).method_17782()) instanceof class_1657
                        || this.strayBypass.getValue() && var10 instanceof class_1642
                        || this.allEntities.getValue() && var10 != null
                  )) {
                  if (var10 instanceof class_1657 var13 && this.checkShield.getValue() && var13.method_6039() && !WorldUtils.isShieldFacingAway(var13)) {
                     return;
                  }

                  if (this.onlyCritAxe.getValue() && this.mc.field_1724.field_6017 <= 0.0F) {
                     return;
                  }

                  if (this.canAttack(var10, this.currentAxeDelay)) {
                     if (!this.shouldHumanizeMiss()) {
                        WorldUtils.hitEntity(var10, this.swing.getValue());
                        if (this.clickSimulation.getValue()) {
                           MouseSimulation.mouseClick(0);
                        }

                        this.hitCount++;
                     }

                     this.currentAxeDelay = this.axeDelay.getRandomValueInt();
                     this.timer.reset();
                  } else if (this.useShield.getValue() && this.mc.field_1724.method_6079().method_7909() == class_1802.field_8255) {
                     this.raiseShield();
                  }
               }
            }
         } else {
            class_239 var8 = this.mc.field_1765;
            if (var8 instanceof class_3966 && this.mc.field_1765.method_17783() == class_240.field_1331) {
               class_3966 var11 = (class_3966)var8;
               class_1297 var15 = var11.method_17782();

               assert this.mc.field_1724.method_6052() != null;

               if (this.sticky.getValue() && var15 != this.mc.field_1724.method_6052()) {
                  return;
               }

               if (var15 instanceof class_1657 || this.strayBypass.getValue() && var15 instanceof class_1642 || this.allEntities.getValue() && var15 != null) {
                  if (var15 instanceof class_1657 var5 && this.checkShield.getValue() && var5.method_6039() && !WorldUtils.isShieldFacingAway(var5)) {
                     return;
                  }

                  if (this.onlyCritSword.getValue() && this.mc.field_1724.field_6017 <= 0.0F) {
                     return;
                  }

                  if (this.canAttack(var15, this.currentSwordDelay)) {
                     if (!this.shouldHumanizeMiss()) {
                        WorldUtils.hitEntity(var15, this.swing.getValue());
                        if (this.clickSimulation.getValue()) {
                           MouseSimulation.mouseClick(0);
                        }

                        this.hitCount++;
                     }

                     this.currentSwordDelay = this.swordDelay.getRandomValueInt();
                     this.timer.reset();
                  } else if (this.useShield.getValue() && this.mc.field_1724.method_6079().method_7909() == class_1802.field_8255) {
                     this.raiseShield();
                  }
               }
            }
         }
      } catch (Exception var6) {
      }
   }

   private void cpvpHit(class_1297 var1) {
      if (!(var1 instanceof class_1309 var2 && (var2.method_5809() || var2.method_20802() > 0) && var2.field_6235 > 1)) {
         if (var1 != this.cpvpTarget) {
            this.cpvpTarget = var1;
            this.cpvpSeenAt = System.currentTimeMillis();
            this.cpvpReaction = this.swordReady ? Human.reactionMs(2.0, 6.0) : Human.reactionMs(9.0, 14.0);
         }

         if (System.currentTimeMillis() - this.cpvpSeenAt >= this.cpvpReaction) {
            if (this.swordReady || !(this.mc.field_1724.method_7261(0.5F) < this.cpvpCharge)) {
               WorldUtils.hitEntity(var1, true);
               MouseSimulation.mouseClick(0);
               this.cpvpCharge = (float)Human.gauss(0.955, 0.02, 0.91, 1.0);
               this.swordReady = false;
               this.hitCount++;
               this.timer.reset();
            }
         }
      }
   }

   public void applyCpvpPreset() {
      this.applyKnockbackPreset();
      this.humanize.setValue(false);
      this.skipLowSwords.setValue(false);
      this.whileAscend.setValue(true);
      this.fireBypass.setValue(false);
      this.fastResponse.setValue(true);
      this.cpvpTiming.setValue(true);
      this.swordReady = true;
   }

   public void applyKnockbackPreset() {
      this.inScreen.setValue(false);
      this.whileUse.setValue(false);
      this.onLeftClick.setValue(false);
      this.allItems.setValue(false);
      this.swordDelay.setMinValue(500.0);
      this.swordDelay.setMaxValue(520.0);
      this.axeDelay.setMinValue(780.0);
      this.axeDelay.setMaxValue(800.0);
      this.checkShield.setValue(false);
      this.onlyCritSword.setValue(false);
      this.onlyCritAxe.setValue(false);
      this.swing.setValue(true);
      this.whileAscend.setValue(true);
      this.clickSimulation.setValue(true);
      this.strayBypass.setValue(false);
      this.allEntities.setValue(false);
      this.useShield.setValue(false);
      this.sticky.setValue(false);
      this.humanize.setValue(true);
      this.reactionTime.setMinValue(11.0);
      this.reactionTime.setMaxValue(19.0);
      this.missChance.setValue(2.0);
      this.clickJitter.setValue(15.0);
      this.burstLimit.setValue(10.0);
      this.burstPause.setMinValue(250.0);
      this.burstPause.setMaxValue(450.0);
      this.fireBypass.setValue(true);
      this.fireDelay.setValue(0.0);
      this.fireWindow.setValue(1000.0);
      this.fastResponse.setValue(true);
      this.fastDelay.setValue(500.0);
      this.skipLowSwords.setValue(true);
      this.currentSwordDelay = this.swordDelay.getRandomValueInt();
      this.currentAxeDelay = this.axeDelay.getRandomValueInt();
      this.resetHumanization();
      this.timer.reset();
   }

   @Override
   public void onAttack(AttackListener.AttackEvent var1) {
      // While it rests, the hits of the one in Combats are not its business.
      if (Have.crystals() && !this.mc.field_1690.field_1886.method_1434() && !MouseSimulation.isMouseButtonPressed(0)) {
         var1.cancel();
      } else {
         // The hit he does himself counts, so the next one waits its time.
         this.timer.reset();
      }
   }
}
