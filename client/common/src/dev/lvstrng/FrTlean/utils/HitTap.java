package dev.lvstrng.FrTlean.utils;

import dev.lvstrng.FrTlean.FrTlean;
import java.util.function.IntSupplier;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_243;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_746;
import org.lwjgl.glfw.GLFW;

public final class HitTap {
   private final IntSupplier wDelay;
   private final IntSupplier sDelay;
   private HitTap.Phase phase = HitTap.Phase.IDLE;
   private boolean useS;
   /** W is up for one tick only: enough for a fresh sprint, and the run goes on. */
   private boolean quick;
   private boolean sprintDown;
   private long at;
   private double wait;
   private int upAge;
   /** Keeps W down and only takes the sprint away: for a single tick, or for as long as the W release. */
   private boolean slow;
   private final CritWalk walk = new CritWalk();

   public HitTap(IntSupplier var1, IntSupplier var2) {
      this.wDelay = var1;
      this.sDelay = var2;
   }

   private static class_310 mc() {
      return FrTlean.mc;
   }

   /** Whether the player really holds the key right now. */
   public static boolean physical(class_304 var0) {
      int var1 = Press.keyCode(var0);
      if (var1 < 0) {
         return false;
      } else {
         long var2 = mc().method_22683().method_4490();
         return var1 <= 7 ? GLFW.glfwGetMouseButton(var2, var1) == 1 : GLFW.glfwGetKey(var2, var1) == 1;
      }
   }

   public void onHit(HitTap.Mode var1) {
      this.onHit(var1, false, 0.0);
   }

   public void onHit(HitTap.Mode var1, boolean var2, double var3) {
      class_746 var5 = mc().field_1724;
      if (var5 != null && this.phase == HitTap.Phase.IDLE && mc().field_1690.field_1894.method_1434() && var5.method_5624()) {
         class_1297 var6 = mc().field_1692;
         if (var2) {
            if (var5.method_7261(0.5F) < 0.9F) {
               return;
            }

            if (var6 instanceof class_1309 var7 && var7.field_6235 > 0) {
               return;
            }
         }
         this.useS = switch (var1) {
            case W_Tap, Uppercut, Quick, No_Stop, Delay -> false;
            case S_Tap -> true;
            case Smart -> var3 > 0.0 ? smartS(var5, var6, var3) : chooseS(var5);
         };
         this.slow = var1 == HitTap.Mode.No_Stop || var1 == HitTap.Mode.Delay;
         this.quick = var1 == HitTap.Mode.Quick || var1 == HitTap.Mode.No_Stop || var1 == HitTap.Mode.Smart && !this.useS && flees(var5, var6);
         this.phase = HitTap.Phase.WAIT;
         this.at = System.currentTimeMillis();
         this.wait = Human.gauss(var2 ? 18.0 : 30.0, 10.0, 3.0, 55.0);
      }
   }

   /** Whether he runs away, so every step back costs the next hit. */
   private static boolean flees(class_746 me, class_1297 him) {
      if (him == null) {
         return false;
      }

      class_243 goes = him.method_30950(1.0F).method_1020(him.method_30950(0.0F));
      double x = him.method_23317() - me.method_23317();
      double z = him.method_23321() - me.method_23321();
      return (goes.field_1352 * x + goes.field_1350 * z) / Math.max(1.0E-4, Math.hypot(x, z)) > 0.12;
   }

   private static boolean smartS(class_746 var0, class_1297 var1, double var2) {
      return var0.field_6235 > 0 ? true : var1 != null && var0.method_5739(var1) < var2;
   }

   private static boolean chooseS(class_746 var0) {
      class_1297 var1 = mc().field_1692;
      double var2 = 0.22;
      if (var1 != null) {
         float var4 = var0.method_5739(var1);
         if (var4 < 2.4F) {
            var2 += 0.4;
         } else if (var4 < 2.9F) {
            var2 += 0.18;
         } else {
            var2 -= 0.1;
         }
      }

      if (var0.field_6235 > 0) {
         var2 += 0.25;
      }

      return Human.uniform(0.0, 1.0) < Math.max(0.08, Math.min(0.88, var2));
   }

