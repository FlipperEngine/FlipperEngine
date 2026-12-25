package dev.lvstrng.FrTlean.module.modules.misc;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.event.events.AttackListener;
import dev.lvstrng.FrTlean.event.events.BlockBreakingListener;
import dev.lvstrng.FrTlean.event.events.ItemUseListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.BlockUtils;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import net.minecraft.class_1802;
import net.minecraft.class_2246;
import net.minecraft.class_3965;

public final class Prevent extends Module implements ItemUseListener, AttackListener, BlockBreakingListener {
   private final BooleanSetting doubleGlowstone = new BooleanSetting(EncryptedString.of("Double Glowstone"), false)
      .setDescription(EncryptedString.of("Makes it so you can't charge the anchor again if it's already charged"));
   private final BooleanSetting glowstoneMisplace = new BooleanSetting(EncryptedString.of("Glowstone Misplace"), false)
      .setDescription(EncryptedString.of("Makes it so you can only right-click with glowstone only when aiming at an anchor"));
   private final BooleanSetting anchorOnAnchor = new BooleanSetting(EncryptedString.of("Anchor on Anchor"), false)
      .setDescription(EncryptedString.of("Makes it so you can't place an anchor on/next to another anchor unless charged"));
   private final BooleanSetting obiPunch = new BooleanSetting(EncryptedString.of("Obi Punch"), false)
      .setDescription(EncryptedString.of("Makes it so you can crystal faster by not letting you left click/start breaking the obsidian"));
   private final BooleanSetting echestClick = new BooleanSetting(EncryptedString.of("E-chest click"), false)
      .setDescription(EncryptedString.of("Makes it so you can't click on e-chests with PvP items"));

   public Prevent() {
      super(EncryptedString.of("Prevent"), EncryptedString.of("Prevents you from certain actions"), -1, Category.MISC);
      this.addSettings(new Setting[]{this.doubleGlowstone, this.glowstoneMisplace, this.anchorOnAnchor, this.obiPunch, this.echestClick});
   }

   @Override
   public void onEnable() {
      this.eventManager.add(BlockBreakingListener.class, this);
      this.eventManager.add(AttackListener.class, this);
      this.eventManager.add(ItemUseListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(BlockBreakingListener.class, this);
      this.eventManager.remove(AttackListener.class, this);
      this.eventManager.remove(ItemUseListener.class, this);
      super.onDisable();
   }

   @Override
   public void onAttack(AttackListener.AttackEvent event) {
      if (this.mc.field_1765 instanceof class_3965 class_3965
         && BlockUtils.isBlock(class_3965.method_17777(), class_2246.field_10540)
         && this.obiPunch.getValue()
         && this.mc.field_1724.method_24518(class_1802.field_8301)) {
         event.cancel();
      }
   }

   @Override
   public void onBlockBreaking(BlockBreakingListener.BlockBreakingEvent event) {
      if (this.mc.field_1765 instanceof class_3965 class_3965
         && BlockUtils.isBlock(class_3965.method_17777(), class_2246.field_10540)
         && this.obiPunch.getValue()
         && this.mc.field_1724.method_24518(class_1802.field_8301)) {
         event.cancel();
      }
   }

   @Override
   public void onItemUse(ItemUseListener.ItemUseEvent event) {
      if (this.mc.field_1765 instanceof class_3965 class_3965) {
         if (BlockUtils.isAnchorCharged(class_3965.method_17777()) && this.doubleGlowstone.getValue() && this.mc.field_1724.method_24518(class_1802.field_8801)
            )
          {
            event.cancel();
         }

         if (!BlockUtils.isBlock(class_3965.method_17777(), class_2246.field_23152)
            && this.glowstoneMisplace.getValue()
            && this.mc.field_1724.method_24518(class_1802.field_8801)) {
            event.cancel();
         }

         if (BlockUtils.isAnchorNotCharged(class_3965.method_17777())
            && this.anchorOnAnchor.getValue()
            && this.mc.field_1724.method_24518(class_1802.field_23141)) {
            event.cancel();
         }

         if (BlockUtils.isBlock(class_3965.method_17777(), class_2246.field_10443)
            && this.echestClick.getValue()
            && (
               Mc.isSword(this.mc.field_1724.method_6047().method_7909())
                  || this.mc.field_1724.method_6047().method_7909() == class_1802.field_8301
                  || this.mc.field_1724.method_6047().method_7909() == class_1802.field_8281
                  || this.mc.field_1724.method_6047().method_7909() == class_1802.field_23141
                  || this.mc.field_1724.method_6047().method_7909() == class_1802.field_8801
            )) {
            event.cancel();
         }
      }
   }
}
