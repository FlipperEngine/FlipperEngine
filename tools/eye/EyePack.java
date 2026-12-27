package flipperengine.injector;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.awt.image.DataBufferInt;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.plugins.jpeg.JPEGImageWriteParam;
import javax.imageio.stream.ImageOutputStream;

/** Turns the pictures of the injector's eye into one small file. Usage: EyePack [folder with the pictures] [folder for the files] */
final class EyePack {
   private record Picture(int width, int height, byte[] grey, byte[] alpha) {
   }

   private static final float QUALITY = 0.8F;

   public static void main(String[] args) throws IOException {
      Path file = Path.of(args[1], "eye.pack");
      int width = Eye.WIDTH;
      int height = Eye.height(width);
      int lens = Eye.lens(width);

      try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(file))) {
         byte[][] shown = null;

         for (int i = 0; i < Eye.FRAMES; i++) {
            shown = write(out, read(args[0], "lids-%02d".formatted(Math.min(29, i * 2)), width, height), shown);
         }

         write(out, read(args[0], "ball", width, height), null);
         write(out, read(args[0], "iris", lens, lens), null);
         write(out, read(args[0], "pupil", lens, lens), null);
         write(out, read(args[0], "gloss", width, height), null);
      }

      System.out.println(file.getFileName() + " " + Files.size(file) / 1024 + " KB");
   }

   /** A lid frame is stored as what changed since the one before, as the program will show that one. @return grey and alpha as the program will show them */
   private static byte[][] write(DataOutputStream out, Picture picture, byte[][] before) throws IOException {
      byte[][] shown = new byte[2][];

      for (int part = 0; part < 2; part++) {
         byte[] wanted = part == 0 ? picture.grey : picture.alpha;
         byte[] last = before == null ? null : before[part];
         BufferedImage image = new BufferedImage(picture.width, picture.height, BufferedImage.TYPE_BYTE_GRAY);
         byte[] data = ((DataBufferByte)image.getRaster().getDataBuffer()).getData();

         for (int i = 0; i < data.length; i++) {
            data[i] = last == null ? wanted[i] : (byte)Math.clamp(128 + Math.round(((wanted[i] & 255) - (last[i] & 255)) / 2.0F), 0, 255);
         }

         byte[] jpeg = jpeg(image);
         out.writeInt(jpeg.length);
         out.write(jpeg);
         shown[part] = Eye.next(ImageIO.read(new ByteArrayInputStream(jpeg)), last);
      }

      return shown;
   }

   private static byte[] jpeg(BufferedImage image) throws IOException {
      ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
      JPEGImageWriteParam how = new JPEGImageWriteParam(null);
      how.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
      how.setCompressionQuality(QUALITY);
      how.setOptimizeHuffmanTables(true);
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();

      try (ImageOutputStream out = ImageIO.createImageOutputStream(bytes)) {
         writer.setOutput(out);
         writer.write(null, new IIOImage(image, null, null), how);
      }

      writer.dispose();
      return bytes.toByteArray();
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
