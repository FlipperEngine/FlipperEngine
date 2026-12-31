package dev.lvstrng.FrTlean.module.modules.combat;

import dev.lvstrng.FrTlean.event.events.MouseMoveListener;
import dev.lvstrng.FrTlean.event.events.PacketReceiveListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.CtrlHold;
import dev.lvstrng.FrTlean.utils.CursorPull;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.FrameHook;
import dev.lvstrng.FrTlean.utils.Human;
import dev.lvstrng.FrTlean.utils.HumanCursor;
import dev.lvstrng.FrTlean.utils.InventoryUtils;
import dev.lvstrng.FrTlean.utils.Press;
import dev.lvstrng.FrTlean.utils.SlotGuard;
import flipperv2.rt.Mc;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1661;
import net.minecraft.class_1713;
import net.minecraft.class_1735;
import net.minecraft.class_1802;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2846;
import net.minecraft.class_2846.class_2847;
import net.minecraft.class_2663;
import net.minecraft.class_465;
import net.minecraft.class_490;
import org.lwjgl.glfw.GLFW;

/** Open the inventory and a totem goes into the off hand: at once, or carried there by the mouse. */
public final class AutoInventoryTotem extends Module implements TickListener, MouseMoveListener, PacketReceiveListener {
   private static final int OFF_HAND = 40;
   private static final int FIRST = 9;
   private static final int HOTBAR = 36;
   private static final Field LEFT = field("field_2776");
   private static final Field TOP = field("field_2800");
   private final BooleanSetting hotbarFirst = new BooleanSetting(EncryptedString.of("Hotbar First"), true)
      .setDescription(EncryptedString.of("Before you open the inventory, a totem from your hotbar goes into your empty off hand"));
   private final BooleanSetting fastSwitch = new BooleanSetting(EncryptedString.of("Fast Switch"), false)
      .setDescription(EncryptedString.of("When you hold no totem, opening the inventory also puts one in the Fast Switch Slot and selects it"));
   private final NumberSetting fastSwitchSlot = new NumberSetting(EncryptedString.of("Fast Switch Slot"), 1.0, 9.0, 1.0, 1.0)
      .setDescription(EncryptedString.of("The hotbar slot Fast Switch fills"));
   private final BooleanSetting mouseTotem = new BooleanSetting(EncryptedString.of("Mouse Totem"), false)
      .setDescription(EncryptedString.of("In the inventory your mouse moves to the nearest totem and puts it in the off hand, and with Fast Switch another one in that slot. Then the mouse is yours, until the next one pops"));
   private final BooleanSetting noBl = new BooleanSetting(EncryptedString.of("No BL"), false)
      .setDescription(EncryptedString.of("The best settings: turns Mouse Totem on and sets its time, mistakes, resistance and shake itself. Both totems are in after about a tenth of a second"));
   private final NumberSetting mouseTime = new NumberSetting(EncryptedString.of("Mouse Time"), 30.0, 1000.0, 65.0, 1.0)
      .setDescription(EncryptedString.of("Milliseconds until a totem is in, the second one takes half of it. Lower is faster"));
   private final NumberSetting mouseMistakes = new NumberSetting(EncryptedString.of("Mouse Mistakes"), 0.0, 100.0, 5.0, 1.0)
      .setDescription(EncryptedString.of("How often, in percent, it lands on a slot beside the totem first and then corrects itself. Never while a pop or low health makes it urgent"));
   private final NumberSetting mouseResistance = new NumberSetting(EncryptedString.of("Mouse Resistance"), 0.0, 100.0, 10.0, 1.0)
      .setDescription(EncryptedString.of("How far you have to move your mouse to take it back on the way; the totems go in all the same. 0 is at once, 100 is locked"));
   private final NumberSetting mouseShake = new NumberSetting(EncryptedString.of("Mouse Shake"), 0.0, 10.0, 1.5, 0.1)
      .setDescription(EncryptedString.of("How much the mouse trembles while it moves"));
   private final BooleanSetting smart = new BooleanSetting(EncryptedString.of("Smart"), true)
      .setDescription(EncryptedString.of("Knows when you do not want a totem: another item is in your off hand, you took the totem out, or you are sorting your inventory. When one pops it helps again"));
   private final BooleanSetting stayOpen = new BooleanSetting(EncryptedString.of("Wait For Totem"), true)
      .setDescription(EncryptedString.of("With Mouse Totem: after a pop your inventory cannot be closed until the totem is in your off hand, then it closes by itself"));
   private static final long POP_COUNTS = 5000L;
   /** The pop is reported a moment before the empty hand is. */
   private static final long POP_SHOWS = 300L;
   /** An inventory is never held open longer than this. */
   private static final long HOLDS = 3000L;
   /** Pops closer together than this, in milliseconds, are somebody spamming crystals. */
   private static final long SPAM = 1600L;
   private static AutoInventoryTotem instance;
   private final CursorPull pull = new CursorPull();
   private final Runnable frame = this::onFrame;
   private class_1735 target;
   private boolean inside;
   private int slotBefore = -1;
   private int swapWait;
   private int swapBack = -1;
   private int slotChanges;
   private double pace;
   /** When the totem goes in, wherever the mouse is by then. */
   private long due;
   /** He moved the mouse himself: it is not taken again until the inventory opens anew or a totem pops. */
   private boolean his;
   /** When the player's last totem popped; set by the network thread. */
   private volatile long popped;
   private long seenPop;
   private long lastPop;
   private int pops;
   /** The player clicks around in the inventory himself. */
   private boolean sorting;
   /** A mouse button that was already down when the inventory opened; that press belonged to the fight. */
   private boolean fighting;
   /** The player took the totem out of the off hand himself. */
   private boolean tookOut;
   private boolean hadTotem;
   private boolean opened;
   /** A totem popped, and none has come into the off hand since. */
   private boolean owed;
   private long openedAt;
   /** The player tried to close the inventory while it waited for the totem. */
   private boolean leaving;
   private boolean held;
   /** When the inventory closes by itself, or 0. */
   private long closeAt;
   private boolean closing;
   private long closedAt;

