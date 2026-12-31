package flipperv2.rt;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.cosmetics.Looks;
import dev.lvstrng.FrTlean.gui.Notice;
import dev.lvstrng.FrTlean.module.modules.client.SelfDestruct;
import dev.lvstrng.FrTlean.module.modules.misc.PanicKey;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Asks the license server every half minute how this account stands and what the owner has to say. Without an answer the game simply goes on. */
public final class Link {
   private static final String SERVER = "https://flipperengine-license.pages.dev";
   private static final long EVERY = 30_000L;
   private static final long FAREWELL = 6_000L;
   private static volatile String pass = "";
   /** Blocked, or out of time: the client stays out until the injector brings a new pass. */
   private static volatile boolean refused;
   private static volatile Thread thread;
   private static long heard = -1L;
   /** The last config somebody asked the owner about that this game has told him of. */
   private static long knocked;

   private Link() {
   }

   /** The pass the injector handed over with this injection. It is taken out of the properties, where every other mod could read it. */
   public static synchronized void take() {
      refresh();
      if (thread == null && !pass.isEmpty()) {
         thread = new Thread(Link::run, "Session worker");
         thread.setDaemon(true);
         thread.start();
      }

      if (!pass.isEmpty()) {
         Looks.start();
      }
   }

   private static synchronized void refresh() {
      String fresh = System.clearProperty("flipperv2.pass");
      if (fresh != null && !fresh.isEmpty()) {
         pass = fresh;
         refused = false;
      }
   }

   /** The client left the game, so nothing is asked any more until {@link #take}. */
   public static synchronized void rest() {
      Thread old = thread;
      thread = null;
      Looks.rest();
      if (old != null) {
         old.interrupt();
      }
   }

   public static boolean isRefused() {
      return refused;
   }

   private static void run() {
      while (thread == Thread.currentThread()) {
         refresh();
         long wait = EVERY;
         if (!refused) {
            try {
               wait = beat();
            } catch (Exception e) {
               // No internet, or the server is away.
            }
         }

         try {
            Thread.sleep(wait);
         } catch (InterruptedException e) {
            return;
         }
      }
   }

   private static long beat() throws IOException {
      String mine = pass;
      JsonObject answer = post("/api/beat", new JsonObject());
      String state = answer.has("state") ? answer.get("state").getAsString() : "";
      if (!mine.equals(pass)) {
         return 1000L;
      }

      if (state.equals("blocked") || state.equals("ended")) {
         refused = true;
         FrTlean.mc.execute(() -> refuse(state.equals("blocked")));
         return EVERY;
      }

      if (!state.equals("ok")) {
         return EVERY;
      }

      long notice = answer.get("notice").getAsLong();
      if (notice != 0L && notice != lastHeard() && !SelfDestruct.isOut() && !PanicKey.hidden) {
         remember(notice);
         String text = answer.get("text").getAsString();
         FrTlean.mc.execute(() -> Notice.show(text));
      }

      // Only the account of the owner hears of these.
      long knock = answer.has("knock") ? answer.get("knock").getAsLong() : 0L;
      if (knock != 0L && knock != knocked && !SelfDestruct.isOut() && !PanicKey.hidden) {
         knocked = knock;
         String asks = answer.get("asks").getAsString();
         FrTlean.mc.execute(() -> Notice.asks(asks));
      }

      long end = answer.get("expiresAt").getAsLong();
      // Asks again right when the time is over.
      return end == 0L ? EVERY : Math.max(1000L, Math.min(EVERY, end - answer.get("now").getAsLong() + 500L));
   }

   private static void refuse(boolean blocked) {
      boolean here = !SelfDestruct.isOut();
      SelfDestruct.out();
      if (!here) {
         return;
      }

      if (!blocked) {
         Notice.ended();
         return;
      }

      Notice.blocked(FAREWELL);
      Thread close = new Thread(() -> {
         try {
            Thread.sleep(FAREWELL);
         } catch (InterruptedException e) {
         }

         // The way the Quit button does it: the world is saved first.
         FrTlean.mc.execute(FrTlean.mc::method_1592);
      }, "Session close");
      close.setDaemon(true);
      close.start();
   }

   private static Path heardFile() {
      return Path.of(System.getProperty("flipperv2.folder", System.getProperty("java.io.tmpdir"))).resolve("heard.txt");
   }

   /** The last broadcast this computer showed, so that a new game does not show it again. */
   private static long lastHeard() {
      if (heard < 0L) {
         try {
            heard = Long.parseLong(Files.readString(heardFile()).trim());
         } catch (Exception e) {
            heard = 0L;
         }
      }

      return heard;
   }

   private static void remember(long notice) {
      heard = notice;

      try {
         Files.writeString(heardFile(), Long.toString(notice));
      } catch (Exception e) {
         // Then the next game shows it once more.
      }
   }

   /** Asks the server something in the name of this game. Never on the game's own thread. */
   public static JsonObject post(String path, JsonObject body) throws IOException {
      body.addProperty("token", pass);
      HttpURLConnection line = (HttpURLConnection)URI.create(SERVER + path).toURL().openConnection();

      try {
         line.setConnectTimeout(12_000);
         line.setReadTimeout(20_000);
         line.setRequestMethod("POST");
         line.setRequestProperty("content-type", "application/json");
         line.setDoOutput(true);
         line.getOutputStream().write(body.toString().getBytes(StandardCharsets.UTF_8));
         int code = line.getResponseCode();

         try (InputStream in = code < 400 ? line.getInputStream() : line.getErrorStream()) {
            return JsonParser.parseString(new String(in == null ? new byte[0] : in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
         }
      } catch (RuntimeException e) {
         throw new IOException("Not an answer of the server", e);
      } finally {
         line.disconnect();
      }
   }

   public static boolean isSignedIn() {
      return !pass.isEmpty() && !refused;
   }
}
