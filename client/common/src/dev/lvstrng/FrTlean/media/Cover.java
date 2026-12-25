package dev.lvstrng.FrTlean.media;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/** The picture of a song or a video, and the colours that go with it. */
public final class Cover {
   private static final int LARGEST = 8 << 20;

   private Cover() {
   }

   /** Reads the picture the player named, or gives null. Nothing is sent along when it lies on the web. */
   public static BufferedImage load(Track track) {
      try {
         byte[] data = track.picture() != null ? track.picture() : read(track.art());
         return data == null ? null : trim(decode(data));
      } catch (IOException | RuntimeException e) {
         return null;
      }
   }

   static byte[] read(String art) throws IOException {
      if (art == null) {
         return null;
      }

      if (art.startsWith("data:")) {
         int comma = art.indexOf(',');
         return comma > 0 && art.substring(0, comma).endsWith(";base64") && art.length() < LARGEST ? Base64.getDecoder().decode(art.substring(comma + 1)) : null;
      }

      if (art.startsWith("/") || art.startsWith("file:")) {
         Path file = art.startsWith("/") ? Path.of(art) : Path.of(URI.create(art.replace(" ", "%20")).getPath());
         return Files.isRegularFile(file) && Files.size(file) <= LARGEST ? Files.readAllBytes(file) : null;
      }

      if (!art.startsWith("https://")) {
         return null;
      }

      HttpURLConnection web = (HttpURLConnection)URI.create(art).toURL().openConnection();
      web.setConnectTimeout(4000);
      web.setReadTimeout(4000);

      try (InputStream in = web.getInputStream()) {
         byte[] data = in.readNBytes(LARGEST + 1);
         return data.length > LARGEST ? null : data;
      } finally {
         web.disconnect();
      }
   }

