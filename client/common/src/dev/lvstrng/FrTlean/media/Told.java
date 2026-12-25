package dev.lvstrng.FrTlean.media;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

/** Another program asks the players in the game's place and tells what it sees, a line each time: T for what plays, P for its picture, N for nothing. */
abstract class Told implements Source {
   private OutputStream orders;
   private volatile Track latest;
   private volatile boolean answered;
   private volatile boolean over;
   private int pictureNumber;
   private byte[] picture;

   void listen(InputStream from, OutputStream orders) {
      this.orders = orders;
      Thread reader = new Thread(() -> this.read(from), "FlipperEngine media reader");
      reader.setDaemon(true);
      reader.start();
   }

   /** It has said something that makes sense. */
   void works() {
   }

   private void read(InputStream from) {
      try (BufferedReader in = new BufferedReader(new InputStreamReader(from, StandardCharsets.UTF_8))) {
         String line;

         while ((line = in.readLine()) != null) {
            this.understand(line);
         }
      } catch (IOException | RuntimeException e) {
         // The same as its end
      }

      this.over = true;
   }

   private void understand(String line) {
      String[] parts = line.split("\t", -1);
      if (parts[0].equals("P") && parts.length == 3) {
         this.picture = Base64.getDecoder().decode(parts[2]);
         this.pictureNumber = Integer.parseInt(parts[1]);
      } else if (parts[0].equals("T") && parts.length == 10) {
         String title = unpack(parts[2]).strip();
         String player = unpack(parts[1]);
         int art = Integer.parseInt(parts[9]);
         boolean has = art != 0 && art == this.pictureNumber;
         this.latest = new Track(
            player, "", title.isEmpty() ? name(player) : title, unpack(parts[3]).strip(), parts[4].equals("1"), Long.parseLong(parts[5]), System.nanoTime(), Long.parseLong(parts[6]), has ? "picture " + art : null,
            has ? this.picture : null, parts[7].equals("1"), parts[8].equals("1")
         );
         this.answered = true;
         this.works();
      } else if (parts[0].equals("N")) {
         this.latest = null;
         this.answered = true;
         this.works();
      }
   }

   private static String unpack(String text) {
      return new String(Base64.getDecoder().decode(text), StandardCharsets.UTF_8);
   }

   private static String name(String player) {
      String name = player.toLowerCase(Locale.ROOT).endsWith(".exe") ? player.substring(0, player.length() - 4) : "";
      return name.isEmpty() ? "Something is playing" : name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
   }

   @Override
   public Track look() throws IOException {
      if (this.over) {
         throw new IOException("It stopped telling what plays");
      }

      return this.answered ? this.latest : null;
   }

   @Override
   public void send(Media.Order order, long position) throws IOException {
      String wish = switch (order) {
         case TOGGLE -> "toggle";
         case NEXT -> "next";
         case PREVIOUS -> "previous";
         case SEEK -> "seek " + Math.max(0L, position);
      };
      this.orders.write((wish + "\n").getBytes(StandardCharsets.US_ASCII));
      this.orders.flush();
   }
}
