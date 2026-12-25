package dev.lvstrng.FrTlean.media;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.channels.Channels;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Base64;
import java.util.Objects;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * A program of its own, next to a game whose launcher runs in a sandbox. It tells the game what plays and passes on play, next, previous and seek. The game gets
 * nothing else of what is outside its sandbox. It ends with the game.
 */
public final class Relay {
   private Relay() {
   }

   public static String name(String gamePid) {
      return "media-" + gamePid + ".sock";
   }

   /** The game's process number and the path of the socket, both as seen from out here. */
   public static void main(String[] args) throws IOException {
      Path socket = Path.of(args[1]);
      ProcessHandle game = ProcessHandle.of(Long.parseLong(args[0])).orElse(null);
      if (game == null) {
         return;
      }

      game.onExit().thenRun(() -> Runtime.getRuntime().halt(0));
      Files.deleteIfExists(socket);

      try (ServerSocketChannel server = ServerSocketChannel.open(StandardProtocolFamily.UNIX)) {
         server.bind(UnixDomainSocketAddress.of(socket));
         Files.setPosixFilePermissions(socket, PosixFilePermissions.fromString("rw-------"));

         while (true) {
            try (SocketChannel client = server.accept()) {
               serve(client);
            } catch (IOException | RuntimeException e) {
               // The module was turned off; it may come back
            }
         }
      }
   }

   private static void serve(SocketChannel client) throws IOException {
      LinkedBlockingQueue<String> wishes = new LinkedBlockingQueue<>();
      Thread reader = new Thread(() -> {
         try (BufferedReader in = new BufferedReader(new InputStreamReader(Channels.newInputStream(client), StandardCharsets.US_ASCII))) {
            String line;

            while ((line = in.readLine()) != null) {
               wishes.add(line);
            }
         } catch (IOException e) {
            // The same as its end
         }

         wishes.add("over");
      });
      reader.setDaemon(true);
      reader.start();
      OutputStream out = Channels.newOutputStream(client);
      LinuxPlayers players = null;
      String shown = null;
      int number = 0;
      boolean pictured = false;

      try {
         while (true) {
            Track track = null;

            try {
               if (players == null) {
                  players = new LinuxPlayers();
               }

               track = players.look();
            } catch (IOException | RuntimeException e) {
               close(players);
               players = null;
            }

            StringBuilder say = new StringBuilder();
            if (track == null) {
               shown = null;
               say.append("N\n");
            } else {
               String key = track.key();
               if (!Objects.equals(key, shown)) {
                  shown = key;
                  byte[] picture = picture(track.art());
                  pictured = picture != null;
                  if (pictured) {
                     say.append("P\t").append(++number).append('\t').append(Base64.getEncoder().encodeToString(picture)).append('\n');
                  }
               }

               say.append("T\t").append(pack(track.player())).append('\t').append(pack(track.title())).append('\t').append(pack(track.artist()));
               say.append('\t').append(track.playing() ? 1 : 0).append('\t').append(track.position()).append('\t').append(track.length());
               say.append('\t').append(track.seeks() ? 1 : 0).append('\t').append(track.skips() ? 1 : 0).append('\t').append(pictured ? number : 0).append('\n');
            }

            out.write(say.toString().getBytes(StandardCharsets.US_ASCII));
            String wish = wishes.poll(500L, TimeUnit.MILLISECONDS);
            if ("over".equals(wish)) {
               return;
            }

            if (wish != null && players != null) {
               obey(players, wish);
               Thread.sleep(80L);
            }
         }
      } catch (InterruptedException e) {
         Thread.currentThread().interrupt();
      } finally {
         close(players);
      }
   }

   private static void obey(LinuxPlayers players, String wish) {
      try {
         switch (wish) {
            case "toggle" -> players.send(Media.Order.TOGGLE, 0L);
            case "next" -> players.send(Media.Order.NEXT, 0L);
            case "previous" -> players.send(Media.Order.PREVIOUS, 0L);
            default -> {
               if (wish.matches("seek \\d{1,12}")) {
                  players.send(Media.Order.SEEK, Long.parseLong(wish.substring(5)));
               }
            }
         }
      } catch (IOException | RuntimeException e) {
         // The next look finds out
      }
   }

   private static byte[] picture(String art) {
      try {
         return Cover.read(art);
      } catch (IOException | RuntimeException e) {
         return null;
      }
   }

   private static void close(LinuxPlayers players) {
      if (players != null) {
         try {
            players.close();
         } catch (IOException e) {
            // It is gone either way
         }
      }
   }

   private static String pack(String text) {
      return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
   }
}
