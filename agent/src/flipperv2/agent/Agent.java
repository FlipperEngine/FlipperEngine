package flipperv2.agent;

import flipperengine.license.License;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import org.objectweb.asm.ClassReader;

public final class Agent {
   private static volatile boolean loaded;
   private static volatile boolean clientAdded;
   private static volatile ClassLoader game;
   /** Whether the client's calls are in the game's classes, and which classes would not give them back. */
   private static volatile boolean hooked;
   /** Clients before VFX 1.0.12 only go quiet and never ask for their calls to be taken out. */
   private static volatile boolean leaves;
   private static volatile String stuck = "";
   /** The Discord application the client shows in the profile. */
   private static final Pattern APPLICATION = Pattern.compile("app:(\\d{17,20})\\|");
   /** The client for one Minecraft version, which the injector put next to this file. */
   private static final Pattern CLIENT = Pattern.compile("client:([0-9.]+):([^|]+)\\|");
   /** What the game shows the license server when it asks how its account stands. */
   private static final Pattern PASS = Pattern.compile("pass:([A-Za-z0-9._-]*)\\|");
   /** Six letters that stand for settings, when the owner of the client put it in with them. */
   private static final Pattern SETTINGS = Pattern.compile("config:([2-9A-Z]{6})\\|");
   private static String clientVersion;
   private static Path clientFile;

   private Agent() {
   }

   public static void agentmain(String var0, Instrumentation var1) {
      boolean var3 = var0 != null && var0.startsWith("disinject|");
      if (var3) {
         var0 = var0.substring("disinject|".length());
      }

      Matcher client = CLIENT.matcher(var0 == null ? "" : var0);
      if (client.lookingAt()) {
         clientVersion = client.group(1);
         clientFile = Path.of(client.group(2));
         clientFile.toFile().deleteOnExit();
         var0 = var0.substring(client.end());
      }

      Matcher app = APPLICATION.matcher(var0 == null ? "" : var0);
      if (app.lookingAt()) {
         System.setProperty("flipperv2.discord", app.group(1));
         var0 = var0.substring(app.end());
      }

      Matcher pass = PASS.matcher(var0 == null ? "" : var0);
      if (pass.lookingAt()) {
         System.setProperty("flipperv2.pass", pass.group(1));
         var0 = var0.substring(pass.end());
      }

      String settings = "";
      Matcher code = SETTINGS.matcher(var0 == null ? "" : var0);
      if (code.lookingAt()) {
         settings = code.group(1);
         var0 = var0.substring(code.end());
      }

      if (var0 != null && !var0.isBlank()) {
         // The client keeps its state file where the injector looks for it.
         System.setProperty("flipperv2.folder", Path.of(var0).toAbsolutePath().getParent().toString());
      }

      String var2;
      try {
         var2 = var3 ? switchClient(false) : load(var1);
      } catch (Throwable var6) {
         var2 = "FAIL " + describe(var6);
      }

      if (var2.startsWith("OK")) {
         var2 += "|" + playerName() + (settings.isEmpty() ? "" : "|" + settings(settings));
      }

      if (var0 != null && !var0.isBlank()) {
         try {
            Files.writeString(Path.of(var0), var2);
         } catch (Exception var5) {
         }
      }
   }

   private static String settings(String code) {
      try {
         return (String)Class.forName("dev.lvstrng.FrTlean.module.modules.client.ConfigShare", true, game).getMethod("order", String.class).invoke(null, code);
      } catch (Throwable e) {
         return "The settings could not be loaded: " + describe(e);
      }
   }

   /** Only the visible name; the rest of the session is never touched. */
   private static String playerName() {
      try {
         Object client = Class.forName("net.minecraft.class_310", true, game).getMethod("method_1551").invoke(null);
         Object user = client.getClass().getMethod("method_1548").invoke(client);
         return (String)user.getClass().getMethod("method_1676").invoke(user);
      } catch (Throwable e) {
         return "";
      }
   }

