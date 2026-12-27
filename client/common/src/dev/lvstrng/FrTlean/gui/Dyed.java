package dev.lvstrng.FrTlean.gui;

import java.awt.Color;
import net.minecraft.class_332;

/**
 * A picture that can take another colour while it is shown. It is drawn in two layers then: how bright it is, and over that how much colour it has, in the
 * colour that is wanted now. So a colour that breathes costs nothing more than one that stands still.
 */
final class Dyed {
   private final Picture whole;
   private final String name;
   private final boolean fits;
   private Picture gray;
   private Picture color;

   Dyed(String name, boolean fits) {
      this.name = name;
      this.fits = fits;
      this.whole = new Picture(name, fits, Picture.Layer.WHOLE);
   }

   /** @param dye the colour it should have, or null for its own */
   boolean draw(class_332 context, float x, float y, float width, float height, float scale, float alpha, Color dye) {
      if (dye == null) {
         return this.whole.draw(context, x, y, width, height, scale, alpha);
      }

      this.split();
      // Both are asked, so that both are read.
      boolean below = this.gray.draw(context, x, y, width, height, scale, alpha);
      return this.color.draw(context, x, y, width, height, scale, below ? Picture.tint(dye.getRGB(), alpha) : 0) && below;
   }

   boolean draw(class_332 context, float x, float y, float width, float height, float u, float v, float u2, float v2, float angle, float alpha, Color dye) {
      if (dye == null) {
         return this.whole.draw(context, x, y, width, height, u, v, u2, v2, angle, alpha);
      }

      this.split();
      boolean below = this.gray.draw(context, x, y, width, height, u, v, u2, v2, angle, alpha);
      return this.color.draw(context, x, y, width, height, u, v, u2, v2, angle, below ? Picture.tint(dye.getRGB(), alpha) : 0) && below;
   }

   boolean draw(class_332 context, float x, float y, float width, float height, float alpha, Color dye) {
      return this.draw(context, x, y, width, height, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, alpha, dye);
   }

   private void split() {
      if (this.gray == null) {
         this.gray = new Picture(this.name, this.fits, Picture.Layer.GRAY);
         this.color = new Picture(this.name, this.fits, Picture.Layer.COLOR);
      }
   }
}
