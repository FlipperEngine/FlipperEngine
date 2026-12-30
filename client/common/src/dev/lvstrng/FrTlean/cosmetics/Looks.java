package dev.lvstrng.FrTlean.cosmetics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.GameRenderListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.cosmetics.Cosmetic;
import dev.lvstrng.FrTlean.module.modules.vfx.Cape;
import dev.lvstrng.FrTlean.module.modules.vfx.Effect;
import dev.lvstrng.FrTlean.module.modules.vfx.Light;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.ClientKeyGuard;
import flipperv2.rt.Link;
import flipperv2.rt.Mc;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_1657;
import net.minecraft.class_243;

/**
 * What the other players of this client wear, so that you see their doll, cape and lights on them, and they see yours. The license server carries it from
 * one to the other; the Minecraft server is told nothing, and nobody is marked anywhere.
 */
public final class Looks implements TickListener, GameRenderListener {
   /** The lights that live on a body. The others belong to the world of the one who looks. */
   private static final Light.Kind[] LIGHTS = {Light.Kind.TRAIL, Light.Kind.AURA, Light.Kind.HALO, Light.Kind.JUMP_CIRCLE, Light.Kind.WINGS, Light.Kind.HAT};
   private static final Effect.Kind[] EFFECTS = {Effect.Kind.GLOWY, Effect.Kind.JUMP_EYE};
   private static final double SECOND = 1.0E9;
   /** Seconds until somebody is asked about again: who wears something, and at most for who did not, which begins soon and doubles every time. */
   private static final double KNOWN = 30.0;
   private static final double UNKNOWN = 240.0;
   /** Seconds after which the server is told again, before it forgets. */
   private static final double AGAIN = 900.0;
   private static final int ASKED = 40;
   private static final double FAR = 64.0 * 64.0;
   private static final Map<UUID, Worn> WORN = new ConcurrentHashMap<>();
   private static Looks instance;
   private static volatile Thread thread;
   private static volatile String mine = "";
   private static volatile String me = "";
   private static volatile List<UUID> near = List.of();
   private int ticks;

   /** What one player wears, and what of it has to be remembered from one frame to the next. */
   static final class Worn {
      final String text;
      final Map<Light.Kind, Light> lights = new EnumMap<>(Light.Kind.class);
      final Map<Effect.Kind, Effect> effects = new EnumMap<>(Effect.Kind.class);
      final Cape.Worn cape;
      final boolean doll;
      final Lights drawer;
      DollPose pose;
      /** Where this player jumped, for the eye that opens there. */
      final List<Vfx.JumpEye> eyes = new ArrayList<>();
      private class_243 ground;

      /** Every tick. */
      void follow(class_1657 player) {
         if (this.drawer != null) {
            this.drawer.follow(player);
         }

         class_243 at = Mc.pos(player);
         if (player.method_24828()) {
            this.ground = at;
         } else if (this.ground != null) {
            if (at.field_1351 > this.ground.field_1351 + 0.1 && this.effects.containsKey(Effect.Kind.JUMP_EYE) && !player.method_5767() && this.eyes.size() < 20) {
               this.eyes.add(new Vfx.JumpEye(this.ground, player.method_36454(), System.nanoTime()));
            }

            this.ground = null;
         }
      }

      void draw(class_1657 player, float partial) {
         if (this.drawer != null) {
            this.drawer.wear(player, partial);
         }

         Effect jump = this.effects.get(Effect.Kind.JUMP_EYE);
         if (jump != null) {
            Vfx.eyes(this.eyes, jump);
         }
      }

      Worn(String text) {
         this.text = text;
         boolean doll = false;
         Cape.Worn cape = null;

         for (String part : text.split(";")) {
            String[] all = part.split(":", 2);
            String[] values = all.length < 2 ? new String[0] : all[1].split(",");
            if (all[0].equals("DOLL")) {
               doll = true;
            } else if (all[0].equals("CAPE")) {
               Cape.Picture picture = Cape.Picture.Sideways;

               for (Cape.Picture one : Cape.Picture.values()) {
                  if (values.length > 0 && values[0].equals(Integer.toString(one.ordinal()))) {
                     picture = one;
                  }
               }

               cape = new Cape.Worn(picture);
            } else {
               for (Light.Kind kind : LIGHTS) {
                  if (kind.name().equals(all[0])) {
                     this.lights.put(kind, fill(Light.of(kind), values));
                  }
               }

               for (Effect.Kind kind : EFFECTS) {
                  if (kind.name().equals(all[0])) {
                     this.effects.put(kind, fill(Effect.of(kind), values));
                  }
               }
            }
         }

         this.doll = doll;
         this.cape = cape;
         this.drawer = this.lights.isEmpty() ? null : new Lights(this.lights);
      }
   }

