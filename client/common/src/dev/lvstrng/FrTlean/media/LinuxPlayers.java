package dev.lvstrng.FrTlean.media;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Browsers, Spotify, VLC and the rest all answer to the same name on the session bus: MPRIS. */
final class LinuxPlayers implements Source {
   private static final String NAME = "org.mpris.MediaPlayer2";
   private static final String PATH = "/org/mpris/MediaPlayer2";
   private static final String PLAYER = NAME + ".Player";
   private static final Pattern YOUTUBE = Pattern.compile("^https?://(?:www\\.|m\\.|music\\.)?(?:youtube\\.com/(?:watch\\?(?:[^#]*&)?v=|shorts/|live/)|youtu\\.be/)([A-Za-z0-9_-]{11})(?:[^A-Za-z0-9_-].*)?$");
   private final Bus bus = new Bus();
   private String chosen;

   LinuxPlayers() throws IOException {
   }

   @Override
   public Track look() throws IOException {
      Track best = null;

      for (Object name : (List<?>)this.bus.call("org.freedesktop.DBus", "/org/freedesktop/DBus", "org.freedesktop.DBus", "ListNames").get(0)) {
         String player = (String)name;
         // playerctld only repeats what the others say
         if (!player.startsWith(NAME + ".") || player.endsWith(".playerctld")) {
            continue;
         }

         Track track;

         try {
            track = this.ask(player);
         } catch (Bus.Refused | InterruptedIOException e) {
            if (Thread.currentThread().isInterrupted()) {
               throw e;
            }

            continue;
         }

         if (track != null && (best == null || this.rank(track) > this.rank(best))) {
            best = track;
         }
      }

      this.chosen = best == null ? null : best.player();
      return best;
   }

   /** What plays comes before what is paused, and the player that was shown before the others. */
   private int rank(Track track) {
      return (track.playing() ? 2 : 0) + (track.player().equals(this.chosen) ? 1 : 0);
   }

   private Track ask(String player) throws IOException {
      if (!(this.bus.call(player, PATH, "org.freedesktop.DBus.Properties", "GetAll", PLAYER).get(0) instanceof Map<?, ?> all)) {
         return null;
      }

      String status = text(all.get("PlaybackStatus"));
      Map<?, ?> about = all.get("Metadata") instanceof Map<?, ?> map ? map : Map.of();
      String title = text(about.get("xesam:title")).strip();
      if (status.equals("Stopped") || title.isEmpty() && about.get("xesam:url") == null && !status.equals("Playing")) {
         return null;
      }

      if (title.isEmpty()) {
         String url = text(about.get("xesam:url"));
         String file = java.net.URLDecoder.decode(url.substring(url.lastIndexOf('/') + 1).replace("+", "%2B").replaceAll("%(?![0-9A-Fa-f]{2})", "%25"), java.nio.charset.StandardCharsets.UTF_8);
         title = file.isBlank() ? "Something is playing" : file;
      }

      String artist = about.get("xesam:artist") instanceof List<?> many ? String.join(", ", many.stream().map(LinuxPlayers::text).filter(a -> !a.isBlank()).toList()) : text(about.get("xesam:artist"));
      String art = text(about.get("mpris:artUrl"));
      if (art.isEmpty() || hidden(art)) {
         Matcher video = YOUTUBE.matcher(text(about.get("xesam:url")));
         art = video.matches() ? "https://i.ytimg.com/vi/" + video.group(1) + "/mqdefault.jpg" : null;
      }

      return new Track(
         player, text(about.get("mpris:trackid")), title, artist.strip(), status.equals("Playing"), number(all.get("Position")) / 1000L, System.nanoTime(), number(about.get("mpris:length")) / 1000L, art, null,
         !Boolean.FALSE.equals(all.get("CanSeek")), !Boolean.FALSE.equals(all.get("CanGoNext"))
      );
   }

   @Override
   public void send(Media.Order order, long position) throws IOException {
      if (this.chosen == null) {
         return;
      }

      try {
         switch (order) {
            case TOGGLE -> this.bus.call(this.chosen, PATH, PLAYER, "PlayPause");
            case NEXT -> this.bus.call(this.chosen, PATH, PLAYER, "Next");
            case PREVIOUS -> this.bus.call(this.chosen, PATH, PLAYER, "Previous");
            case SEEK -> {
               Track track = this.ask(this.chosen);
               if (track != null) {
                  if (track.id().startsWith("/")) {
                     this.bus.call(this.chosen, PATH, PLAYER, "SetPosition", new Bus.Place(track.id()), position * 1000L);
                  } else {
                     this.bus.call(this.chosen, PATH, PLAYER, "Seek", (position - track.position()) * 1000L);
                  }
               }
            }
         }
      } catch (Bus.Refused | InterruptedIOException e) {
         if (Thread.currentThread().isInterrupted()) {
            throw e;
         }
         // It closed, or can't do that
      }
   }

   /** A browser from Snap or Flatpak names a picture in a folder only itself can see. */
   private static boolean hidden(String art) {
      try {
         return art.startsWith("file:") && !Files.isReadable(Path.of(URI.create(art.replace(" ", "%20")).getPath()));
      } catch (RuntimeException e) {
         return true;
      }
   }

   private static String text(Object value) {
      return value instanceof String text ? text : "";
   }

   private static long number(Object value) {
      return value instanceof Number number ? number.longValue() : 0L;
   }

   @Override
   public void close() throws IOException {
      this.bus.close();
   }
}
