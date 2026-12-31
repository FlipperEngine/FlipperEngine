package flipperv2.rt;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

/**
 * The frosted picture behind the menu. The game's own blur reads many points around every pixel of the full window, several times over; this one
 * makes the picture small and large again, which looks alike and costs the graphics card a fraction.
 */
public final class Frost {
   private static final int DEEPEST = 4;
   private static final int[] BUFFERS = new int[DEEPEST];
   private static final int[] PICTURES = new int[DEEPEST];
   private static int wide;
   private static int tall;
   private static int own;

   private Frost() {
   }

   /** @param texture the picture of the window */
   public static void texture(int texture, int width, int height, int strength) {
      int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
      int write = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
      if (own == 0) {
         own = GL30.glGenFramebuffers();
      }

      GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, own);
      GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
      frost(own, width, height, strength);
      GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
      GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, write);
   }

   /** @param buffer what the window is drawn into */
   public static void buffer(int buffer, int width, int height, int strength) {
      int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
      int write = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
      frost(buffer, width, height, strength);
      GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
      GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, write);
   }

   private static void frost(int buffer, int width, int height, int strength) {
      if (width != wide || height != tall) {
         make(width, height);
      }

      // The strength is the game's own setting, from 1 to 10
      int deep = strength <= 2 ? 2 : strength <= 6 ? 3 : 4;
      boolean cut = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
      if (cut) {
         GL11.glDisable(GL11.GL_SCISSOR_TEST);
      }

      for (int i = 0; i < deep; i++) {
         copy(i == 0 ? buffer : BUFFERS[i - 1], i, BUFFERS[i], i + 1);
      }

      for (int i = deep; i > 0; i--) {
         copy(BUFFERS[i - 1], i, i == 1 ? buffer : BUFFERS[i - 2], i - 1);
      }

      if (cut) {
         GL11.glEnable(GL11.GL_SCISSOR_TEST);
      }
   }

   /** Each step is half as wide and half as high as the one before. */
   private static int size(int full, int step) {
      return Math.max(1, full >> step);
   }

   private static void copy(int from, int step, int to, int other) {
      GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from);
      GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to);
      GL30.glBlitFramebuffer(
         0, 0, size(wide, step), size(tall, step), 0, 0, size(wide, other), size(tall, other), GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR
      );
   }

   private static void make(int width, int height) {
      wide = width;
      tall = height;
      int bound = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

      for (int i = 0; i < DEEPEST; i++) {
         if (BUFFERS[i] == 0) {
            BUFFERS[i] = GL30.glGenFramebuffers();
            PICTURES[i] = GL11.glGenTextures();
         }

         GL11.glBindTexture(GL11.GL_TEXTURE_2D, PICTURES[i]);
         GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
         GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
         GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
         GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
         GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, size(width, i + 1), size(height, i + 1), 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, 0L);
         GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, BUFFERS[i]);
         GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, PICTURES[i], 0);
      }

      GL11.glBindTexture(GL11.GL_TEXTURE_2D, bound);
   }
}
