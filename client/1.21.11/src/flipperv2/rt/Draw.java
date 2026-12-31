package flipperv2.rt;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat.class_5596;
import java.awt.Color;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.class_1011;
import net.minecraft.class_1041;
import net.minecraft.class_1043;
import net.minecraft.class_1044;
import net.minecraft.class_10789;
import net.minecraft.class_10868;
import net.minecraft.class_10799;
import net.minecraft.class_11231;
import net.minecraft.class_11244;
import net.minecraft.class_11246;
import net.minecraft.class_12247;
import net.minecraft.class_12249;
import net.minecraft.class_1921;
import net.minecraft.class_243;
import net.minecraft.class_287;
import net.minecraft.class_289;
import net.minecraft.class_290;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_8030;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * All drawing goes through here, because the renderer differs between Minecraft versions. This copy is for 1.21.11.
 *
 * <p>The game collects GUI elements and draws them later, so shapes are gathered into batches and handed over in drawing order.
 */
public final class Draw {
   private static final RenderPipeline GUI_SHAPE = base("gui_shape")
      .withVertexShader("core/gui")
      .withFragmentShader("core/gui")
      .withBlend(BlendFunction.TRANSLUCENT)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withCull(false)
      .withVertexFormat(class_290.field_1576, class_5596.field_27382)
      .build();
   private static final class_1921 WORLD = layer(
      "world",
      class_12247.method_75927(
            base("world")
               .withVertexShader("core/position_color")
               .withFragmentShader("core/position_color")
               .withBlend(BlendFunction.TRANSLUCENT)
               .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
               .withDepthWrite(false)
               .withCull(false)
               .withVertexFormat(class_290.field_1576, class_5596.field_27382)
               .build()
         )
         .method_75938()
   );
   // The game's own "eyes" layer no longer adds light, which would turn the halos black.
   // Light has no fog: this version would lay the fog's own colour over far lights instead of letting them fade.
   private static final RenderPipeline GLOW = base("glow")
      .withVertexShader("core/position_tex_color")
      .withFragmentShader("core/position_tex_color")
      .withSampler("Sampler0")
      .withBlend(BlendFunction.ADDITIVE)
      .withDepthWrite(false)
      .withVertexFormat(class_290.field_1580, class_5596.field_27382)
      .build();
   private static final RenderPipeline GLASS = base("glass")
      .withVertexShader("core/position_tex_color")
      .withFragmentShader("core/position_tex_color")
      .withSampler("Sampler0")
      .withBlend(BlendFunction.TRANSLUCENT)
      .withDepthWrite(false)
      .withVertexFormat(class_290.field_1580, class_5596.field_27382)
      .build();
   private static final RenderPipeline GUI_LIGHT = base("gui_light")
      .withVertexShader("core/position_tex_color")
      .withFragmentShader("core/position_tex_color")
      .withSampler("Sampler0")
      .withBlend(BlendFunction.ADDITIVE)
      .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
      .withCull(false)
      .withVertexFormat(class_290.field_1575, class_5596.field_27382)
      .build();
   private static final RenderPipeline MESH = base("mesh")
      .withUniform("Fog", class_10789.field_60031)
      .withUniform("Lighting", class_10789.field_60031)
      .withVertexShader("core/entity")
      .withFragmentShader("core/entity")
      .withShaderDefine("ALPHA_CUTOUT", 0.1F)
      .withSampler("Sampler0")
      .withSampler("Sampler1")
      .withSampler("Sampler2")
      .withCull(false)
      .withVertexFormat(class_290.field_1580, class_5596.field_27382)
      .build();
   private static final Map<class_2960, class_1921> GLOW_LAYERS = new HashMap<>();
   private static final Map<class_2960, class_1921> GLASS_LAYERS = new HashMap<>();
   private static final Map<class_2960, class_1921> MESH_LAYERS = new HashMap<>();
   private static final float NEAR = 0.05F;
   private static final class_4587 POSE = new class_4587();
   private static boolean active;
   private static boolean frosting;
   private static float guiScale = 1.0F;
   private static class_8030 clip;
   private static Batch batch;
   private static Field guiState;
   private static class_287 world;
   private static float pixelSize = 0.002F;

