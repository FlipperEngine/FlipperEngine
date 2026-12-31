package flipperv2.rt;

import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import java.awt.Color;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.class_1011;
import net.minecraft.class_1041;
import net.minecraft.class_1043;
import net.minecraft.class_1044;
import net.minecraft.class_1921;
import net.minecraft.class_243;
import net.minecraft.class_276;
import net.minecraft.class_286;
import net.minecraft.class_287;
import net.minecraft.class_289;
import net.minecraft.class_290;
import net.minecraft.class_293.class_5596;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_3300;
import net.minecraft.class_332;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_757;
import net.minecraft.class_8251;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/** All drawing goes through here, because the renderer differs between Minecraft versions. This copy is for 1.21.1. */
public final class Draw {
   private static final Map<class_2960, class_1921> GLASS_LAYERS = new HashMap<>();
   private static final Map<class_2960, class_1921> GLOW_LAYERS = new HashMap<>();
   private static final Set<class_1044> WHITE = new HashSet<>();
   private static class_8251 sorting;
   /** Pieces of one picture in one tint, held back until something else comes: every order to the graphics card costs time, however small. */
   private static float[] held = new float[1280];
   private static int count;
   private static int picture;
   private static int tint;
   private static boolean open;

   private Draw() {
   }

   /** Blurs everything drawn so far, about as strongly as the game's own menus do. */
   public static void blur(class_332 context, float tick) {
      context.method_51452();
      class_310 client = class_310.method_1551();
      int strength = client.field_1690.method_57703();
      if (strength >= 1) {
         class_276 screen = client.method_1522();
         Frost.buffer(screen.field_1476, screen.field_1482, screen.field_1481, strength);
      }
   }

   /** Switches the GUI to real window pixels until {@link #end}. */
   public static void begin(class_332 context) {
      context.method_51452();
      class_1041 window = class_310.method_1551().method_22683();
      flush();
      open = true;
      sorting = RenderSystem.getVertexSorting();
      RenderSystem.setProjectionMatrix(
         new Matrix4f().setOrtho(0.0F, window.method_4489(), window.method_4506(), 0.0F, 1000.0F, 21000.0F), class_8251.field_43361
      );
   }

   public static void end(class_332 context) {
      flush();
      open = false;
      class_1041 window = class_310.method_1551().method_22683();
      RenderSystem.setProjectionMatrix(
         new Matrix4f()
            .setOrtho(
               0.0F,
               (float)(window.method_4489() / window.method_4495()),
               (float)(window.method_4506() / window.method_4495()),
               0.0F,
               1000.0F,
               21000.0F
            ),
         sorting
      );
   }

   /** Lets what follows cover an open menu, whose words the game puts in front of everything else. */
   public static void above(boolean on) {
      flush();
      if (on) {
         RenderSystem.disableDepthTest();
      } else {
         RenderSystem.enableDepthTest();
      }
   }

   public static class_4587 pose(class_332 context) {
      return context.method_51448();
   }

   /** Window pixels, from the top left corner. */
   public static void scissor(int x, int y, int width, int height) {
      flush();
      int bottom = class_310.method_1551().method_22683().method_4506() - y - height;
      RenderSystem.enableScissor(Math.max(0, x), Math.max(0, bottom), Math.max(0, width), Math.max(0, height));
   }

   public static void clearScissor() {
      flush();
      RenderSystem.disableScissor();
   }

   public static void fan(Matrix4f matrix, float[] xy, int count, Color color) {
      shape(class_5596.field_27381, matrix, xy, count, color);
   }

   public static void strip(Matrix4f matrix, float[] xy, int count, Color color) {
      shape(class_5596.field_27380, matrix, xy, count, color);
   }

   private static void hold(Matrix4f matrix, int texture, float[] xyuv, int quads, int argb) {
      if (count > 0 && (picture != texture || tint != argb)) {
         flush();
      }

      picture = texture;
      tint = argb;
      if (count + quads * 20 > held.length) {
         held = Arrays.copyOf(held, Math.max(held.length * 2, count + quads * 20));
      }

      for (int i = 0; i < quads * 16; i += 4) {
         float x = xyuv[i];
         float y = xyuv[i + 1];
         float px = matrix.m00() * x + matrix.m10() * y + matrix.m30();
         float py = matrix.m01() * x + matrix.m11() * y + matrix.m31();
         held[count++] = Warp.on ? Warp.x(px, py) : px;
         held[count++] = Warp.on ? Warp.y(px, py) : py;
         held[count++] = matrix.m02() * x + matrix.m12() * y + matrix.m32();
         held[count++] = xyuv[i + 2];
         held[count++] = xyuv[i + 3];
      }
   }

