package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.module.modules.client.Theme;
import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.class_332;

/** The picture behind a menu, and for the menus with flowers the petals that come down in front of it. */
final class PictureRoom {
   private static final int BUDS = 8;
   private final MenuStyle style;
   private final Dyed backdrop;
   private final Dyed thumb;
   /** How far across the picture lies what should be in the middle of the screen, or below 0 for the picture as it is. */
   private final float focus;
   private final float zoom;
   /** Whether what does not fit is cut off above, instead of below. */
   private final boolean stands;
   private final boolean lily;
   private Dyed petals;
   private Dyed small;
   private Dyed bloom;
   private Dyed buds;
   private final Random random = new Random(7);
   /** x, y, speed, size, angle, spin, phase, picture */
   private final float[][] falling;
   private float time;

   private PictureRoom(MenuStyle style, String name, float focus, float zoom, boolean stands, int petals) {
      this.style = style;
      this.backdrop = new Dyed(name + ".jpg", true);
      this.thumb = new Dyed(name.replace("backdrop", "") + (name.endsWith("backdrop") ? "thumb.jpg" : "-thumb.jpg"), false);
      this.focus = focus;
      this.zoom = zoom;
      this.stands = stands;
      this.lily = style == MenuStyle.WHITE_LILY;
      this.falling = new float[petals][];
      if (petals > 0) {
         String flower = this.lily ? "flowers/lily-" : "flowers/";
         this.petals = new Dyed(flower + "petals.png", false);
         this.small = this.lily ? new Dyed("flowers/lily-petals-small.png", false) : this.petals;
         this.bloom = this.lily ? new Dyed("flowers/lily.png", false) : null;
         this.buds = new Dyed(flower + "switch.png", false);
      }
   }

   /** The colour the pictures wear, or null for their own. */
   private Color dye() {
      return this.style.iris();
   }

   /** One for every look that has a picture. */
   static Map<MenuStyle, PictureRoom> all() {
      Map<MenuStyle, PictureRoom> rooms = new EnumMap<>(MenuStyle.class);

      for (PictureRoom room : new PictureRoom[]{
         new PictureRoom(MenuStyle.ANIME_FLOWERS, "flowers/backdrop", -1.0F, 1.02F, false, 34),
         // The eye in the picture of the lily is where the ring of sections turns around.
         new PictureRoom(MenuStyle.WHITE_LILY, "flowers/lily-backdrop", 0.4805F, 1.06F, false, 26),
         new PictureRoom(MenuStyle.BEHIND_GLASS, "rooms/behind-glass", 0.5F, 1.06F, true, 0),
         new PictureRoom(MenuStyle.LATE_NIGHT, "rooms/late-night", 0.5F, 1.02F, true, 0)
      }) {
         rooms.put(room.style, room);
      }

      return rooms;
   }

   /**
    * Call between Draw.begin and Draw.end.
    *
    * @param scale how many pixels of the window one unit has
    * @param grown how much larger than usual the picture is, usually 1
    * @param look moves the picture a little, from -1 to 1
    */
   void draw(class_332 context, float width, float height, float scale, float grown, float delta, float look, float alpha) {
      this.time += delta;
      float tall = Math.round(Math.max(height, width * 9.0F / 16.0F) * this.zoom * grown * scale) / scale;
      float wide = Math.round(tall * 16.0F / 9.0F * scale) / scale;
      float x = this.focus >= 0.0F ? Math.max(width - wide, Math.min(0.0F, width * 0.5F - wide * this.focus - look * 7.0F)) : -look * 7.0F - 9.0F;
      // On whole pixels, where the picture stays as sharp as it is
      x = Math.round(x * scale) / scale;
      float y = this.stands ? Math.round((height - tall) * scale) / scale : 0.0F;
      if (!this.backdrop.draw(context, x, y, wide, tall, scale, alpha, this.dye()) && !this.thumb.draw(context, x, y, wide, tall, alpha, this.dye())) {
         // Nothing is read yet; the small picture is there first.
         ClickGui.rect(context, new Color(this.style.paper.getRGB() & 0xFFFFFF | Math.round(255.0F * alpha) << 24, true), 0.0F, 0.0F, width, height, 0.0F);
      }

      for (int i = 0; i < this.falling.length; i++) {
         float[] p = this.falling[i];
         if (p == null || p[1] > height + 40.0F || p[0] > width + 40.0F) {
            boolean first = p == null;
            p = this.falling[i] = new float[8];
            p[0] = this.random.nextFloat() * width * 0.95F - width * 0.15F;
            p[1] = first ? this.random.nextFloat() * height : -100.0F;
            p[3] = 9.0F + this.random.nextFloat() * this.random.nextFloat() * 26.0F;
            if (this.lily) {
               // Whole flowers are larger than single petals.
               p[7] = this.random.nextInt(4);
               p[3] = (p[7] > 2.5F ? 44.0F : 26.0F) + this.random.nextFloat() * this.random.nextFloat() * 54.0F;
            }
            p[2] = 22.0F + p[3] * (this.lily ? 0.7F : 1.8F);
            p[4] = this.random.nextFloat() * 360.0F;
            p[5] = (this.random.nextFloat() - 0.5F) * 130.0F;
            p[6] = this.random.nextFloat() * 6.28F;
            if (!this.lily) {
               p[7] = this.random.nextInt(4);
            }
         }

         float wave = (float)Math.sin(this.time * 1.4F + p[6]);
         p[0] += (24.0F + 26.0F * wave + p[3] * 0.6F) * delta;
         p[1] += p[2] * (1.0F - 0.35F * wave) * delta;
         p[4] += p[5] * delta;
         float turn = 0.45F + 0.55F * Math.abs((float)Math.sin(this.time * 1.1F + p[6] * 2.0F));
         (p[3] < 58.0F ? this.small : this.petals).draw(context, p[0], p[1], p[3], p[3] * turn, p[7] / 4.0F, 0.0F, (p[7] + 1.0F) / 4.0F, 1.0F, p[4], alpha * 0.92F, this.dye());
      }
   }

   void thumbnail(class_332 context, float x, float y, float width, float height, float alpha) {
      this.thumb.draw(context, x, y, width, height, alpha, Theme.active() ? Theme.main() : null);
   }

   /** The switch of a menu with flowers: a bud that opens. */
   void bud(class_332 context, float x, float y, float size, float open, float alpha) {
      if (this.bloom != null && size > 80.0F && open >= 1.0F) {
         this.bloom.draw(context, x - size / 2.0F, y - size / 2.0F, size, size, alpha, this.dye());
         return;
      }

      float at = Math.max(0.0F, Math.min(1.0F, open)) * (BUDS - 1);
      int frame = Math.min(BUDS - 1, (int)at);
      float part = at - frame;
      this.frame(context, x, y, size, frame, alpha);
      if (part > 0.02F && frame < BUDS - 1) {
         this.frame(context, x, y, size, frame + 1, alpha * part);
      }
   }

   private void frame(class_332 context, float x, float y, float size, int frame, float alpha) {
      this.buds.draw(context, x - size / 2.0F, y - size / 2.0F, size, size, (float)frame / BUDS, 0.0F, (frame + 1.0F) / BUDS, 1.0F, 0.0F, alpha, this.dye());
   }
}