   private Draw() {
   }

   private static RenderPipeline.Builder base(String name) {
      return RenderPipeline.builder()
         .withLocation(class_2960.method_60655("flipperv2", "pipeline/" + name))
         .withUniform("DynamicTransforms", class_10789.field_60031)
         .withUniform("Projection", class_10789.field_60031);
   }

   private static class_1921 layer(String name, class_12247 setup) {
      try {
         return (class_1921)MethodHandles.privateLookupIn(class_1921.class, MethodHandles.lookup())
            .findStatic(class_1921.class, "method_75940", MethodType.methodType(class_1921.class, String.class, class_12247.class))
            .invoke("flipperv2_" + name, setup);
      } catch (Throwable e) {
         throw new IllegalStateException("Could not create the " + name + " layer", e);
      }
   }

   /** Blurs everything drawn so far, about as strongly as the game's own menus do. */
   public static void blur(class_332 context, float tick) {
      class_310 client = class_310.method_1551();
      if (client.field_1690.method_57703() >= 1) {
         context.method_71278();
         frosting = true;
      }
   }

   /** The game is about to blur what is drawn. @return whether that is done already, for the menu */
   public static boolean frost() {
      if (!frosting) {
         return false;
      }

      frosting = false;
      class_310 client = class_310.method_1551();
      if (!(client.method_1522().method_30277() instanceof class_10868 screen)) {
         return false;
      }

      Frost.texture(screen.method_68427(), screen.getWidth(0), screen.getHeight(0), client.field_1690.method_57703());
      return true;
   }

   /** Switches the GUI to real window pixels until {@link #end}. */
   public static void begin(class_332 context) {
      while (!POSE.method_67795()) {
         POSE.method_22909();
      }

      POSE.method_34426();
      clip = null;
      batch = null;
      guiScale = class_310.method_1551().method_22683().method_4495();
      active = true;
   }

   public static void end(class_332 context) {
      flush(context);
      active = false;
      clip = null;
   }

   /** Lets what follows cover an open menu. This version draws in order anyway. */
   public static void above(boolean on) {
   }

   public static class_4587 pose(class_332 context) {
      if (active) {
         return POSE;
      }

      class_4587 pose = new class_4587();
      pose.method_23760().method_23761().set(new Matrix4f().mul(context.method_51448()));
      return pose;
   }

   /** Window pixels, from the top left corner. */
   public static void scissor(int x, int y, int width, int height) {
      int left = Math.round(Math.max(0, x) / guiScale);
      int top = Math.round(Math.max(0, y) / guiScale);
      int right = Math.round((x + Math.max(0, width)) / guiScale);
      int bottom = Math.round((y + Math.max(0, height)) / guiScale);
      clip = new class_8030(left, top, Math.max(0, right - left), Math.max(0, bottom - top));
   }

   public static void clearScissor() {
      clip = null;
   }

   public static void fan(Matrix4f matrix, float[] xy, int count, Color color) {
      for (int i = 1; i < count - 1; i++) {
         triangle(matrix, xy, 0, i, i + 1, color.getRGB());
      }
   }

   public static void strip(Matrix4f matrix, float[] xy, int count, Color color) {
      for (int i = 0; i < count - 2; i++) {
         triangle(matrix, xy, i, i + 1, i + 2, color.getRGB());
      }
   }

   private static void triangle(Matrix4f matrix, float[] xy, int a, int b, int c, int argb) {
      Batch target = batch(null);
      vertex(target, matrix, xy[a * 2], xy[a * 2 + 1], 0.0F, 0.0F, argb);
      vertex(target, matrix, xy[b * 2], xy[b * 2 + 1], 0.0F, 0.0F, argb);
      vertex(target, matrix, xy[c * 2], xy[c * 2 + 1], 0.0F, 0.0F, argb);
      vertex(target, matrix, xy[c * 2], xy[c * 2 + 1], 0.0F, 0.0F, argb);
   }

