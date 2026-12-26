package flipperv2.rt;

import com.mojang.authlib.GameProfile;
import dev.lvstrng.FrTlean.FrTlean;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_1269;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1844;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2382;
import net.minecraft.class_243;
import net.minecraft.class_2708;
import net.minecraft.class_2960;
import net.minecraft.class_312;
import net.minecraft.class_315;
import net.minecraft.class_3675;
import net.minecraft.class_4184;
import net.minecraft.class_7172;
import net.minecraft.class_8685;
import net.minecraft.class_2848;
import net.minecraft.class_746;
import net.minecraft.class_765;
import net.minecraft.class_8791;
import net.minecraft.class_9334;
import org.lwjgl.glfw.GLFW;
import net.minecraft.class_1829;
import net.minecraft.class_1831;
import net.minecraft.class_1832;
import net.minecraft.class_1834;

/** Game calls that differ between Minecraft versions. This copy is for 1.21.1. */
public final class Mc {
   public static final String VERSION = "1.21.1";
   /** Whether the hat, jacket, sleeves and trousers are drawn along with the body part they cover. */
   public static final boolean NESTED_OVERLAYS = false;
   private static MethodHandle mouseButton;
   private static Field lightImage;
   private static Field lightTexture;

   private Mc() {
   }

   /** Paints the picture the game takes the light of a place from: everything is lit fully. */
   public static void lightAll(class_765 light) {
      try {
         if (lightImage == null) {
            lightImage = class_765.class.getDeclaredField("field_4133");
            lightImage.setAccessible(true);
            lightTexture = class_765.class.getDeclaredField("field_4138");
            lightTexture.setAccessible(true);
         }

         class_1011 image = (class_1011)lightImage.get(light);

         for (int i = 0; i < 256; i++) {
            image.method_4305(i % 16, i / 16, -1);
         }

         ((class_1043)lightTexture.get(light)).method_4524();
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException(e);
      }
   }

   public static boolean isSword(class_1792 item) {
      return item instanceof class_1829;
   }

   public static boolean isDiamondOrNetheriteTool(class_1799 stack) {
      if (!(stack.method_7909() instanceof class_1831 tool)) {
         return false;
      }

      class_1832 tier = tool.method_8022();
      return tier == class_1834.field_8930 || tier == class_1834.field_22033;
   }

   public static int slot(class_1661 inventory) {
      return inventory.field_7545;
   }

   public static void setSlot(class_1661 inventory, int slot) {
      dev.lvstrng.FrTlean.utils.SlotGuard.sent(slot);
      inventory.field_7545 = slot;
   }

   public static class_243 pos(class_1297 entity) {
      return entity.method_19538();
   }

   public static class_243 camPos(class_4184 camera) {
      return camera.method_19326();
   }

   public static boolean shouldSwing(class_1269 result) {
      return result.method_23666();
   }

   public static void breakParticles(class_2338 pos, class_2350 side) {
      FrTlean.mc.field_1713.method_3054(pos, side);
   }

   public static void kill(class_1297 entity) {
      entity.method_5768();
   }

   public static class_2382 normal(class_2350 side) {
      return side.method_10163();
   }

   public static class_1844 potion(class_1799 stack) {
      return stack.method_57824(class_9334.field_49651);
   }

   /** Whether this version has spears. */
   public static boolean hasSpears() {
      return false;
   }

   /** The level of Lunge on a spear, 0 for everything else. */
   public static int lunge(class_1799 stack) {
      return 0;
   }

   /** The jab of the spear in the hand. */
   public static void jab(net.minecraft.class_746 player) {
   }

   /** What a firework rocket is made of, null for anything else. */
   public static net.minecraft.class_9284 fireworks(class_1799 stack) {
      return stack.method_57824(net.minecraft.class_9334.field_49616);
   }

   public static boolean onCooldown(class_1657 player, class_1792 item) {
      return player.method_7357().method_7904(item);
   }

   public static float yaw(class_2708 packet) {
      return packet.method_11736();
   }

   public static float pitch(class_2708 packet) {
      return packet.method_11739();
   }

   public static boolean keyDown(int key) {
      return class_3675.method_15987(FrTlean.mc.method_22683().method_4490(), key);
   }

   public static void mouseButton(long window, int button, int action) throws Throwable {
      if (mouseButton == null) {
         mouseButton = MethodHandles.privateLookupIn(class_312.class, MethodHandles.lookup())
            .findVirtual(class_312.class, "method_1601", MethodType.methodType(void.class, long.class, int.class, int.class, int.class));
      }

      mouseButton.invoke(FrTlean.mc.field_1729, window, button, action, 0);
   }

   public static void key(long window, int key, int action) throws Throwable {
      FrTlean.mc.field_1774.method_1466(window, key, GLFW.glfwGetKeyScancode(key), action, 0);
   }

   public static boolean slim(class_8685 skin) {
      return skin.comp_1629() == class_8685.class_7920.field_41122;
   }

   public static class_2960 skinTexture(class_8685 skin) {
      return skin.comp_1626();
   }

   public static class_8685 withCape(class_8685 skin, class_2960 cape) {
      return new class_8685(skin.comp_1626(), skin.comp_1911(), cape, skin.comp_1628(), skin.comp_1629(), skin.comp_1630());
   }

   public static Field modelPartsField() throws NoSuchFieldException {
      return class_1657.class.getDeclaredField("field_7518");
   }

   public static class_8791 withModelParts(class_8791 info, int parts) {
      return new class_8791(
         info.comp_1951(), info.comp_1952(), info.comp_1953(), info.comp_1954(), parts, info.comp_1956(), info.comp_1957(), info.comp_1958()
      );
   }

   public static String profileName(GameProfile profile) {
      return profile.getName();
   }

   public static UUID profileId(GameProfile profile) {
      return profile.getId();
   }

   /**
    * Runs an interaction as a standing player and goes back to sneaking right after, within the same tick. The view and the sneak key stay as they are.
    */
   public static void withoutSneaking(Runnable interaction) {
      class_746 player = FrTlean.mc.field_1724;
      if (!player.method_5715()) {
         interaction.run();
         return;
      }

      player.field_3913.field_3903 = false;
      player.field_3944.method_52787(new class_2848(player, class_2848.class_2849.field_12984));

      try {
         interaction.run();
      } finally {
         player.field_3913.field_3903 = true;
         player.field_3944.method_52787(new class_2848(player, class_2848.class_2849.field_12979));
      }
   }

   /** Video settings only some versions have, with the value that costs the least. */
   public static Map<class_7172<?>, Object> screenExtras(class_315 options) {
      return Map.of();
   }

   /** The plain look of leaves, water and weather. */
   public static Map<class_7172<?>, Object> plainWorld(class_315 options) {
      return Map.of(options.method_42534(), net.minecraft.class_5365.field_25427);
   }

   /** How far the game is between two of its ticks. */
   public static float part() {
      return net.minecraft.class_310.method_1551().method_60646().method_60637(true);
   }

   /** The skin of whoever plays; the default one until it has been downloaded. */
   public static class_8685 ownSkin() {
      return FrTlean.mc.method_1582().method_52862(FrTlean.mc.method_53462());
   }
}
