package flipperv2.rt;

import dev.lvstrng.FrTlean.gui.UiFont;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import net.minecraft.class_1011;
import net.minecraft.class_2960;
import net.minecraft.class_310;

public final class Boot {
   private static volatile String state = "waiting";

   private static final String[] TEXTURES = {
      "textures/cosmetics/white.png", "textures/cosmetics/cape-sideways-1024.png",
      "textures/cosmetics/cape-sideways-512.png", "textures/cosmetics/cape-upright-1024.png", "textures/cosmetics/cape-upright-512.png",
      "textures/cosmetics/cape-cortisol-1024.png", "textures/cosmetics/cape-cortisol-512.png",
      "textures/cosmetics/cape-hypergamy-1024.png", "textures/cosmetics/cape-hypergamy-512.png", "textures/vfx/glow.png", "textures/vfx/eye.png", "textures/vfx/ring.png",
      "textures/vfx/glint.png", "textures/vfx/pane.png", "textures/vfx/soft.png", "textures/vfx/blob.png", "textures/vfx/petal.png", "textures/vfx/flake.png"
   };

   private Boot() {
   }

   public static String state() {
      return state;
   }

   /** The pictures are read here, on the injector's thread. The game's own thread only gets what nobody else may do. */
   public static void start() throws InterruptedException {
      dev.lvstrng.FrTlean.utils.LogHush.install();
      class_310 game = class_310.method_1551();
      Map<String, class_1011> images = new LinkedHashMap<>();

      for (String path : TEXTURES) {
         try (InputStream in = Boot.class.getResourceAsStream("/assets/flipperv2/" + path)) {
            images.put(path, class_1011.method_4309(in));
         } catch (Exception e) {
            // Silent: the texture is simply missing; LogHush catches any leak.
         }
      }

      UiFont.prepare();
      CountDownLatch shown = new CountDownLatch(1);
      game.execute(() -> {
         try {
            images.forEach((path, image) -> game.method_1531()
               .method_4616(class_2960.method_60655("flipperv2", path), path.contains("/cape-") ? Draw.fine(path, image) : Draw.texture(path, image, !path.endsWith("white.png"))));
         } finally {
            shown.countDown();
         }
      });
      // A few frames in between, so the two halves are never one long one.
      shown.await(15L, TimeUnit.SECONDS);
      Thread.sleep(60L);
      game.execute(Boot::create);
   }

   private static void create() {
      try {
         Class<?> main = Class.forName("dev.lvstrng.FrTlean.Main", true, Boot.class.getClassLoader());
         main.getMethod("onInitialize").invoke(main.getConstructor().newInstance());
         state = "ok";
         Link.take();
      } catch (Throwable e) {
         state = "failed: " + e;
      }
   }
}