   public AutoInventoryTotem() {
      super(EncryptedString.of("Auto Inv Totem"), EncryptedString.of("Puts a totem in your off hand when you open your inventory"), -1, Category.COMBAT);
      this.addSettings(
         new Setting[]{
            this.noBl,
            this.hotbarFirst,
            this.fastSwitch,
            this.fastSwitchSlot,
            this.mouseTotem,
            this.mouseTime,
            this.mouseMistakes,
            this.mouseResistance,
            this.mouseShake,
            this.smart,
            this.stayOpen
         }
      );
      instance = this;
   }

   private static Field field(String name) {
      try {
         Field field = class_465.class.getDeclaredField(name);
         field.setAccessible(true);
         return field;
      } catch (NoSuchFieldException e) {
         throw new IllegalStateException(e);
      }
   }

   @Override
   public void onEnable() {
      this.inside = false;
      this.slotBefore = -1;
      this.swapWait = 0;
      this.swapBack = -1;
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(MouseMoveListener.class, this);
      this.eventManager.add(PacketReceiveListener.class, this);
      this.opened = false;
      this.tookOut = false;
      this.hadTotem = false;
      this.owed = false;
      this.leaving = false;
      this.held = false;
      this.closeAt = 0L;
      this.closedAt = 0L;
      FrameHook.add(this.frame);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(MouseMoveListener.class, this);
      this.eventManager.remove(PacketReceiveListener.class, this);
      FrameHook.remove(this.frame);
      this.letGo();
      super.onDisable();
   }

   @Override
   public void onTick() {
      if (this.mc.field_1724 == null || this.mc.field_1761 == null) {
         this.inside = false;
         this.swapBack = -1;
         return;
      }

      this.dropLateKey();
      if (this.swapBack >= 0) {
         if (this.slotChanges == SlotGuard.changes()) {
            InventoryUtils.setInvSlot(this.swapBack);
         }

         this.swapBack = -1;
      }

      boolean now = this.mc.field_1755 instanceof class_490;
      if (now != this.inside) {
         this.inside = now;
         if (now) {
            this.slotBefore = Mc.slot(this.inventory());
         } else {
            this.letGo();
            if (this.slotBefore >= 0 && this.fastSwitch.getValue()) {
               InventoryUtils.setInvSlot(this.slotBefore);
            }
         }
      }

      if (now) {
         if (this.fastSwitch.getValue() && !this.holdsTotem() && this.isTotem(this.fastSlot())) {
            Mc.setSlot(this.inventory(), this.fastSlot());
         }

         this.watch();
         if (!this.mouseOn() && this.wanted()) {
            this.place(this.nearest((class_490)this.mc.field_1755));
         }
      } else {
         this.watch();
         if (this.mc.field_1755 == null && this.hotbarFirst.getValue()) {
            this.fromHotbar();
         }
      }
   }

