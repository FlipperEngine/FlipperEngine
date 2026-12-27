package dev.lvstrng.FrTlean.boost;

import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;

/** Shader packs draw the world a second time for the shadows, and there a thing behind a wall still counts. */
public final class Shaders {
   private static final Object API = find();
   private static Method inUse;
   private static Method inShadows;

   private Shaders() {
   }

   private static Object find() {
      if (!FabricLoader.getInstance().isModLoaded("iris")) {
         return null;
      }

      try {
         Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
         inUse = type.getMethod("isShaderPackInUse");
         inShadows = type.getMethod("isRenderingShadowPass");
         return type.getMethod("getInstance").invoke(null);
      } catch (ReflectiveOperationException | LinkageError error) {
         return null;
      }
   }

   /** Whether what is drawn right now only casts a shadow. */
   public static boolean shadows() {
      try {
         return API != null && (Boolean)inShadows.invoke(API);
      } catch (ReflectiveOperationException error) {
         return false;
      }
   }

   public static boolean on() {
      try {
         return API != null && (Boolean)inUse.invoke(API);
      } catch (ReflectiveOperationException error) {
         return true;
      }
   }
}
