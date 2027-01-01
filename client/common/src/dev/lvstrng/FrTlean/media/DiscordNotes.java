package dev.lvstrng.FrTlean.media;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.ProcessBuilder.Redirect;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;

/**
 * Reads the notifications Discord shows on this computer, in a thread of its own. No account, token or id, and nothing is sent anywhere: it only sees what pops up on
 * the desktop anyway.
 */
public final class DiscordNotes {
   /** "Name (#channel, category)" comes from a server, only the name from a direct message. */
   private static final Pattern SERVER = Pattern.compile("\\(#[^()]*.*\\)\\s*$");
   private static final Pattern APPS = Pattern.compile("discord|vesktop|vencord|legcord|armcord|webcord|equibop|abaddon");
   private static final Pattern SITE = Pattern.compile("^(<a [^>]*>)?(https?://)?(www\\.)?((ptb|canary)\\.)?discord\\.com/?(</a>)?\\s*", Pattern.CASE_INSENSITIVE);
   static final String RULE = "type='method_call',interface='org.freedesktop.Notifications',member='Notify'";
   private final BiConsumer<String, String> hears;
   private volatile Thread thread;
   private volatile Process process;
   private volatile String problem;
   private String lastOne = "";
   private long lastAt;

   /** @param hears gets the name and the words of every direct message, on another thread than the game's */
   public DiscordNotes(BiConsumer<String, String> hears) {
      this.hears = hears;
   }

   public synchronized void start() {
      if (this.thread == null) {
         this.problem = null;
         Thread listener = new Thread(this::work, "Discord notifications");
         listener.setDaemon(true);
         this.thread = listener;
         listener.start();
      }
   }

   public synchronized void stop() {
      Thread listener = this.thread;
      this.thread = null;
      if (listener != null) {
         listener.interrupt();
      }

      Process script = this.process;
      if (script != null) {
         script.destroy();
      }
   }

   /** Why nothing can come, or null if all is well. */
   public String problem() {
      return this.problem;
   }

   private boolean runs() {
      return this.thread == Thread.currentThread();
   }

   private void work() {
      String system = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);

      while (this.runs()) {
         try {
            if (system.contains("win")) {
               this.windows();
            } else if (system.contains("linux")) {
               this.linux();
            } else {
               this.problem = "Only works on Windows and Linux";
               return;
            }
         } catch (Bus.Refused e) {
            this.problem = "Your launcher is in a sandbox and keeps notifications out";
         } catch (IOException | RuntimeException e) {
            if (this.problem == null) {
               this.problem = "Your system does not show its notifications";
            }
         }

         try {
            Thread.sleep(10000L);
         } catch (InterruptedException e) {
            return;
         }
      }
   }

   private void linux() throws IOException {
      // A launcher in a sandbox keeps the bus away from the game. The injector then leaves a relay outside.
      String folder = System.getProperty("flipperv2.folder");
      Path relay = folder == null ? null : Path.of(folder, Relay.notes(Long.toString(ProcessHandle.current().pid())));
      if (relay != null && Files.exists(relay)) {
         try (SocketChannel channel = SocketChannel.open(StandardProtocolFamily.UNIX)) {
            channel.connect(UnixDomainSocketAddress.of(relay));
            this.hear(Channels.newInputStream(channel));
            return;
         } catch (IOException e) {
            if (!this.runs()) {
               return;
            }

            // It is gone, so the game listens for itself
         }
      }

      try (Bus bus = new Bus()) {
         bus.listen(RULE);
         this.problem = null;

         while (this.runs()) {
            // The program, the one it takes the place of, its picture, the title and the words
            List<Object> note = bus.hear("Notify", "susss", 60000L);
            if (note != null) {
               this.note((String)note.get(0), (String)note.get(3), (String)note.get(4), true);
            }
         }
      }
   }

   /** What another program tells, a line each time: M for a notification, R for all is well, D for not allowed, X for not possible. */
   private void hear(InputStream from) throws IOException {
      try (BufferedReader in = new BufferedReader(new InputStreamReader(from, StandardCharsets.UTF_8))) {
         String line;

         while (this.runs() && (line = in.readLine()) != null) {
            String[] parts = line.split("\t", -1);
            if (parts[0].equals("M") && parts.length == 4) {
               this.note(text(parts[1]), text(parts[2]), text(parts[3]), false);
            } else if (parts[0].equals("R")) {
               this.problem = null;
            } else if (parts[0].equals("D")) {
               this.problem = "Turn on notification access in the Windows privacy settings";
            } else if (parts[0].equals("X")) {
               this.problem = "Your system does not show its notifications";
            }
         }
      }
   }

   private void windows() throws IOException {
      Path script = Files.createTempFile("flipper-notes", ".ps1");

      try {
         try (InputStream in = DiscordNotes.class.getResourceAsStream("/assets/flipperv2/media/notes.ps1")) {
            Files.write(script, in.readAllBytes());
         }

         String root = System.getenv("SystemRoot") == null ? "C:\\Windows" : System.getenv("SystemRoot");
         String shell = System.getProperty("flipperv2.powershell", root + "\\System32\\WindowsPowerShell\\v1.0\\powershell.exe");
         Process asked = new ProcessBuilder(shell, "-NoLogo", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-File", script.toString())
            .redirectError(Redirect.DISCARD)
            .start();
         this.process = asked;

         try {
            this.hear(asked.getInputStream());
         } finally {
            // Without anyone to talk to it ends by itself
            asked.getOutputStream().close();
            asked.destroy();
            this.process = null;
         }
      } finally {
         Files.deleteIfExists(script);
      }
   }

   private static String text(String packed) {
      return new String(Base64.getDecoder().decode(packed), StandardCharsets.UTF_8);
   }

   /** Whether it is a direct message from Discord, in its app or in a browser. */
   static boolean direct(String app, String title, String words) {
      return (APPS.matcher(app.toLowerCase(Locale.ROOT)).find() || SITE.matcher(words).find()) && !title.isBlank() && !SERVER.matcher(title).find();
   }

   /** Without the marks a desktop allows in the words of a notification. */
   static String plain(String words) {
      return words.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'").replace("&amp;", "&");
   }

   private void note(String app, String title, String words, boolean marked) {
      if (!direct(app, title, words)) {
         return;
      }

      words = SITE.matcher(words).replaceFirst("");
      if (marked) {
         words = plain(words);
      }

      // Some desktops pass a notification on to themselves, and it comes by twice.
      long now = System.nanoTime();
      String one = title + '\n' + words;
      if (one.equals(this.lastOne) && now - this.lastAt < 200_000_000L) {
         return;
      }

      this.lastOne = one;
      this.lastAt = now;
      if (this.runs()) {
         this.hears.accept(title.strip(), words.strip());
      }
   }
}
