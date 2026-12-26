package dev.lvstrng.FrTlean.module.modules.client;

import com.google.gson.JsonObject;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.module.setting.StringSetting;
import dev.lvstrng.FrTlean.utils.DiscordIpc;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import flipperv2.rt.Mc;
import java.io.IOException;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.class_2561;
import net.minecraft.class_642;

/** Shows in the player's Discord profile that they play, with the eye and the picture of the server they are on. */
public final class DiscordPresence extends Module implements TickListener {
   /** Set by the injector from discord.txt. */
   private static final String FROM_INJECTOR = "flipperv2.discord";
   private static final Pattern APPLICATION = Pattern.compile("\\d{17,20}");
   private static final Pattern PUBLIC_NAME = Pattern.compile("([a-z0-9_-]+\\.)+[a-z][a-z0-9-]+");
   private static final long STARTED = ProcessHandle.current().info().startInstant().map(at -> at.getEpochSecond()).orElse(System.currentTimeMillis() / 1000L);
   private final BooleanSetting showServer = new BooleanSetting(EncryptedString.of("Show Server"), true)
      .setDescription(EncryptedString.of("Also shows the name and picture of the server you are on"));
   private final StringSetting application = new StringSetting(EncryptedString.of("App ID"), "");
   private volatile String place = "";
   private volatile String server = "";
   private volatile String problem;
   private volatile Thread worker;

   public DiscordPresence() {
      super(EncryptedString.of("Discord Presence"), EncryptedString.of("Shows in your Discord profile that you play, with the eye and the server"), -1, Category.CLIENT);
      this.addSettings(new Setting[]{this.showServer, this.application});
   }

   @Override
   public void onEnable() {
      this.look();
      this.problem = null;
      this.eventManager.add(TickListener.class, this);
      Thread thread = new Thread(this::work, "Discord presence");
      thread.setDaemon(true);
      this.worker = thread;
      thread.start();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      Thread thread = this.worker;
      this.worker = null;
      if (thread != null) {
         thread.interrupt();
      }

      super.onDisable();
   }

   @Override
   public void onTick() {
      this.look();
      String news = this.problem;
      if (news != null && this.mc.field_1724 != null) {
         this.problem = null;
         this.mc.field_1705.method_1743().method_1812(class_2561.method_43470("[FlipperEngine] Discord Presence: " + news));
      }
   }

   private void look() {
      class_642 on = this.mc.method_1558();
      String name = "";
      if (this.mc.field_1724 == null) {
         this.place = "In the menu";
      } else if (on == null || this.mc.method_1542()) {
         this.place = "Singleplayer";
      } else {
         String address = on.field_3761.trim().toLowerCase(Locale.ROOT).replaceFirst(":\\d+$", "").replaceFirst("\\.$", "");
         // Home addresses and plain numbers are nobody else's business.
         boolean known = this.showServer.getValue() && PUBLIC_NAME.matcher(address).matches() && !address.endsWith(".local") && !address.endsWith(".lan");
         name = known ? address : "";
         this.place = known ? "Playing on " + address : "On a server";
      }

      this.server = name;
   }

   private void work() {
      DiscordIpc discord = null;
      String shown = null;
      String told = null;

      while (this.worker == Thread.currentThread()) {
         String own = this.application.getValue() == null ? "" : this.application.getValue().trim();
         String id = own.isEmpty() ? System.getProperty(FROM_INJECTOR, "") : own;

         try {
            if (!APPLICATION.matcher(id).matches()) {
               throw new IOException("App ID is missing. Put it in the module's App ID, or in a file discord.txt next to the program (see README.txt)");
            }

            String now = id + this.place;
            if (!now.equals(shown)) {
               if (discord != null && !shown.startsWith(id)) {
                  discord.close();
                  discord = null;
               }

               if (discord == null) {
                  discord = new DiscordIpc(id);
               }

               discord.show(this.activity());
               shown = now;
               told = null;
            }
         } catch (IOException | RuntimeException e) {
            if (discord != null) {
               discord.close();
               discord = null;
            }

            shown = null;
            // An interrupt is only this module being switched off.
            if (this.worker == Thread.currentThread() && !String.valueOf(e.getMessage()).equals(told)) {
               told = String.valueOf(e.getMessage());
               this.problem = told;
            }
         }

         try {
            // Discord takes a few changes per 20 seconds and drops the rest.
            Thread.sleep(shown == null ? 8000L : 4000L);
         } catch (InterruptedException e) {
            break;
         }
      }

      if (discord != null) {
         // Clears the interrupt first, or the goodbye would not be sent. Discord also forgets the activity when the connection ends.
         Thread.interrupted();

         try {
            discord.show(null);
         } catch (IOException | RuntimeException e) {
            // Discord was closed.
         }

         discord.close();
      }
   }

   private JsonObject activity() {
      String host = this.server;
      JsonObject times = new JsonObject();
      times.addProperty("start", STARTED);
      JsonObject pictures = new JsonObject();
      if (host.isEmpty()) {
         pictures.addProperty("large_image", "eye");
         pictures.addProperty("large_text", flipperengine.news.Updates.NAME);
      } else {
         pictures.addProperty("large_image", "https://api.mcsrvstat.us/icon/" + host);
         pictures.addProperty("large_text", host);
         pictures.addProperty("small_image", "eye");
         pictures.addProperty("small_text", flipperengine.news.Updates.NAME);
      }

      JsonObject activity = new JsonObject();
      activity.addProperty("details", this.place);
      activity.addProperty("state", "Minecraft " + Mc.VERSION);
      activity.add("timestamps", times);
      activity.add("assets", pictures);
      return activity;
   }
}
