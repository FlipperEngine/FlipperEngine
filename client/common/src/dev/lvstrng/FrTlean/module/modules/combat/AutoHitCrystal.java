package dev.lvstrng.FrTlean.module.modules.combat;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.AttackListener;
import dev.lvstrng.FrTlean.event.events.ItemUseListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.KeybindSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.BlockUtils;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.InventoryUtils;
import dev.lvstrng.FrTlean.utils.KeyUtils;
import dev.lvstrng.FrTlean.utils.MathUtils;
import dev.lvstrng.FrTlean.utils.MouseSimulation;
import dev.lvstrng.FrTlean.utils.SlotGuard;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import net.minecraft.class_1309;
import net.minecraft.class_1511;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2246;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_3965;
import net.minecraft.class_3966;
import net.minecraft.class_239.class_240;

public final class AutoHitCrystal extends Module implements TickListener, ItemUseListener, AttackListener {
   private final KeybindSetting activateKey = new KeybindSetting(EncryptedString.of("Activate Key"), 1, false)
      .setDescription(EncryptedString.of("Key that does hit crystalling"));
   private final BooleanSetting checkPlace = new BooleanSetting(EncryptedString.of("Check Place"), false)
      .setDescription(EncryptedString.of("Checks if you can place the obsidian on that block"));
   private final NumberSetting switchDelay = new NumberSetting(EncryptedString.of("Switch Delay"), 0.0, 20.0, 0.0, 1.0);
   private final NumberSetting switchChance = new NumberSetting(EncryptedString.of("Switch Chance"), 0.0, 100.0, 100.0, 1.0);
   private final NumberSetting placeDelay = new NumberSetting(EncryptedString.of("Place Delay"), 0.0, 20.0, 0.0, 1.0);
   private final NumberSetting placeChance = new NumberSetting(EncryptedString.of("Place Chance"), 0.0, 100.0, 100.0, 1.0)
      .setDescription(EncryptedString.of("Randomization"));
   private final BooleanSetting workWithTotem = new BooleanSetting(EncryptedString.of("Work With Totem"), false);
   private final BooleanSetting workWithCrystal = new BooleanSetting(EncryptedString.of("Work With Crystal"), false);
   private final BooleanSetting swordSwap = new BooleanSetting(EncryptedString.of("Sword Swap"), true);
   private final NumberSetting tapGuard = new NumberSetting(EncryptedString.of("D-Tap Guard"), 0.0, 5.0, 2.0, 0.1)
      .setDescription(EncryptedString.of("Seconds after your last crystal in which a right click with the sword puts down no new obsidian, only a crystal on obsidian that is there. Hit him with the sword and the next one works at once. 0 is off"));
   private int placeClock = 0;
   private int switchClock = 0;
   private int legitRetries = 0;
   private int legitWait = 0;
   private int legitSwitchWait = 0;
   private boolean active;
   private boolean crystalling;
   private boolean crystalSelected;
   /** This tick the item was used already; the game must not do it again for the same click. */
   private boolean used;
   /** The obsidian of this round and how many ticks ago it went down. */
   private class_2338 placed;
   private int sincePlaced;
   private class_2338 aimed;
   private int slotPicks;
   /** He picked another slot himself in the middle of it: no more obsidian and no slot changes until he takes the sword again. */
   private boolean left;
   /** Ticks since the last obsidian or crystal, and whether he has hit somebody with the sword after it. */
   private int sinceTap = 1000;
   private boolean struck;
   /** This click came in the middle of a double tap: no obsidian for as long as it is held. */
   private boolean guarded;
   private static final int NEXT_OBSIDIAN = 4;
   private static final int REFUSED = 2;

   public AutoHitCrystal() {
      super(EncryptedString.of("Hit Crystal"), EncryptedString.of("Hit-crystals for you: Legit and No Air Place are built in. It leaves bedrock alone"), -1, Category.COMBAT);
      this.addSettings(
         new Setting[]{
            this.activateKey,
            this.checkPlace,
            this.switchDelay,
            this.switchChance,
            this.placeDelay,
            this.placeChance,
            this.workWithTotem,
            this.workWithCrystal,
            this.swordSwap,
            this.tapGuard
         }
      );
   }

   @Override
   public void onEnable() {
      // Before Crystal Macro, so that one finds the crystal in the hand in the same tick.
      this.eventManager.add(TickListener.class, this, 10);
      this.eventManager.add(ItemUseListener.class, this);
      this.eventManager.add(AttackListener.class, this);
      this.reset();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(ItemUseListener.class, this);
      this.eventManager.remove(AttackListener.class, this);
      super.onDisable();
   }

