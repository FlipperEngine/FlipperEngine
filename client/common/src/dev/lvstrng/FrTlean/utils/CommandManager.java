package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.event.events.PacketSendListener;
import net.minecraft.class_2561;
import net.minecraft.class_2797;
import net.minecraft.class_310;
import net.minecraft.class_634;
import net.minecraft.class_640;
import net.minecraft.class_642;

public final class CommandManager implements PacketSendListener {
   private static final String PREFIX = "[FrTlean] ";
   private final class_310 mc = class_310.method_1551();

   @Override
   public void onPacketSend(PacketSendListener.PacketSendEvent event) {
      if (event.packet instanceof class_2797) {
         String s = ((class_2797)event.packet).comp_945();
         if (s != null && s.startsWith(".")) {
            event.cancel();
            if (s.equals(".") || s.equalsIgnoreCase(".help") || s.equalsIgnoreCase(".commands")) {
               this.send("[FrTlean] Commands:");
               this.send(" - .help  Show this list");
               this.send(" - .server  Real IP, domain, ping, players and server type");
            } else if (s.equalsIgnoreCase(".server")) {
               this.server();
            }
         }
      }
   }

   private void send(String string) {
      this.mc.field_1705.method_1743().method_1812(class_2561.method_43470(string));
   }

   private void server() {
      class_634 class_634 = this.mc.method_1562();
      if (class_634 != null && this.mc.field_1724 != null) {
         this.send("[FrTlean] Server Info:");
         String s = "Unknown";

         try {
            s = class_634.method_48296().method_52909(false);
         } catch (Throwable var10) {
         }

         this.send(" - IP: " + s);
         String s1 = "Unknown";
         class_642 class_642 = this.mc.method_1558();
         if (class_642 != null && class_642.field_3761 != null) {
            s1 = class_642.field_3761;
         }

         this.send(" - Domain: " + s1);
         String s2 = "Unknown";

         try {
            class_640 class_640 = class_634.method_2871(this.mc.field_1724.method_5667());
            if (class_640 != null) {
               s2 = Integer.toString(class_640.method_2959());
            }
         } catch (Throwable var9) {
         }

         this.send(" - Ping: " + s2 + " ms");
         this.send(" - Players: " + Integer.toString(class_634.method_2880().size()));
         String s3 = "Unknown";

         try {
            s3 = class_634.method_52790();
         } catch (Throwable var8) {
         }

         this.send(" - Type: " + this.type(s3));
      } else {
         this.send("[FrTlean] You must be in a server to use this command.");
      }
   }

   private String type(String string) {
      if (string == null) {
         return "Vanilla";
      } else {
         String s = string.toLowerCase();
         if (s.contains("folia")) {
            return "Folia";
         } else if (s.contains("paper") || s.contains("purpur") || s.contains("spigot")) {
            return "Paper";
         } else if (s.contains("quilt")) {
            return "Quilt";
         } else {
            return s.contains("fabric") ? "Fabric" : "Vanilla";
         }
      }
   }
}
