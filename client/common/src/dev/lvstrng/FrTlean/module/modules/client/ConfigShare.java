package dev.lvstrng.FrTlean.module.modules.client;

import com.google.gson.JsonObject;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.vfx.Skies;
import dev.lvstrng.FrTlean.module.setting.ActionSetting;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.ColorSetting;
import dev.lvstrng.FrTlean.module.setting.KeybindSetting;
import dev.lvstrng.FrTlean.module.setting.MinMaxSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.module.setting.StringSetting;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import flipperv2.rt.Link;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.zip.Inflater;

/** Six letters stand for the whole setup: the server keeps the settings, and whoever types the letters gets them. */
public final class ConfigShare extends Module {
   /** Everything not in it goes back to its default. With keys, the keys do too. */
   private static final String PLAIN = "v2";
   private static final String WITH_KEYS = "v2 keys";
   private static final String OLD = "FEV2:";
   private final BooleanSetting includeKeys = new BooleanSetting(EncryptedString.of("Include Keybinds"), false)
      .setDescription(EncryptedString.of("Also share which key turns each module on. Off: your friend keeps their own keys"));
   private final ActionSetting copy = new ActionSetting(EncryptedString.of("Copy Share Code"), this::copyCode);
   private final ActionSetting load = new ActionSetting(EncryptedString.of("Load From Clipboard"), this::loadCode);
   private final StringSetting result = new StringSetting(EncryptedString.of("Result"), "Copy a code, or load one")
      .setDescription(EncryptedString.of("What the last Copy or Load did"));
   private static final Map<Setting<?>, String> DEFAULTS = new IdentityHashMap<>();
   private boolean busy;

   public ConfigShare() {
      super(EncryptedString.of("Config Share"), EncryptedString.of("Share your settings with a code of six letters, or load a friend's code"), -1, Category.CLIENT);
      this.addSettings(new Setting[]{this.copy, this.load, this.includeKeys, this.result});
   }

   @Override
   public void onEnable() {
      this.setEnabledStatus(false);
   }

   private static boolean skip(Module var0) {
      return var0 instanceof ConfigShare || var0 instanceof Community || var0 instanceof SelfDestruct || var0 instanceof ClickGUI;
   }

   private static final String MENU = "CLIENT/Menu";

   private static String id(Module var0) {
      return var0.getCategory().name() + "/" + var0.getName();
   }

   private static String clean(String var0) {
      return var0.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
   }

   public static void snapshotDefaults() {
      if (DEFAULTS.isEmpty()) {
         try {
            for (Module var1 : FrTlean.INSTANCE.getModuleManager().getModules()) {
               for (Setting var3 : var1.getSettings()) {
                  String var4 = value(var3, true);
                  if (var4 != null) {
                     DEFAULTS.put(var3, var4);
                  }
               }
            }
         } catch (Throwable var5) {
         }
      }
   }

   private static List<Module> shared() {
      return FrTlean.INSTANCE.getModuleManager().getModules().stream().filter(module -> !skip(module)).toList();
   }

   private static String many(int count, String word) {
      return count + " " + word + (count == 1 ? "" : "s");
   }

   private interface Question {
      JsonObject ask() throws IOException;
   }

   private interface Answer {
      void take(JsonObject answer);
   }

   /** The question goes out on a thread of its own; the answer comes back on the game's. */
   private void ask(Question question, Answer answer) {
      if (this.busy) {
         return;
      }

      if (!Link.isSignedIn()) {
         this.result.setValue("Inject with FlipperEngine first");
         return;
      }

      this.busy = true;
      this.result.setValue("One moment...");
      Thread thread = new Thread(() -> {
         JsonObject came = null;

         try {
            came = question.ask();
         } catch (IOException e) {
            // Said below.
         }

         JsonObject found = came;
         FrTlean.mc.execute(() -> {
            this.busy = false;
            if (found == null) {
               this.result.setValue("No answer from the server");
            } else {
               answer.take(found);
            }
         });
      }, "Config worker");
      thread.setDaemon(true);
      thread.start();
   }

   private record Written(String text, int changed) {
   }

   /** The settings as they are now, for the page where the players share theirs. Keys and typed words stay here. */
   static String open() {
      return write(false, false).text();
   }

