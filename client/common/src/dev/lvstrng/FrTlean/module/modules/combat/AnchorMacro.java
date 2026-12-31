package dev.lvstrng.FrTlean.module.modules.combat;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.event.events.GameRenderListener;
import dev.lvstrng.FrTlean.event.events.ItemUseListener;
import dev.lvstrng.FrTlean.event.events.ItemUsedListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.mixin.MinecraftClientAccessor$B;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.BlockUtils;
import dev.lvstrng.FrTlean.utils.DamageUtils;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Human;
import dev.lvstrng.FrTlean.utils.InventoryUtils;
import dev.lvstrng.FrTlean.utils.MathUtils;
import dev.lvstrng.FrTlean.utils.MouseSimulation;
import dev.lvstrng.FrTlean.utils.Press;
import dev.lvstrng.FrTlean.utils.RenderUtils;
import dev.lvstrng.FrTlean.utils.Utils;
import dev.lvstrng.FrTlean.utils.SlotGuard;
import dev.lvstrng.FrTlean.utils.TickDelay;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.class_1802;
import net.minecraft.class_1819;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_3965;
import net.minecraft.class_9334;
import net.minecraft.class_239.class_240;
import org.lwjgl.glfw.GLFW;

public final class AnchorMacro extends Module implements TickListener, ItemUseListener, ItemUsedListener, GameRenderListener {
   private final BooleanSetting whileUse = new BooleanSetting(EncryptedString.of("While Use"), true)
      .setDescription(EncryptedString.of("If it should trigger while eating/using shield"));
   private final BooleanSetting stopOnKill = new BooleanSetting(EncryptedString.of("Stop on Kill"), false)
      .setDescription(EncryptedString.of("Doesn't anchor if body nearby"));
   private final NumberSetting switchDelay = new NumberSetting(EncryptedString.of("Switch Delay"), 0.0, 20.0, 0.0, 0.1)
      .setDescription(EncryptedString.of("Ticks before each slot change. Decimals count: 1 = one tick (50ms), 0.1 = 5ms on average"));
   private final NumberSetting switchChance = new NumberSetting(EncryptedString.of("Switch Chance"), 0.0, 100.0, 100.0, 1.0);
   private final NumberSetting placeChance = new NumberSetting(EncryptedString.of("Place Chance"), 0.0, 100.0, 100.0, 1.0)
      .setDescription(EncryptedString.of("Randomization"));
   private final NumberSetting glowstoneDelay = new NumberSetting(EncryptedString.of("Glowstone Delay"), 0.0, 20.0, 0.0, 0.1)
      .setDescription(EncryptedString.of("Ticks before the glowstone. Decimals count: 1 = one tick (50ms), 0.1 = 5ms on average"));
   private final NumberSetting chargeWait = new NumberSetting(EncryptedString.of("Charge Wait"), 0.0, 200.0, 40.0, 1.0)
      .setDescription(
         EncryptedString.of(
            "Ticks it waits after the glowstone for the anchor to charge up before it detonates anyway. Vanilla anchors only charge in the Nether, so in the Overworld this is what stops it waiting forever"
         )
      );
   private final NumberSetting glowstoneChance = new NumberSetting(EncryptedString.of("Glowstone Chance"), 0.0, 100.0, 100.0, 1.0);
   private final NumberSetting explodeDelay = new NumberSetting(EncryptedString.of("Explode Delay"), 0.0, 20.0, 0.0, 0.1)
      .setDescription(EncryptedString.of("Ticks before the blow. Decimals count: 1 = one tick (50ms), 0.1 = 5ms on average"));
   private final NumberSetting explodeChance = new NumberSetting(EncryptedString.of("Explode Chance"), 0.0, 100.0, 100.0, 1.0);
   private final NumberSetting glowstoneSlot = new NumberSetting(EncryptedString.of("Glowstone Slot"), 0.0, 9.0, 0.0, 1.0)
      .setDescription(EncryptedString.of("The slot it charges the anchor from, 0 = find the glowstone in the hotbar automatically"));
   private final NumberSetting explodeSlot = new NumberSetting(EncryptedString.of("Explode Slot"), 1.0, 9.0, 1.0, 1.0)
      .setDescription(EncryptedString.of("The slot it right clicks to blow the anchor up"));
   private final BooleanSetting onlyOwn = new BooleanSetting(EncryptedString.of("Only Own"), true)
      .setDescription(EncryptedString.of("Only detonate respawn anchors that YOU placed, never the ones an enemy placed"));
   private final BooleanSetting onlyCharge = new BooleanSetting(EncryptedString.of("Only Charge"), false);
   private static final int INSTANT = 20;
   private static final int FASTEST = 25;
   private final NumberSetting speed = new NumberSetting(EncryptedString.of("Speed"), 1.0, FASTEST, INSTANT, 0.1)
      .setDescription(
         EncryptedString.of(
            "25 = charged and blown up in the same tick you place it. 20 = one tick (50ms) after you place it; in between, some go off at once. Each step below 20 adds half a tick (25ms) to every hotbar step: 18 = 1 tick, 16 = 2 ticks, 1 = slowest"
         )
      );
   private final BooleanSetting blockOutline = new BooleanSetting(EncryptedString.of("Block Outline"), true)
      .setDescription(EncryptedString.of("Renders an outline around the anchor you're looking at"));
   private final NumberSetting outlineAlpha = new NumberSetting(EncryptedString.of("Outline Alpha"), 0.0, 255.0, 150.0, 1.0);
   private final BooleanSetting noSuicide = new BooleanSetting(EncryptedString.of("No Suicide"), true)
      .setDescription(EncryptedString.of("Leaves the anchor alone while the blast would kill you and there is no totem in your off hand. It goes on once you hold one"));
   private static final int SETTLE_TICKS = 3;
   private final TickDelay switchWait = new TickDelay(this.switchDelay::getValue);
   private final TickDelay glowstoneStep = new TickDelay(() -> this.stepTicks() + this.glowstoneDelay.getValue());
   private final TickDelay explodeStep = new TickDelay(() -> this.stepTicks() + this.explodeDelay.getValue());
   private int glowstoneClock = 0;
   private int explodeClock = 0;
   private int chargeClock = 0;
   private Object lastWorld = null;
   private final Set<class_2338> ownedAnchors = new HashSet<>();
   private final Set<class_2338> glowstonedAnchors = new HashSet<>();
   private int dwell = -1;
   private int explodeDwell;
   /** The anchor this right click is placing. */
   private class_2338 placing;
   /** The slot the last anchor was blown up with, -1 once the player uses it for something else. */
   private int blownSlot = -1;
   private int blownClicks;
   private int blownTicks;
   private static final int COVER_TICKS = 20;
   /** The anchor he just placed, while his next block may be the glowstone in front of it. */
   private class_2338 uncovered;
   private int uncoveredTicks;
   private int uncoveredPicks;