   /** Swap hands with the totem's hotbar slot, then back to the slot the player was on. */
   private void fromHotbar() {
      if (this.offHandHasTotem() || this.smart.getValue() && this.tookOut) {
         this.swapWait = 0;
      } else if (this.swapWait > 0) {
         // The server still has to answer; asking again would swap it back out.
         this.swapWait--;
      } else if (this.mc.field_1724.method_6079().method_7960() && this.mc.method_1562() != null) {
         for (int slot = 0; slot < 9; slot++) {
            if (this.isTotem(slot)) {
               this.swapBack = Mc.slot(this.inventory());
               this.slotChanges = SlotGuard.changes();
               InventoryUtils.setInvSlot(slot);
               this.mc.method_1562().method_52787(new class_2846(class_2847.field_12969, class_2338.field_10980, class_2350.field_11033));
               this.swapWait = 20;
               return;
            }
         }
      }
   }

   /** Notices what the player does with the inventory and the off hand. */
   private void watch() {
      boolean open = this.mc.field_1755 instanceof class_490;
      boolean totem = this.offHandHasTotem();
      boolean pop = this.popped != this.seenPop;
      this.seenPop = this.popped;
      if (pop) {
         this.pops = System.currentTimeMillis() - this.lastPop < SPAM ? this.pops + 1 : 1;
         this.lastPop = System.currentTimeMillis();
      }

      if (open && !this.opened) {
         this.sorting = false;
         this.his = false;
         this.tookOut = false;
         this.fighting = this.clicking();
         this.openedAt = System.currentTimeMillis();
         this.leaving = false;
         this.held = false;
         this.closeAt = 0L;
      } else if (open && this.clicking()) {
         this.sorting |= !this.fighting;
      } else {
         this.fighting = false;
      }

      if (totem || pop) {
         this.tookOut = false;
      } else if (this.hadTotem && open && !this.poppedLately()) {
         this.tookOut = true;
      }

      if (pop) {
         this.sorting = false;
         this.his = false;
      }

      if (totem && this.owed) {
         this.owed = false;
         if (open && this.stays() && !this.spammed()) {
            // A hand needs a moment to go from the mouse to the key.
            this.closeAt = System.currentTimeMillis() + Math.round(Human.gauss(42.0, 8.0, 28.0, 62.0));
         }
      } else if (!totem && this.hadTotem && this.poppedLately()) {
         this.owed = true;
      } else if (this.owed && !this.mc.field_1724.method_6079().method_7960()) {
         // The player put something else there.
         this.owed = false;
      }

      this.opened = open;
      this.hadTotem = totem;
   }

   /** One pop right after the other: the inventory stays open and every new totem goes in the moment the last one is gone. */
   private boolean spammed() {
      return this.pops >= 2 && System.currentTimeMillis() - this.lastPop < SPAM;
   }