   private Looks() {
   }

   /** From the moment there is a pass to ask the server with. */
   public static synchronized void start() {
      if (instance == null) {
         instance = new Looks();
         FrTlean.INSTANCE.getEventManager().add(TickListener.class, instance);
         FrTlean.INSTANCE.getEventManager().add(GameRenderListener.class, instance);
      }

      if (thread == null) {
         thread = new Thread(Looks::run, "Looks worker");
         thread.setDaemon(true);
         thread.start();
      }
   }

   public static synchronized void rest() {
      Thread old = thread;
      thread = null;
      WORN.clear();
      if (old != null) {
         old.interrupt();
      }
   }

   private static Worn worn(Object player) {
      return WORN.isEmpty() || !(player instanceof class_1657 one) || one == FrTlean.mc.field_1724 ? null : WORN.get(one.method_5667());
   }

   static boolean doll(Object player) {
      Worn worn = worn(player);
      return worn != null && worn.doll;
   }

   /** Every doll swings her hair for herself. */
   static DollPose pose(Object player, java.util.function.Supplier<DollPose> fresh) {
      Worn worn = worn(player);
      if (worn == null) {
         return null;
      }

      if (worn.pose == null) {
         worn.pose = fresh.get();
      }

      return worn.pose;
   }

   public static Cape.Worn cape(Object player) {
      Worn worn = worn(player);
      return worn == null || worn.doll && Doll.ready() ? null : worn.cape;
   }

   static Effect effect(Object player, Effect.Kind kind) {
      Worn worn = worn(player);
      return worn == null ? null : worn.effects.get(kind);
   }

   // On the game's own thread

   @Override
   public void onTick() {
      for (class_1657 player : FrTlean.mc.field_1687.method_18456()) {
         Worn worn = worn(player);
         if (worn != null) {
            worn.follow(player);
         }
      }

      if (this.ticks++ % 20 != 0 || FrTlean.mc.field_1724 == null) {
         return;
      }

      me = FrTlean.mc.field_1724.method_5667().toString();
      mine = describe();
      List<UUID> all = new ArrayList<>();

      for (class_1657 player : FrTlean.mc.field_1687.method_18456()) {
         if (player != FrTlean.mc.field_1724) {
            all.add(player.method_5667());
         }
      }

      near = all;
   }

   @Override
   public void onGameRender(GameRenderEvent event) {
      if (WORN.isEmpty() || FrTlean.mc.field_1687 == null || FrTlean.mc.field_1724 == null) {
         return;
      }

      for (class_1657 player : FrTlean.mc.field_1687.method_18456()) {
         Worn worn = worn(player);
         // Whoever drank a potion to be unseen stays unseen.
         if (worn != null && !player.method_5767() && !player.method_7325() && player.method_5858(FrTlean.mc.field_1724) < FAR) {
            worn.draw(player, event.delta);
         }
      }
   }

   private static String describe() {
      if (ClientKeyGuard.isDisabled()) {
         return "";
      }

      StringBuilder text = new StringBuilder();
      if (Cosmetic.on()) {
         add(text, "DOLL", null);
      }

      Cape cape = Cape.own();
      if (cape != null) {
         add(text, "CAPE", cape);
      }

      for (Light.Kind kind : LIGHTS) {
         if (Light.on(kind) != null) {
            add(text, kind.name(), Light.on(kind));
         }
      }

      for (Effect.Kind kind : EFFECTS) {
         if (Effect.on(kind) != null) {
            add(text, kind.name(), Effect.on(kind));
         }
      }

      return text.toString();
   }