   /** Textured quads; each vertex is x, y, u, v. */
   public static void quads(class_332 context, Matrix4f matrix, class_1044 texture, float[] xyuv, int quads, int argb) {
      Batch target = batch(texture);

      for (int i = 0; i < quads * 16; i += 4) {
         vertex(target, matrix, xyuv[i], xyuv[i + 1], xyuv[i + 2], xyuv[i + 3], argb);
      }

      if (!active) {
         flush(context);
      }
   }

   /** Textured quads with one colour each. */
   public static void quads(class_332 context, Matrix4f matrix, class_1044 texture, float[] xyuv, int[] argb) {
      Batch target = batch(texture);

      for (int i = 0; i < argb.length * 16; i += 4) {
         vertex(target, matrix, xyuv[i], xyuv[i + 1], xyuv[i + 2], xyuv[i + 3], argb[i / 16]);
      }

      if (!active) {
         flush(context);
      }
   }

   /** Textured quads with a colour for every corner. As light they are added to what is behind them. */
   public static void corners(class_332 context, Matrix4f matrix, class_1044 texture, float[] xyuv, int[] argb, int corners, boolean light) {
      Batch target = batch(texture);
      if (light) {
         target = batch = new Batch(texture, clip, target);
         target.light = true;
      }

      for (int i = 0; i < corners; i++) {
         vertex(target, matrix, xyuv[i * 4], xyuv[i * 4 + 1], xyuv[i * 4 + 2], xyuv[i * 4 + 3], argb[i]);
      }

      if (!active) {
         flush(context);
      }
   }

   private static void vertex(Batch target, Matrix4f matrix, float x, float y, float u, float v, int argb) {
      float scale = active ? guiScale : 1.0F;
      float px = matrix.m00() * x + matrix.m10() * y + matrix.m30();
      float py = matrix.m01() * x + matrix.m11() * y + matrix.m31();
      if (Warp.on && active) {
         target.add(Warp.x(px, py) / scale, Warp.y(px, py) / scale, u, v, argb);
         return;
      }

      target.add(px / scale, py / scale, u, v, argb);
   }

   private static Batch batch(class_1044 texture) {
      if (batch == null || batch.texture != texture || batch.clip != clip || batch.light) {
         batch = new Batch(texture, clip, batch);
      }

      return batch;
   }

   private static void flush(class_332 context) {
      Batch last = batch;
      batch = null;
      Batch first = null;

      while (last != null) {
         Batch previous = last.previous;
         last.previous = first;
         first = last;
         last = previous;
      }

      if (first == null) {
         return;
      }

      class_11246 state;

      try {
         if (guiState == null) {
            guiState = class_332.class.getDeclaredField("field_59826");
            guiState.setAccessible(true);
         }

         state = (class_11246)guiState.get(context);
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException(e);
      }

      for (Batch next = first; next != null; next = next.previous) {
         state.method_70919(next);
      }
   }

   public static class_1043 texture(String name, class_1011 image, boolean smooth) {
      return new Texture(name, image, smooth);
   }

   /** A picture the game itself draws with, smooth instead of in pixels. */
   public static class_1043 fine(String name, class_1011 image) {
      return texture(name, image, true);
   }

   /** One pixel, with its four parts in whatever order this version keeps them. */
   public static int pixel(class_1011 image, int x, int y) {
      return image.method_61940(x, y);
   }

   public static void pixel(class_1011 image, int x, int y, int color) {
      image.method_61941(x, y, color);
   }

