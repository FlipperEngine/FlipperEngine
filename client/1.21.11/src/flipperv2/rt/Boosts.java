package flipperv2.rt;

/** Sky and haze, where each Minecraft version has them. This copy is for 1.21.11. */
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

   /** The sky is drawn, and nothing in front of it yet. */
   public static void sky() {
      if (!SkyRoom.open()) {
         return;
      }

      // Here the game has already turned the world with the head, and our places are turned by themselves.
      org.joml.Matrix4fStack view = com.mojang.blaze3d.systems.RenderSystem.getModelViewStack();
      view.pushMatrix();
      view.identity();

      try {
         SkyRoom.draw(skyBuffers());
      } finally {
         view.popMatrix();
      }
   }

   /** The game knows the colour of the haze for this frame. */
   public static org.joml.Vector4f haze(org.joml.Vector4f own) {
      int rgb = SkyRoom.haze();
      return rgb < 0 ? own : new org.joml.Vector4f((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F, own.w);
   }
}
