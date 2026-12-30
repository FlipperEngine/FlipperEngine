package dev.lvstrng.FrTlean.module.modules.client;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.gui.EyeView;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.MouseSimulation;
import flipperv2.rt.Link;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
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
         EncryptedString.of("WaxedPanic"),
         EncryptedString.of("Self destruct: every module off, the game's own code back in place and nothing of the client running. Press Inject again to bring it back"),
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