   private boolean clicking() {
      return this.pressed(GLFW.GLFW_MOUSE_BUTTON_LEFT) || this.pressed(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
   }

   private boolean pressed(int button) {
      return GLFW.glfwGetMouseButton(this.mc.method_22683().method_4490(), button) == GLFW.GLFW_PRESS;
   }

   private boolean poppedLately() {
      return System.currentTimeMillis() - this.popped < POP_COUNTS;
   }

   /** No time for a wrong slot. */
   private boolean urgent() {
      return this.poppedLately() || this.lowHealth();
   }

   private boolean lowHealth() {
      return this.mc.field_1724.method_6032() + this.mc.field_1724.method_6067() <= 7.0F;
   }

   private boolean stays() {
      return this.stayOpen.getValue() && this.mouseOn() && !CtrlHold.held();
   }

   /** Whether the inventory has to stay open: a totem popped and the mouse is still bringing the next one. */
   private boolean holds() {
      long now = System.currentTimeMillis();
      return this.stays()
         && this.mc.field_1724 != null
         && this.mc.field_1755 instanceof class_490 screen
         && now - Math.max(this.openedAt, this.popped) < HOLDS
         && (this.owed && this.nearest(screen) != null || this.closeAt != 0L || this.offHandHasTotem() && now - this.popped < POP_SHOWS);
   }

   /** Asked by the inventory before it closes. */
   public static boolean keepsOpen(class_465<?> screen) {
      AutoInventoryTotem module = instance;
      if (module == null || !module.isEnabled() || module.closing || !(screen instanceof class_490)) {
         return false;
      }

      module.watch();
      if (!module.holds()) {
         return false;
      }

      module.leaving = true;
      return true;
   }

   /** @return whether the inventory was closed */
   private boolean closes(class_490 screen) {
      boolean holds = this.holds();
      boolean due = this.closeAt != 0L && System.currentTimeMillis() >= this.closeAt && (!this.needsHotbar() || !this.wanted() || this.nearest(screen) == null);
      // Nothing came of the wait: then it closes as the player asked it to.
      boolean freed = this.held && !holds && this.leaving;
      this.held = holds;
      if (!due && !freed) {
         return false;
      }

      this.closedAt = due && !this.leaving ? System.currentTimeMillis() : 0L;
      this.closeAt = 0L;
      this.leaving = false;
      this.held = false;
      this.closing = true;

      try {
         screen.method_25419();
      } finally {
         this.closing = false;
      }

      return true;
   }

   /** The player reaches for the key just as the inventory closes by itself; that press would open it again. */
   private void dropLateKey() {
      if (this.closedAt == 0L) {
         return;
      }

      if (System.currentTimeMillis() - this.closedAt > 350L || this.popped > this.closedAt || this.mc.field_1755 != null) {
         this.closedAt = 0L;
      } else if (this.mc.field_1690.field_1822.method_1436()) {
         while (this.mc.field_1690.field_1822.method_1436()) {
         }

         this.closedAt = 0L;
      }
   }

   /** Whether the player would want a totem now. */
   private boolean wanted() {
      if (this.owed && this.stays()) {
         return true;
      }

      if (!this.smart.getValue()) {
         return true;
      }

      if (!this.mc.field_1724.field_7498.method_34255().method_7960() || this.sorting || this.tookOut) {
         return false;
      }

      return this.mc.field_1724.method_6079().method_7960() || this.offHandHasTotem() || this.urgent();
   }

   @Override
   public void onPacketReceive(PacketReceiveListener.PacketReceiveEvent event) {
      if (event.packet instanceof class_2663 status && status.method_11470() == 35 && this.mc.field_1687 != null && status.method_11469(this.mc.field_1687) == this.mc.field_1724) {
         this.popped = System.currentTimeMillis();
      }
   }

   private void onFrame() {
      if (!this.mouseOn() || CtrlHold.held() || this.mc.field_1724 == null || this.mc.field_1761 == null) {
         this.letGo();
         return;
      }

      boolean first = !this.opened;
      this.watch();
      if (!(this.mc.field_1755 instanceof class_490 screen)) {
         if (this.target != null && this.mc.field_1755 == null && this.isTotem(this.target) && this.wanted()) {
            // Closed again while the mouse was still on its way: the totem goes in all the same.
            this.place(this.target);
         }

         this.letGo();
         return;
      }

      if (this.closes(screen)) {
         this.letGo();
         return;
      }

      if (!this.wanted()) {
         this.letGo();
         return;
      }

      long now = System.currentTimeMillis();
      boolean fresh = false;
      if (this.target == null || !this.isTotem(this.target) || !this.needsOffHand() && !this.needsHotbar()) {
         this.target = this.nearest(screen);
         if (this.target == null) {
            this.letGo();
            return;
         }

         fresh = true;
      }

      try {
         double x = (LEFT.getInt(screen) + this.target.field_7873 + 8) * HumanCursor.guiToWindowX();
         double y = (TOP.getInt(screen) + this.target.field_7872 + 8) * HumanCursor.guiToWindowY();
         boolean best = this.noBl.getValue();
         if (fresh) {
            this.pace = (best ? Human.gauss(58.0, 6.0, 46.0, 72.0) : this.mouseTime.getValue()) * (first ? 1.0 : 0.5);
            boolean wrong = !this.urgent() && Human.chance(best ? 0.04 : this.mouseMistakes.getValue() / 100.0);
            // The second one counts on from the first, so that slow frames do not add up.
            this.due = (first || now - this.due > 250L ? now : this.due) + Math.round(this.pace * (wrong ? 2.2 : 1.1));
            if (!this.his) {
               this.pull.aim(x, y, this.pace, 0.0, wrong ? this.wrongSlot(screen) : null);
            }
         }

         double away = this.his ? Double.MAX_VALUE : this.pull.step(x, y, best ? 0.1 : this.mouseResistance.getValue() / 100.0, (best ? 1.0 : this.mouseShake.getValue()) * 0.35);
         this.his |= !this.pull.running();
         if (away <= 7.0 || now >= this.due) {
            this.place(this.target);
            this.target = null;
         }
      } catch (IllegalAccessException e) {
         this.letGo();
      }
   }

   /** A slot beside the target that holds no totem, in inventory pixels from the target, or null. */
   private double[] wrongSlot(class_490 screen) {
      List<double[]> found = new ArrayList<>();

      for (int i = FIRST; i < HOTBAR + 9; i++) {
         class_1735 slot = screen.method_17577().method_7611(i);
         double x = slot.field_7873 - this.target.field_7873;
         double y = slot.field_7872 - this.target.field_7872;
         double away = Math.hypot(x, y);
         if (away > 1.0 && away < 27.0 && !this.isTotem(slot)) {
            found.add(new double[]{x, y});
         }
      }

      return found.isEmpty() ? null : found.get((int)Human.uniform(0.0, found.size()));
   }

   private boolean mouseOn() {
      return this.mouseTotem.getValue() || this.noBl.getValue();
   }

   @Override
   public void onHold() {
      this.letGo();
   }

   private void letGo() {
      this.target = null;
      this.pull.stop();
   }

   /** The cursor is moved in onFrame, which has already counted what the hand did. */
   @Override
   public void onMouseMove(MouseMoveListener.MouseMoveEvent event) {
      if (this.pull.running() && !Press.synthetic) {
         event.cancel();
      }
   }

   private void place(class_1735 from) {
      if (from != null) {
         int button = this.needsOffHand() ? OFF_HAND : this.fastSlot();
         this.mc.field_1761.method_2906(this.mc.field_1724.field_7498.field_7763, from.field_7874, button, class_1713.field_7791, this.mc.field_1724);
         if (button != OFF_HAND) {
            Mc.setSlot(this.inventory(), button);
         }
      }
   }

   private boolean needsOffHand() {
      return !this.offHandHasTotem();
   }

   private boolean needsHotbar() {
      return this.fastSwitch.getValue() && !this.holdsTotem() && !this.isTotem(this.fastSlot());
   }

   /** The totem closest to the mouse. Those in the hotbar are the last choice, and the Fast Switch one stays where it is. */
   private class_1735 nearest(class_490 screen) {
      if (!this.needsOffHand() && !this.needsHotbar()) {
         return null;
      }

      class_1735 best = null;
      double bestAway = Double.MAX_VALUE;

      try {
         double mouseX = HumanCursor.mouseX() / HumanCursor.guiToWindowX() - LEFT.getInt(screen) - 8.0;
         double mouseY = HumanCursor.mouseY() / HumanCursor.guiToWindowY() - TOP.getInt(screen) - 8.0;

         for (int i = FIRST; i < HOTBAR + 9; i++) {
            class_1735 slot = screen.method_17577().method_7611(i);
            boolean hotbar = i >= HOTBAR;
            if (i == HOTBAR && best != null) {
               break;
            }

            if (this.isTotem(slot) && !(hotbar && this.fastSwitch.getValue() && i - HOTBAR == this.fastSlot())) {
               double away = Math.hypot(slot.field_7873 - mouseX, slot.field_7872 - mouseY);
               if (away < bestAway) {
                  bestAway = away;
                  best = slot;
               }
            }
         }
      } catch (IllegalAccessException e) {
         return null;
      }

      return best;
   }

   private class_1661 inventory() {
      return this.mc.field_1724.method_31548();
   }

   private int fastSlot() {
      return this.fastSwitchSlot.getValueInt() - 1;
   }

   private boolean isTotem(int slot) {
      return this.inventory().method_5438(slot).method_7909() == class_1802.field_8288;
   }

   private boolean isTotem(class_1735 slot) {
      return slot.method_7677().method_7909() == class_1802.field_8288;
   }

   private boolean holdsTotem() {
      return this.isTotem(Mc.slot(this.inventory()));
   }

   private boolean offHandHasTotem() {
      return this.mc.field_1724.method_6079().method_7909() == class_1802.field_8288;
   }
}