   private static void flush() {
      if (count == 0) {
         return;
      }

      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      // The game's shader for coloured vertices drops everything that is more than 90% see-through, which eats soft edges. This one keeps it.
      RenderSystem.setShader(class_757::method_34542);
      RenderSystem.setShaderColor((tint >> 16 & 255) / 255.0F, (tint >> 8 & 255) / 255.0F, (tint & 255) / 255.0F, (tint >>> 24) / 255.0F);
      RenderSystem.setShaderTexture(0, picture);
      class_287 buffer = class_289.method_1348().method_60827(class_5596.field_27382, class_290.field_1585);

      for (int i = 0; i < count; i += 5) {
         buffer.method_22912(held[i], held[i + 1], held[i + 2]).method_22913(held[i + 3], held[i + 4]);
      }

      count = 0;
      class_286.method_43433(buffer.method_60800());
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.setShaderTexture(0, 0);
   }

   private static class_4588 point(class_287 buffer, Matrix4f matrix, float x, float y) {
      if (!Warp.on) {
         return buffer.method_22918(matrix, x, y, 0.0F);
      }

      float px = matrix.m00() * x + matrix.m10() * y + matrix.m30();
      float py = matrix.m01() * x + matrix.m11() * y + matrix.m31();
      return buffer.method_22912(Warp.x(px, py), Warp.y(px, py), matrix.m02() * x + matrix.m12() * y + matrix.m32());
   }

   private static void shape(class_5596 mode, Matrix4f matrix, float[] xy, int count, Color color) {
      flush();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.setShader(class_757::method_34540);
      class_287 buffer = class_289.method_1348().method_60827(mode, class_290.field_1576);

      for (int i = 0; i < count; i++) {
         point(buffer, matrix, xy[i * 2], xy[i * 2 + 1]).method_39415(color.getRGB());
      }

      class_286.method_43433(buffer.method_60800());
      RenderSystem.enableCull();
      RenderSystem.disableBlend();
   }

   /** Textured quads; each vertex is x, y, u, v. */
   public static void quads(class_332 context, Matrix4f matrix, class_1044 texture, float[] xyuv, int quads, int argb) {
      hold(matrix, texture.method_4624(), xyuv, quads, argb);
      if (!open) {
         flush();
      }
   }

   /** Textured quads with one colour each. */
   public static void quads(class_332 context, Matrix4f matrix, class_1044 texture, float[] xyuv, int[] argb) {
      flush();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(class_757::method_34543);
      RenderSystem.setShaderTexture(0, texture.method_4624());
      class_287 buffer = class_289.method_1348().method_60827(class_5596.field_27382, class_290.field_1575);

      for (int i = 0; i < argb.length * 16; i += 4) {
         point(buffer, matrix, xyuv[i], xyuv[i + 1]).method_22913(xyuv[i + 2], xyuv[i + 3]).method_39415(argb[i / 16]);
      }

      class_286.method_43433(buffer.method_60800());
      RenderSystem.setShaderTexture(0, 0);
   }

   /**
    * Textured quads with a colour for every corner. As light they are added to what is behind them. The game's shader throws away what is thinner than a
    * tenth: plain white goes through the one without a texture, and anything else is drawn thicker and thinned out behind that check.
    */
   public static void corners(class_332 context, Matrix4f matrix, class_1044 texture, float[] xyuv, int[] argb, int corners, boolean light) {
      if (corners == 0) {
         return;
      }

      flush();
      boolean plain = WHITE.contains(texture);
      int most = 0;

      for (int i = 0; i < corners; i++) {
         most = Math.max(most, argb[i] >>> 24);
      }

      if (most == 0) {
         return;
      }

      RenderSystem.enableBlend();
      if (light) {
         RenderSystem.blendFunc(GL11.GL_ONE, GL11.GL_ONE);
      } else {
         RenderSystem.defaultBlendFunc();
      }

      RenderSystem.disableCull();
      RenderSystem.setShader(plain ? class_757::method_34540 : class_757::method_34543);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, plain ? 1.0F : most / 255.0F);
      RenderSystem.setShaderTexture(0, texture.method_4624());
      class_287 buffer = class_289.method_1348().method_60827(class_5596.field_27382, plain ? class_290.field_1576 : class_290.field_1575);

      for (int i = 0; i < corners; i++) {
         class_4588 point = point(buffer, matrix, xyuv[i * 4], xyuv[i * 4 + 1]);
         if (plain) {
            point.method_39415(argb[i]);
         } else {
            point.method_22913(xyuv[i * 4 + 2], xyuv[i * 4 + 3]).method_39415((argb[i] >>> 24) * 255 / most << 24 | argb[i] & 0xFFFFFF);
         }
      }