   private static BufferedImage decode(byte[] data) throws IOException {
      try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
         Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
         if (!readers.hasNext()) {
            return null;
         }

         ImageReader reader = readers.next();

         try {
            reader.setInput(in, true, true);
            // A small file can hold a picture that would fill the memory
            return (long)reader.getWidth(0) * reader.getHeight(0) > 36_000_000L ? null : reader.read(0);
         } finally {
            reader.dispose();
         }
      }
   }

   /** Without the black bars some videos carry above and below. */
   private static BufferedImage trim(BufferedImage image) {
      if (image == null) {
         return null;
      }

      int height = image.getHeight();
      int top = 0;
      int bottom = 0;

      while (top < height / 4 && black(image, top)) {
         top++;
      }

      while (bottom < height / 4 && black(image, height - 1 - bottom)) {
         bottom++;
      }

      int cut = Math.min(top, bottom);
      return cut < height / 40 || cut >= height / 4 ? image : image.getSubimage(0, cut, image.getWidth(), height - cut * 2);
   }

   private static boolean black(BufferedImage image, int y) {
      for (int x = 0; x < image.getWidth(); x += Math.max(1, image.getWidth() / 48)) {
         int c = image.getRGB(x, y);
         if ((c >> 16 & 0xFF) + (c >> 8 & 0xFF) + (c & 0xFF) > 48) {
            return false;
         }
      }

      return true;
   }

   /** Scaled in halves, so that nothing is skipped, and cut to the wanted shape around its middle. */
   public static BufferedImage fit(BufferedImage image, int width, int height) {
      double shape = (double)width / height;
      int w = Math.min(image.getWidth(), (int)Math.round(image.getHeight() * shape));
      int h = Math.min(image.getHeight(), (int)Math.round(image.getWidth() / shape));
      BufferedImage at = image.getSubimage((image.getWidth() - w) / 2, (image.getHeight() - h) / 2, Math.max(1, w), Math.max(1, h));

      while (at.getWidth() > width * 2 && at.getHeight() > height * 2) {
         at = scale(at, at.getWidth() / 2, at.getHeight() / 2);
      }

      return scale(at, width, height);
   }

   public static BufferedImage scale(BufferedImage image, int width, int height) {
      BufferedImage out = new BufferedImage(Math.max(1, width), Math.max(1, height), BufferedImage.TYPE_INT_RGB);
      Graphics2D g = out.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      g.drawImage(image, 0, 0, out.getWidth(), out.getHeight(), null);
      g.dispose();
      return out;
   }

   /** The colour that stands out in a picture, made light enough to read on a dark ground. White for a grey picture. */
   public static Color accent(BufferedImage image) {
      BufferedImage small = fit(image, 48, 48);
      double[] weight = new double[36];
      double[][] sum = new double[36][3];
      float[] hsb = new float[3];

      for (int y = 0; y < 48; y++) {
         for (int x = 0; x < 48; x++) {
            int c = small.getRGB(x, y);
            Color.RGBtoHSB(c >> 16 & 0xFF, c >> 8 & 0xFF, c & 0xFF, hsb);
            if (hsb[1] < 0.20F || hsb[2] < 0.18F) {
               continue;
            }

            double counts = hsb[1] * hsb[1] * hsb[2];
            int bin = Math.min(35, (int)(hsb[0] * 36.0F));
            weight[bin] += counts;
            sum[bin][0] += (c >> 16 & 0xFF) * counts;
            sum[bin][1] += (c >> 8 & 0xFF) * counts;
            sum[bin][2] += (c & 0xFF) * counts;
         }
      }

      int best = 0;
      double most = 0.0;

      for (int i = 0; i < 36; i++) {
         double near = weight[i] + 0.6 * (weight[(i + 1) % 36] + weight[(i + 35) % 36]);
         if (near > most) {
            most = near;
            best = i;
         }
      }

      if (most < 14.0 || weight[best] <= 0.0) {
         return new Color(0xF1F1F4);
      }

      Color.RGBtoHSB((int)(sum[best][0] / weight[best]), (int)(sum[best][1] / weight[best]), (int)(sum[best][2] / weight[best]), hsb);
      float hue = hsb[0];
      float rich = Math.min(0.72F, Math.max(0.30F, hsb[1]));
      Color color = Color.getHSBColor(hue, rich, 1.0F);

      // Blue at its strongest is still dark to the eye
      while (light(color) < 0.62 && rich > 0.12F) {
         rich -= 0.03F;
         color = Color.getHSBColor(hue, rich, 1.0F);
      }

      return color;
   }

   public static double light(Color c) {
      return (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue()) / 255.0;
   }

   /** The picture out of focus and in the dark: a ground that belongs to it and that white words can stand on. */
   public static BufferedImage ground(BufferedImage image, Color accent, int width, int height) {
      BufferedImage soft = fit(image, 28, Math.max(4, Math.round(28.0F * height / width)));

      for (int i = 0; i < 3; i++) {
         soft = blur(soft);
      }

      // Dark yellow and orange turn to mud, so everything leans towards the colour that stands out
      float[] hsb = Color.RGBtoHSB(accent.getRed(), accent.getGreen(), accent.getBlue(), null);
      Color lean = Color.getHSBColor(hsb[0], Math.min(0.75F, hsb[1] * 1.3F), 1.0F);
      double[] pull = {lean.getRed(), lean.getGreen(), lean.getBlue()};
      double full = Math.max(1.0, Cover.light(lean) * 255.0);
      double sum = 0.0;
      double[][] rgb = new double[soft.getWidth() * soft.getHeight()][3];

      for (int i = 0; i < rgb.length; i++) {
         int c = soft.getRGB(i % soft.getWidth(), i / soft.getWidth());
         double grey = 0.299 * (c >> 16 & 0xFF) + 0.587 * (c >> 8 & 0xFF) + 0.114 * (c & 0xFF);

         for (int k = 0; k < 3; k++) {
            rgb[i][k] = Math.max(0.0, grey + ((c >> 16 - 8 * k & 0xFF) - grey) * 1.25) * 0.45 + pull[k] * grey / full * 0.55;
         }

         sum += grey;
      }

      double mean = sum / rgb.length;
      double dim = Math.min(1.0, 50.0 / Math.max(1.0, mean));

      for (int i = 0; i < rgb.length; i++) {
         int c = 0;

         for (int k = 0; k < 3; k++) {
            // Bright spots are held back more than the rest
            double v = rgb[i][k] * dim;
            v = v > 60.0 ? 60.0 + (v - 60.0) * 0.45 : v;
            c = c << 8 | (int)Math.min(255.0, v + 7.0);
         }

         soft.setRGB(i % soft.getWidth(), i / soft.getWidth(), c);
      }

      BufferedImage out = soft;

      while (out.getWidth() * 2 < width) {
         out = scale(out, out.getWidth() * 2, out.getHeight() * 2);
      }

      return scale(out, width, height);
   }

   private static BufferedImage blur(BufferedImage image) {
      int w = image.getWidth();
      int h = image.getHeight();
      BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int r = 0;
            int g = 0;
            int b = 0;

            for (int j = -2; j <= 2; j++) {
               for (int i = -2; i <= 2; i++) {
                  int c = image.getRGB(Math.max(0, Math.min(w - 1, x + i)), Math.max(0, Math.min(h - 1, y + j)));
                  r += c >> 16 & 0xFF;
                  g += c >> 8 & 0xFF;
                  b += c & 0xFF;
               }
            }

            out.setRGB(x, y, r / 25 << 16 | g / 25 << 8 | b / 25);
         }
      }

      return out;
   }
}
