package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Draw;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.class_1011;
import net.minecraft.class_2960;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_4608;
import net.minecraft.class_4587.class_4665;
import org.joml.Vector3f;

/** The chrome eye of the menu as a thing in the world: its pictures on a curved front, closed chrome behind. */
final class ChromeEye {
   private static final int FRAMES = 8;
   private static final int WIDTH = 384;
   private static final int HEIGHT = 256;
   private static final class_2960[] PICTURES = new class_2960[FRAMES];
   private static volatile boolean loading;
   private static boolean ready;

   private ChromeEye() {
   }

   /** Puts the pictures together away from the game's own thread. */
   static void load() {
      if (loading) {
         return;
      }

      loading = true;
      Thread reader = new Thread(() -> {
         try {
            class_1011[][] all = new class_1011[FRAMES][];

            for (int i = 0; i < FRAMES; i++) {
               class_1011 whole = new class_1011(WIDTH, HEIGHT, true);
               lay(whole, "ball", WIDTH, HEIGHT);
               lay(whole, "lens", 193, 193);
               lay(whole, "pupil", 180, 180);
               lay(whole, "gloss", WIDTH, HEIGHT);
               int lid = i * 15 / (FRAMES - 1);
               lay(whole, "lids-" + (lid < 10 ? "0" : "") + lid, WIDTH, HEIGHT);
               all[i] = Doll.levels(whole);
            }

            FrTlean.mc.execute(() -> {
               for (int i = 0; i < FRAMES; i++) {
                  PICTURES[i] = class_2960.method_60655("flipperv2", "chrome_eye_" + i);
                  FrTlean.mc.method_1531().method_4616(PICTURES[i], Draw.layered("chrome eye " + i, all[i]));
               }

               ready = true;
            });
         } catch (IOException | RuntimeException e) {
            // Silent
         }
      }, "Render worker");
      reader.setDaemon(true);
      reader.start();
   }

   /** One picture over the middle of what is there already. */
   private static void lay(class_1011 whole, String name, int width, int height) throws IOException {
      try (InputStream in = ChromeEye.class.getResourceAsStream("/assets/flipperv2/textures/eye/small-chrome-" + name + ".png"); class_1011 picture = class_1011.method_4309(in)) {
         int left = (WIDTH - width) / 2;
         int top = (HEIGHT - height) / 2;

         for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
               if (left + x < 0 || top + y < 0 || left + x >= WIDTH || top + y >= HEIGHT) {
                  continue;
               }

               int over = Draw.pixel(picture, x * picture.method_4307() / width, y * picture.method_4323() / height);
               int under = Draw.pixel(whole, left + x, top + y);
               float a = (over >>> 24) / 255.0F;
               float b = (under >>> 24) / 255.0F * (1.0F - a);
               float sum = a + b;
               if (sum <= 0.0F) {
                  continue;
               }

               int out = Math.round(sum * 255.0F) << 24;

               for (int shift = 0; shift < 24; shift += 8) {
                  out |= Math.round(((over >> shift & 0xFF) * a + (under >> shift & 0xFF) * b) / sum) << shift;
               }

               Draw.pixel(whole, left + x, top + y, out);
            }
         }
      }
   }

   /** Around the origin, one block wide, looking to -z. */
   static void draw(class_4587 pose, class_4597 buffers, float open) {
      if (!ready) {
         return;
      }

      class_4665 entry = pose.method_23760();
      shell(entry, Draw.buffer(buffers, Draw.meshLayer(PICTURES[0])), 0.20F);
      shell(entry, Draw.buffer(buffers, Draw.meshLayer(PICTURES[Math.round(Math.max(0.0F, Math.min(1.0F, open)) * (FRAMES - 1))])), -0.24F);
   }

   private static void shell(class_4665 entry, class_4588 out, float deep) {
      int across = 16;
      int down = 10;

      for (int i = 0; i < across; i++) {
         for (int j = 0; j < down; j++) {
            for (int k = 0; k < 4; k++) {
               float u = (float)(i + (k == 0 || k == 3 ? 0 : 1)) / across;
               float v = (float)(j + (k < 2 ? 1 : 0)) / down;
               float x = u - 0.5F;
               float y = (0.5F - v) * 2.0F / 3.0F;
               float round = x * x / 0.22F + y * y / 0.085F;
               Vector3f at = entry.method_23761().transformPosition(new Vector3f(-x, y, deep * (float)Math.sqrt(Math.max(0.0F, 1.0F - round))));
               out.method_23919(at.x, at.y, at.z, -1, u, v, class_4608.field_21444, KillEffects.FULL_BRIGHT, 0.0F, 1.0F, 0.0F);
            }
         }
      }
   }
}