   private static String describe(Throwable var0) {
      while (var0.getCause() != null && var0 != var0.getCause()) {
         var0 = var0.getCause();
      }

      return var0.getClass().getSimpleName() + (var0.getMessage() == null ? "" : ": " + var0.getMessage());
   }

   private static String switchClient(boolean var0) throws Exception {
      if (loaded && game != null) {
         Class var1 = Class.forName("dev.lvstrng.FrTlean.module.modules.client.SelfDestruct", true, game);
         boolean var2 = (Boolean)var1.getMethod("isOut").invoke(null);
         if (var2 != var0) {
            return var0 ? "OK already" : "OK out";
         } else {
            var1.getMethod("request", boolean.class).invoke(null, var0);

            for (int var3 = 0; var3 < 100; var3++) {
               Thread.sleep(50L);
               if ((Boolean)var1.getMethod("isOut").invoke(null) != var0 && (hooked == var0 || !leaves)) {
                  if (!var0 && !stuck.isEmpty()) {
                     throw new IllegalStateException("Every module is off, but these classes kept the client's calls: " + stuck);
                  }

                  return var0 ? "OK back" : "OK out";
               }
            }

            throw new IllegalStateException("The game didn't answer in time (is it frozen or minimized on a loading screen?)");
         }
      } else {
         return var0 ? "OK already" : "OK out";
      }
   }

   private static synchronized String load(Instrumentation var0) throws Exception {
      if (!License.fitsMachine()) {
         throw new IllegalStateException("This copy belongs to " + License.owner() + " and works on one computer only");
      }

      if (loaded) {
         refuseRightShift();
         return switchClient(true);
      } else if (!var0.isRetransformClassesSupported()) {
         throw new IllegalStateException("This Java can't change game classes while running");
      } else {
         Class var1 = null;

         for (Class var5 : var0.getAllLoadedClasses()) {
            if ("net.minecraft.class_310".equals(var5.getName())) {
               var1 = var5;
               break;
            }
         }

         if (var1 == null) {
            throw new IllegalStateException("Minecraft isn't loaded in this game (wait for the title screen)");
         } else {
            ClassLoader var22 = var1.getClassLoader();
            game = var22;
            refuseRightShift();
            String var23 = gameVersion(var22);
            if (clientFile == null || !Files.isRegularFile(clientFile)) {
               throw new IllegalStateException("The client is missing. Download the program again");
            } else if (!var23.equals(clientVersion)) {
               throw new IllegalStateException("This game is Minecraft " + var23 + ", but it was started as " + clientVersion);
            } else {
               Class var25;
               try {
                  var25 = Class.forName("net.fabricmc.loader.impl.launch.FabricLauncherBase", true, var22);
               } catch (ClassNotFoundException var19) {
                  throw new IllegalStateException("This game isn't running Fabric");
               }

               for (Class var8 : clientAdded ? new Class[0] : var0.getAllLoadedClasses()) {
                  if (var8.getName().startsWith("dev.lvstrng.FrTlean.")) {
                     throw new IllegalStateException(
                        "The brave mod (NoChatRports) is installed in this game. Disable it in the mods folder, restart, then inject"
                     );
                  }
               }

               if (!clientAdded && var22.getResource("client.mixins.json") != null && var22.getResource("dev/lvstrng/FrTlean/FrTlean.class") != null) {
                  throw new IllegalStateException("The brave mod (NoChatRports) is installed in this game. Disable it in the mods folder, restart, then inject");
               } else {
                  Object var27 = var25.getMethod("getLauncher").invoke(null);
                  Method var28 = var27.getClass().getMethod("addToClassPath", Path.class, String[].class);
                  if (!clientAdded) {
                     var28.invoke(var27, clientFile, new String[0]);
                     clientAdded = true;
                  }

                  Map<String, List<Patch.Inj>> var29 = new HashMap<>();

                  try (InputStream var30 = var22.getResourceAsStream("flipperv2/hooks.txt")) {
                     if (var30 == null) {
                        throw new IllegalStateException("hooks.txt is missing from the client");
                     }

                     BufferedReader var9 = new BufferedReader(new InputStreamReader(var30, StandardCharsets.UTF_8));

                     String var10;
                     while ((var10 = var9.readLine()) != null) {
                        if (!var10.isBlank()) {
                           Patch.Inj var11 = Patch.Inj.parse(var10);
                           var29.computeIfAbsent(var11.owner(), var0x -> new ArrayList<>()).add(var11);
                        }
                     }
                  }

                  link(var22);
                  Class var31 = Class.forName("flipperv2.rt.Boot", true, var22);
                  var31.getMethod("start").invoke(null);
                  String var32 = "waiting";

                  for (int var33 = 0; var33 < 300 && var32.equals("waiting"); var33++) {
                     Thread.sleep(50L);
                     var32 = (String)var31.getMethod("state").invoke(null);
                  }

                  if (var32.startsWith("failed")) {
                     throw new IllegalStateException("The client didn't start: " + var32.substring(8));
                  } else if (!var32.equals("ok")) {
                     throw new IllegalStateException("The game didn't start the client in time (is it frozen or minimized on a loading screen?)");
                  } else {
                     loaded = true;

                     try {
                        Class.forName("dev.lvstrng.FrTlean.module.modules.client.SelfDestruct", true, var22)
                           .getMethod("writeState", boolean.class)
                           .invoke(null, true);
                     } catch (Throwable var18) {
                     }

                     Agent.Hooker var34 = new Agent.Hooker(var22, var29);
                     long var36 = hook(var0, var34, true);
                     Consumer<Boolean> hooks = in -> hook(var0, var34, in);
                     try {
                        Class.forName("dev.lvstrng.FrTlean.module.modules.client.SelfDestruct", true, var22).getField("hooks").set(null, hooks);
                        leaves = true;
                     } catch (NoSuchFieldException e) {
                        // An older client
                     }

                     return "OK " + var34.done.size() + (var36 > 0L ? " (" + var36 + " hooks failed)" : "");
                  }
               }
            }
         }
      }
   }

