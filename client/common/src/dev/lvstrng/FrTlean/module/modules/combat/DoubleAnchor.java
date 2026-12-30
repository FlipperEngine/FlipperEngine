package dev.lvstrng.FrTlean.module.modules.combat;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.ButtonListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.KeybindSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.BlockUtils;
import dev.lvstrng.FrTlean.utils.DamageUtils;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Have;
import dev.lvstrng.FrTlean.utils.InventoryUtils;
import dev.lvstrng.FrTlean.utils.Press;
import dev.lvstrng.FrTlean.utils.SlotGuard;
import dev.lvstrng.FrTlean.utils.TickDelay;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import flipperv2.rt.Mc;
import net.minecraft.class_1792;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_239.class_240;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_3965;
import org.lwjgl.glfw.GLFW;

/**
 * One key press, two respawn anchors in the same block: place, charge, blow, and all of it again.
 *
 * <p>The second anchor needs nothing to stand on. A click on a block names the place of that block, and once the first anchor is gone the server finds air
 * there, which an anchor may replace. So the second one goes into the very place of the first, over a crater or in the middle of the air. The game itself
 * hears of the blast a moment later and still shows the first anchor, which is why every click after the first names the place and not the crosshair.
 *
 * <p>Like Anchor Macro it only works on what the player looks at. While he looks elsewhere it waits, and it goes on once he looks back.
 */
public final class DoubleAnchor extends Module implements TickListener, ButtonListener {
   private static final int PLACE = 0;
   private static final int CHARGE = 1;
   private static final int BLOW = 2;
   private static final int ROUND = 3;
   private static final int LAST = 2 * ROUND;
   /** Ticks it waits for a totem before it gives up. */
   private static final int PATIENCE = 20;
   /** Ticks it waits for him to look back before it gives up. */
   private static final int AWAY = 40;
   private final KeybindSetting activateKey = new KeybindSetting(EncryptedString.of("Activate Key"), GLFW.GLFW_KEY_R, false)
      .setDescription(EncryptedString.of("Each press does both anchors where you look. Look away and it waits, for up to two seconds. On right click it only starts with an anchor in your hand"));
   private final NumberSetting delay = new NumberSetting(EncryptedString.of("Delay"), 0.0, 10.0, 1.0, 0.1)
      .setDescription(EncryptedString.of("Ticks between the steps of the first anchor. Decimals count: 1 = one tick (50ms), 0 = everything at once"));
   private final NumberSetting explodeSlot = new NumberSetting(EncryptedString.of("Explode Slot"), 1.0, 9.0, 1.0, 1.0)
      .setDescription(EncryptedString.of("The slot it blows both anchors up with. Anything but glowstone"));
   private final BooleanSetting noSuicide = new BooleanSetting(EncryptedString.of("No Suicide"), true)
      .setDescription(EncryptedString.of("Holds a blast that would kill you while there is no totem in your off hand, for up to a second, then stops"));
   private final BooleanSetting fullDamage = new BooleanSetting(EncryptedString.of("Full Damage"), true)
      .setDescription(
         EncryptedString.of(
            "The game shields everybody for half a second after a hit. On: the second anchor is ready at once and goes off when that is over, or earlier if you are pushed out of reach. Off: it goes off at once and hardly hurts who was hit already"
         )
      );
   private final NumberSetting secondDelay = new NumberSetting(EncryptedString.of("Second Delay"), 0.0, 20.0, 5.0, 0.1)
      .setDescription(EncryptedString.of("Ticks before each step of the second anchor, so it comes slower than the first. The same as Delay = both equally fast"));
   /** Of the 20 ticks a hit is remembered the first 10 shield, and one more for a server that runs a little behind. */
   private static final int SHIELDED = 11;
   private final TickDelay pace = new TickDelay(this.delay::getValue);
   private final TickDelay secondPace = new TickDelay(this.secondDelay::getValue);
   private volatile boolean wanted;
   /** The step that comes next, -1 while nothing happens. */
   private int step = -1;
   private int clock;
   private int waited;
   private int away;
   private int sinceBlast;
   private int slotChanges;
   private class_3965 aimed;
   private class_2338 place;