   /** A smooth picture with smaller copies of itself for when it is far away, the largest first. The copies are let go of here. */
   public static class_1044 layered(String name, class_1011[] levels) {
      return new class_1044() {
         {
            GpuDevice device = RenderSystem.getDevice();
            this.field_56974 = device.createTexture("flipperv2 " + name, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, levels[0].method_4307(), levels[0].method_4323(), 1, levels.length);
            this.field_60597 = device.createTextureView(this.field_56974);
            this.field_63613 = RenderSystem.getSamplerCache().method_75293(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, true);

            for (int i = 0; i < levels.length; i++) {
               device.createCommandEncoder().writeToTexture(this.field_56974, levels[i], i, 0, 0, 0, levels[i].method_4307(), levels[i].method_4323(), 0, 0);
               levels[i].close();
            }
         }
      };
   }

   private static final class Texture extends class_1043 {
      Texture(String name, class_1011 image, boolean smooth) {
         super(() -> "flipperv2 " + name, image);
         if (smooth) {
            this.field_63613 = RenderSystem.getSamplerCache().method_75294(FilterMode.LINEAR);
         }

         // The graphics card has the picture now, so the game's memory need not hold it a second time.
         this.method_4526(null);
      }
   }

   private static final class Batch implements class_11244 {
      final class_1044 texture;
      final class_8030 clip;
      Batch previous;
      boolean light;
      private float[] data = new float[64];
      private int[] colors = new int[16];
      private int count;
      private float minX = Float.MAX_VALUE;
      private float minY = Float.MAX_VALUE;
      private float maxX = -Float.MAX_VALUE;
      private float maxY = -Float.MAX_VALUE;

      Batch(class_1044 texture, class_8030 clip, Batch previous) {
         this.texture = texture;
         this.clip = clip;
         this.previous = previous;
      }

      void add(float x, float y, float u, float v, int argb) {
         if (this.count == this.colors.length) {
            this.colors = Arrays.copyOf(this.colors, this.count * 2);
            this.data = Arrays.copyOf(this.data, this.count * 8);
         }

         int at = this.count * 4;
         this.data[at] = x;
         this.data[at + 1] = y;
         this.data[at + 2] = u;
         this.data[at + 3] = v;
         this.colors[this.count++] = argb;
         this.minX = Math.min(this.minX, x);
         this.minY = Math.min(this.minY, y);
         this.maxX = Math.max(this.maxX, x);
         this.maxY = Math.max(this.maxY, y);
      }

      @Override
      public void method_70917(class_4588 out) {
         for (int i = 0; i < this.count; i++) {
            class_4588 vertex = out.method_22912(this.data[i * 4], this.data[i * 4 + 1], 0.0F);
            if (this.texture != null) {
               vertex = vertex.method_22913(this.data[i * 4 + 2], this.data[i * 4 + 3]);
            }

            vertex.method_39415(this.colors[i]);
         }
      }

      @Override
      public RenderPipeline comp_4055() {
         return this.texture == null ? GUI_SHAPE : this.light ? GUI_LIGHT : class_10799.field_56883;
      }

      @Override
      public class_11231 comp_4056() {
         return this.texture == null ? class_11231.method_70899() : class_11231.method_70900(this.texture.method_71659(), this.texture.method_75484());
      }

      @Override
      public class_8030 comp_4069() {
         return this.clip;
      }

      @Override
      public class_8030 comp_4274() {
         int left = (int)Math.floor(this.minX);
         int top = (int)Math.floor(this.minY);
         class_8030 bounds = new class_8030(left, top, (int)Math.ceil(this.maxX) - left, (int)Math.ceil(this.maxY) - top);
         return this.clip == null ? bounds : this.clip.method_49701(bounds);
      }
   }

   public static void beginWorld(double fov) {
      class_1041 window = class_310.method_1551().method_22683();
      pixelSize = (float)(2.0 * Math.tan(Math.toRadians(fov) / 2.0) / Math.max(1, window.method_4506()));
      world = null;
   }

   public static void endWorld() {
      if (world != null) {
         class_287 buffer = world;
         world = null;
         WORLD.method_60895(buffer.method_60800());
      }
   }