   /** @return what was loaded, or why nothing was */
   static String wear(String text) {
      ConfigShare share = FrTlean.INSTANCE.getModuleManager().getModule(ConfigShare.class);
      share.use(text);
      return share.result.getValue();
   }

   private static Written write(boolean keys, boolean words) {
      StringBuilder text = new StringBuilder(keys ? WITH_KEYS : PLAIN).append('\n');
      int changed = 0;

      // Of the menu itself only its shape goes along.
      if (!ClickGUI.guiStyle.isMode(ClickGUI.GuiStyle.Eye_Bloob)) {
         text.append("S\t").append(MENU).append('\t').append(ClickGUI.guiStyle.getName()).append('\t').append(value(ClickGUI.guiStyle, keys)).append('\n');
         changed++;
      }

      for (Map.Entry<String, String> line : Colors.others().entrySet()) {
         text.append("S\t").append(MENU).append('\t').append(line.getKey()).append('\t').append(line.getValue()).append('\n');
         changed++;
      }

      for (Module module : shared()) {
         String id = id(module);
         text.append("M\t").append(id).append('\t').append(module.isEnabled() ? '1' : '0').append(keys ? "\t" + module.getKey() : "").append('\n');

         for (Setting<?> setting : module.getSettings()) {
            String value = value(setting, keys);
            if (value != null && (words || !(setting instanceof StringSetting)) && !value.equals(DEFAULTS.get(setting))) {
               text.append("S\t").append(id).append('\t').append(setting.getName()).append('\t').append(clean(value)).append('\n');
               changed++;
            }
         }
      }

      return new Written(text.toString(), changed);
   }

   private void copyCode() {
      Written written = write(this.includeKeys.getValue(), true);
      this.ask(() -> {
         JsonObject body = new JsonObject();
         body.addProperty("data", written.text());
         return Link.post("/api/config/save", body);
      }, answer -> {
         if (answer.has("code")) {
            String code = answer.get("code").getAsString();
            FrTlean.mc.field_1774.method_1455(code);
            this.result.setValue("Copied " + code + ", " + many(written.changed(), "change"));
         } else {
            this.result.setValue("That did not work, try again");
         }
      });
   }

   private void loadCode() {
      String text = FrTlean.mc.field_1774.method_1460();
      text = text == null ? "" : text.trim();
      if (text.startsWith(OLD)) {
         try {
            this.use(unpack(text.substring(OLD.length()), "v1\n"));
         } catch (Exception e) {
            this.result.setValue("That code is broken or cut off");
         }
      } else if (text.startsWith("FE:")) {
         this.result.setValue("Too old. New codes have six letters");
      } else if (!text.matches("[2-9A-Za-z]{6}")) {
         this.result.setValue("No six letter code on the clipboard");
      } else {
         String code = text.toUpperCase(Locale.ROOT);
         this.ask(() -> {
            JsonObject body = new JsonObject();
            body.addProperty("code", code);
            return Link.post("/api/config/load", body);
         }, answer -> {
            if (answer.has("data")) {
               this.use(answer.get("data").getAsString());
            } else {
               this.result.setValue("There is no code " + code);
            }
         });
      }
   }

   /**
    * Loads the settings behind a code right after an injection, for the owner of the client. Called by the agent, never on the game's own thread.
    *
    * @return "OK " and what was loaded, or why nothing was
    */
   public static String order(String code) {
      try {
         Link.take();
         JsonObject body = new JsonObject();
         body.addProperty("code", code);
         JsonObject answer = Link.post("/api/config/load", body);
         if (!answer.has("data")) {
            return "There are no settings with the code " + code;
         }

         String data = answer.get("data").getAsString();
         ConfigShare share = (ConfigShare)FrTlean.INSTANCE.getModuleManager().getModule(ConfigShare.class);
         CountDownLatch done = new CountDownLatch(1);
         FrTlean.mc.execute(() -> {
            try {
               share.use(data);
            } finally {
               done.countDown();
            }
         });
         if (!done.await(15L, TimeUnit.SECONDS)) {
            return "The game did not load the settings in time";
         }

         String said = share.result.getValue();
         return said.startsWith("Loaded") ? "OK " + said : said;
      } catch (Exception e) {
         return "The settings could not be loaded: no answer from the server";
      }
   }

