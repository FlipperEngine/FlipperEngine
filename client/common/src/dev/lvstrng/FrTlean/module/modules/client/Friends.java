package dev.lvstrng.FrTlean.module.modules.client;

import flipperv2.rt.Draw;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.AttackListener;
import dev.lvstrng.FrTlean.event.events.ButtonListener;
import dev.lvstrng.FrTlean.event.events.HudListener;
import dev.lvstrng.FrTlean.managers.FriendManager;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.KeybindSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.TextRenderer;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import java.awt.Color;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_332;
import net.minecraft.class_3966;

public final class Friends extends Module implements ButtonListener, AttackListener, HudListener {
   private final KeybindSetting addFriendKey = new KeybindSetting(EncryptedString.of("Friend Key"), 2, false)
      .setDescription(EncryptedString.of("Key to add/remove friends"));
   public final BooleanSetting antiAttack = new BooleanSetting(EncryptedString.of("Anti-Attack"), false)
      .setDescription(EncryptedString.of("Doesn't let you hit friends"));
   public final BooleanSetting disableAimAssist = new BooleanSetting(EncryptedString.of("Anti-Aim"), false)
      .setDescription(EncryptedString.of("Disables aim assist for friends"));
   public final BooleanSetting noWeb = new BooleanSetting(EncryptedString.of("No Web"), true)
      .setDescription(EncryptedString.of("Doesn't place cobwebs on friends (Auto Web)"));
   public final BooleanSetting friendStatus = new BooleanSetting(EncryptedString.of("Friend Status"), false)
      .setDescription(EncryptedString.of("Tells you if you're aiming at a friend or not"));
   private FriendManager manager;

   public Friends() {
      super(
         EncryptedString.of("Friends"),
         EncryptedString.of("This module makes it so you can't do certain stuff if you have a player friended!"),
         -1,
         Category.CLIENT
      );
      this.addSettings(new Setting[]{this.addFriendKey, this.antiAttack, this.disableAimAssist, this.noWeb, this.friendStatus});
      this.setKey(-1);
   }

   @Override
   public void onEnable() {
      this.manager = FrTlean.INSTANCE.getFriendManager();
      this.eventManager.add(ButtonListener.class, this);
      this.eventManager.add(AttackListener.class, this);
      this.eventManager.add(HudListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(ButtonListener.class, this);
      this.eventManager.remove(AttackListener.class, this);
      this.eventManager.remove(HudListener.class, this);
      super.onDisable();
   }

   @Override
   public void onButtonPress(ButtonListener.ButtonEvent event) {
      if (this.mc.field_1724 != null
         && this.mc.field_1755 == null
         && this.mc.field_1765 instanceof class_3966 class_3966
         && class_3966.method_17782() instanceof class_1657 class_1657
         && event.button == this.addFriendKey.getKey()
         && event.action == 1) {
         if (!this.manager.isFriend(class_1657)) {
            this.manager.addFriend(class_1657);
         } else {
            this.manager.removeFriend(class_1657);
         }
      }
   }

   @Override
   public void onAttack(AttackListener.AttackEvent event) {
      if (this.antiAttack.getValue() && this.manager.isAimingOverFriend()) {
         event.cancel();
      }
   }

   @Override
   public void onRenderHud(HudListener.HudEvent event) {
      if (this.friendStatus.getValue()) {
         Draw.begin(event.context);
         if (WorldUtils.getHitResult(100.0) instanceof class_3966 class_3966) {
            class_1297 class_1297 = class_3966.method_17782();
            class_332 class_332 = event.context;
            if (class_1297 instanceof class_1657 class_1657 && this.manager.isFriend(class_1657)) {
               TextRenderer.drawCenteredString(
                  EncryptedString.of("Player is friend"),
                  class_332,
                  this.mc.method_22683().method_4489() / 2,
                  this.mc.method_22683().method_4506() / 2 + 25,
                  Color.GREEN.getRGB()
               );
            }
         }

         Draw.end(event.context);
      }
   }
}
