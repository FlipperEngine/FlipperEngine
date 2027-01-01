package dev.lvstrng.FrTlean.module.modules.sword;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.client.Friends;
import dev.lvstrng.FrTlean.module.modules.combat.TriggerBot;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.MinMaxSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Have;
import dev.lvstrng.FrTlean.utils.HitTap;
import dev.lvstrng.FrTlean.utils.MouseSimulation;
import dev.lvstrng.FrTlean.utils.Press;
import dev.lvstrng.FrTlean.utils.TimerUtils;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import flipperv2.rt.Mc;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1743;
import net.minecraft.class_1792;
import net.minecraft.class_1802;
import net.minecraft.class_1819;
import net.minecraft.class_3966;
import net.minecraft.class_746;
import net.minecraft.class_9334;

/** The trigger bot of Argon. The Combats Bot hits with {@link #strike} as well. */
public final class SwordTriggerBot extends Module implements TickListener {
   private final BooleanSetting inScreen = new BooleanSetting(EncryptedString.of("Work In Screen"), false)
      .setDescription(EncryptedString.of("Will trigger even if you are inside a screen"));
   private final BooleanSetting whileUse = new BooleanSetting(EncryptedString.of("While Use"), false)
      .setDescription(EncryptedString.of("Will hit the player no matter if you're eating or blocking with a shield"));
   private final BooleanSetting onLeftClick = new BooleanSetting(EncryptedString.of("On Left Click"), false)
      .setDescription(EncryptedString.of("Only gets triggered if holding down left click"));
   private final BooleanSetting allItems = new BooleanSetting(EncryptedString.of("All Items"), false)
      .setDescription(EncryptedString.of("Works with all items. It uses the sword delay for them"));
   private final MinMaxSetting swordDelay = new MinMaxSetting(EncryptedString.of("Sword Delay"), 0.0, 1000.0, 1.0, 540.0, 550.0)
      .setDescription(EncryptedString.of("Delay for swords, in milliseconds. A sword is full after 625"));
   private final MinMaxSetting axeDelay = new MinMaxSetting(EncryptedString.of("Axe Delay"), 0.0, 1000.0, 1.0, 780.0, 800.0)
      .setDescription(EncryptedString.of("Delay for axes, in milliseconds"));
   private final BooleanSetting checkShield = new BooleanSetting(EncryptedString.of("Check Shield"), false)
      .setDescription(EncryptedString.of("Does not hit while the player is blocking your hits with a shield"));
   private final BooleanSetting whileAscend = new BooleanSetting(EncryptedString.of("While Ascending"), false)
      .setDescription(EncryptedString.of("On: also hits on your way up from a jump. Off: only on the ground or falling"));
   private final BooleanSetting sticky = new BooleanSetting(EncryptedString.of("Same Player"), false)
      .setDescription(EncryptedString.of("Hits the player that was recently attacked, good for FFA"));
   private final BooleanSetting onlyCritSword = new BooleanSetting(EncryptedString.of("Only Crit Sword"), false)
      .setDescription(EncryptedString.of("Only does critical hits with a sword"));
   private final BooleanSetting onlyCritAxe = new BooleanSetting(EncryptedString.of("Only Crit Axe"), false)
      .setDescription(EncryptedString.of("Only does critical hits with an axe"));
   private final BooleanSetting swing = new BooleanSetting(EncryptedString.of("Swing Hand"), true)
      .setDescription(EncryptedString.of("Whether to swing the hand or not. Click Simulation always swings"));
   private final BooleanSetting clickSimulation = new BooleanSetting(EncryptedString.of("Click Simulation"), false)
      .setDescription(EncryptedString.of("Presses the attack button for every hit, so Keystrokes and CPS show it"));
   private final BooleanSetting allEntities = new BooleanSetting(EncryptedString.of("All Entities"), false)
      .setDescription(EncryptedString.of("Will attack all entities"));
   private final BooleanSetting useShield = new BooleanSetting(EncryptedString.of("Use Shield"), false)
      .setDescription(EncryptedString.of("Uses shield if it's in your offhand"));
   private final NumberSetting shieldTime = new NumberSetting(EncryptedString.of("Shield Time"), 100.0, 1000.0, 350.0, 1.0)
      .setDescription(EncryptedString.of("How long the shield stays up, in milliseconds"));
   private final TimerUtils timer = new TimerUtils();
   private int currentSwordDelay;
   private int currentAxeDelay;