   /** Modules and settings go by their names, so a code also works in a newer version. */
   private void use(String text) {
      String[] lines = text.split("\n");
      boolean keys = lines[0].equals(WITH_KEYS);
      List<Module> all = shared();
      if (keys || lines[0].equals(PLAIN)) {
         ClickGUI.guiStyle.setModeIndex(ClickGUI.GuiStyle.Eye_Bloob.ordinal());
         Colors.forget();
         for (Module module : all) {
            for (Setting<?> setting : module.getSettings()) {
               String value = DEFAULTS.get(setting);
               if (value != null && (keys || !(setting instanceof KeybindSetting))) {
                  apply(setting, value);
               }
            }
         }
      } else if (!lines[0].equals("v1")) {
         this.result.setValue("Newer than this version, inject again");
         return;
      }

      Map<String, Module> named = new HashMap<>();
      all.forEach(module -> named.put(id(module), module));
      Map<Module, Boolean> on = new HashMap<>();
      int changed = 0;

      for (String line : lines) {
         String[] part = renew(Skies.renew(line.split("\t", -1)));
         if (part.length >= 4 && part[0].equals("S") && part[1].equals(MENU) && ClickGUI.guiStyle.getName().toString().equals(part[2])) {
            changed += apply(ClickGUI.guiStyle, part[3]) ? 1 : 0;
            Colors.settle();
            continue;
         }

         if (part.length >= 4 && part[0].equals("S") && part[1].equals(MENU) && Colors.other(part[2], part[3])) {
            changed++;
            continue;
         }

         Module module = part.length < 3 ? null : named.get(part[1]);
         if (module == null) {
            continue;
         }

         if (part[0].equals("M")) {
            on.put(module, part[2].equals("1"));
            if (part.length >= 4) {
               try {
                  module.setKey(Integer.parseInt(part[3]));
               } catch (NumberFormatException e) {
                  // It keeps the key it has.
               }
            }
         } else if (part[0].equals("P") && part[3].equals("1")) {
            on.put(module, true);
            module.getSettings().stream().filter(setting -> setting.getName().toString().equals(part[2])).findFirst().ifPresent(setting -> apply(setting, "1"));
         } else if (part[0].equals("P")) {
            module.getSettings().stream().filter(setting -> setting.getName().toString().equals(part[2])).findFirst().ifPresent(setting -> apply(setting, "0"));
         } else if (part[0].equals("S") && part.length >= 4) {
            for (Setting<?> setting : module.getSettings()) {
               if (setting.getName().toString().equals(part[2])) {
                  if (apply(setting, part[3])) {
                     changed++;
                  }
                  break;
               }
            }
         }
      }

      on.forEach((module, wanted) -> {
         if (module.isEnabled() != wanted) {
            try {
               module.setEnabled(wanted);
            } catch (Throwable e) {
               // Silent
            }
         }
      });
      FrTlean.INSTANCE.getModuleManager().getModule(KitDetect.class).again();
      this.result.setValue("Loaded " + many((int)on.values().stream().filter(wanted -> wanted).count(), "module") + ", " + many(changed, "change"));
   }

   private static String[] rename(String[] line, String module, String setting, String now) {
      line[1] = module;
      if (line[2].equals(setting)) {
         line[2] = now;
      }

      return line;
   }

   /** What was called something else in the codes of older versions. */
   private static String[] renew(String[] line) {
      if (line.length >= 3 && line[1].equals("VFX/White Crystals")) {
         line[1] = "VFX/Crystal Color";
         return line;
      }

      if (line.length >= 3 && line[1].equals("CLIENT/Theme")) {
         line[1] = "CLIENT/Colors";
         return line;
      }

      if (line.length >= 3 && (line[1].equals("SWORD/Sword Bot") || line[1].equals("SWORD/Kit Bot"))) {
         // The two became one: it is on if either was.
         return line[0].equals("M") && !line[2].equals("1") ? new String[0] : rename(line, "SWORD/Combats Bot", "Pearl Chase", "Pearls");
      }

      if (line.length >= 3 && line[1].equals("SPEAR_MACE/Spear Aim")) {
         // It only aims in there: having had it on must not switch the slam on as well.
         String home = "SPEAR_MACE/Auto Stun Slam";
         return line[0].equals("M") ? new String[]{"S", home, "Spear Aim", line[2]} : line.length < 4 ? line : new String[]{line[0], home, "Aim " + line[2], line[3]};
      }

      if (line.length >= 3 && line[0].equals("M") && line[1].equals("CLIENT/SlideDown") && line[2].equals("1")) {
         return new String[]{"S", MENU, "GUI Style", "Slide_Down"};
      }

      if (line.length >= 4 && line[1].equals("SWORD/AimAssist") && line[2].equals("After My Hit")) {
         return new String[]{line[0], line[1], "Sticky Aim", line[3]};
      }

      return line;
   }

