package dev.lvstrng.FrTlean.gui;

import flipperv2.rt.Draw;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.font.LineMetrics;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_332;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class UiFont {
   public static final UiFont MEDIUM = new UiFont("/assets/flipperv2/font/Geist-SemiBold.ttf");
   public static final UiFont MARU = new UiFont("/assets/flipperv2/font/ZenMaru.ttf");
   public static final UiFont WIDE = new UiFont("/assets/flipperv2/font/Anybody.ttf");
   public static final UiFont HOST = new UiFont("/assets/flipperv2/font/Host.ttf");
   public static final UiFont HOST_BOLD = new UiFont("/assets/flipperv2/font/Host-SemiBold.ttf");
   private static final float REF = 40.0F;
   private static final int FIRST = 32;
   private static final String EXTRA = "·…–—•";
   private static final FontRenderContext FRC = new FontRenderContext(null, true, true);
   private final String path;
   private volatile Font base;
   private float lineH;
   private float ascent;
   private final float[] adv = new float[256];
   private final Map<Character, Float> advExtra = new HashMap<>();
   private final Map<Integer, UiFont.Atlas> atlases = new HashMap<>();

   private UiFont(String var1) {
      this.path = var1;
   }

   /** Reads the menu's fonts ahead of time, on the caller's thread. */
   public static void prepare() {
      for (UiFont font : new UiFont[]{HOST, HOST_BOLD, WIDE}) {
         font.base();
      }
   }

   /** The font itself, for pictures of words. Its size is that of the 40 it was read with. */
   Font base() {
      return this.base != null ? this.base : this.load();
   }

   private synchronized Font load() {
      if (this.base == null) {
         Font var1 = null;
         String var2 = this.path.startsWith("system:") ? this.path.substring(7) : this.path;

         for (String var6 : var2.split("\\|")) {
            try {
               if (var6.startsWith("/")) {
                  try (InputStream var7 = UiFont.class.getResourceAsStream(var6)) {
                     var1 = Font.createFont(0, var7).deriveFont(40.0F);
                  }
               } else {
                  String var18 = System.getenv("WINDIR") == null ? "C:\\Windows\\Fonts" : System.getenv("WINDIR") + "\\Fonts";
                  File var8 = new File(var18, var6);
                  if (var8.isFile()) {
                     var1 = Font.createFont(0, var8).deriveFont(40.0F);
                  }
               }
            } catch (Exception var12) {
               var1 = null;
            }

            if (var1 != null) {
               break;
            }
         }

         if (var1 == null) {
            var1 = new Font("SansSerif", 0, 40);
         }

         LineMetrics var13 = var1.getLineMetrics("Hg", FRC);
         this.lineH = var13.getAscent() + var13.getDescent() + var13.getLeading();
         this.ascent = var13.getAscent() + var13.getLeading() / 2.0F;

         for (int var14 = 0; var14 < 256; var14++) {
            this.adv[var14] = var14 < 32 ? 0.0F : (float)var1.getStringBounds(String.valueOf((char)var14), FRC).getWidth();
         }

         for (char var19 : "·…–—•".toCharArray()) {
            this.advExtra.put(var19, (float)var1.getStringBounds(String.valueOf(var19), FRC).getWidth());
         }

         this.base = var1;
      }

      return this.base;
   }

   private float advance40(char var1) {
      if (var1 < 256) {
         return this.adv[var1];
      } else {
         Float var2 = this.advExtra.get(var1);
         return var2 != null ? var2 : this.adv[63];
      }
   }

   /** Whether every sign of the text can be drawn. */
   public boolean has(CharSequence text) {
      Font font = this.base();

      for (int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         if (c < 32 || c >= 256 && !this.advExtra.containsKey(c) || !font.canDisplay(c)) {
            return false;
         }
      }

      return true;
   }

   public float width(CharSequence var1, float var2) {
      this.base();
      float var3 = 0.0F;

      for (int var4 = 0; var4 < var1.length(); var4++) {
         var3 += this.advance40(var1.charAt(var4));
      }

      return var3 * var2 / this.lineH;
   }

   public void draw(class_332 var1, CharSequence var2, float var3, float var4, float var5, int var6) {
      int var7 = var6 >>> 24;
      if (var2 != null && var2.length() != 0 && var7 >= 4) {
         this.base();
         Matrix4f var8 = Draw.pose(var1).method_23760().method_23761();
         float var9 = (float)Math.sqrt(var8.m00() * var8.m00() + var8.m01() * var8.m01());
         if (!(var9 <= 0.0F)) {
            int var10 = Math.max(16, Math.round(var5 * var9 * 4.0F));
            UiFont.Atlas var11 = this.atlases.get(var10);
            if (var11 == null) {
               var11 = new UiFont.Atlas(this, var10 / 4.0F);
               this.atlases.put(var10, var11);
            }

            float var12 = var10 / 4.0F / this.lineH;
            Vector3f var13 = var8.transformPosition(new Vector3f(var3, var4 - var5 * 0.5F, 0.0F));
            float var14 = Math.round(var13.x);
            float var15 = Math.round(var13.y + this.ascent * var12);
            float[] quads = new float[var2.length() * 16];
            float var22 = 0.0F;
            int var23 = 0;

            for (int var24 = 0; var24 < var2.length(); var24++) {
               char var25 = var2.charAt(var24);
               UiFont.Glyph var26 = var11.glyph(var25);
               if (var26 != null && var26.w > 0) {
                  float var27 = var14 + Math.round(var22) + var26.offX;
                  float var28 = var15 + var26.offY;
                  float var29 = (float)var26.x / var11.w;
                  float var30 = (float)var26.y / var11.h;
                  float var31 = (float)(var26.x + var26.w) / var11.w;
                  float var32 = (float)(var26.y + var26.h) / var11.h;
                  float right = var27 + var26.w;
                  float bottom = var28 + var26.h;
                  float[] quad = {var27, bottom, var29, var32, right, bottom, var31, var32, right, var28, var31, var30, var27, var28, var29, var30};
                  System.arraycopy(quad, 0, quads, var23 * 16, 16);
                  var23++;
               }

               var22 += this.advance40(var25) * var12;
            }

            if (var23 > 0) {
               Draw.quads(var1, new Matrix4f(), var11.tex, quads, var23, var6);
            }
         }
      }
   }

   private static final class Atlas {
      final Map<Character, UiFont.Glyph> glyphs = new HashMap<>();
      final class_1043 tex;
      final int w;
      final int h;

      Atlas(UiFont var1, float var2) {
         Font var3 = var1.base.deriveFont(40.0F * var2 / var1.lineH);
         StringBuilder var4 = new StringBuilder();

         for (int var5 = 33; var5 < 256; var5++) {
            if (var5 < 127 || var5 >= 160) {
               var4.append((char)var5);
            }
         }

         var4.append("·…–—•");
         byte var17 = 2;
         short var6 = 1024;
         int var7 = 0;
         int var8 = 0;
         int var9 = 0;
         HashMap<Character, GlyphVector> var10 = new HashMap<>();

         for (int var11 = 0; var11 < var4.length(); var11++) {
            char var12 = var4.charAt(var11);
            if (var3.canDisplay(var12)) {
               GlyphVector var13 = var3.createGlyphVector(UiFont.FRC, String.valueOf(var12));
               Rectangle var14 = var13.getPixelBounds(UiFont.FRC, 0.0F, 0.0F);
               UiFont.Glyph var15 = new UiFont.Glyph();
               var15.w = var14.width + var17 * 2;
               var15.h = var14.height + var17 * 2;
               var15.offX = var14.x - var17;
               var15.offY = var14.y - var17;
               if (var14.width > 0 && var14.height > 0) {
                  if (var7 + var15.w > var6) {
                     var7 = 0;
                     var8 += var9;
                     var9 = 0;
                  }

                  var15.x = var7;
                  var15.y = var8;
                  var7 += var15.w;
                  var9 = Math.max(var9, var15.h);
                  this.glyphs.put(var12, var15);
                  var10.put(var12, var13);
               } else {
                  var15.w = 0;
                  this.glyphs.put(var12, var15);
               }
            }
         }

         this.w = var6;
         this.h = Math.max(1, var8 + var9);
         BufferedImage var18 = new BufferedImage(this.w, this.h, 2);
         Graphics2D var19 = var18.createGraphics();
         var19.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
         var19.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
         var19.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
         var19.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
         var19.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
         var19.setColor(Color.WHITE);

         for (Entry<Character, GlyphVector> var22 : var10.entrySet()) {
            UiFont.Glyph var24 = this.glyphs.get(var22.getKey());
            var19.drawGlyphVector((GlyphVector)var22.getValue(), var24.x - var24.offX, var24.y - var24.offY);
         }

         var19.dispose();
         class_1011 var21 = new class_1011(this.w, this.h, true);

         for (int var23 = 0; var23 < this.h; var23++) {
            for (int var25 = 0; var25 < this.w; var25++) {
               int var16 = var18.getRGB(var25, var23) >>> 24;
               var21.method_4305(var25, var23, var16 << 24 | 16777215);
            }
         }

         this.tex = Draw.texture("font atlas", var21, true);
      }

      UiFont.Glyph glyph(char var1) {
         if (!Character.isWhitespace(var1) && !Character.isSpaceChar(var1)) {
            UiFont.Glyph var2 = this.glyphs.get(var1);
            return var2 != null ? var2 : this.glyphs.get('?');
         } else {
            return null;
         }
      }
   }

   private static final class Glyph {
      int x;
      int y;
      int w;
      int h;
      int offX;
      int offY;
   }
}
