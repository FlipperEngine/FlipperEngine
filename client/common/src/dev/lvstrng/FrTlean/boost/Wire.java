package dev.lvstrng.FrTlean.boost;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Bridge;
import io.netty.channel.Channel;
import io.netty.channel.local.LocalChannel;
import io.netty.handler.flush.FlushConsolidationHandler;
import java.lang.invoke.MethodHandle;
import net.minecraft.class_2535;
import net.minecraft.class_634;

/**
 * The game sends every packet on its own, even when several leave in the same moment. Here they leave together: one trip
 * through the system instead of one each, less load on a weak connection. Nothing waits for anything.
 */
final class Wire {
   private static final String NAME = "flipper_together";
   private static final MethodHandle CHANNEL = Bridge.mh(
      Wire.class, 0, "net/minecraft/class_2535", "field_11651", "Lio/netty/channel/Channel;", "(Lnet/minecraft/class_2535;)Lio/netty/channel/Channel;"
   );
   private static Channel joined;

   private Wire() {
   }

   static void use(boolean wanted) {
      Channel now = null;
      try {
         class_634 server = wanted && FrTlean.mc != null ? FrTlean.mc.method_1562() : null;
         now = server == null ? null : (Channel)CHANNEL.invokeExact(server.method_48296());
      } catch (Throwable error) {
         Boost.failed("wire", error);
      }

      if (now == joined) {
         return;
      }

      Channel before = joined;
      joined = now;
      if (before != null && before.isOpen()) {
         before.eventLoop().execute(() -> {
            if (before.pipeline().get(NAME) != null) {
               before.pipeline().remove(NAME);
            }
         });
      }

      if (now != null && now.isOpen() && !(now instanceof LocalChannel)) {
         Channel channel = now;
         channel.eventLoop().execute(() -> {
            // Another mod may already do the same.
            if (channel.isOpen() && channel.pipeline().get(FlushConsolidationHandler.class) == null) {
               channel.pipeline().addFirst(NAME, new FlushConsolidationHandler(256, true));
            }
         });
      }
   }
}