   public AnchorMacro() {
      super(
         EncryptedString.of("Anchor Macro"),
         EncryptedString.of("Charges and blows up your respawn anchors with real clicks and hotbar presses. The Speed bar sets how fast. With Safe Anchor on as well, sneak while you place one to make it a safe one"),
         -1,
         Category.COMBAT
      );
      this.addSettings(
         new Setting[]{
            this.speed,
            this.whileUse,
            this.stopOnKill,
            this.placeChance,
            this.switchDelay,
            this.switchChance,
            this.glowstoneDelay,
            this.glowstoneChance,
            this.glowstoneSlot,
            this.chargeWait,
            this.explodeDelay,
            this.explodeChance,
            this.explodeSlot,
            this.onlyOwn,
            this.onlyCharge,
            this.blockOutline,
            this.outlineAlpha,
            this.noSuicide
         }
      );
   }

   @Override
   public void onEnable() {
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(ItemUseListener.class, this);
      this.eventManager.add(ItemUsedListener.class, this);
      this.eventManager.add(GameRenderListener.class, this);
      this.switchWait.reset();
      this.glowstoneClock = 0;
      this.explodeClock = 0;
      this.chargeClock = 0;
      this.dwell = -1;
      this.blownSlot = -1;
      this.uncovered = null;
      this.lastWorld = null;
      this.glowstonedAnchors.clear();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(ItemUseListener.class, this);
      this.eventManager.remove(ItemUsedListener.class, this);
      this.eventManager.remove(GameRenderListener.class, this);
      this.chargeClock = 0;
      super.onDisable();
   }

