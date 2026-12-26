package flipperv2.rt;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import dev.lvstrng.FrTlean.FrTlean;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import net.minecraft.class_12079;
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
import net.minecraft.class_10185;
import net.minecraft.class_2851;
import net.minecraft.class_746;
import net.minecraft.class_765;
import net.minecraft.class_8791;
import net.minecraft.class_9334;
import org.lwjgl.glfw.GLFW;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import net.minecraft.class_11890;
import net.minecraft.class_11908;
import net.minecraft.class_11910;
import net.minecraft.class_3489;
import net.minecraft.class_7920;
import net.minecraft.class_7923;

/** Game calls that differ between Minecraft versions. This copy is for 1.21.11. */
public final class Mc {
   public static final String VERSION = "1.21.11";
   /** Whether the hat, jacket, sleeves and trousers are drawn along with the body part they cover. */
   public static final boolean NESTED_OVERLAYS = true;
   private static MethodHandle mouseButton;
   private static MethodHandle keyPress;
   private static Field lightTexture;
   private static final Pattern TOOL = Pattern.compile("(diamond|netherite)_(sword|axe|pickaxe|shovel|hoe)");

   private Mc() {
   }

   /** Paints the picture the game takes the light of a place from: everything is lit fully. */
   public static void lightAll(class_765 light) {
      try {
         if (lightTexture == null) {
            lightTexture = class_765.class.getDeclaredField("field_57927");
            lightTexture.setAccessible(true);
         }

         RenderSystem.getDevice().createCommandEncoder().clearColorTexture((GpuTexture)lightTexture.get(light), -1);
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException(e);
      }
   }

   // Swords and tools stopped being item classes in 1.21.5; the item tag and id replace them.
   public static boolean isSword(class_1792 item) {
      return item.method_40131().method_40220(class_3489.field_42611);
   }

   public static boolean isDiamondOrNetheriteTool(class_1799 stack) {
      return TOOL.matcher(class_7923.field_41178.method_10221(stack.method_7909()).method_12832()).matches();
   }

   public static int slot(class_1661 inventory) {
      return inventory.method_67532();
   }

   public static void setSlot(class_1661 inventory, int slot) {
      dev.lvstrng.FrTlean.utils.SlotGuard.sent(slot);
      inventory.method_61496(slot);
   }

   public static class_243 pos(class_1297 entity) {
      return entity.method_73189();
   }

   public static class_243 camPos(class_4184 camera) {
      return camera.method_71156();
   }

   public static boolean shouldSwing(class_1269 result) {
      return result instanceof class_1269.class_9860 success && success.comp_2909() == class_1269.class_9861.field_52427;
   }

   public static void breakParticles(class_2338 pos, class_2350 side) {
      FrTlean.mc.field_1687.method_74254(pos, side);
   }

   public static void kill(class_1297 entity) {
      entity.method_5650(class_1297.class_5529.field_26998);
   }

   public static class_2382 normal(class_2350 side) {
      return side.method_62675();
   }

   public static class_1844 potion(class_1799 stack) {
      return stack.method_58694(class_9334.field_49651);
   }

   /** Whether this version has spears. */
   public static boolean hasSpears() {
      return true;
   }

   /** The level of Lunge on a spear, 0 for everything else. */
   public static int lunge(class_1799 stack) {
      return stack.method_58694(net.minecraft.class_9334.field_63631) == null ? 0 : dev.lvstrng.FrTlean.utils.Gear.level(stack, net.minecraft.class_1893.field_63420);
   }

   /** The jab of the spear in the hand. */
   public static void jab(net.minecraft.class_746 player) {
      net.minecraft.class_12125 spear = player.method_6047().method_58694(net.minecraft.class_9334.field_63631);
      if (spear != null) {
         FrTlean.mc.field_1761.method_75407(spear);
         player.method_6104(net.minecraft.class_1268.field_5808);
      }
   }

   /** What a firework rocket is made of, null for anything else. */
   public static net.minecraft.class_9284 fireworks(class_1799 stack) {
      return stack.method_58694(net.minecraft.class_9334.field_49616);
   }

