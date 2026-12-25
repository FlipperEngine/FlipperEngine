package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.EyeScreen;
import flipperengine.eye.EyeMotion;
import flipperv2.rt.Bridge;
import flipperv2.rt.Draw;
import java.awt.Color;
import java.lang.invoke.MethodHandle;
import java.util.List;
import java.util.Set;
import net.minecraft.class_2561;
import net.minecraft.class_332;
import net.minecraft.class_4068;
import net.minecraft.class_412;
import net.minecraft.class_419;
import net.minecraft.class_433;
import net.minecraft.class_437;

/** The eye that stands in for the server loading screens: shut while joining, open once in, shut again on the way out or on an error. */
public final class ServerEye {
   // "Loading terrain", the 1.21.1 and the 1.21.11 screen, and the wait while a server sends its settings.
   private static final Set<String> WAITING = Set.of("net.minecraft.class_434", "net.minecraft.class_3928", "net.minecraft.class_8671", "net.minecraft.class_435");
   private static final MethodHandle WIDGETS = Bridge.mh(
      ServerEye.class, 0, "net/minecraft/class_437", "field_33816", "Ljava/util/List;", "(Lnet/minecraft/class_437;)Ljava/util/List;"
   );
   private static final MethodHandle STATUS = Bridge.mh(
      ServerEye.class, 0, "net/minecraft/class_412", "field_2413", "Lnet/minecraft/class_2561;", "(Lnet/minecraft/class_412;)Lnet/minecraft/class_2561;"
   );
   private static final double SHOWN = 0.75;
   private static final double DIVE = 0.45;
   private static final double CLEAR = 0.35;
   private static final double LEAVE = 0.75;

   private enum Phase {
      IDLE, JOINING, OPENING, LEAVING, REFUSED
   }

   private static final EyeMotion MOTION = new EyeMotion();
   private static Phase phase = Phase.IDLE;
   private static boolean inServer;
   private static double age;
   private static int hidden;
   private static long last;

   private ServerEye() {
   }

   public static void stop() {
      phase = Phase.IDLE;
   }

   /** Whether the eye stands behind the buttons that are being drawn. */
   static boolean isShown() {
      return phase == Phase.REFUSED || phase == Phase.JOINING;
   }

   private static void enter(Phase next) {
      phase = next;
      age = 0.0;
   }

   /** Called for every drawn frame, with or without a screen. */
   private static void follow(class_437 screen) {
      long now = System.nanoTime();
      double delta = Math.min(0.05, (now - last) / 1.0E9);
      last = now;
      age += delta;
      MOTION.update(delta, 0.0, 0.0);
      boolean nowIn = FrTlean.mc.field_1724 != null && FrTlean.mc.method_1558() != null && !FrTlean.mc.method_1542();
      if (screen instanceof class_412) {
         if (phase != Phase.JOINING) {
            enter(Phase.JOINING);
            MOTION.place(EyeMotion.Mood.ASLEEP, 0.0);
         }
      } else if (screen instanceof class_419) {
         if (phase != Phase.REFUSED) {
            boolean wasIn = inServer || phase == Phase.LEAVING;
            enter(Phase.REFUSED);
            // Refused at the door: the eye had only begun to open.
            MOTION.place(EyeMotion.Mood.ASLEEP, wasIn ? 0.6 : 0.3);
         }
      } else if (nowIn && phase == Phase.JOINING && !isWaiting(screen)) {
         enter(Phase.OPENING);
         MOTION.set(EyeMotion.Mood.TERRIFIED);
      } else if (inServer && !nowIn && phase != Phase.JOINING) {
         enter(Phase.LEAVING);
         MOTION.place(EyeMotion.Mood.ASLEEP, 0.6);
      } else if (phase == Phase.REFUSED || phase == Phase.JOINING && !nowIn && !isWaiting(screen)) {
         enter(Phase.IDLE);
      } else if (phase == Phase.OPENING && age > SHOWN + DIVE + CLEAR || phase == Phase.LEAVING && age > LEAVE + CLEAR) {
         enter(Phase.IDLE);
      }

      if (nowIn && screen instanceof class_433) {
         EyeView.prepare();
      }

      if (phase == Phase.LEAVING && !EyeView.isReady()) {
         enter(Phase.LEAVING);
         MOTION.place(EyeMotion.Mood.ASLEEP, 0.6);
      }

      inServer = nowIn;
   }