   @Override
   public void onGameRender(GameRenderListener.GameRenderEvent var1) {
      if (this.blockOutline.getValue()) {
         class_239 var2 = this.mc.field_1765;
         class_3965 var3;
         if (this.mc.field_1765 instanceof class_3965
            && BlockUtils.isBlock((var3 = (class_3965)var2).method_17777(), class_2246.field_23152)
            && !FrTlean.INSTANCE.getModuleManager().getModule(SafeAnchor.class).owns(var3.method_17777())) {
            RenderUtils.renderBlockOutline(var1.matrices, var3.method_17777(), Utils.getMainColor(this.outlineAlpha.getValueInt(), 2));
         }
      }
   }

   private int glowstoneSlot() {
      if (this.mc.field_1724.method_6047().method_31574(class_1802.field_8801)) {
         return Mc.slot(this.mc.field_1724.method_31548());
      } else {
         int var1 = this.glowstoneSlot.getValueInt();
         if (var1 > 0 && var1 <= 9 && this.mc.field_1724.method_31548().method_5438(var1 - 1).method_7909() == class_1802.field_8801) {
            return var1 - 1;
         } else {
            for (int var2 = 0; var2 < 9; var2++) {
               if (this.mc.field_1724.method_31548().method_5438(var2).method_7909() == class_1802.field_8801) {
                  return var2;
               }
            }

            return -1;
         }
      }
   }

   private int detonateSlot() {
      // With both anchor modules on there is one explode slot, the one from Safe Anchor.
      SafeAnchor safe = FrTlean.INSTANCE.getModuleManager().getModule(SafeAnchor.class);
      int var1 = (safe.isEnabled() ? safe.explodeSlot() : this.explodeSlot.getValueInt()) - 1;
      return var1 >= 0 && var1 <= 8 ? var1 : -1;
   }

   private void selectGlowstone() {
      int var1 = this.glowstoneSlot();
      if (var1 != -1) {
         InventoryUtils.setInvSlot(var1);
      }
   }

   private void selectDetonate(int var1) {
      InventoryUtils.setInvSlot(var1);
   }

   private boolean isInstant() {
      return this.speed.getValue() >= INSTANT;
   }

   /** Whether glowstone went into this anchor already, even if the server has not shown it yet. Safe Anchor asks before it charges. */
   boolean hasGlowstone(class_2338 anchor) {
      return this.isEnabled() && this.glowstonedAnchors.contains(anchor);
   }

   /** Safe Anchor passes on an anchor it charged but no longer looks after. */
   void takeOver(class_2338 anchor) {
      if (this.isEnabled()) {
         this.ownedAnchors.add(anchor);
         this.glowstonedAnchors.add(anchor);
      }
   }

   /** While Use and Stop on Kill; with both modules on they count for both. */
   boolean mayAct() {
      boolean using = this.mc.field_1724.method_6047().method_7909().method_57347().method_57832(class_9334.field_50075)
         || this.mc.field_1724.method_6047().method_7909() instanceof class_1819
         || this.mc.field_1724.method_6079().method_7909() instanceof class_1819
         || this.mc.field_1724.method_6079().method_7909().method_57347().method_57832(class_9334.field_50075);
      return (!using || GLFW.glfwGetMouseButton(this.mc.method_22683().method_4490(), 1) != 1 || this.whileUse.getValue())
         && (!this.stopOnKill.getValue() || !WorldUtils.isDeadBodyNearby());
   }

   double stepTicks() {
      return this.isInstant() ? 0.0 : (INSTANT - this.speed.getValue()) / 2.0 + Human.slipTicks(0.25);
   }

   private int glowstoneDwell() {
      if (this.dwell < 0) {
         this.dwell = this.glowstoneStep.next();
         this.explodeDwell = this.explodeStep.next();
      }

      return this.dwell;
   }

   private void click() {
      MouseSimulation.mouseClick(1);
      // The pause after every right click. Without it the game takes the held button for the player's and uses the anchor again.
      MinecraftClientAccessor$B.setItemUseCooldown(this.mc, 4);
   }