   private void go(HitTap.Phase var1, double var2, long var4) {
      this.phase = var1;
      this.at = var4;
      this.wait = var2;
   }

   public void frame(boolean var1) {
      class_746 var2 = mc().field_1724;
      if (var2 == null) {
         this.reset();
      } else {
         class_304 var3 = mc().field_1690.field_1894;
         class_304 var4 = mc().field_1690.field_1881;
         class_304 var5 = mc().field_1690.field_1867;
         long var6 = System.currentTimeMillis();
         if (this.phase != HitTap.Phase.IDLE && !physical(var3)) {
            this.release();
         } else {
            boolean var8 = var6 - this.at >= this.wait;
            switch (this.phase) {
               case WAIT:
                  if (!var1) {
                     if (var6 - this.at > 400L) {
                        this.phase = HitTap.Phase.IDLE;
                     }
                  } else if (var8 && this.slow) {
                     this.upAge = var2.field_6012;
                     this.walk.walk(var2);
                     this.go(HitTap.Phase.SLOW, this.quick ? 0.0 : this.wDelay.getAsInt(), var6);
                  } else if (var8) {
                     var3.method_23481(false);
                     this.upAge = var2.field_6012;
                     if (this.useS) {
                        var4.method_23481(true);
                        this.go(HitTap.Phase.S_DOWN, Math.max(60, this.sDelay.getAsInt()) * Human.gauss(1.0, 0.08, 0.85, 1.15), var6);
                     } else {
                        this.go(HitTap.Phase.W_UP, this.quick ? 0.0 : this.wDelay.getAsInt(), var6);
                     }
                  }
                  break;
               case SLOW:
                  if (var8 && var2.field_6012 > this.upAge) {
                     this.walk.sprintAgain();
                     this.phase = HitTap.Phase.IDLE;
                  } else {
                     this.walk.walk(var2);
                  }
                  break;
               case W_UP:
               case GAP:
                  if (var8 && (this.phase == HitTap.Phase.GAP || var2.field_6012 > this.upAge)) {
                     var3.method_23481(true);
                     this.go(HitTap.Phase.SPRINT, Human.gauss(70.0, 15.0, 40.0, 110.0), var6);
                  }
                  break;
               case S_DOWN:
                  if (var8 && var2.field_6012 > this.upAge) {
                     var4.method_23481(physical(var4));
                     this.go(HitTap.Phase.GAP, Human.gauss(28.0, 10.0, 8.0, 60.0), var6);
                  }
                  break;
               case SPRINT:
                  if (this.sprintDown) {
                     if (var8) {
                        var5.method_23481(physical(var5));
                        this.sprintDown = false;
                        this.phase = HitTap.Phase.IDLE;
                     }
                  } else if (var8) {
                     if (!var2.method_5624() && !physical(var5) && !var2.method_6115()) {
                        var5.method_23481(true);
                        this.sprintDown = true;
                        this.go(HitTap.Phase.SPRINT, Human.gauss(65.0, 15.0, 50.0, 110.0), var6);
                     } else {
                        this.phase = HitTap.Phase.IDLE;
                     }
                  }
            }
         }
      }
   }

   public boolean isIdle() {
      return this.phase == HitTap.Phase.IDLE;
   }

   public void reset() {
      this.phase = HitTap.Phase.IDLE;
      this.sprintDown = false;
   }

   public void release() {
      this.walk.sprintAgain();
      if (mc().field_1724 != null && this.phase != HitTap.Phase.IDLE) {
         mc().field_1690.field_1881.method_23481(physical(mc().field_1690.field_1881));
         mc().field_1690.field_1867.method_23481(physical(mc().field_1690.field_1867));
         mc().field_1690.field_1894.method_23481(physical(mc().field_1690.field_1894));
      }

      this.reset();
   }

   public static enum Mode {
      W_Tap,
      S_Tap,
      Smart,
      Uppercut,
      Quick,
      No_Stop,
      Delay;
   }

   private static enum Phase {
      IDLE,
      WAIT,
      W_UP,
      SLOW,
      S_DOWN,
      GAP,
      SPRINT;
   }
}