   private static class_287 world() {
      if (world == null) {
         world = class_289.method_1348().method_60827(class_5596.field_27382, class_290.field_1576);
      }

      return world;
   }

   /** A see-through-walls triangle strip in camera space; each vertex is x, y, z. Sides facing away are left out, or they would darken the fill. */
   public static void worldStrip(Matrix4f matrix, float[] xyz, int count, Color color) {
      class_287 buffer = world();
      Vector3f[] points = new Vector3f[count];

      for (int i = 0; i < count; i++) {
         points[i] = matrix.transformPosition(new Vector3f(xyz[i * 3], xyz[i * 3 + 1], xyz[i * 3 + 2]));
      }

      for (int i = 0; i < count - 2; i++) {
         Vector3f a = points[i + i % 2];
         Vector3f b = points[i + 1 - i % 2];
         Vector3f c = points[i + 2];
         Vector3f normal = new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a));
         if (normal.dot(a) < 0.0F) {
            for (Vector3f corner : new Vector3f[]{a, b, c, c}) {
               buffer.method_22912(corner.x, corner.y, corner.z).method_39415(color.getRGB());
            }
         }
      }
   }

   /** A see-through-walls line in camera space, drawn as a flat strip that stays {@code width} pixels wide. */
   public static void worldLine(Matrix4f matrix, class_243 from, class_243 to, Color color, float width) {
      Vector3f a = matrix.transformPosition(from.method_46409());
      Vector3f b = matrix.transformPosition(to.method_46409());
      if (a.z > -NEAR && b.z > -NEAR) {
         return;
      }

      if (a.z > -NEAR) {
         a.lerp(b, (a.z + NEAR) / (a.z - b.z));
      } else if (b.z > -NEAR) {
         b.lerp(a, (b.z + NEAR) / (b.z - a.z));
      }

      float dx = b.x / -b.z - a.x / -a.z;
      float dy = b.y / -b.z - a.y / -a.z;
      float length = (float)Math.sqrt(dx * dx + dy * dy);
      if (length < 1.0E-6F) {
         return;
      }

      float half = Math.max(1.0F, width) * 0.5F * pixelSize;
      float nx = -dy / length * half;
      float ny = dx / length * half;
      class_287 buffer = world();
      buffer.method_22912(a.x + nx * -a.z, a.y + ny * -a.z, a.z).method_39415(color.getRGB());
      buffer.method_22912(a.x - nx * -a.z, a.y - ny * -a.z, a.z).method_39415(color.getRGB());
      buffer.method_22912(b.x - nx * -b.z, b.y - ny * -b.z, b.z).method_39415(color.getRGB());
      buffer.method_22912(b.x + nx * -b.z, b.y + ny * -b.z, b.z).method_39415(color.getRGB());
   }

   public static class_4588 buffer(class_4597 buffers, class_1921 layer) {
      return buffers.method_73477(layer);
   }

   public static class_1921 entityLayer(class_2960 texture) {
      return class_12249.method_75969(texture, true);
   }

   /** For the client's own models, whose triangles do not all wind the same way; the game's layer would shade some of them from behind. */
   public static class_1921 meshLayer(class_2960 texture) {
      return MESH_LAYERS.computeIfAbsent(
         texture, id -> layer("mesh", class_12247.method_75927(MESH).method_75934("Sampler0", id).method_75928().method_75935().method_75938())
      );
   }

   public static class_1921 glowLayer(class_2960 texture) {
      return GLOW_LAYERS.computeIfAbsent(
         texture, id -> layer("glow", class_12247.method_75927(GLOW).method_75934("Sampler0", id).method_75938())
      );
   }

   /** See-through and never shaded; the older version needs an alpha of at least a tenth. */
   public static class_1921 glassLayer(class_2960 texture) {
      return GLASS_LAYERS.computeIfAbsent(
         texture, id -> layer("glass", class_12247.method_75927(GLASS).method_75934("Sampler0", id).method_75937().method_75938())
      );
   }
}
