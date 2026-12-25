package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.event.EventManager;
import dev.lvstrng.FrTlean.event.events.CameraUpdateListener;
import net.minecraft.class_4184;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

public class CameraMixin {
   public static void update(class_4184 args, Args var1) {
      CameraUpdateListener.CameraUpdateEvent var2 = new CameraUpdateListener.CameraUpdateEvent((Double)var1.get(0), (Double)var1.get(1), (Double)var1.get(2));
      EventManager.fire(var2);
      var1.set(0, var2.getX());
      var1.set(1, var2.getY());
      var1.set(2, var2.getZ());
   }
}
