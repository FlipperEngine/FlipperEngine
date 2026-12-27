package flipperengine.injector;

import flipperengine.eye.EyeMotion;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.awt.image.DataBufferInt;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;

/**
 * The eye: rendered lid frames over an eyeball whose iris and pupil move on their own, with nothing around it. Everything is grey, so it is mixed here as
 * single bytes on all processors; Java's own picture drawing needs far longer than one frame for this many see-through layers.
 */
final class Eye {
   static final int FRAMES = 16;
   /** The width of the pictures. Dense screens stretch them. */
   static final int WIDTH = 690;
   /** The size of the pictures; everything below is scaled from it. */
   private static final double PICTURE = 960.0;
   private static final int BANDS = 8;
   /** Up to here, in 1/64 frame, nothing of the eyeball can be seen. */
   private static final int SHUT = 12;

   /** Grey already multiplied with alpha, and alpha. */
   private record Layer(int width, int height, byte[] grey, byte[] alpha) {
   }

   private final Layer[] lids = new Layer[FRAMES];
   private volatile boolean ready;
   private volatile boolean asleep;
   private final int width;
   private final int height;
   private final int lensSize;
   private final int centerX;
   private final int centerY;
   private final double scale;
   private final BufferedImage shown;
   private final int[] pixels;
   private final EyeMotion motion;
   private Layer ball;
   private Layer lens;
   private Layer pupil;
   private Layer gloss;
   private long drawn = Long.MIN_VALUE;

   static int height(int width) {
      return width * 2 / 3;
   }

   static int lens(int width) {
      return (int)Math.round(483.0 * width / PICTURE);
   }

   Eye(EyeMotion motion) {
      this.motion = motion;
      this.width = WIDTH;
      this.height = height(WIDTH);
      this.scale = WIDTH / PICTURE;
      this.lensSize = lens(WIDTH);
      this.centerX = WIDTH / 2;
      this.centerY = (int)Math.round(326.0 * this.scale);
      this.shown = new BufferedImage(this.width, this.height, BufferedImage.TYPE_INT_ARGB_PRE);
      this.pixels = ((DataBufferInt)this.shown.getRaster().getDataBuffer()).getData();
      Thread reader = new Thread(this::read, "eye");
      reader.setDaemon(true);
      reader.start();
   }

   /** The shut eye comes first in the file and can be shown while the rest is still on its way. */
   private void read() {
      try (DataInputStream in = new DataInputStream(new BufferedInputStream(Eye.class.getResourceAsStream("/eye/eye.pack"), 1 << 16))) {
         for (int i = 0; i < FRAMES; i++) {
            this.lids[i] = layer(in, i == 0 ? null : this.lids[i - 1]);
            this.asleep = true;
         }

         this.ball = layer(in, null);
         this.lens = layer(in, null);
         this.pupil = layer(in, null);
         this.gloss = layer(in, null);
         this.ready = true;
      } catch (IOException e) {
         throw new IllegalStateException("The pictures of the eye are damaged", e);
      }
   }

   private static Layer layer(DataInputStream in, Layer before) throws IOException {
      BufferedImage grey = picture(in);
      byte[] greys = next(grey, before == null ? null : before.grey);
      return new Layer(grey.getWidth(), grey.getHeight(), greys, next(picture(in), before == null ? null : before.alpha));
   }

   private static BufferedImage picture(DataInputStream in) throws IOException {
      return ImageIO.read(new ByteArrayInputStream(in.readNBytes(in.readInt())));
   }

   /** What a picture in the file stands for: itself, or half of what changed since the one before it, around 128. */
   static byte[] next(BufferedImage picture, byte[] before) {
      byte[] data = ((DataBufferByte)picture.getRaster().getDataBuffer()).getData();

      for (int i = 0; before != null && i < data.length; i++) {
         data[i] = (byte)Math.clamp((before[i] & 255) + ((data[i] & 255) - 128) * 2, 0, 255);
      }

      return data;
   }

