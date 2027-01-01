package dev.lvstrng.FrTlean.mixin;

import dev.lvstrng.FrTlean.gui.MenuEye;
import dev.lvstrng.FrTlean.gui.Notice;
import dev.lvstrng.FrTlean.gui.ServerEye;
import dev.lvstrng.FrTlean.gui.ClickGui;
import dev.lvstrng.FrTlean.module.modules.misc.DiscordChat;
import dev.lvstrng.FrTlean.module.modules.sword.SwordBot;
import dev.lvstrng.FrTlean.module.modules.vfx.Keystrokes;
import dev.lvstrng.FrTlean.module.modules.vfx.SoundHud;
import dev.lvstrng.FrTlean.utils.CursorPull;
import flipperv2.rt.Bridge;
import java.lang.invoke.MethodHandle;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_408;
import net.minecraft.class_437;
import net.minecraft.class_8020;
import net.minecraft.class_8519;
import net.minecraft.class_9779;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public class ScreenMixin {
   private static final MethodHandle mh$b$0$field_22787 = Bridge.mh(
      ScreenMixin.class, 0, "net/minecraft/class_437", "field_22787", "Lnet/minecraft/class_310;", "(Lnet/minecraft/class_437;)Lnet/minecraft/class_310;"
   );

   public static void beforeScreen(class_437 screen, class_332 context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (ServerEye.instead(screen, context, mouseX, mouseY, delta)) {
         ci.cancel();
      }
   }

   public static void onPanorama(class_437 screen, class_332 context, float delta, CallbackInfo ci) {
      if (MenuEye.background(screen, context)) {
         ci.cancel();
      }
   }

   public static void onWorld(class_9779 time, CallbackInfo ci) {
      if (ServerEye.hidesWorld()) {
         ci.cancel();
      }
   }

   public static void onLogo(class_8020 logo, class_332 context, int width, float alpha, CallbackInfo ci) {
      if (MenuEye.hidesLogo()) {
         ci.cancel();
      }
   }

   public static void onSplash(class_8519 splash, class_332 context, int width, class_327 font, int alpha, CallbackInfo ci) {
      if (MenuEye.hidesLogo()) {
         ci.cancel();
      }
   }

   public static void onSplash(class_8519 splash, class_332 context, int width, class_327 font, float alpha, CallbackInfo ci) {
      if (MenuEye.hidesLogo()) {
         ci.cancel();
      }
   }

   public static void afterScreen(class_437 screen, class_332 context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (screen instanceof class_408) {
         Keystrokes.edit(context);
         SwordBot.edit(context);
         DiscordChat.edit(context);
      }

      SoundHud.over(context);
      ServerEye.over(screen, context);
      Notice.over(context);
      CursorPull.drawCursor(context);
   }

   public static void dontRenderBackground(class_437 context, class_332 mouseX, int mouseY, int delta, float ci, CallbackInfo var5) {
      if (b$0$field_22787(context).field_1755 instanceof ClickGui || MenuEye.background(context, mouseX)) {
         var5.cancel();
      }
   }

   private static net.minecraft.class_310 b$0$field_22787(net.minecraft.class_437 a0) {
      try {
         return (net.minecraft.class_310)mh$b$0$field_22787.invokeExact(a0);
      } catch (RuntimeException | Error e) {
         throw e;
      } catch (Throwable e) {
         throw new IllegalStateException(e);
      }
   }
}