   public static boolean onCooldown(class_1657 player, class_1792 item) {
      return player.method_7357().method_7904(new class_1799(item));
   }

   public static float yaw(class_2708 packet) {
      return packet.comp_3228().comp_3150();
   }

   public static float pitch(class_2708 packet) {
      return packet.comp_3228().comp_3151();
   }

   public static boolean keyDown(int key) {
      return class_3675.method_15987(FrTlean.mc.method_22683(), key);
   }

   public static void mouseButton(long window, int button, int action) throws Throwable {
      if (mouseButton == null) {
         mouseButton = MethodHandles.privateLookupIn(class_312.class, MethodHandles.lookup())
            .findVirtual(class_312.class, "method_1601", MethodType.methodType(void.class, long.class, class_11910.class, int.class));
      }

      mouseButton.invoke(FrTlean.mc.field_1729, window, new class_11910(button, 0), action);
   }

   public static void key(long window, int key, int action) throws Throwable {
      if (keyPress == null) {
         keyPress = MethodHandles.privateLookupIn(FrTlean.mc.field_1774.getClass(), MethodHandles.lookup())
            .findVirtual(FrTlean.mc.field_1774.getClass(), "method_1466", MethodType.methodType(void.class, long.class, int.class, class_11908.class));
      }

      keyPress.invoke(FrTlean.mc.field_1774, window, action, new class_11908(key, GLFW.glfwGetKeyScancode(key), 0));
   }

   public static boolean slim(class_8685 skin) {
      return skin.comp_1629() == class_7920.field_41122;
   }

   public static class_2960 skinTexture(class_8685 skin) {
      return skin.comp_1626().comp_3627();
   }

   public static class_8685 withCape(class_8685 skin, class_2960 cape) {
      return new class_8685(skin.comp_1626(), new class_12079.class_10726(cape, cape), skin.comp_1628(), skin.comp_1629(), skin.comp_1630());
   }

   public static Field modelPartsField() throws NoSuchFieldException {
      return class_11890.class.getDeclaredField("field_62514");
   }

   public static class_8791 withModelParts(class_8791 info, int parts) {
      return new class_8791(
         info.comp_1951(),
         info.comp_1952(),
         info.comp_1953(),
         info.comp_1954(),
         parts,
         info.comp_1956(),
         info.comp_1957(),
         info.comp_1958(),
         info.comp_2906()
      );
   }

   public static String profileName(GameProfile profile) {
      return profile.name();
   }

   public static UUID profileId(GameProfile profile) {
      return profile.id();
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

      class_10185 held = player.field_3913.field_54155;
      class_10185 standing = new class_10185(
         held.comp_3159(), held.comp_3160(), held.comp_3161(), held.comp_3162(), held.comp_3163(), false, held.comp_3165()
      );
      player.field_3913.field_54155 = standing;
      player.field_3944.method_52787(new class_2851(standing));

      try {
         interaction.run();
      } finally {
         player.field_3913.field_54155 = held;
         player.field_3944.method_52787(new class_2851(held));
      }
   }

   /** Video settings only some versions have, with the value that costs the least. */
   public static Map<class_7172<?>, Object> screenExtras(class_315 options) {
      return Map.of(options.method_75335(), false, options.method_76253(), 0.0);
   }

   private static Supplier<class_8685> ownSkin;

   /** The plain look of leaves, water and weather. */
   public static Map<class_7172<?>, Object> plainWorld(class_315 options) {
      return Map.of(options.method_75333(), 3, options.method_75334(), false, options.method_75337(), false);
   }

   /** How far the game is between two of its ticks. */
   public static float part() {
      return net.minecraft.class_310.method_1551().method_61966().method_60637(true);
   }

   /** The skin of whoever plays; the default one until it has been downloaded. */
   public static class_8685 ownSkin() {
      if (ownSkin == null) {
         ownSkin = FrTlean.mc.method_1582().method_73544(FrTlean.mc.method_53462(), false);
      }

      return ownSkin.get();
   }
}