      class_286.method_43433(buffer.method_60800());
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.setShaderTexture(0, 0);
      RenderSystem.enableCull();
      RenderSystem.defaultBlendFunc();
   }

   public static class_1043 texture(String name, class_1011 image, boolean smooth) {
      class_1043 texture = new Texture(image);
      if (name.equals("cosmetics/white.png")) {
         WHITE.add(texture);
      }

      if (smooth) {
         texture.method_4527(true, false);
      }

      return texture;
   }

   /** A picture the game itself draws with. It would fall into pixels there, as the game wants its own pictures to; this one stays smooth. */
   public static class_1043 fine(String name, class_1011 image) {
      return new Texture(image) {
         @Override
         public void method_4527(boolean smooth, boolean levels) {
            super.method_4527(true, false);
         }
      };
   }

   /** Once the graphics card has the picture, the game's memory need not hold it a second time. */
   private static class Texture extends class_1043 {
      Texture(class_1011 image) {
         super(image);
         if (RenderSystem.isOnRenderThread()) {
            this.method_4526(null);
         }
      }

      @Override
      public void close() {
         super.close();
         // The game only does this while it still has the picture.
         this.method_4528();
      }
   }

   /** One pixel, with its four parts in whatever order this version keeps them. */
   public static int pixel(class_1011 image, int x, int y) {
      return image.method_4315(x, y);
   }

   public static void pixel(class_1011 image, int x, int y, int color) {
      image.method_4305(x, y, color);
   }

   /** A smooth picture with smaller copies of itself for when it is far away, the largest first. The copies are let go of here. */
   public static class_1044 layered(String name, class_1011[] levels) {
      return new class_1044() {
         {
            TextureUtil.prepareImage(this.method_4624(), levels.length - 1, levels[0].method_4307(), levels[0].method_4323());

            for (int i = 0; i < levels.length; i++) {
               this.method_23207();
               levels[i].method_22619(i, 0, 0, 0, 0, levels[i].method_4307(), levels[i].method_4323(), true, true, true, true);
            }

            super.method_4527(true, true);
         }

         @Override
         public void method_4527(boolean smooth, boolean layers) {
            super.method_4527(true, true);
         }

         @Override
         public void method_4625(class_3300 resources) {
         }
      };
   }

   public static void beginWorld(double fov) {
   }

   public static void endWorld() {
   }

   /** A see-through-walls triangle strip in camera space; each vertex is x, y, z. */
   public static void worldStrip(Matrix4f matrix, float[] xyz, int count, Color color) {
      RenderSystem.enableBlend();
      RenderSystem.disableDepthTest();
      RenderSystem.setShaderColor(color.getRed() / 255.0F, color.getGreen() / 255.0F, color.getBlue() / 255.0F, color.getAlpha() / 255.0F);
      RenderSystem.setShader(class_757::method_34539);
      class_287 buffer = class_289.method_1348().method_60827(class_5596.field_27380, class_290.field_1592);

      for (int i = 0; i < count; i++) {
         buffer.method_22918(matrix, xyz[i * 3], xyz[i * 3 + 1], xyz[i * 3 + 2]);
      }

      class_286.method_43433(buffer.method_60800());
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.enableDepthTest();
      RenderSystem.disableBlend();
   }

   /** A see-through-walls line in camera space. */
   public static void worldLine(Matrix4f matrix, class_243 from, class_243 to, Color color, float width) {
      GL11.glEnable(32925);
      GL11.glEnable(2848);
      GL11.glHint(3154, 4354);
      GL11.glDepthFunc(519);
      GL11.glLineWidth(width);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShader(class_757::method_34540);
      class_287 buffer = class_289.method_1348().method_60827(class_5596.field_29344, class_290.field_1576);
      buffer.method_22918(matrix, (float)from.field_1352, (float)from.field_1351, (float)from.field_1350).method_39415(color.getRGB());
      buffer.method_22918(matrix, (float)to.field_1352, (float)to.field_1351, (float)to.field_1350).method_39415(color.getRGB());
      class_286.method_43433(buffer.method_60800());
      RenderSystem.enableCull();
      RenderSystem.disableBlend();
      GL11.glLineWidth(1.0F);
      GL11.glDepthFunc(515);
      GL11.glDisable(2848);
      GL11.glDisable(32925);
   }

   public static class_4588 buffer(class_4597 buffers, class_1921 layer) {
      return buffers.getBuffer(layer);
   }

   public static class_1921 entityLayer(class_2960 texture) {
      return class_1921.method_24293(texture, true);
   }

   /** For the client's own models, whose triangles do not all wind the same way. */
   public static class_1921 meshLayer(class_2960 texture) {
      return entityLayer(texture);
   }

   public static class_1921 glowLayer(class_2960 texture) {
      return GLOW_LAYERS.computeIfAbsent(texture, id -> {
         // Added light looks the same in any order, so unlike the game's own layer this one is not sorted by distance.
         class_1921 eyes = class_1921.method_23026(id);
         return new class_1921("flipperv2_glow", eyes.method_23031(), eyes.method_23033(), 1536, false, false, eyes::method_23516, eyes::method_23518) {
         };
      });
   }

   /**
    * See-through and never shaded; needs its own alpha of at least a tenth. The game's text layer looks right but marks its depth, and light that is
    * drawn after it would be cut out around it.
    */
   public static class_1921 glassLayer(class_2960 texture) {
      return GLASS_LAYERS.computeIfAbsent(texture, id -> {
         class_1921 text = class_1921.method_23028(id);
         return new class_1921(
            "flipperv2_glass", text.method_23031(), text.method_23033(), 1536, false, true,
            () -> {
               text.method_23516();
               RenderSystem.depthMask(false);
            },
            () -> {
               RenderSystem.depthMask(true);
               text.method_23518();
            }
         ) {
         };
      });
   }
}