   void paint(Graphics2D g, double x, double y, int width) {
      if (!this.asleep) {
         return;
      }

      boolean all = this.ready;
      // Positions in 1/16 pixel and lids in 1/64 frame: finer changes are not visible, and an eye at rest costs nothing.
      int at = all ? (int)Math.round(this.motion.open() * (FRAMES - 1) * 64.0) : 0;
      boolean shut = at <= SHUT;
      int lookX = shut ? 0 : (int)Math.round(this.motion.lookX() * 46.0 * this.scale * 16.0);
      int lookY = shut ? 0 : (int)Math.round(this.motion.lookY() * 26.0 * this.scale * 16.0);
      int wide = shut ? 128 : (int)Math.round(this.motion.pupil() * 128.0);
      long state = (all ? 1L << 40 : 0L) | (long)wide << 41 | (long)at << 24 | (long)(lookX + 2048) << 12 | lookY + 2048;
      if (state != this.drawn) {
         this.drawn = state;
         IntStream.range(0, BANDS).parallel().forEach(i -> this.mix(at, lookX, lookY, wide, this.height * i / BANDS, this.height * (i + 1) / BANDS));
      }

      AffineTransform place = AffineTransform.getTranslateInstance(x, y);
      place.scale((double)width / this.width, (double)width / this.width);
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      g.drawImage(this.shown, place, null);
   }

   private void mix(int at, int lookX, int lookY, int wide, int from, int to) {
      Layer lid = this.lids[at >> 6];
      int part = at & 63;
      Layer next = part == 0 ? lid : this.lids[(at >> 6) + 1];
      int lensX = (this.centerX * 16 - this.lensSize * 8 + lookX) * 16;
      int lensY = (this.centerY * 16 - this.lensSize * 8 + lookY) * 16;
      int half = this.lensSize * 128;
      int glossX = lookX * 16 * 14 / 46;
      int glossY = lookY * 16 * 8 / 26;

      for (int y = from; y < to; y++) {
         for (int x = 0, i = y * this.width; x < this.width; x++, i++) {
            int alpha = ((lid.alpha[i] & 255) * (64 - part) + (next.alpha[i] & 255) * part) >> 6;
            int grey = ((lid.grey[i] & 255) * (64 - part) + (next.grey[i] & 255) * part) >> 6;
            if (alpha < 255 && at > SHUT) {
               int ballAlpha = this.ball.alpha[i] & 255;
               if (ballAlpha > 0) {
                  // The iris and the pupil stay on the ball, so its edge is theirs as well.
                  int under = Math.min(255, (this.ball.grey[i] & 255) * 255 / ballAlpha);
                  int inX = x * 256 - lensX;
                  int inY = y * 256 - lensY;
                  under = over(this.lens, inX, inY, under);
                  under = over(this.pupil, (inX - half) * 128 / wide + half, (inY - half) * 128 / wide + half, under);
                  under = Math.min(255, over(this.gloss, x * 256 - glossX, y * 256 - glossY, under));
                  int left = div255(ballAlpha * (255 - alpha));
                  grey += div255(under * left);
                  alpha += left;
               }
            }

            alpha = Math.min(255, alpha);
            grey = Math.min(alpha, grey);
            this.pixels[i] = alpha << 24 | grey << 16 | grey << 8 | grey;
         }
      }
   }

   private static int div255(int value) {
      return (value + 128) * 257 >> 16;
   }

   /** Puts one point of a layer, given in 1/256 pixel, over {@code under}. */
   private static int over(Layer layer, int x, int y, int under) {
      int left = x >> 8;
      int top = y >> 8;
      if (left < 0 || top < 0 || left >= layer.width - 1 || top >= layer.height - 1) {
         return under;
      }

      int i = top * layer.width + left;
      int fx = x & 255;
      int fy = y & 255;
      int alpha = blend(layer.alpha, i, layer.width, fx, fy);
      return alpha == 0 ? under : blend(layer.grey, i, layer.width, fx, fy) + div255(under * (255 - alpha));
   }

   private static int blend(byte[] data, int i, int width, int fx, int fy) {
      int above = (data[i] & 255) * (256 - fx) + (data[i + 1] & 255) * fx;
      int below = (data[i + width] & 255) * (256 - fx) + (data[i + width + 1] & 255) * fx;
      return above * (256 - fy) + below * fy + 32768 >> 16;
   }
}