   @Override
   public void onTick() {
      this.used = false;
      int var1 = MathUtils.randomInt(1, 100);
      this.sincePlaced++;
      this.sinceTap++;
      if (this.mc.field_1755 != null) {
         this.reset();
      } else {
         if (KeyUtils.isKeyPressed(this.activateKey.getKey())) {
            if (!this.active && SlotGuard.moving()) {
               // The key of another slot was pressed in this very tick: the sword still in his hand is not a wish for obsidian.
               return;
            }

            if (!this.active && this.mc.field_1724.method_24518(class_1802.field_8301)) {
               // Crystals he puts down himself or with Crystal Macro belong to the double tap too.
               this.tapped();
            }

            // Where the crosshair is in this very tick: the last picture may still show the ground without the obsidian.
            this.mc.field_1773.method_3190(1.0F);
            if (this.mc.field_1765 instanceof class_3965 on && on.method_17783() == class_240.field_1332 && BlockUtils.isBlock(on.method_17777(), class_2246.field_9987)) {
               // Bedrock is left alone: no obsidian on it and no crystal.
               this.aimed = null;
               // Nor may the held button put the crystal of this round there.
               this.used = this.active && !this.left;
               return;
            }

            if (this.mc.field_1765 instanceof class_3965 var2
               && this.mc.field_1765.method_17783() == class_240.field_1332
               && !this.active
               && !BlockUtils.canPlaceBlockClient(var2.method_17777())
               && this.checkPlace.getValue()) {
               return;
            }

            if (this.active && this.slotPicks != SlotGuard.picks()) {
               this.slotPicks = SlotGuard.picks();
               this.left = true;
            } else if (this.left && Mc.isSword(this.mc.field_1724.method_6047().method_7909())) {
               this.reset();
            }

            class_1799 var6;
            if (!Mc.isSword((var6 = this.mc.field_1724.method_6047()).method_7909())
               && (!this.workWithTotem.getValue() || !var6.method_31574(class_1802.field_8288))
               && (!this.workWithCrystal.getValue() || !var6.method_31574(class_1802.field_8301))
               && !this.active) {
               return;
            }

            class_239 var7 = this.mc.field_1765;
            if (var7 instanceof class_3965 var4 && !this.active && this.swordSwap.getValue() && this.mc.field_1765.method_17783() == class_240.field_1332) {
               class_2248 var5 = this.mc.field_1687.method_8320(var4.method_17777()).method_26204();
               this.crystalling = var5 == class_2246.field_10540;
            }

            if (!this.active) {
               this.active = true;
               this.guarded = Mc.isSword(var6.method_7909()) && !this.struck && this.sinceTap < this.tapGuard.getValueFloat() * 20.0F;
               this.slotPicks = SlotGuard.picks();
               AutoCrystal macro = macro();
               if (!macro.isEnabled()) {
                  macro.fresh();
               }
            }

            this.legitTick(var7);
            this.aimed = var7 instanceof class_3965 hit ? hit.method_17777() : null;
         } else {
            this.reset();
         }
      }
   }

   private void legitTick(class_239 var1) {
      if (this.crystalling && var1 instanceof class_3966 on && on.method_17782() instanceof class_1511) {
         // The crystal stands and the crosshair is on it: this is the moment to hit.
         this.crystal();
         return;
      }

      if (this.guarded && !(var1 instanceof class_3965 on && on.method_17783() == class_240.field_1332 && BlockUtils.isBlock(on.method_17777(), class_2246.field_10540))) {
         return;
      }

      class_3965 var2 = var1 instanceof class_3965 ? (class_3965)var1 : null;
      if (var2 != null) {
         if (this.mc.field_1765.method_17783() != class_240.field_1332) {
            if (this.mc.field_1765.method_17783() != class_240.field_1333) {
               return;
            }

            this.legitRetries = 0;
            this.legitWait = 0;
            this.legitSwitchWait = 0;
            this.crystalling = true;
         } else {
            if (!BlockUtils.isBlock(var2.method_17777(), class_2246.field_10540)) {
               if (BlockUtils.isBlock(var2.method_17777(), class_2246.field_23152) && BlockUtils.isAnchorCharged(var2.method_17777())) {
                  return;
               }

               if (!this.canPlaceObsidian(var2)) {
                  return;
               }

               if (this.left || !this.isNextDue(var2.method_17777())) {
                  return;
               }

               if (this.legitRetries >= 4 + this.switchDelay.getValueInt()) {
                  return;
               }

               if (!this.mc.field_1724.method_24518(class_1802.field_8281)) {
                  this.legitRetries = 0;
                  this.legitWait = 0;
                  this.legitSwitchWait = 0;
                  this.mc.field_1690.field_1904.method_23481(false);
                  if (MathUtils.randomInt(1, 101) <= this.switchChance.getValueInt()) {
                     InventoryUtils.selectItemFromHotbar(class_1802.field_8281);
                  }

                  // Without a delay the block goes down in the tick the slot key is pressed.
                  if (this.placeDelay.getValueInt() > 0 || !this.mc.field_1724.method_24518(class_1802.field_8281)) {
                     return;
                  }
               }

               if (this.legitWait == 0) {
                  this.legitWait = wait(this.placeDelay);
               }

               if (--this.legitWait > 0) {
                  return;
               }

               if (MathUtils.randomInt(1, 101) > this.placeChance.getValueInt()) {
                  return;
               }

               this.legitRetries++;
               MouseSimulation.mouseClick(1);
               WorldUtils.placeBlock(var2, true);
               this.used = true;
               this.crystalling = true;
               this.placed = this.spot(var2);
               this.sincePlaced = 0;
               this.tapped();
               return;
            }

            this.legitRetries = 0;
            this.legitWait = 0;
            this.legitSwitchWait = 0;
            this.crystalling = true;
         }

         this.crystal();
      }
   }