   private static void add(StringBuilder text, String name, Module module) {
      if (text.length() > 0) {
         text.append(';');
      }

      text.append(name);
      if (module != null) {
         char before = ':';

         for (Setting<?> setting : module.getSettings()) {
            String value = setting instanceof ModeSetting<?> mode ? Integer.toString(mode.getModeIndex())
               : setting instanceof BooleanSetting flag ? flag.getValue() ? "1" : "0"
               : setting instanceof NumberSetting number ? Float.toString(number.getValueFloat()) : null;
            if (value != null) {
               text.append(before).append(value);
               before = ',';
            }
         }
      }
   }

   /** Takes over the values another player chose, each kept inside what the setting allows. */
   private static <T extends Module> T fill(T module, String[] values) {
      int i = 0;

      for (Setting<?> setting : module.getSettings()) {
         if (i >= values.length) {
            break;
         }

         double value;
         try {
            value = Double.parseDouble(values[i]);
         } catch (NumberFormatException e) {
            value = Double.NaN;
         }

         boolean good = Double.isFinite(value);
         if (setting instanceof ModeSetting<?> mode) {
            if (good && value >= 0.0 && value < mode.size()) {
               mode.setModeIndex((int)value);
            }

            i++;
         } else if (setting instanceof BooleanSetting flag) {
            flag.setValue(good && value != 0.0);
            i++;
         } else if (setting instanceof NumberSetting number) {
            if (good) {
               number.setValue(value);
            }

            i++;
         }
      }

      return module;
   }

   // On a thread of its own

   private static void run() {
      Map<UUID, Long> due = new HashMap<>();
      Map<UUID, Double> pause = new HashMap<>();
      String sent = "";
      long sentAt = 0L;
      long wait = 3000L;

      while (thread == Thread.currentThread()) {
         try {
            Thread.sleep(wait);
         } catch (InterruptedException e) {
            break;
         }

         wait = 3000L;
         if (me.isEmpty() || !Link.isSignedIn()) {
            continue;
         }

         long now = System.nanoTime();
         String key = me + "|" + mine;
         boolean tells = !key.equals(sent) && !(sent.isEmpty() && mine.isEmpty()) || !mine.isEmpty() && now - sentAt > AGAIN * SECOND;
         List<UUID> here = near;
         due.keySet().retainAll(here);
         pause.keySet().retainAll(here);
         WORN.keySet().retainAll(here);
         List<UUID> asks = new ArrayList<>();

         for (UUID one : here) {
            Long at = due.get(one);
            if (asks.size() < ASKED && (at == null || now >= at)) {
               asks.add(one);
            }
         }

         if (!tells && asks.isEmpty()) {
            continue;
         }

         try {
            JsonObject answer = ask(tells, asks);
            if (!answer.has("looks")) {
               // An older server, or it does not want to right now.
               wait = 300_000L;
               continue;
            }

            if (tells) {
               sent = key;
               sentAt = now;
            }

            JsonObject looks = answer.getAsJsonObject("looks");

            for (UUID one : asks) {
               JsonElement look = looks.get(one.toString());
               double later = look != null ? KNOWN : Math.min(UNKNOWN, pause.getOrDefault(one, KNOWN / 4.0) * 2.0);
               if (look == null) {
                  pause.put(one, later);
               } else {
                  pause.remove(one);
               }

               due.put(one, now + (long)(later * SECOND));
               take(one, look == null ? "" : look.getAsString());
            }
         } catch (IOException | RuntimeException e) {
            // No internet, or the server is away.
            wait = 30_000L;
         }
      }

      if (!sent.isEmpty() && !sent.endsWith("|")) {
         try {
            mine = "";
            ask(true, List.of());
         } catch (IOException | RuntimeException e) {
            // Then the server forgets it by itself.
         }
      }
   }

   private static JsonObject ask(boolean tells, List<UUID> asks) throws IOException {
      JsonObject body = new JsonObject();
      if (tells) {
         body.addProperty("me", me);
         body.addProperty("look", mine);
      }

      JsonArray all = new JsonArray();
      asks.forEach(one -> all.add(one.toString()));
      body.add("near", all);
      return Link.post("/api/looks", body);
   }

   private static void take(UUID one, String text) {
      Worn before = WORN.get(one);
      if (text.isEmpty()) {
         WORN.remove(one);
      } else if (before == null || !before.text.equals(text)) {
         FrTlean.mc.execute(() -> {
            if (thread == null) {
               return;
            }

            Worn worn = new Worn(text);
            if (worn.doll) {
               Doll.load();
            }

            WORN.put(one, worn);
         });
      }
   }
}