   /** Puts the client's calls into the game's classes or takes them out: without the transformer Java builds each class from what the game itself loaded. Returns how many failed. */
   private static long hook(Instrumentation instrumentation, Hooker hooker, boolean in) {
      hooker.log.clear();
      if (in) {
         instrumentation.addTransformer(hooker, true);
      } else {
         instrumentation.removeTransformer(hooker);
      }

      List<Class<?>> classes = new ArrayList<>();
      for (Class<?> loadedClass : instrumentation.getAllLoadedClasses()) {
         if (loadedClass.getClassLoader() == hooker.game && hooker.hooks.containsKey(loadedClass.getName().replace('.', '/')) && instrumentation.isModifiableClass(loadedClass)) {
            classes.add(loadedClass);
         }
      }

      retransform(instrumentation, classes, hooker.log);
      List<String> failed = hooker.log.stream().filter(line -> line.startsWith("FAIL")).toList();
      for (String line : hooker.log) {
         System.err.println("[FlipperEngineV2] " + line);
      }

      stuck = in ? "" : String.join(", ", failed);
      hooked = in;
      return failed.size();
   }

   /** All classes at once: the game stands still for every single call, however few classes are in it. */
   private static void retransform(Instrumentation instrumentation, List<Class<?>> classes, List<String> log) {
      if (classes.isEmpty()) {
         return;
      }

      try {
         instrumentation.retransformClasses(classes.toArray(new Class[0]));
      } catch (Throwable together) {
         // One class that cannot be changed stops all of them, so each gets its own try.
         log.clear();

         for (Class<?> single : classes) {
            try {
               instrumentation.retransformClasses(single);
            } catch (Throwable e) {
               log.add("FAIL retransform " + single.getName() + ": " + e);
            }
         }
      }
   }