   private void tapped() {
      this.sinceTap = 0;
      this.struck = false;
   }

   private static AutoCrystal macro() {
      return FrTlean.INSTANCE.getModuleManager().getModule(AutoCrystal.class);
   }

   /** Takes the crystal, then places or hits it, whichever the crosshair asks for. */
   private void crystal() {
      if (!this.left && !this.mc.field_1724.method_24518(class_1802.field_8301)) {
         if (this.legitSwitchWait == 0) {
            this.legitSwitchWait = wait(this.switchDelay);
         }

         if (--this.legitSwitchWait <= 0 && MathUtils.randomInt(1, 101) <= this.switchChance.getValueInt()) {
            this.crystalSelected = InventoryUtils.selectItemFromHotbar(class_1802.field_8301);
         }
      }

      if (this.mc.field_1724.method_24518(class_1802.field_8301)) {
         this.tapped();
         AutoCrystal macro = macro();
         if (!macro.isEnabled()) {
            this.used = true;
            macro.drive();
         }
      }
   }

   /** On which tick from now it happens; 1 is this one. */
   private static int wait(NumberSetting delay) {
      return MathUtils.randomInt(1, 2 + delay.getValueInt());
   }

   @Override
   public void onItemUse(ItemUseListener.ItemUseEvent var1) {
      if (this.used) {
         var1.cancel();
         return;
      }

      class_1799 var2 = this.mc.field_1724.method_6047();
      if (this.active && !this.left && var2.method_31574(class_1802.field_8281) && this.mc.field_1755 == null) {
         // Every obsidian of a round is placed above; the held button would add its own.
         var1.cancel();
         return;
      }

      if ((var2.method_31574(class_1802.field_8301) || var2.method_31574(class_1802.field_8281))
         && !this.active
         && !this.mc.field_1690.field_1904.method_1434()
         && !MouseSimulation.isMouseButtonPressed(1)) {
         var1.cancel();
      }
   }

   /** One obsidian for each crystal: the next one waits until he has moved on to another spot and stays there, or the server refused this one. */
   private boolean isNextDue(class_2338 looking) {
      return this.placed == null
         || (BlockUtils.isBlock(this.placed, class_2246.field_10540) ? this.sincePlaced >= NEXT_OBSIDIAN && looking.equals(this.aimed) : this.sincePlaced >= REFUSED);
   }

   private class_2338 spot(class_3965 hit) {
      return this.mc.field_1687.method_8320(hit.method_17777()).method_45474() ? hit.method_17777() : hit.method_17777().method_10084();
   }

   /** Whether somebody stands where the block would go. */
   private boolean isTaken(class_2338 spot) {
      return this.mc.field_1687.method_8335(null, new class_238(spot)).stream().anyMatch(entity -> entity.field_23807 && !entity.method_31481());
   }

   private boolean canPlaceObsidian(class_3965 var1) {
      if (var1 != null && var1.method_17783() == class_240.field_1332) {
         class_2338 var2 = var1.method_17777();
         return !this.isTaken(this.spot(var1)) && (this.mc.field_1687.method_8320(var2).method_45474()
            ? !this.mc.field_1687.method_8320(var2.method_10069(0, -1, 0)).method_45474()
            : var1.method_17780() == class_2350.field_11036 && this.mc.field_1687.method_8320(var2.method_10069(0, 1, 0)).method_45474());
      } else {
         return false;
      }
   }

   public void reset() {
      this.placeClock = this.placeDelay.getValueInt();
      this.switchClock = this.switchDelay.getValueInt();
      this.legitRetries = 0;
      this.legitWait = 0;
      this.legitSwitchWait = 0;
      this.active = false;
      this.crystalling = false;
      this.crystalSelected = false;
      this.placed = null;
      this.aimed = null;
      this.left = false;
      this.guarded = false;
   }

   @Override
   public void onAttack(AttackListener.AttackEvent var1) {
      class_1799 var2 = this.mc.field_1724.method_6047();
      if (var2.method_31574(class_1802.field_8301) && !this.active && !this.mc.field_1690.field_1886.method_1434() && !MouseSimulation.isMouseButtonPressed(0)) {
         var1.cancel();
      } else if (this.mc.field_1765 instanceof class_3966 on) {
         if (on.method_17782() instanceof class_1511) {
            this.tapped();
         } else if (on.method_17782() instanceof class_1309 && Mc.isSword(var2.method_7909())) {
            this.struck = true;
         }
      }
   }
}
