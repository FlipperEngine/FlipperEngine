package flipperengine.injector;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import javax.imageio.ImageIO;

/** Turns the pictures of the injector's eye into one file per size that opens at once. Usage: EyePack [folder with the pictures] [folder for the files] */
final class EyePack {
   private record Picture(int width, int height, byte[] grey, byte[] alpha) {
   }

   public static void main(String[] args) throws IOException {
      for (int width : Eye.SIZES) {
         Path file = Path.of(args[1], "eye-" + width + ".pack");

         try (DataOutputStream out = new DataOutputStream(new DeflaterOutputStream(Files.newOutputStream(file), new Deflater(Deflater.BEST_COMPRESSION), 65536))) {
            Picture before = null;

            for (int i = 0; i < Eye.FRAMES; i++) {
               Picture lids = read(args[0], "lids-%02d".formatted(i), width, Eye.height(width));
               write(out, lids, before);
               before = lids;
            }

            int lens = Eye.lens(width);
            write(out, read(args[0], "ball", width, Eye.height(width)), null);
            write(out, read(args[0], "iris", lens, lens), null);
            write(out, read(args[0], "pupil", lens, lens), null);
            write(out, read(args[0], "gloss", width, Eye.height(width)), null);
         }

         System.out.println(file.getFileName() + " " + Files.size(file) / 1024 + " KB");
      }
   }

   /** A lid frame is stored as its difference from the one before, which is mostly nothing. */
   private static void write(DataOutputStream out, Picture picture, Picture before) throws IOException {
      out.writeInt(picture.width);
      out.writeInt(picture.height);
      out.write(difference(picture.grey, before == null ? null : before.grey));
      out.write(difference(picture.alpha, before == null ? null : before.alpha));
   }

   private static byte[] difference(byte[] now, byte[] before) {
      byte[] result = now.clone();

      for (int i = 0; before != null && i < result.length; i++) {
         result[i] -= before[i];
      }

      return result;
   }

   private static Picture read(String folder, String name, int toWidth, int toHeight) throws IOException {
      BufferedImage source = ImageIO.read(new File(folder, name + ".png"));
      int width = source.getWidth();
      int height = source.getHeight();
      BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);
      // Copied value by value: Java would brighten grey pictures while converting them.
      int bands = source.getRaster().getNumBands();
      int[] row = new int[width * bands];

      for (int y = 0; y < height; y++) {
         source.getRaster().getPixels(0, y, width, 1, row);

         for (int x = 0; x < width; x++) {
            int grey = row[x * bands];
            int alpha = bands > 1 ? row[x * bands + 1] : 255;
            image.setRGB(x, y, alpha << 24 | grey << 16 | grey << 8 | grey);
         }
      }

      if (width != toWidth || height != toHeight) {
         BufferedImage scaled = new BufferedImage(toWidth, toHeight, BufferedImage.TYPE_INT_ARGB_PRE);
         Graphics2D g = scaled.createGraphics();
         g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
         g.drawImage(image, 0, 0, toWidth, toHeight, null);
         g.dispose();
         image = scaled;
      }

      int[] data = ((DataBufferInt)image.getRaster().getDataBuffer()).getData();
      Picture picture = new Picture(toWidth, toHeight, new byte[data.length], new byte[data.length]);

      for (int i = 0; i < data.length; i++) {
         picture.grey[i] = (byte)data[i];
         picture.alpha[i] = (byte)(data[i] >>> 24);
      }

      return picture;
   }
}