   /** Loads and checks the client's classes here, so the game's own thread does not have to do it between two frames. None of them runs yet. */
   private static void link(ClassLoader loader) throws Exception {
      List<String> names = new ArrayList<>();

      try (JarFile jar = new JarFile(clientFile.toFile())) {
         jar.stream().map(JarEntry::getName).filter(name -> name.endsWith(".class")).forEach(name -> names.add(name.substring(0, name.length() - 6).replace('/', '.')));
      }

      for (String name : names) {
         try {
            // Asking for the methods is what makes Java check the class.
            Class.forName(name, false, loader).getDeclaredMethods();
         } catch (Throwable e) {
            // Whoever needs it gets the same error with a better place for it.
         }
      }
   }

   /** Right Shift opens the client's menu. If a control of the game uses it, the client stays out. */
   private static void refuseRightShift() {
      String control = null;

      try {
         Object client = Class.forName("net.minecraft.class_310", true, game).getMethod("method_1551").invoke(null);
         Object options = client.getClass().getField("field_1690").get(client);
         Class<?> type = Class.forName("net.minecraft.class_304", true, game);
         Field bound = type.getDeclaredField("field_1655");
         bound.setAccessible(true);

         for (Object key : (Object[])options.getClass().getField("field_1839").get(options)) {
            Object input = bound.get(key);
            if ((Integer)input.getClass().getMethod("method_1444").invoke(input) == 344) {
               String id = (String)type.getMethod("method_1431").invoke(key);
               control = (String)Class.forName("net.minecraft.class_1074", true, game)
                  .getMethod("method_4662", String.class, Object[].class)
                  .invoke(null, id, new Object[0]);
            }
         }
      } catch (ReflectiveOperationException | RuntimeException e) {
         // Too early to know. The client looks again itself, every half second.
      }

      if (control != null) {
         throw new IllegalStateException("\"" + control + "\" uses Right Shift in the game's Controls. Give it another key, then inject");
      }
   }

   private static String gameVersion(ClassLoader loader) throws Exception {
      Object version = Class.forName("net.minecraft.class_155", false, loader).getMethod("method_16673").invoke(null);

      for (Method method : Class.forName("net.minecraft.class_6489", false, loader).getMethods()) {
         // The id accessor was renamed in 1.21.6.
         if (method.getName().equals("method_48019") || method.getName().equals("comp_4024")) {
            return (String)method.invoke(version);
         }
      }

      return "?";
   }

   static final class Hooker implements ClassFileTransformer {
      final ClassLoader game;
      final Map<String, List<Patch.Inj>> hooks;
      final List<String> log = Collections.synchronizedList(new ArrayList<>());
      final Map<String, Boolean> done = new ConcurrentHashMap<>();
      private final Map<String, String> supers = new ConcurrentHashMap<>();

      Hooker(ClassLoader var1, Map<String, List<Patch.Inj>> var2) {
         this.game = var1;
         this.hooks = var2;
      }

      String superOf(String var1) {
         return var1.equals("java/lang/Object") ? null : this.supers.computeIfAbsent(var1, var1x -> {
            try {
               String var4;
               try (InputStream var2 = this.open(var1x)) {
                  if (var2 == null) {
                     return "java/lang/Object";
                  }

                  ClassReader var3 = new ClassReader(var2.readAllBytes());
                  var4 = (var3.getAccess() & 512) != 0 ? "java/lang/Object" : var3.getSuperName();
               }

               return var4;
            } catch (Exception var7) {
               return "java/lang/Object";
            }
         });
      }

      private InputStream open(String var1) {
         InputStream var2 = this.game.getResourceAsStream(var1 + ".class");
         return var2 != null ? var2 : ClassLoader.getSystemResourceAsStream(var1 + ".class");
      }

      @Override
      public byte[] transform(ClassLoader var1, String var2, Class<?> var3, ProtectionDomain var4, byte[] var5) {
         if (var1 == this.game && var2 != null) {
            List var6 = this.hooks.get(var2);
            if (var6 == null) {
               return null;
            } else {
               try {
                  byte[] var7 = Patch.apply(var5, var6, this::superOf, this.log);
                  if (var7 != null) {
                     this.done.put(var2, true);
                  }

                  return var7;
               } catch (Throwable var8) {
                  this.log.add("FAIL " + var2 + ": " + var8);
                  return null;
               }
            }
         } else {
            return null;
         }
      }
   }
}