   public SwordTriggerBot() {
      super(EncryptedString.of("TriggerBot"), EncryptedString.of("Automatically hits players for you"), -1, Category.SWORD);
      this.addSettings(
         new Setting[]{
            this.inScreen, this.whileUse, this.onLeftClick, this.allItems, this.swordDelay, this.axeDelay, this.checkShield, this.whileAscend, this.sticky, this.onlyCritSword, this.onlyCritAxe,
            this.swing, this.clickSimulation, this.allEntities, this.useShield, this.shieldTime
         }
      );
   }

   @Override
   public void onEnable() {
      this.currentSwordDelay = this.swordDelay.getRandomValueInt();
      this.currentAxeDelay = this.axeDelay.getRandomValueInt();
      this.eventManager.add(TickListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      super.onDisable();
   }

   @Override
   public void onTick() {
      class_746 me = this.mc.field_1724;
      if (me == null || this.mc.field_1761 == null || !this.inScreen.getValue() && this.mc.field_1755 != null || Have.crystals() && FrTlean.INSTANCE.getModuleManager().getModule(TriggerBot.class).isEnabled()) {
         return;
      }

      Friends friends = FrTlean.INSTANCE.getModuleManager().getModule(Friends.class);
      class_1792 item = me.method_6047().method_7909();
      class_1792 other = me.method_6079().method_7909();
      boolean shield = other == class_1802.field_8255;
      boolean axe = !this.allItems.getValue() && item instanceof class_1743;
      if (!axe && !this.allItems.getValue() && !Mc.isSword(item)
         || this.onLeftClick.getValue() && !HitTap.physical(this.mc.field_1690.field_1886)
         || !this.whileUse.getValue() && (other.method_57347().method_57832(class_9334.field_50075) || other instanceof class_1819) && HitTap.physical(this.mc.field_1690.field_1904)
         || !this.whileAscend.getValue() && !me.method_24828() && (me.method_18798().field_1351 > 0.0 || me.field_6017 <= 0.0F)) {
         return;
      }

      // Where the crosshair is in this very tick, not where the last picture showed it.
      this.mc.field_1773.method_3190(1.0F);
      class_1297 target = this.mc.field_1765 instanceof class_3966 hit ? hit.method_17782() : null;
      if (target == null || !this.allEntities.getValue() && !(target instanceof class_1657) || !target.method_5805() || this.sticky.getValue() && target != me.method_6052()) {
         return;
      }

      if (target instanceof class_1657 player) {
         if (friends != null && friends.antiAttack.getValue() && FrTlean.INSTANCE.getFriendManager().isFriend(player) || this.checkShield.getValue() && player.method_6039() && !WorldUtils.isShieldFacingAway(player)) {
            return;
         }
      }

      if ((axe ? this.onlyCritAxe : this.onlyCritSword).getValue() && me.field_6017 <= 0.0F) {
         return;
      }

      if (this.timer.delay(axe ? this.currentAxeDelay : this.currentSwordDelay)) {
         if (this.useShield.getValue() && shield && me.method_6039()) {
            MouseSimulation.mouseRelease(1);
         }

         strike(target, this.clickSimulation.getValue(), this.swing.getValue());
         this.currentSwordDelay = this.swordDelay.getRandomValueInt();
         this.currentAxeDelay = this.axeDelay.getRandomValueInt();
         this.timer.reset();
      } else if (this.useShield.getValue() && shield && !me.method_6039()) {
         MouseSimulation.mouseClick(1, this.shieldTime.getValueInt());
      }
   }

   /** One hit: with a click it is the game itself that hits, and everything that shows clicks sees it. */
   static void strike(class_1297 target, boolean click, boolean swing) {
      if (click) {
         Press.key(FrTlean.mc.field_1690.field_1886);
      } else {
         WorldUtils.hitEntity(target, swing);
      }
   }
}
