package dev.lvstrng.FrTlean.gui;

import flipperv2.rt.Draw;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import javax.imageio.ImageIO;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_332;

public final class GuiImage {
   public static final GuiImage CRYSTAL = new GuiImage("/assets/flipperv2/textures/gui/crystal.png", true);
   public static final GuiImage SWORD = new GuiImage("/assets/flipperv2/textures/gui/sword.png", true);
   public static final GuiImage MARK = new GuiImage("/assets/flipperv2/textures/gui/mark.png", false);
   private static final int SIZE = 128;
   private final String path;
   /** Keeps only the outline of the picture, so it can be drawn in any colour. */
   private final boolean shapeOnly;
   private class_1043 tex;
   private boolean failed;

   private GuiImage(String var1, boolean var2) {
      this.path = var1;
      this.shapeOnly = var2;
   }

   private class_1043 texture() {
      if (this.tex == null && !this.failed) {
         try (InputStream var1 = GuiImage.class.getResourceAsStream(this.path)) {
            BufferedImage var2 = ImageIO.read(var1);
            BufferedImage var3 = new BufferedImage(128, 128, 2);
            Graphics2D var4 = var3.createGraphics();
            var4.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            var4.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            var4.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double var5 = Math.min(128.0 / var2.getWidth(), 128.0 / var2.getHeight());
            int var7 = (int)Math.round(var2.getWidth() * var5);
            int var8 = (int)Math.round(var2.getHeight() * var5);
            var4.drawImage(var2, (128 - var7) / 2, (128 - var8) / 2, var7, var8, null);
            var4.dispose();
            class_1011 var9 = new class_1011(128, 128, true);

            for (int var10 = 0; var10 < 128; var10++) {
               for (int var11 = 0; var11 < 128; var11++) {
                  int var12 = var3.getRGB(var11, var10) | (this.shapeOnly ? 0xFFFFFF : 0);
                  int var13 = var12 & -16711936 | var12 >> 16 & 0xFF | (var12 & 0xFF) << 16;
                  var9.method_4305(var11, var10, var13);
               }
            }

            this.tex = Draw.texture(this.path, var9, true);
         } catch (Exception var16) {
            this.failed = true;
         }
      }

      return this.tex;
   }

   public boolean draw(class_332 var1, float var2, float var3, float var4, Color var5) {
      class_1043 var6 = this.texture();
      if (var6 != null && var5.getAlpha() > 2) {
         float[] quad = {
            var2 - var4, var3 + var4, 0.0F, 1.0F, var2 + var4, var3 + var4, 1.0F, 1.0F,
            var2 + var4, var3 - var4, 1.0F, 0.0F, var2 - var4, var3 - var4, 0.0F, 0.0F
         };
         Draw.quads(var1, Draw.pose(var1).method_23760().method_23761(), var6, quad, 1, var5.getRGB());
         return true;
      } else {
         return var6 != null;
      }
   }
}