   private void pruneAnchors() {
      this.ownedAnchors.removeIf(var0 -> !BlockUtils.isBlock(var0, class_2246.field_23152));
      this.glowstonedAnchors.removeIf(var0 -> !BlockUtils.isBlock(var0, class_2246.field_23152));
   }

   private boolean readyToBlow(class_2338 var1) {
      if (BlockUtils.isAnchorCharged(var1)) {
         return true;
      } else if (!this.glowstonedAnchors.contains(var1)) {
         return false;
      } else if (this.isInstant()) {
         // The server handles the glowstone before the blow, so there is no need to see the charge first.
         return true;
      } else if (this.chargeClock < this.chargeWait.getValueInt()) {
         this.chargeClock++;
         return false;
      } else {
         return true;
      }
   }

   private void normalTick(class_3965 var1) {
      if (this.noSuicide.getValue()
         && !this.onlyCharge.getValue()
         && DamageUtils.killsMe(class_243.method_24953(var1.method_17777()), true, this.detonateSlot())) {
         return;
      }

      boolean charging = false;
      int var2 = MathUtils.randomInt(1, 100);
      if (BlockUtils.isAnchorNotCharged(var1.method_17777())
         && !this.glowstonedAnchors.contains(var1.method_17777())
         && (var2 = MathUtils.randomInt(1, 100)) <= this.placeChance.getValueInt()) {
         if (!this.mc.field_1724.method_6047().method_31574(class_1802.field_8801)) {
            if (!this.switchWait.ready()) {
               return;
            }

            var2 = MathUtils.randomInt(1, 100);
            if (var2 <= this.switchChance.getValueInt()) {
               this.switchWait.reset();
               this.selectGlowstone();
            }
         }

         if (this.mc.field_1724.method_6047().method_31574(class_1802.field_8801)) {
            if (this.glowstoneClock != this.glowstoneDwell()) {
               this.glowstoneClock++;
               return;
            }

            var2 = MathUtils.randomInt(1, 100);
            if (var2 <= this.glowstoneChance.getValueInt()) {
               this.glowstoneClock = 0;
               this.dwell = -1;
               this.click();
               Mc.withoutSneaking(() -> WorldUtils.placeBlock(var1, true));
               this.glowstonedAnchors.add(var1.method_17777());
               this.chargeClock = 0;
               charging = true;
            }
         }
      }

      if (this.readyToBlow(var1.method_17777())) {
         int var3 = this.detonateSlot();
         if (var3 == -1) {
            return;
         }

         if (Mc.slot(this.mc.field_1724.method_31548()) != var3) {
            if (!this.switchWait.ready()) {
               return;
            }

            if (var2 <= this.switchChance.getValueInt()) {
               this.switchWait.reset();
               this.selectDetonate(var3);
            }
         }

         if (Mc.slot(this.mc.field_1724.method_31548()) == var3) {
            if (this.explodeClock < this.explodeDwell) {
               this.explodeClock++;
               return;
            }

            var2 = MathUtils.randomInt(1, 100);
            if (var2 <= this.explodeChance.getValueInt()) {
               this.explodeClock = 0;
               if (!this.onlyCharge.getValue()) {
                  this.click();
                  if (charging) {
                     // Of two clicks in one tick the game would take the second for the player's own and use the anchor once more.
                     this.mc.field_1690.field_1904.method_1436();
                  }

                  Mc.withoutSneaking(() -> WorldUtils.placeBlock(var1, true));
                  this.blownSlot = var3;
                  this.blownClicks = SlotGuard.clicks();
                  this.blownTicks = SETTLE_TICKS;
                  this.uncovered = null;
                  this.ownedAnchors.remove(var1.method_17777());
                  this.glowstonedAnchors.remove(var1.method_17777());
                  this.chargeClock = 0;
               }
            }
         }
      }
   }

   @Override
   public void onTick() {
      if (this.blownTicks > 0) {
         this.blownTicks--;
      }

      if (this.uncoveredTicks > 0) {
         this.uncoveredTicks--;
      }

      this.act();
   }