   public DoubleAnchor() {
      super(
         EncryptedString.of("Double Anchor"),
         EncryptedString.of("Press the Activate Key: it places an anchor, charges and blows it, then does the same again in the same block, even in the air. Switches itself off when you have no anchor left"),
         -1,
         Category.COMBAT
      );
      this.addSettings(new Setting[]{this.activateKey, this.delay, this.explodeSlot, this.noSuicide, this.fullDamage, this.secondDelay});
   }

   @Override
   public void onEnable() {
      this.stop();
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(ButtonListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(ButtonListener.class, this);
      this.stop();
      super.onDisable();
   }

   /** The other anchor modules keep their hands off meanwhile, unless he looks elsewhere. */
   static boolean isBusy() {
      DoubleAnchor module = FrTlean.INSTANCE.getModuleManager().getModule(DoubleAnchor.class);
      return module.step >= 0 && module.isLookedAt();
   }

   private void stop() {
      this.step = -1;
      this.clock = 0;
      this.waited = 0;
      this.away = 0;
      this.wanted = false;
      this.aimed = null;
      this.place = null;
   }

   private void stop(String why) {
      this.stop();
      this.mc.field_1724.method_7353(class_2561.method_43470("Double Anchor: " + why), true);
   }

   @Override
   public void onButtonPress(ButtonListener.ButtonEvent event) {
      if (Press.synthetic || event.action != 1 || event.button != this.activateKey.getKey() || this.mc.field_1755 != null) {
         return;
      }

      if (!Have.item(class_1802.field_23141) && !this.onAnchor()) {
         // Not one anchor left: it switches itself off without a word.
         this.setEnabled(false);
         return;
      }

      if (Have.item(class_1802.field_8801)) {
         this.wanted = true;
      }
   }

   /** One that stands there already can be the first of the two. */
   private boolean onAnchor() {
      return this.mc.field_1765 instanceof class_3965 hit && hit.method_17783() == class_240.field_1332 && BlockUtils.isBlock(hit.method_17777(), class_2246.field_23152);
   }

   @Override
   public void onTick() {
      if (this.mc.field_1724 == null || this.mc.field_1687 == null || this.mc.field_1755 != null || !this.mc.field_1724.method_5805()) {
         this.stop();
         return;
      }

      if (this.clock > 0) {
         this.clock--;
      }

      this.sinceBlast++;

      boolean pressed = this.wanted;
      this.wanted = false;
      if (this.step >= 0 && this.slotChanges != SlotGuard.changes()) {
         // He picked a slot himself, so he wants something else now.
         this.stop();
      }

      if (this.step >= 0 && !this.isLookedAt()) {
         if (!pressed) {
            if (++this.away > AWAY) {
               this.stop();
            }

            return;
         }

         // A press while he looks elsewhere means the place he looks at now.
         this.stop();
      }

      this.away = 0;
      if (this.step < 0) {
         if (!pressed) {
            return;
         }

         this.begin();
      }

      if (this.step >= 0 && this.activateKey.getKey() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
         this.mc.field_1690.field_1904.method_23481(false);

         while (this.mc.field_1690.field_1904.method_1436()) {
         }
      }

      while (this.step >= 0 && this.clock == 0 && this.act()) {
         this.step = this.step + 1 == LAST ? -1 : this.step + 1;
         this.clock = (this.step < ROUND ? this.pace : this.secondPace).next();
      }
   }

   private void begin() {
      if (this.activateKey.getKey() == GLFW.GLFW_MOUSE_BUTTON_RIGHT && !this.mc.field_1724.method_6047().method_31574(class_1802.field_23141)) {
         return;
      }

      if (this.mc.field_1687.method_27983() == class_1937.field_25180) {
         this.stop("anchors do not explode in the Nether");
      } else if (!(this.mc.field_1765 instanceof class_3965 hit) || hit.method_17783() != class_240.field_1332) {
         this.stop();
      } else if (slotOf(class_1802.field_8801) < 0) {
         this.stop("no glowstone in your hotbar");
      } else if (this.mc.field_1724.method_31548().method_5438(this.explodeSlot.getValueInt() - 1).method_31574(class_1802.field_8801)) {
         this.stop("the Explode Slot holds glowstone, choose another one");
      } else {
         class_2338 at = hit.method_17777();
         if (BlockUtils.isBlock(at, class_2246.field_23152)) {
            // An anchor stands there already: it is the first one.
            this.place = at;
            this.step = BlockUtils.isAnchorCharged(at) ? BLOW : CHARGE;
         } else if (slotOf(class_1802.field_23141) < 0) {
            this.stop();
            return;
         } else {
            this.place = this.mc.field_1687.method_8320(at).method_45474() ? at : at.method_10081(Mc.normal(hit.method_17780()));
            this.step = PLACE;
         }

         this.aimed = hit;
         this.clock = 0;
         this.waited = 0;
         this.slotChanges = SlotGuard.changes();
      }
   }

   /** Does the step that is due. @return whether it is done; otherwise it is tried again in the next tick, or everything has stopped */
   private boolean act() {
      class_243 eyes = this.mc.field_1724.method_33571();
      if (!this.reaches(eyes)) {
         this.stop();
         return false;
      }

      switch (this.step % ROUND) {
         case PLACE -> {
            if (!this.take(class_1802.field_23141)) {
               this.stop();
               return false;
            }

            if (this.step == PLACE) {
               WorldUtils.placeBlock(this.aimed, true);
               if (!BlockUtils.isBlock(this.place, class_2246.field_23152)) {
                  this.stop();
                  return false;
               }
            } else {
               this.use();
            }
         }
         case CHARGE -> {
            if (!this.take(class_1802.field_8801)) {
               this.stop("out of glowstone");
               return false;
            }

            this.use();
         }
         default -> {
            if (this.step > ROUND && this.fullDamage.getValue() && this.sinceBlast < SHIELDED && this.reaches(eyes.method_1019(this.mc.field_1724.method_18798()))) {
               return false;
            }

            int slot = this.explodeSlot.getValueInt() - 1;
            if (this.noSuicide.getValue() && DamageUtils.killsMe(class_243.method_24953(this.place), true, slot)) {
               if (++this.waited > PATIENCE) {
                  this.stop("it would kill you");
               }

               return false;
            }

            this.waited = 0;
            this.sinceBlast = 0;
            InventoryUtils.setInvSlot(slot);
            this.use();
         }
      }

      return true;
   }

   /**
    * Whether the crosshair is on the place of the anchor, with nothing in front of it. After the first blast there may be only air, so this follows his look
    * through the place itself instead of asking which block the crosshair found.
    */
   private boolean isLookedAt() {
      if (this.mc.field_1724 == null || this.place == null) {
         return false;
      }

      class_243 eyes = this.mc.field_1724.method_33571();
      class_238 box = new class_238(this.place);
      if (box.method_1006(eyes)) {
         return true;
      }

      class_243 end = eyes.method_1019(this.mc.field_1724.method_5828(1.0F).method_1021(this.mc.field_1724.method_55754() + 1.0));
      class_243 entry = box.method_992(eyes, end).orElse(null);
      if (entry == null) {
         return false;
      }

      class_239 hit = this.mc.field_1765;
      return hit == null
         || hit.method_17783() == class_240.field_1333
         || hit instanceof class_3965 block && block.method_17777().equals(this.place)
         || hit.method_17784().method_1022(eyes) > entry.method_1022(eyes) - 0.05;
   }

   /** As the server measures it: from the eyes to the nearest point of the block, and one block more than the usual reach. */
   private boolean reaches(class_243 eyes) {
      double x = gap(eyes.field_1352, this.place.method_10263());
      double y = gap(eyes.field_1351, this.place.method_10264());
      double z = gap(eyes.field_1350, this.place.method_10260());
      double reach = this.mc.field_1724.method_55754() + 1.0;
      return x * x + y * y + z * z < reach * reach;
   }

   private static double gap(double eye, int block) {
      return Math.max(0.0, Math.max(block - eye, eye - block - 1.0));
   }

   private boolean take(class_1792 item) {
      int slot = slotOf(item);
      if (slot >= 0) {
         InventoryUtils.setInvSlot(slot);
      }

      return slot >= 0;
   }

   private static int slotOf(class_1792 item) {
      int now = Mc.slot(FrTlean.mc.field_1724.method_31548());

      for (int i = 0; i < 9; i++) {
         int slot = (now + i) % 9;
         if (FrTlean.mc.field_1724.method_31548().method_5438(slot).method_31574(item)) {
            return slot;
         }
      }

      return -1;
   }

   private void use() {
      Mc.withoutSneaking(() -> WorldUtils.placeBlock(new class_3965(class_243.method_24953(this.place), class_2350.field_11036, this.place, false), true));
   }
}
