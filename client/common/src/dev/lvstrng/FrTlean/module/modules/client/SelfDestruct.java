package dev.lvstrng.FrTlean.module.modules.client;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.gui.EyeView;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.MouseSimulation;
import flipperv2.rt.Link;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.class_310;

public final class SelfDestruct extends Module {
   public static volatile boolean destruct;
   /** Set by the agent: true puts the client's calls into the game's classes, false gives the classes back as they were. */
   public static volatile Consumer<Boolean> hooks;
   /** The game's classes are its own again. Only the game's own thread changes it. */
   private static volatile boolean gone;
   private static final List<Module> wasOn = new ArrayList<>();

   public SelfDestruct() {
      super(
         EncryptedString.of("Self Destruct"),
         EncryptedString.of("Every module off, the game's own code back in place, every file and trace the client left wiped from the disk, and nothing of it running. Press Inject again to bring it back"),
         -1,
         Category.CLIENT
      );
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.setEnabledStatus(false);
      destroy();
   }

   /** Everything {@link #out} does, and then the client's calls leave the game's classes and its threads end. */
   public static void destroy() {
      out();
      if (gone || hooks == null) {
         return;
      }

      Link.rest();
      ExecutorService clicks = MouseSimulation.rest();
      Thread leave = new Thread(() -> {
         try {
            // A click that is still down gets its release first.
            clicks.awaitTermination(2L, TimeUnit.SECONDS);
         } catch (InterruptedException e) {
         }

         // From this thread it waits in the game's queue, so it runs between two frames and never in the middle of a hook.
         FrTlean.mc.execute(SelfDestruct::leave);
      }, "FlipperEngine leave");
      leave.setDaemon(true);
      leave.start();
   }

   private static synchronized void leave() {
      // Injected again in the meantime
      if (!destruct || gone) {
         return;
      }

      EyeView.release();
      gone = true;
      hooks.accept(false);
      wipe();
   }

   /**
    * Deletes what the injection left on the disk: the client the program downloaded for this game and the files it was carried in. The game keeps the
    * classes it has already read, so it does not need the file any more. Anything of another game that is still open is left alone.
    */
   private static void wipe() {
      String dir = System.getProperty("flipperv2.folder");
      if (dir == null) {
         return;
      }

      long mine = ProcessHandle.current().pid();
      Path folder = Path.of(dir);
      try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "{client,agent,status,state}-*")) {
         for (Path file : files) {
            if (free(file, mine)) {
               delete(file);
            }
         }
      } catch (IOException e) {
      }

      // The native Freezer's library. It keeps filtering the log from memory after this, so the file on disk can go (Windows holds it until the game closes).
      try (DirectoryStream<Path> libs = Files.newDirectoryStream(folder, "boot-*")) {
         for (Path lib : libs) {
            delete(lib);
         }
      } catch (IOException e) {
      }

      // The one broadcast this computer last showed is kept here between games; after this there is nothing to find.
      delete(folder.resolve("heard.txt"));
      // On Windows the helper that reads what plays leaves a script in the temporary folder.
      try (DirectoryStream<Path> scripts = Files.newDirectoryStream(Path.of(System.getProperty("java.io.tmpdir")), "flipper-playing*.ps1")) {
         for (Path script : scripts) {
            delete(script);
         }
      } catch (IOException | RuntimeException e) {
      }

      // Nothing of the client stays in this game's own settings for anyone to read. The program sets them again on the next inject.
      System.clearProperty("flipperv2.folder");
      System.clearProperty("flipperv2.discord");
      System.clearProperty("flipperv2.pass");
   }

   private static void delete(Path file) {
      try {
         Files.deleteIfExists(file);
      } catch (IOException e) {
         // Still in use, or already gone. The program takes it on the next inject, and the game takes it when it closes.
      }
   }

   /** Whether a leftover belongs to this game, or to one that is no longer open. A file of a game still running is kept. */
   private static boolean free(Path file, long mine) {
      Matcher pid = Pattern.compile("(?:client|state)-(\\d+)[.-].*").matcher(file.getFileName().toString());
      if (pid.matches()) {
         long who = Long.parseLong(pid.group(1));
         return who == mine || ProcessHandle.of(who).isEmpty();
      }

      try {
         // An agent or status file is named by the moment it was made, not by a game. Only once it is not from an inject going on right now.
         return Files.getLastModifiedTime(file).toMillis() < System.currentTimeMillis() - 20000L;
      } catch (IOException e) {
         return false;
      }
   }

   public static synchronized void out() {
      if (!destruct && FrTlean.INSTANCE != null) {
         FrTlean var1 = FrTlean.INSTANCE;


         if (FrTlean.mc != null && FrTlean.mc.field_1755 != null && FrTlean.mc.field_1755 == var1.clickGui) {
            FrTlean.mc.field_1755.method_25419();
         }

         wasOn.clear();

         for (Module var3 : var1.getModuleManager().getModules()) {
            if (var3.isEnabled() && !(var3 instanceof SelfDestruct)) {
               wasOn.add(var3);

               try {
                  var3.setEnabled(false);
               } catch (Throwable var6) {
                  var3.setEnabledStatus(false);
               }
            }
         }

         destruct = true;
         writeState(false);
      } else {
         destruct = true;
      }
   }

   public static synchronized void back() {
      Link.take();
      if (Link.isRefused()) {
         return;
      }

      if (destruct && FrTlean.INSTANCE != null) {
         if (gone) {
            hooks.accept(true);
            gone = false;
         }

         destruct = false;

         for (Module var1 : wasOn) {
            try {
               if (!var1.isEnabled()) {
                  var1.setEnabled(true);
               }
            } catch (Throwable var4) {
            }
         }

         wasOn.clear();
         writeState(true);

      } else {
         destruct = false;
      }
   }

   public static void request(boolean var0) {
      class_310 var1 = class_310.method_1551();
      var1.execute(() -> {
         if (var0) {
            back();
         } else {
            destroy();
         }
      });
   }

   public static boolean isOut() {
      return destruct;
   }

   public static void writeState(boolean var0) {
      try {
         ProcessHandle var1 = ProcessHandle.current();
         long var2 = var1.info().startInstant().map(Instant::toEpochMilli).orElse(0L);
         // Set by the agent: the folder the injector looks in.
         Path var4 = Path.of(System.getProperty("flipperv2.folder"));
         Files.createDirectories(var4);
         Path state = var4.resolve("state-" + var1.pid() + ".txt");
         Files.writeString(state, (var0 ? "in" : "out") + "|" + var2);
         state.toFile().deleteOnExit();
      } catch (Throwable var5) {
      }
   }
}