   static String value(Setting<?> var0, boolean var1) {
      if (var0 instanceof BooleanSetting var7) {
         return var7.getValue() ? "1" : "0";
      } else if (var0 instanceof NumberSetting var6) {
         return Double.toString(var6.getValue());
      } else if (var0 instanceof MinMaxSetting var5) {
         return var5.getMinValue() + "~" + var5.getMaxValue();
      } else if (var0 instanceof ModeSetting var4) {
         return var4.getMode().name();
      } else if (var0 instanceof ColorSetting color) {
         return color.write();
      } else if (var0 instanceof StringSetting var3) {
         return var3.getValue() == null ? "" : var3.getValue();
      } else if (var0 instanceof KeybindSetting var2) {
         return var1 ? Integer.toString(var2.getKey()) : null;
      } else {
         return null;
      }
   }

   static boolean apply(Setting<?> var0, String var1) {
      try {
         if (var0 instanceof BooleanSetting var3) {
            var3.setValue(var1.equals("1"));
         } else if (var0 instanceof NumberSetting var4) {
            var4.setValue(Math.max(var4.getMin(), Math.min(var4.getMax(), Double.parseDouble(var1))));
         } else if (var0 instanceof MinMaxSetting var5) {
            String[] var8 = var1.split("~");
            double var9 = Math.max(var5.getMin(), Math.min(var5.getMax(), Double.parseDouble(var8[0])));
            double var11 = Math.max(var9, Math.min(var5.getMax(), Double.parseDouble(var8[1])));
            var5.setMaxValue(var11);
            var5.setMinValue(var9);
            var5.setMaxValue(var11);
         } else {
            if (var0 instanceof ModeSetting var6) {
               Enum[] var14 = (Enum[])var6.getMode().getDeclaringClass().getEnumConstants();

               for (int var15 = 0; var15 < var14.length; var15++) {
                  if (var14[var15].name().equalsIgnoreCase(var1.toLowerCase(Locale.ROOT)) || var14[var15].name().equals(var1)) {
                     var6.setModeIndex(var15);
                     return true;
                  }
               }

               return false;
            }

            if (var0 instanceof ColorSetting color) {
               color.read(var1);
            } else if (var0 instanceof StringSetting var7) {
               var7.setValue(var1);
            } else {
               if (!(var0 instanceof KeybindSetting var2)) {
                  return false;
               }

               var2.setKey(Integer.parseInt(var1));
            }
         }

         return true;
      } catch (Throwable var13) {
         return false;
      }
   }

   private static String unpack(String var0, String var1) throws Exception {
      Inflater var2 = new Inflater();
      byte[] var3 = Base64.getUrlDecoder().decode(var0.replaceAll("\\s", ""));
      var2.setInput(var3);
      ByteArrayOutputStream var4 = new ByteArrayOutputStream();
      byte[] var5 = new byte[4096];

      while (!var2.finished()) {
         int var6 = var2.inflate(var5);
         if (var6 == 0 && (var2.needsInput() || var2.needsDictionary())) {
            throw new IllegalArgumentException("cut off");
         }

         var4.write(var5, 0, var6);
         if (var4.size() > 1048576) {
            throw new IllegalArgumentException("too big");
         }
      }

      var2.end();
      String var7 = var4.toString(StandardCharsets.UTF_8);
      if (!var7.startsWith(var1)) {
         throw new IllegalArgumentException("unknown version");
      } else {
         return var7;
      }
   }
}
