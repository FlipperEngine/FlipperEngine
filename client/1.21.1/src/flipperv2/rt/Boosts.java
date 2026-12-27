package flipperv2.rt;

import dev.lvstrng.FrTlean.boost.Horizon;

/** Sky and haze, where each Minecraft version has them. This copy is for 1.21.1. */
public final class Boosts {
   private Boosts() {
   }

   private static net.minecraft.class_4597.class_4598 skyBuffers;

   private static net.minecraft.class_4597.class_4598 skyBuffers() {
      if (skyBuffers == null) {
         skyBuffers = net.minecraft.class_4597.method_22991(new net.minecraft.class_9799(1 << 18));
      }

      return skyBuffers;
   }

   private static final java.lang.invoke.MethodHandle RED = haze("field_4034");
   private static final java.lang.invoke.MethodHandle GREEN = haze("field_4033");
   private static final java.lang.invoke.MethodHandle BLUE = haze("field_4032");

   private static java.lang.invoke.MethodHandle haze(String field) {
      return Bridge.mh(Boosts.class, 3, "net/minecraft/class_758", field, "F", "(F)V");
   }

   /** The sky is drawn, and nothing in front of it yet. */
   public static void sky() {
      if (!SkyRoom.open()) {
         return;
      }

      com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
      // The sky has no haze of its own; what comes after it sets its own again.
      net.minecraft.class_758.method_23792();
      SkyRoom.draw(skyBuffers());
   }

   /** The game knows the colour of the haze for this frame. */
   public static void haze() {
      int rgb = SkyRoom.haze();
      if (rgb < 0) {
         return;
      }

      float red = (rgb >> 16 & 0xFF) / 255.0F;
      float green = (rgb >> 8 & 0xFF) / 255.0F;
      float blue = (rgb & 0xFF) / 255.0F;

      try {
         RED.invokeExact(red);
         GREEN.invokeExact(green);
         BLUE.invokeExact(blue);
         com.mojang.blaze3d.systems.RenderSystem.clearColor(red, green, blue, 0.0F);
      } catch (Throwable error) {
         SkyRoom.failed(error);
      }
   }

   /** Where the haze begins, right before the game hands it to the graphics card. */
   public static void fogStart(float start) {
      com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(Horizon.start(start));
   }
}
