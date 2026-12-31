package dev.lvstrng.FrTlean.boost;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.PacketReceiveListener;
import dev.lvstrng.FrTlean.event.events.PacketSendListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.utils.WorldUtils;
import flipperv2.rt.Mc;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_1268;
import net.minecraft.class_1293;
import net.minecraft.class_1294;
import net.minecraft.class_1297;
import net.minecraft.class_1297.class_5529;
import net.minecraft.class_1511;
import net.minecraft.class_243;
import net.minecraft.class_2716;
import net.minecraft.class_2824;
import net.minecraft.class_2824.class_5908;
import net.minecraft.class_3966;
import net.minecraft.class_638;
import net.minecraft.class_746;

/**
 * Always on: a crystal the player hits is gone at once and not only when the server says so, so the place is free for the next one whatever the ping is. It
 * sends nothing of its own. If the server lets a crystal live after all, it comes back.
 */
public final class QuickCrystals implements PacketSendListener, PacketReceiveListener, TickListener {
   /** The server's word takes no longer than this, in milliseconds. */
   private static final long ANSWER = 1500L;
   /** After a crystal that came back the server decides for so long: this may be a place where nothing breaks. */
   private static final long REST = 10000L;
   private final Map<Integer, Gone> gone = new ConcurrentHashMap<>();
   private long restUntil;

   private record Gone(class_1511 crystal, class_638 world, long at) {
   }

   public QuickCrystals() {
      FrTlean client = FrTlean.INSTANCE;
      // After everything else that looks at the crystal.
      client.getEventManager().add(PacketSendListener.class, this, -100);
      client.getEventManager().add(PacketReceiveListener.class, this);
      client.getEventManager().add(TickListener.class, this);
   }

   /** Weakness takes the strength to break a crystal with anything but a tool. */
   public static boolean tooWeak(class_746 player) {
      class_1293 weakness = player.method_6112(class_1294.field_5911);
      class_1293 strength = player.method_6112(class_1294.field_5910);
      return weakness != null && (strength == null || strength.method_5578() <= weakness.method_5578()) && !WorldUtils.isTool(player.method_6047());
   }

   @Override
   public void onPacketSend(PacketSendEvent event) {
      if (event.packet instanceof class_2824 packet && !event.isCancelled() && FrTlean.mc.method_18854()) {
         packet.method_34209(new class_5908() {
            @Override
            public void method_34219(class_1268 hand) {
            }

            @Override
            public void method_34220(class_1268 hand, class_243 at) {
            }

            @Override
            public void method_34218() {
               QuickCrystals.this.hit();
            }
         });
      }
   }

   private void hit() {
      class_746 player = FrTlean.mc.field_1724;
      if (player != null
         && !player.method_7325()
         && FrTlean.mc.field_1765 instanceof class_3966 on
         && on.method_17782() instanceof class_1511 crystal
         && !crystal.method_31481()
         && System.currentTimeMillis() >= this.restUntil
         && !tooWeak(player)) {
         this.gone.put(crystal.method_5628(), new Gone(crystal, FrTlean.mc.field_1687, System.currentTimeMillis()));
         FrTlean.mc.field_1687.method_2945(crystal.method_5628(), class_5529.field_26998);
         // What is behind it can be clicked in this very tick.
         FrTlean.mc.field_1773.method_3190(1.0F);
      }
   }

   @Override
   public void onPacketReceive(PacketReceiveEvent event) {
      if (!this.gone.isEmpty() && event.packet instanceof class_2716 packet) {
         for (int id : packet.method_36548()) {
            this.gone.remove(id);
         }
      }
   }

   @Override
   public void onTick() {
      long now = System.currentTimeMillis();

      for (Iterator<Gone> all = this.gone.values().iterator(); all.hasNext();) {
         Gone one = all.next();
         if (one.world() != FrTlean.mc.field_1687) {
            all.remove();
         } else if (now - one.at() > ANSWER) {
            all.remove();
            this.restUntil = now + REST;
            this.back(one);
         }
      }
   }

   private void back(Gone one) {
      class_1511 old = one.crystal();
      class_243 at = Mc.pos(old);
      class_1511 crystal = new class_1511(one.world(), at.field_1352, at.field_1351, at.field_1350);
      crystal.method_5838(old.method_5628());
      crystal.method_5826(old.method_5667());
      crystal.method_6839(old.method_6836());
      crystal.method_6837(old.method_6838());
      class_1297 there = one.world().method_8469(old.method_5628());
      if (there == null) {
         one.world().method_53875(crystal);
      }
   }
}