   private static boolean isWaiting(class_437 screen) {
      return screen != null && WAITING.contains(screen.getClass().getName());
   }

   /** @return whether the eye was drawn in place of the screen */
   public static boolean instead(class_437 screen, class_332 context, int mouseX, int mouseY, float delta) {
      if (!EyeScreen.on()) {
         return false;
      }

      follow(screen);
      if (phase != Phase.REFUSED && !(phase == Phase.JOINING && (screen instanceof class_412 || isWaiting(screen)))) {
         return false;
      }

      float width = FrTlean.mc.method_22683().method_4489();
      float height = FrTlean.mc.method_22683().method_4506();
      Draw.begin(context);
      EyeView.room(context, room(), 1.0F);
      EyeView.draw(context, MOTION, width / 2.0F, height * (phase == Phase.REFUSED && !Festive.hat() ? 0.36F : middle()), size(width, height), 1.0F, 1.0F, eye());
      if (phase == Phase.REFUSED) {
         // The reason and the buttons stay readable over the lid.
         EyeView.cover(context, 0.62F * (float)Math.min(1.0, age / 0.5));
      } else {
         String line = screen instanceof class_412 connecting ? text(connecting) : "Loading the world...";
         float size = height * 0.036F;
         UiFont.HOST.draw(context, line, width / 2.0F - UiFont.HOST.width(line, size) / 2.0F, height * 0.93F, size, eye().isEmpty() ? 0xFF0C0C0C : 0xFFF4F4F4);
      }

      Draw.end(context);
      for (Object widget : widgets(screen)) {
         ((class_4068)widget).method_25394(context, mouseX, mouseY, delta);
      }

      return true;
   }

   /** Opening and leaving play over whatever is on screen. */
   public static void over(class_437 screen, class_332 context) {
      if (!EyeScreen.on()) {
         return;
      }

      if (screen == null) {
         follow(null);
      }

      if (phase == Phase.OPENING || phase == Phase.LEAVING) {
         float width = FrTlean.mc.method_22683().method_4489();
         float height = FrTlean.mc.method_22683().method_4506();
         Draw.begin(context);
         Draw.pose(context).method_22903();
         Draw.pose(context).method_46416(0.0F, 0.0F, 5000.0F);
         if (phase == Phase.LEAVING) {
            float left = 1.0F - (float)Math.max(0.0, (age - LEAVE) / CLEAR);
            EyeView.room(context, room(), left);
            EyeView.draw(context, MOTION, width / 2.0F, height * middle(), size(width, height), 1.0F, left, eye());
         } else if (age < SHOWN + DIVE) {
            double dive = Math.max(0.0, (age - SHOWN) / DIVE);
            float zoom = (float)Math.pow(12.0, dive * dive);
            float shake = (float)MOTION.shake() * height / 720.0F;
            EyeView.room(context, room(), 1.0F);
            EyeView.draw(
               context, MOTION, width / 2.0F + shake * (float)Math.sin(age * 83.0), height * middle() + shake * (float)Math.cos(age * 71.0),
               size(width, height), zoom, 1.0F, eye());
            EyeView.cover(context, (float)Math.max(0.0, dive * 2.0 - 1.0));
         } else {
            EyeView.cover(context, 1.0F - (float)((age - SHOWN - DIVE) / CLEAR));
         }

         Draw.pose(context).method_22909();
         Draw.end(context);
      }
   }

   /** While the eye covers everything, the world behind it is drawn only now and then, to keep loading. */
   public static boolean hidesWorld() {
      return EyeScreen.on() && phase == Phase.OPENING && age < SHOWN + DIVE && age > 0.05 && ++hidden % 4 != 0;
   }

   private static String eye() {
      return MenuStyle.current().eye;
   }

   private static Color room() {
      return eye().isEmpty() ? Color.WHITE : Color.BLACK;
   }

   /** With the hat on, the eye makes room for it. */
   private static float middle() {
      return Festive.hat() ? 0.54F : 0.44F;
   }

   private static float size(float width, float height) {
      return Math.min(height * (Festive.hat() ? 0.70F : 0.96F), width / 1.5F);
   }

   private static String text(class_412 screen) {
      try {
         return ((class_2561)STATUS.invokeExact(screen)).getString();
      } catch (Throwable e) {
         return "Connecting...";
      }
   }

   private static List<?> widgets(class_437 screen) {
      try {
         return (List<?>)(List)WIDGETS.invokeExact(screen);
      } catch (Throwable e) {
         return List.of();
      }
   }
}
