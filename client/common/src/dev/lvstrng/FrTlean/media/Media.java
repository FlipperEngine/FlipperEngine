package dev.lvstrng.FrTlean.media;

import java.io.IOException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Follows what the computer plays, in a thread of its own, and passes on play, pause, next and the like. It only talks to the media controls of this computer,
 * the same ones the keys of a keyboard use.
 */
public final class Media {
   /** A song that has run for longer than this has no real end, as with live streams. */
   private static final long ENDLESS = 48L * 3600L * 1000L;
   private static volatile Thread thread;
   private static volatile Track now;
   private static volatile long settles;
   private static volatile LinkedBlockingQueue<Wish> wishes = new LinkedBlockingQueue<>();

   public enum Order {
      TOGGLE,
      NEXT,
      PREVIOUS,
      SEEK
   }

   private record Wish(Order order, long position) {
   }

   private Media() {
   }

   public static synchronized void start() {
      if (thread == null) {
         wishes = new LinkedBlockingQueue<>();
         Thread follower = new Thread(Media::follow, "FlipperEngine media");
         follower.setDaemon(true);
         thread = follower;
         follower.start();
      }
   }

   public static synchronized void stop() {
      Thread follower = thread;
      thread = null;
      now = null;
      if (follower != null) {
         follower.interrupt();
      }
   }

   public static Track now() {
      return now;
   }

   /** Shows at once what was asked for; the player needs a moment to follow. */
   public static void order(Order order, long position) {
      Track track = now;
      if (track == null || order == Order.SEEK && !track.seeks()) {
         return;
      }

      if (order == Order.TOGGLE) {
         now = track.at(track.now(), !track.playing());
      } else if (order == Order.SEEK) {
         now = track.at(position, track.playing());
      }

      settles = System.nanoTime() + 700_000_000L;
      wishes.add(new Wish(order, position));
   }

   private static void follow() {
      LinkedBlockingQueue<Wish> mine = wishes;
      Source source = null;

      while (thread == Thread.currentThread()) {
         long rest = 1000L;

         try {
            if (source == null) {
               source = System.getProperty("os.name", "").toLowerCase().contains("win") ? new WindowsPlayers() : linux();
            }

            Track seen = source.look();
            if (seen != null && (seen.length() <= 0L || seen.length() > ENDLESS)) {
               seen = new Track(seen.player(), seen.id(), seen.title(), seen.artist(), seen.playing(), seen.position(), seen.at(), 0L, seen.art(), seen.picture(), false, seen.skips());
            }

            show(seen);
         } catch (IOException | RuntimeException e) {
            close(source);
            source = null;
            show(null);
            rest = 5000L;
         }

         try {
            Wish wish = mine.poll(System.nanoTime() < settles ? 200L : rest, TimeUnit.MILLISECONDS);
            if (wish != null && source != null) {
               source.send(wish.order(), wish.position());
               Thread.sleep(90L);
            }
         } catch (IOException | RuntimeException e) {
            close(source);
            source = null;
         } catch (InterruptedException e) {
            break;
         }
      }

      close(source);
   }

   /** A launcher in a sandbox, such as Flatpak, keeps the players out of the game's sight. The injector then leaves a relay outside. */
   private static Source linux() throws IOException {
      try {
         Source relay = RelayPlayers.find();
         if (relay != null) {
            return relay;
         }
      } catch (IOException e) {
         // It is gone, so the game looks for itself
      }

      return new LinuxPlayers();
   }

   private static synchronized void show(Track seen) {
      if (thread != Thread.currentThread()) {
         return;
      }

      Track before = now;
      if (seen != null && seen.same(before)) {
         boolean early = System.nanoTime() < settles;
         if (early && (seen.playing() != before.playing() || Math.abs(seen.now() - before.now()) > 1500L)) {
            return;
         }

         // Some players always answer with the place where the song was when it last started or stopped
         if (seen.playing() && before.playing() && seen.position() == Media.reported && before.now() > seen.position()) {
            seen = new Track(seen.player(), seen.id(), seen.title(), seen.artist(), true, before.now(), System.nanoTime(), seen.length(), seen.art(), seen.picture(), seen.seeks(), seen.skips());
            now = seen;
            return;
         }
      }

      reported = seen == null ? -1L : seen.position();
      now = seen;
   }

   private static long reported = -1L;

   private static void close(Source source) {
      if (source != null) {
         try {
            source.close();
         } catch (IOException e) {
            // It is gone either way
         }
      }
   }
}
