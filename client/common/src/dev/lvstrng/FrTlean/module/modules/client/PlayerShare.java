package dev.lvstrng.FrTlean.module.modules.client;

import java.awt.Color;
import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.cosmetics.Characters;
import dev.lvstrng.FrTlean.event.events.PacketSendListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.gui.GuiImage;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.class_1657;
import net.minecraft.class_2803;
import net.minecraft.class_2940;
import net.minecraft.class_2960;
import net.minecraft.class_332;
import net.minecraft.class_634;
import net.minecraft.class_640;
import net.minecraft.class_8791;

public final class PlayerShare extends Module implements TickListener, PacketSendListener {
   private static final int MARK_BIT = 128;
   private static final class_2960 MARK = class_2960.method_60655("flipperv2", "textures/gui/mark.png");
   private static final String ALIEN_NAME = new StringBuilder("latsewQ").reverse().toString();
   private static final String DUCK_NAME = new StringBuilder("rfc_").reverse().toString();
   private static final Set<UUID> USERS = Collections.synchronizedSet(new HashSet<>());
   private static volatile boolean on;
   private static Field partsField;
   private Object sentOn;

   public PlayerShare() {
      super(
         EncryptedString.of("PlayerShare"), EncryptedString.of("See your friends in their 3D skins and mark FlipperEngineV2 users in TAB"), -1, Category.CLIENT
      );
   }

   @Override
   public void onEnable() {
      on = true;
      this.sentOn = null;
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(PacketSendListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      on = false;
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(PacketSendListener.class, this);
      USERS.clear();
      resendOptions();
      super.onDisable();
   }

   private static void resendOptions() {
      try {
         if (FrTlean.mc.field_1724 != null && FrTlean.mc.method_1562() != null) {
            FrTlean.mc.field_1690.method_1643();
         }
      } catch (Throwable var1) {
      }
   }

   @Override
   public void onTick() {
      if (FrTlean.mc.field_1724 != null && FrTlean.mc.field_1687 != null && FrTlean.mc.method_1562() != null) {
         class_634 var1 = FrTlean.mc.method_1562();
         if (this.sentOn != var1) {
            this.sentOn = var1;
            USERS.clear();
            resendOptions();
         }

         USERS.add(FrTlean.mc.field_1724.method_5667());

         for (class_1657 var3 : FrTlean.mc.field_1687.method_18456()) {
            if (var3 != FrTlean.mc.field_1724) {
               int var4 = parts(var3);
               if (var4 >= 0) {
                  if ((var4 & 128) != 0) {
                     USERS.add(var3.method_5667());
                  } else {
                     USERS.remove(var3.method_5667());
                  }
               }
            }
         }
      }
   }

   private static int parts(class_1657 var0) {
      try {
         if (partsField == null) {
            Field var1 = Mc.modelPartsField();
            var1.setAccessible(true);
            partsField = var1;
         }

         class_2940 var3 = (class_2940)partsField.get(null);
         return (Byte)var0.method_5841().method_12789(var3) & 0xFF;
      } catch (Throwable var2) {
         return -1;
      }
   }

   @Override
   public void onPacketSend(PacketSendListener.PacketSendEvent var1) {
      if (var1.packet instanceof class_2803 var2 && FrTlean.mc.method_1562() != null) {
         class_8791 var4 = var2.comp_1963();
         if ((var4.comp_1955() & 128) == 0) {
            var1.cancel();
            FrTlean.mc
               .method_1562()
               .method_52787(
                  new class_2803(
                     Mc.withModelParts(var4, var4.comp_1955() | 128)
                  )
               );
         }
      }
   }

   public static Characters.Who skinFor(Object var0) {
      if (on && var0 instanceof class_1657 var1 && var0 != FrTlean.mc.field_1724) {
         String var2 = Mc.profileName(var1.method_7334());
         if (ALIEN_NAME.equalsIgnoreCase(var2)) {
            return Characters.Who.ALIEN;
         } else {
            return DUCK_NAME.equalsIgnoreCase(var2) ? Characters.Who.DUCK : null;
         }
      } else {
         return null;
      }
   }

   public static boolean marked(class_640 var0) {
      return on && var0 != null && USERS.contains(Mc.profileId(var0.method_2966()));
   }

   public static void drawTabIcon(class_332 var0, int var1, int var2, int var3, class_640 var4) {
      if (marked(var4)) {
         GuiImage.MARK.draw(var0, var2 + var1 - 17, var3 + 4, 4.0F, Color.WHITE);
      }
   }
}
