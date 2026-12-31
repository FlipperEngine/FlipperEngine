package dev.lvstrng.FrTlean.module.modules.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import flipperv2.rt.Link;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The configs other players put up for everybody, each under its player's name. The owner says which ones are shown. */
public final class Community extends Module {
   /** @param user the account it came from, only told to the owner */
   public record Shared(String id, String title, String by, String user, int on) {
   }

   private final List<Shared> items = new ArrayList<>();
   private final List<Shared> waiting = new ArrayList<>();
   private final List<Shared> mine = new ArrayList<>();
   private boolean owner;
   private boolean busy;
   private boolean known;
   private String said = "";
   private boolean bad;
   /** The one that was loaded last. */
   private String worn = "";

   public Community() {
      super(EncryptedString.of("Community"), EncryptedString.of("Configs other players share: load one with a click, or send yours to the owner"), -1, Category.CLIENT);
   }

   @Override
   public void onEnable() {
      this.setEnabledStatus(false);
   }

   public List<Shared> items() {
      return this.items;
   }

   /** For the owner all that wait for an answer, for everybody else the own ones that do. */
   public List<Shared> waiting() {
      return this.owner ? this.waiting : this.mine;
   }

   public boolean isOwner() {
      return this.owner;
   }

   public boolean isBusy() {
      return this.busy;
   }

   public boolean isKnown() {
      return this.known;
   }

   public String said() {
      return this.said;
   }

   public boolean isBad() {
      return this.bad;
   }

   public String worn() {
      return this.worn;
   }

   private void say(String words, boolean bad) {
      this.said = words;
      this.bad = bad;
   }

   /** The question goes out on a thread of its own; the answer comes back on the game's. */
   private void ask(String path, JsonObject body, String fine, Consumer<JsonObject> answer) {
      if (this.busy) {
         return;
      }

      if (!Link.isSignedIn()) {
         this.say("Inject with FlipperEngine first", true);
         return;
      }

      this.busy = true;
      Thread thread = new Thread(() -> {
         JsonObject came = null;

         try {
            came = Link.post(path, body);
         } catch (IOException e) {
            // Said below.
         }

         JsonObject found = came;
         FrTlean.mc.execute(() -> {
            this.busy = false;
            if (found == null) {
               this.say("No answer from the server, try again", true);
            } else if (found.has("error")) {
               this.say(switch (found.get("error").getAsString()) {
                  case "taken" -> "You already shared one with this name";
                  case "many" -> "Too many of yours are waiting or up already";
                  case "name" -> "The name needs 2 to 24 letters";
                  case "gone" -> "This config is not there any more";
                  default -> "That did not work, try again";
               }, true);
            } else {
               this.say(fine, false);
               answer.accept(found);
            }
         });
      }, "Community worker");
      thread.setDaemon(true);
      thread.start();
   }

   private static void read(JsonArray from, List<Shared> to) {
      to.clear();
      for (JsonElement one : from) {
         to.add(read(one.getAsJsonObject()));
      }
   }

   private static Shared read(JsonObject one) {
      return new Shared(
         one.get("id").getAsString(),
         one.get("title").getAsString(),
         one.get("by").getAsString(),
         one.has("user") ? one.get("user").getAsString() : "",
         one.get("on").getAsInt()
      );
   }

   public void refresh() {
      this.ask("/api/community/list", new JsonObject(), "", answer -> {
         read(answer.getAsJsonArray("items"), this.items);
         read(answer.getAsJsonArray("waiting"), this.waiting);
         read(answer.getAsJsonArray("mine"), this.mine);
         this.owner = answer.get("owner").getAsBoolean();
         this.known = true;
      });
   }

   /** Sends the settings as they are now. */
   public void send(String title, Runnable sent) {
      if (this.mc.field_1724 == null) {
         this.say("Join a world first, your name goes with it", true);
         return;
      }

      JsonObject body = new JsonObject();
      body.addProperty("title", title);
      body.addProperty("by", this.mc.field_1724.method_5477().getString());
      body.addProperty("data", ConfigShare.open());
      this.ask("/api/community/send", body, "", answer -> {
         boolean live = answer.get("live").getAsBoolean();
         (live ? this.items : this.mine).add(0, read(answer.getAsJsonObject("item")));
         this.say(live ? "It is up for everybody" : "Sent. The owner has to approve it first", false);
         sent.run();
      });
   }

   public void load(Shared one) {
      JsonObject body = new JsonObject();
      body.addProperty("id", one.id());
      this.ask("/api/community/load", body, "", answer -> {
         String result = ConfigShare.wear(answer.get("data").getAsString());
         boolean loaded = result.startsWith("Loaded");
         this.worn = loaded ? one.id() : this.worn;
         this.say(loaded ? "Loaded " + one.title() + " by " + one.by() : result, !loaded);
      });
   }

   /** The owner's answer: up for everybody, or gone. */
   public void judge(Shared one, boolean yes) {
      JsonObject body = new JsonObject();
      body.addProperty("id", one.id());
      body.addProperty("yes", yes);
      this.ask("/api/community/judge", body, one.title() + (yes ? " is up for everybody" : " is gone"), answer -> {
         this.waiting.remove(one);
         this.items.remove(one);
         if (yes) {
            this.items.add(0, one);
         }
      });
   }
}