   /** Above 20 it does not wait for the next tick. */
   @Override
   public void onItemUsed() {
      class_2338 placed = this.placing;
      this.placing = null;
      if (placed != null && BlockUtils.isAnchorNotCharged(placed) && Math.random() * (FASTEST - INSTANT) < this.speed.getValue() - INSTANT) {
         // What he looks at was worked out before the anchor stood there.
         this.mc.field_1773.method_3190(1.0F);
         if (this.mc.field_1765 instanceof class_3965 hit && hit.method_17777().equals(placed)) {
            this.act();
            if (this.glowstonedAnchors.contains(placed) || !this.ownedAnchors.contains(placed)) {
               Press.forget();
            }
         }
      }
   }

   /** The click that placed the anchor is still down: with the explode slot in his hand it would put a block into the crater. */
   private boolean isLeftover() {
      if (this.blownSlot >= 0
         && (Mc.slot(this.mc.field_1724.method_31548()) != this.blownSlot || this.blownTicks <= 0 && !(Press.mouseHeld(1) && this.blownClicks == SlotGuard.clicks()))) {
         this.blownSlot = -1;
      }

      return this.blownSlot >= 0;
   }

   /** With both anchor modules on: he placed an anchor and turned away from it, so this block is its cover and not a second anchor. */
   private void coverAnchor(class_2338 ground) {
      class_2338 last = this.uncovered;
      if (last == null || ground.equals(last)) {
         return;
      }

      this.uncovered = null;
      int hand = Mc.slot(this.mc.field_1724.method_31548());
      if (this.uncoveredTicks > 0
         && this.uncoveredPicks == SlotGuard.picks()
         && FrTlean.INSTANCE.getModuleManager().getModule(SafeAnchor.class).isEnabled()
         && BlockUtils.isBlock(last, class_2246.field_23152)
         && (this.mc.field_1724.method_6047().method_31574(class_1802.field_23141) || hand == this.detonateSlot())
         && !SlotGuard.yields()
         && !DoubleAnchor.isBusy()
         && this.mayAct()) {
         this.selectGlowstone();
      }
   }

   private void act() {
      if (this.mc.field_1755 == null && !SlotGuard.yields() && !DoubleAnchor.isBusy()) {
         if (this.mc.field_1687 != this.lastWorld) {
            this.lastWorld = this.mc.field_1687;
            this.ownedAnchors.clear();
            this.glowstonedAnchors.clear();
            this.chargeClock = 0;
         }

         this.pruneAnchors();
         if (Mc.slot(this.mc.field_1724.method_31548()) < 0 || Mc.slot(this.mc.field_1724.method_31548()) > 8) {
            Mc.setSlot(this.mc.field_1724.method_31548(), 0);
         }

         if (this.mayAct()) {
            class_3965 var2 = null;
            class_239 var3 = this.mc.field_1765;
            if (var3 instanceof class_3965 && BlockUtils.isBlock(((class_3965)var3).method_17777(), class_2246.field_23152)) {
               var2 = (class_3965)var3;
            }

            if (var2 == null) {
               this.dwell = -1;
               this.switchWait.reset();
               this.glowstoneClock = 0;
               this.explodeClock = 0;
            } else if (FrTlean.INSTANCE.getModuleManager().getModule(SafeAnchor.class).owns(var2.method_17777())) {
               this.glowstonedAnchors.remove(var2.method_17777());
            } else if (!this.onlyOwn.getValue() || this.ownedAnchors.contains(var2.method_17777())) {
               this.mc.field_1690.field_1904.method_23481(false);
               this.normalTick(var2);
            }
         }
      }
   }

   @Override
   public void onItemUse(ItemUseListener.ItemUseEvent var1) {
      this.placing = null;
      if (this.isLeftover()) {
         var1.cancel();
         return;
      }

      if (this.mc.field_1765 instanceof class_3965 var2 && var2.method_17783() == class_240.field_1332) {
         class_2338 var5 = var2.method_17777();
         this.coverAnchor(var5);
         if (this.mc.field_1724.method_6047().method_7909() == class_1802.field_23141) {
            this.placing = this.mc.field_1687.method_8320(var5).method_45474() ? var5 : var5.method_10081(Mc.normal(var2.method_17780()));
            this.ownedAnchors.add(this.placing);
            if (!this.mc.field_1724.method_5715()) {
               this.uncovered = this.placing;
               this.uncoveredTicks = COVER_TICKS;
               this.uncoveredPicks = SlotGuard.picks();
            }
         }
      }
   }
}
