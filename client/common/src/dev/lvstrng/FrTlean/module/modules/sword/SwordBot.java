package dev.lvstrng.FrTlean.module.modules.sword;

import flipperv2.rt.Mc;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.ButtonListener;
import dev.lvstrng.FrTlean.event.events.GameRenderListener;
import dev.lvstrng.FrTlean.event.events.HudListener;
import dev.lvstrng.FrTlean.event.events.MouseMoveListener;
import dev.lvstrng.FrTlean.event.events.PacketReceiveListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.gui.SwordBotHud;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.MinMaxSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.DamageUtils;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Human;
import dev.lvstrng.FrTlean.utils.Look;
import dev.lvstrng.FrTlean.utils.Press;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.class_1294;
import net.minecraft.class_1304;
import net.minecraft.class_1322.class_1323;
import net.minecraft.class_1657;
import net.minecraft.class_1743;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1887;
import net.minecraft.class_1893;
import net.minecraft.class_243;
import net.minecraft.class_2663;
import net.minecraft.class_304;
import net.minecraft.class_315;
import net.minecraft.class_332;
import net.minecraft.class_3532;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_3966;
import net.minecraft.class_5134;
import net.minecraft.class_6880;
import net.minecraft.class_746;
import net.minecraft.class_9304;
import org.lwjgl.glfw.GLFW;

public abstract class SwordBot extends Module implements TickListener, GameRenderListener, MouseMoveListener, ButtonListener, HudListener, PacketReceiveListener {
   private final NumberSetting range = new NumberSetting(EncryptedString.of("Range"), 3.0, 200.0, 8.0, 0.5)
      .setDescription(EncryptedString.of("Looks for players this many blocks around you"));
   private final BooleanSetting seeOnly = new BooleanSetting(EncryptedString.of("See Only"), true)
      .setDescription(EncryptedString.of("Only picks players you can see (not behind walls)"));
   private final NumberSetting waitDistance = new NumberSetting(EncryptedString.of("Wait Distance"), 2.5, 4.5, 2.75, 0.05)
      .setDescription(EncryptedString.of("Where it waits while the sword charges: just outside their reach"));
   private final MinMaxSetting charge = new MinMaxSetting(EncryptedString.of("Hit Charge"), 0.91, 1.0, 0.01, 1.0, 1.0)
      .setDescription(EncryptedString.of("Hits once the attack bar is this full. A new random value for every hit"));
   private final MinMaxSetting reaction = new MinMaxSetting(EncryptedString.of("Reaction"), 0.0, 300.0, 5.0, 0.0, 0.0)
      .setDescription(EncryptedString.of("Delay in ms when they first come under the crosshair"));
   private final ModeSetting<SwordBot.Crits> crits = new ModeSetting<>(EncryptedString.of("Crits"), SwordBot.Crits.Smart, SwordBot.Crits.class);
   private final ModeSetting<SwordBot.Tap> tap = new ModeSetting<>(EncryptedString.of("After Hit"), SwordBot.Tap.Mixed, SwordBot.Tap.class);
   private final BooleanSetting uppercuts = new BooleanSetting(EncryptedString.of("Uppercuts"), true)
      .setDescription(EncryptedString.of("Sprint jumps at them and hits while going up, or on the way down with sprint"));
   private final BooleanSetting strafe = new BooleanSetting(EncryptedString.of("Strafe"), true)
      .setDescription(EncryptedString.of("Steps to the side while it waits for its sword. Harder to hit for a slow hand, but every step costs speed: against a good aim it is better off"));
   private final NumberSetting jumpReset = new NumberSetting(EncryptedString.of("Jump Reset"), 0.0, 100.0, 90.0, 1.0)
      .setDescription(EncryptedString.of("Chance to jump as their hit lands, to take less knockback"));
   private final ModeSetting<SwordBot.AimAt> aimAt = new ModeSetting<>(EncryptedString.of("Aim At"), SwordBot.AimAt.Head, SwordBot.AimAt.class);
   private final MinMaxSetting aimSpeed = new MinMaxSetting(EncryptedString.of("Aim Speed"), 1.0, 15.0, 0.1, 11.0, 14.0)
      .setDescription(EncryptedString.of("How fast the crosshair follows them. A new random value every moment"));
   private final BooleanSetting autoSword = new BooleanSetting(EncryptedString.of("Auto Sword"), true)
      .setDescription(EncryptedString.of("Switches to the sword in your hotbar when it finds a target"));
   private final BooleanSetting stopOnInput = new BooleanSetting(EncryptedString.of("Stop On Input"), true)
      .setDescription(EncryptedString.of("Turns off when you swipe the mouse or press W, A, S, D or jump"));
   private final NumberSetting stopHealth = new NumberSetting(EncryptedString.of("Stop At Health"), 0.0, 20.0, 0.0, 1.0)
      .setDescription(EncryptedString.of("Turns off when your health is this low (2 = one heart). 0 = never"));
   private final ModeSetting<SwordBot.Style> style = new ModeSetting<>(EncryptedString.of("Style"), SwordBot.Style.Adaptive, SwordBot.Style.class)
      .setDescription(EncryptedString.of("Adaptive weighs both healths. Pressure: always on them. Counter: careful, hits back. Combo: keeps them in the air"));
   private final NumberSetting eatAt;
   private final BooleanSetting breakShields = new BooleanSetting(EncryptedString.of("Break Shields"), true)
      .setDescription(EncryptedString.of("Hits a raised shield with the axe in your hotbar, then takes the sword again"));
   private final BooleanSetting card = new BooleanSetting(EncryptedString.of("Status Card"), true)
      .setDescription(EncryptedString.of("Shows the fight on your screen: both healths, how good every hit was, and the next move. Press T to move it"));
   private final ModeSetting<Plays> plays = new ModeSetting<>(EncryptedString.of("Playbook"), Plays.Auto, Plays.class)
      .setDescription(EncryptedString.of("Which plays it fights by. Auto: punish crits, their push becomes a crit on the way down; chained uppercuts where a crit is worth little. Classic: as before"));
   private final Playbook book = new Playbook();
   private Playbook.Order order;
   /** What is known of every enemy met in this game; somebody who comes back is no stranger. */
   private final Map<UUID, SwordMind> minds = new HashMap<>();
   private SwordMind mind = new SwordMind();
   private final SwordBotHud hud;
   private SwordMind.Choice choice;
   private SwordMind.Mark dealt;
   private long dealtAt;
   private SwordMind.Mark took;
   private long tookAt;
   /** The hit whose result is still awaited */
   private Move awaited;
   private long awaitedAt;
   private double awaitedHit;
   private float awaitedHealth;
   private double awaitedDistance;
   private int awaitedTicks;
   private int unseenHits;
   private double guessed = 20.0;
   private float shownHealth;
   private double theirSide;
   private long theyStrafedAt;
   private long theirBlowAt;
   private long enabledAt;
   private class_1799 theirWeapon = class_1799.field_8037;
   private long guessedAt;
   private volatile long theyPoppedAt;
   /** Own health over the last ticks, newest first, to tell what a hit took */
   private final float[] health = new float[6];
   private int hurtTicks;
   private long eatUntil;
   private long eatNext;
   private boolean eating;
   private long axeAt;
   private class_1657 target;
   private long lostSince;
   private SwordBot.Move plan;
   private long planAt;
   private double needCharge;
   private boolean jumped;
   private boolean jumpNow;
   private long missAt;
   private long theirSwingAt;
   private class_1792 theirItem;
   private long watchedAt;
   private boolean retreating;
   private long retreatAt;
   private boolean spacingBack;
   private long strafeSwitchAt;
   private int theyJumpReset;
   private boolean resetCounted;
   private boolean sHold;
   private int sideTicks;
   private int sideDir;
   private long reactUntil;
   private long lastOnTarget;
   private int waitTicks;
   private int ourStreak;
   private int theirStreak;
   private long ourHitAt;
   private long gotHitAt;
   private boolean critOnUs;
   private int prevHurt;
   private SwordBot.Move lastMove;
   private int tapTicks;
   /** What a sprint jump makes in a tick, and how many ticks before they meet it has to start so that he is on his way down by then. */
   private static final double RUN = 0.31;
   private static final double DIVE_FROM = 6.5;
   private static final double DIVE_TO = 9.5;
   /** So long without a hit on either side is a new opening. */
   private static final long OPENING = 1500L;
   private boolean dive;
   private long runAt;
   private boolean sTap;
   private int noKbTicks;
   private int strafeDir;
   private long strafeUntil;
   private boolean jumpRolled;
   private int jumpHurt;
   /** For how many ticks the server has known that he sprints; only then a hit throws far. Counted before a tick changes it. */
   private int sprintTicks;
   private boolean held;
   private long swordAt;
   private long graceUntil;
   private boolean screenWasOpen;
   private double mouseX = Double.NaN;
   private double mouseY = Double.NaN;
   private double mouseMoved;
   private long mouseAt;
   private final List<Module> pausedModules = new ArrayList<>();
   private long lastNanos;
   private float engage;
   /** Degrees a second: how fast the view turns, and how fast its goal moves. */
   private float turnYaw;
   private float turnPitch;
   private float goalYaw;
   private float goalPitch;
   private float lastYaw;
   private float lastPitch;
   private boolean goalKnown;
   private float speed;
   private float speedTarget;
   private long speedNext;
   private float driftX;
   private float driftY;
   private float driftZ;
   private float driftTX;
   private float driftTY;
   private float driftTZ;
   private long driftNext;

   protected SwordBot(String name, String about, double eatAt) {
      super(EncryptedString.of(name), EncryptedString.of(about), -1, Category.SWORD);
      this.hud = new SwordBotHud(name);
      this.eatAt = new NumberSetting(EncryptedString.of("Eat At Health"), 0.0, 20.0, eatAt, 1.0)
         .setDescription(EncryptedString.of("Steps away and eats a golden apple from your hotbar when this low. 0 = never"));
      this.crits.setDescription(EncryptedString.of("Smart: picks crits from the fight (sprint hit then crit, punish crits). Always or Never"));
      this.tap.setDescription(EncryptedString.of("After a hit: W Tap (let go of W) or S Tap (step back), or Mixed (S tap when close)"));
      this.aimAt.setDescription(EncryptedString.of("Keeps the crosshair on their head or on their chest"));
      this.addSettings(
         new Setting[]{
            this.range,
            this.seeOnly,
            this.waitDistance,
            this.charge,
            this.reaction,
            this.crits,
            this.tap,
            this.uppercuts,
            this.strafe,
            this.jumpReset,
            this.aimAt,
            this.aimSpeed,
            this.autoSword,
            this.stopOnInput,
            this.stopHealth,
            this.style,
            this.eatAt,
            this.breakShields,
            this.card,
            this.plays
         }
      );
   }

   // What a bot with a bigger kit adds to the sword

   /** Something other than the sword is in the hand, so there is no hit in this tick. */
   protected boolean support(class_746 me, double distance, long now) {
      return false;
   }

   /** Nobody to fight right now. */
   protected void quiet(class_746 me, long now) {
   }

   /** A screen is open. True if the bot opened it itself and is at work in it. */
   protected boolean inScreen(class_746 me) {
      return false;
   }

   /** Where to look instead of at the enemy, as yaw and pitch, or null. */
   protected float[] looksAt(class_746 me, class_243 eyes, float tick) {
      return null;
   }

   /** Whether it wants to be out of their reach for a moment. */
   protected boolean backsOff(class_746 me, double distance) {
      return false;
   }

   /** They cannot follow: a crit each time, from outside their reach. */
   protected boolean pinned() {
      return false;
   }

   /** The keys it wants to hold instead of those of the sword fight, or null. */
   protected Steer steer(class_746 me, double distance, long now) {
      return null;
   }

   /** What it does besides fighting, for the card, or null. */
   protected String doing() {
      return null;
   }

   /** Why it does that. */
   protected String because() {
      return "Uses the kit";
   }

   /** Whether apples are what it heals with. */
   protected boolean eats() {
      return true;
   }

   /** Whether an apple is worth it with them right there. */
   protected boolean eatsUnderFire(class_746 me) {
      return false;
   }

   /** The keys of one tick; side is -1 for left and 1 for right. */
   protected record Steer(boolean forward, boolean back, int side, boolean jump, boolean sprint) {
   }

   protected final int hitsInARow() {
      return this.theirStreak;
   }

   protected final class_1657 target() {
      return this.target;
   }

   protected final boolean winning(long now) {
      return this.comboing(now);
   }

   protected final boolean losing(long now) {
      return this.comboed(now);
   }

   protected final boolean isEating() {
      return this.eating;
   }

   protected final long lastHitAt() {
      return this.ourHitAt;
   }

   protected final double swordIn(class_746 me) {
      return ticksTo(me, (float)this.needed());
   }

   protected final double theirSwordIn(long now) {
      return this.theirTicks(now);
   }

   @Override
   public void onEnable() {
      this.target = null;
      this.enabledAt = System.currentTimeMillis();
      this.held = false;
      this.waitTicks = 0;
      this.tapTicks = 0;
      this.noKbTicks = 0;
      this.strafeDir = 0;
      this.strafeUntil = 0L;
      this.jumpRolled = false;
      this.lastOnTarget = 0L;
      this.reactUntil = 0L;
      this.ourStreak = 0;
      this.theirStreak = 0;
      this.prevHurt = 0;
      this.retreating = false;
      this.missAt = 0L;
      this.spacingBack = false;
      this.theyJumpReset = 0;
      this.lastMove = null;
      this.engage = 0.0F;
      this.goalKnown = false;
      this.turnYaw = this.turnPitch = 0.0F;
      this.lastNanos = 0L;
      this.speed = this.aimSpeed.getRandomValueFloat();
      this.speedTarget = this.speed;
      this.mouseX = Double.NaN;
      this.mouseMoved = 0.0;
      this.graceUntil = System.currentTimeMillis() + 500L;
      this.screenWasOpen = this.mc.field_1755 != null;
      this.choice = null;
      this.dealt = null;
      this.took = null;
      this.awaited = null;
      this.hurtTicks = 0;
      this.eating = false;
      this.eatNext = 0L;
      Arrays.fill(this.health, 0.0F);
      this.clearPlan();
      this.pauseOthers();
      this.eventManager.add(TickListener.class, this);
      this.eventManager.add(GameRenderListener.class, this);
      this.eventManager.add(MouseMoveListener.class, this);
      this.eventManager.add(ButtonListener.class, this);
      this.eventManager.add(HudListener.class, this);
      this.eventManager.add(PacketReceiveListener.class, this);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.eventManager.remove(TickListener.class, this);
      this.eventManager.remove(GameRenderListener.class, this);
      this.eventManager.remove(MouseMoveListener.class, this);
      this.eventManager.remove(ButtonListener.class, this);
      this.eventManager.remove(HudListener.class, this);
      this.eventManager.remove(PacketReceiveListener.class, this);
      this.stopEating();
      this.releaseKeys();
      this.target = null;
      this.resumeOthers();
      super.onDisable();
   }

   @Override
   public void onHold() {
      this.stopEating();
      this.releaseKeys();
   }

   private void pauseOthers() {
      if (FrTlean.INSTANCE != null) {
         for (Module other : FrTlean.INSTANCE.getModuleManager().getModules()) {
            // One bot at a time.
            if (other instanceof SwordBot && other != this && other.isEnabled()) {
               other.setEnabled(false);
            }
         }

         Class[] var1 = new Class[]{SwordAimAssist.class, SwordTriggerBot.class, SwordAutoWTap.class, SwordAutoJumpReset.class, WebAssist.class, AutoPot.class};

         for (Class var5 : var1) {
            Module var6 = FrTlean.INSTANCE.getModuleManager().getModule(var5);
            if (var6 != null && var6.isEnabled()) {
               var6.setEnabled(false);
               if (!this.pausedModules.contains(var6)) {
                  this.pausedModules.add(var6);
               }
            }
         }
      }
   }

   private void resumeOthers() {
      if (!StackWalker.getInstance().walk(var0 -> var0.anyMatch(var0x -> var0x.getClassName().endsWith(".SelfDestruct")))) {
         for (Module var2 : this.pausedModules) {
            if (!var2.isEnabled()) {
               var2.setEnabled(true);
            }
         }

         this.pausedModules.clear();
      }
   }

   private void clearPlan() {
      this.dive = false;
      this.plan = null;
      this.jumped = false;
      this.sHold = false;
      this.sideTicks = 0;
      this.needCharge = this.charge.getRandomValue();
   }

   private boolean comboing(long var1) {
      return this.ourStreak >= 1 && this.theirStreak == 0 && var1 - this.ourHitAt < 1500L;
   }

   private boolean comboed(long var1) {
      return this.theirStreak >= 1 && var1 - this.gotHitAt < 1500L;
   }

   private boolean critsAllowed() {
      return !this.crits.isMode(SwordBot.Crits.Never);
   }

   protected static float ticksTo(class_746 var0, float var1) {
      return Math.max(0.0F, (var1 - var0.method_7261(0.5F)) * var0.method_7279());
   }

   protected static double awaySpeed(class_746 var0, class_1657 var1) {
      class_243 var2 = motion(var1);
      double var3 = var1.method_23317() - var0.method_23317();
      double var5 = var1.method_23321() - var0.method_23321();
      double var7 = Math.max(1.0E-4, Math.sqrt(var3 * var3 + var5 * var5));
      return (var2.field_1352 * var3 + var2.field_1350 * var5) / var7;
   }

   protected static class_243 motion(class_1657 var0) {
      return var0.method_30950(1.0F).method_1020(var0.method_30950(0.0F));
   }

   // What the fight is worth

   /** What a full hit of this player takes from that one, by the weapon that can be seen and the armour. */
   private double hitOf(class_1657 from, class_1657 to) {
      return this.hitOf(from, to, false);
   }

   /** A crit makes half as much again of the weapon and the strength, and nothing of the enchantment; armour holds the less of it the more it is. */
   protected final double hitOf(class_1657 from, class_1657 to, boolean crit) {
      return this.hitOf(from.method_6047(), from, to, crit);
   }

   /** The next hit of his sword, also while an apple or a potion is in the hand. */
   protected final double ourNextHit(class_746 me, boolean crit) {
      int slot = Mc.isSword(me.method_6047().method_7909()) ? -1 : this.hotbar(me, stack -> Mc.isSword(stack.method_7909()));
      return this.hitOf(slot < 0 ? me.method_6047() : me.method_31548().method_5438(slot), me, this.target, crit);
   }

   /** The next hit of the weapon they had last, also while they eat or throw something. */
   protected final double theirNextHit(class_746 me, boolean crit) {
      return Math.max(this.theirHit(me, crit), this.theirWeapon.method_7960() ? 0.0 : this.hitOf(this.theirWeapon, this.target, me, crit) * this.mind.theirPower());
   }

   private double hitOf(class_1799 weapon, class_1657 from, class_1657 to, boolean crit) {
      double[] damage = {1.0};
      weapon.method_57354(class_1304.field_6173, (kind, change) -> {
         if (kind.equals(class_5134.field_23721) && change.comp_2450() == class_1323.field_6328) {
            damage[0] += change.comp_2449();
         }
      });
      if (from.method_6112(class_1294.field_5910) != null) {
         damage[0] += 3.0 * (from.method_6112(class_1294.field_5910).method_5578() + 1);
      }

      if (crit) {
         damage[0] *= 1.5;
      }

      class_9304 enchantments = weapon.method_58657();

      for (class_6880<class_1887> kind : enchantments.method_57534()) {
         if (kind.method_40225(class_1893.field_9118)) {
            damage[0] += 0.5 + 0.5 * enchantments.method_57536(kind);
         }
      }

      return Math.max(0.1, DamageUtils.calculateReductions((float)damage[0], to, this.mc.field_1687.method_48963().method_48802(from)));
   }

   /** What their next hit takes, with all that is known of their strength by now. */
   protected final double theirHit(class_746 me, boolean crit) {
      return this.hitOf(this.target, me, crit) * this.mind.theirPower();
   }

   protected static float healthOf(class_1657 player) {
      return player.method_6032() + player.method_6067();
   }

   private SwordMind.Scene scene(class_746 me, double distance, long now) {
      return new SwordMind.Scene(
         distance, ticksTo(me, 0.91F), this.theirTicks(now), me.method_24828() && me.method_18798().field_1351 < 0.1, awaySpeed(me, this.target), healthOf(me), healthOf(this.target), this.hitOf(me, this.target),
         this.hitOf(this.target, me), this.comboing(now), this.comboed(now), this.critThreat(me, distance), this.critsAllowed(), this.uppercuts.getValue(),
         this.theyJumpReset, this.style.getMode(), this.hitOf(me, this.target, true) / this.hitOf(me, this.target)
      );
   }

   private SwordBot.Move choose(class_746 me, double distance, long now) {
      this.choice = this.mind.choose(this.scene(me, distance, now), Human.uniform(0.0, 1.0));
      if (this.crits.isMode(SwordBot.Crits.Always) || this.pinned() && this.critsAllowed()) {
         return SwordBot.Move.CRIT;
      }

      return this.choice.move();
   }

   /** Looks at what the last hit of each side really did. */
   private void judge(class_746 me, long now) {
      class_1799 held = this.target.method_6047();
      if (Mc.isSword(held.method_7909()) || held.method_7909() instanceof class_1743) {
         this.theirWeapon = held;
      }

      float shown = healthOf(this.target);
      if (Math.abs(shown - this.shownHealth) > 0.3F) {
         // It moves, so it is real, even if it came later than the hit.
         this.shownHealth = shown;
         this.unseenHits = 0;
      }

      if (this.awaited != null) {
         float lost = this.awaitedHealth - healthOf(this.target);
         this.awaitedTicks++;
         boolean flinches = this.target.field_6235 > 0 && this.awaitedTicks > 1 || lost > 0.3F;
         if (flinches && this.awaitedTicks >= 3) {
            boolean unseen = lost < 0.3F;
            this.unseenHits = unseen ? this.unseenHits + 1 : 0;
            double damage = unseen ? this.awaitedHit : lost;
            this.guess(unseen ? this.theirHealth(true) - this.awaitedHit : healthOf(this.target), now);
            this.dealt = this.mind.dealt(this.awaited, this.awaitedHit, this.hitOf(me, this.target, true), damage, me.method_5739(this.target) - this.awaitedDistance);
            this.dealtAt = now;
            this.awaited = null;
         } else if (now - this.awaitedAt > 520L) {
            this.dealt = this.mind.missed(this.awaited);
            this.dealtAt = now;
            this.awaited = null;
            // It was no hit, so it is no combo either.
            this.ourStreak = Math.max(0, this.ourStreak - 1);
         }
      }

      if (this.hurtTicks > 0 && --this.hurtTicks == 0) {
         float before = 0.0F;

         for (float one : this.health) {
            before = Math.max(before, one);
         }

         double damage = before - healthOf(me);
         if (damage > 0.05) {
            this.took = this.mind.took(this.hitOf(this.target, me, this.critOnUs), this.hitOf(this.target, me, true), damage);
            this.tookAt = now;
         }
      }

      System.arraycopy(this.health, 0, this.health, 1, this.health.length - 1);
      this.health[0] = healthOf(me);
   }

   // Apples and shields

   protected final int hotbar(class_746 me, java.util.function.Predicate<class_1799> wanted) {
      for (int i = 0; i < 9; i++) {
         if (wanted.test(me.method_31548().method_5438(i))) {
            return i;
         }
      }

      return -1;
   }

   /** Whether the other hand holds apples to eat between the hits, with the sword still in this one. */
   protected boolean snacks(class_746 me) {
      return false;
   }

   /** How full the attack bar has to be for the next hit. */
   protected double needed() {
      return this.needCharge;
   }

   /** One hit or two more and it is over: whoever leaves now only gives them the time to heal. */
   protected boolean finishes(class_746 me) {
      return false;
   }

   /** What they have left. Where the server hides it: counted from the hits that landed, and healing with time. */
   protected final double theirHealth() {
      return this.theirHealth(!this.seesHealth());
   }

   private double theirHealth(boolean counted) {
      return counted ? Math.min(20.0, this.guessed + (System.currentTimeMillis() - this.guessedAt) * 0.0006) : healthOf(this.target);
   }

   private void guess(double left, long now) {
      // Nothing left and still standing: they healed without him seeing it.
      this.guessed = left > 0.0 ? left : 8.0;
      this.guessedAt = now;
   }

   /** How long ago a totem of theirs went off. */
   protected final long sinceTheirPop(long now) {
      return now - this.theyPoppedAt;
   }

   @Override
   public void onPacketReceive(PacketReceiveListener.PacketReceiveEvent event) {
      class_1657 them = this.target;
      if (them != null && event.packet instanceof class_2663 status && status.method_11470() == 35 && this.mc.field_1687 != null && status.method_11469(this.mc.field_1687) == them) {
         // One health and the absorption of the totem is what it leaves them.
         long now = System.currentTimeMillis();
         this.theyPoppedAt = now;
         this.guess(9.0, now);
      }
   }

   /** Health at which an apple is worth it. */
   protected double eatsAt() {
      return this.eatAt.getValue();
   }

   /** Whether the server lets him see their real health: hits that landed took something from it. */
   protected final boolean seesHealth() {
      return this.unseenHits < 2;
   }

   /** Something that cannot wait for the apple. */
   protected boolean urgent(class_746 me) {
      return false;
   }

   /** Was nearly dead: an apple now, whatever they do. */
   protected boolean recovers(class_746 me) {
      return false;
   }

   /** Whether the view has to be somewhere else soon. */
   protected boolean hurries() {
      return false;
   }

   /** Whether apples come sooner and closer together than in a plain sword fight. */
   protected boolean eatsMore() {
      return false;
   }

   /** An apple is down. */
   protected void ate() {
   }

   private boolean snack(class_746 me, double distance, long now) {
      if (this.eating) {
         boolean down = me.method_6079().method_7947() < this.apples;
         // An apple that has begun goes down, whatever they do: no totem in between.
         if (now > this.eatUntil || down || !apple(me.method_6079())) {
            this.stopEating();
            this.eatNext = now + (down ? (this.eatsMore() ? 4725L : 5200L) : 2500L);
            if (down) {
               this.ate();
            }

            return false;
         }

         this.use(true);
         return true;
      }

      if (this.urgent(me) || !this.recovers(me) && !this.prepares(me, now) && (now < this.eatNext || me.method_6067() > 0.0F || !Mc.isSword(me.method_6047().method_7909()) || !this.canEat(me, distance, now))) {
         return false;
      }

      this.apples = me.method_6079().method_7947();
      this.snacking = true;
      this.eating = true;
      this.eatUntil = now + 2100L;
      this.use(true);
      return true;
   }

   /** Wants an apple although nothing has happened yet: somebody is on the way. */
   protected boolean prepares(class_746 me, long now) {
      return false;
   }

   /** The last hit since it was turned on, his or theirs. */
   protected final long lastBlowAt() {
      long last = Math.max(this.ourHitAt, this.theirBlowAt);
      return last > this.enabledAt ? last : 0L;
   }

   /** Eats while they are still too far away to fight. True while it is at it. */
   private boolean warmUp(class_746 me, long now) {
      if (!this.eating) {
         if (!this.prepares(me, now)) {
            return false;
         }

         this.idle();
         this.snacking = apple(me.method_6079());
         int slot = this.snacking ? -1 : this.hotbar(me, SwordBot::apple);
         this.apples = (this.snacking ? me.method_6079() : me.method_31548().method_5438(slot)).method_7947();
         if (!this.snacking) {
            Press.hotbar(slot);
         }

         this.eating = true;
         this.eatNext = now + 250L;
         this.eatUntil = now + 2100L;
      }

      class_1799 held = this.snacking ? me.method_6079() : me.method_6047();
      boolean holds = apple(held);
      boolean down = holds && held.method_7947() < this.apples || !holds && now > this.eatNext && this.hotbar(me, SwordBot::apple) < 0;
      if (down || now > this.eatUntil || !holds && now > this.eatNext) {
         this.stopEating();
         this.eatNext = now + 300L;
         if (down) {
            this.ate();
         }

         if (!this.prepares(me, now)) {
            this.holdSword(me);
         }
      } else if (holds) {
         this.use(true);
      }

      return true;
   }

   /** Steps back and eats when low. True while it is at it. */
   private boolean eat(class_746 me, double distance, long now) {
      // Before the first blow nobody is as good as dead.
      boolean prepares = this.prepares(me, now);
      if (!prepares && this.finishes(me) && (!this.eating || now < this.eatUntil - 1300L)) {
         // Not with an apple half down, that would be for nothing.
         if (this.eating) {
            this.stopEating();
            this.eatNext = now;
         }

         return false;
      }

      boolean recovers = this.recovers(me) || !this.eating && prepares;
      if (this.eating ? this.snacking : this.snacks(me) || recovers && apple(me.method_6079())) {
         return this.snack(me, distance, now);
      }

      boolean holds = apple(me.method_6047());
      if (this.eating) {
         boolean down = holds && me.method_6047().method_7947() < this.apples || !holds && now > this.eatNext && this.hotbar(me, SwordBot::apple) < 0;
         boolean done = now > this.eatUntil || down || !holds && now > this.eatNext;
         // Not while they stand right here and it has not begun yet
         if (done) {
            this.stopEating();
            this.eatNext = now + 2500L;
            if (down) {
               this.ate();
            }

            return false;
         }

         if (holds) {
            this.use(true);
         }

         return true;
      }

      if (!recovers && (now < this.eatNext || !this.eats() || this.eatAt.getValue() <= 0.0 || healthOf(me) > this.eatsAt() || !this.canEat(me, distance, now))) {
         return false;
      }

      int slot = this.hotbar(me, SwordBot::apple);
      if (slot < 0) {
         return false;
      }

      this.apples = me.method_31548().method_5438(slot).method_7947();
      Press.hotbar(slot);
      this.eating = true;
      this.eatNext = now + 250L;
      this.eatUntil = now + 2100L;
      return true;
   }

   /** Out of reach, or they do nothing, or they fly off from his hit and an apple gives more than they can take until it is down. */
   private boolean canEat(class_746 me, double distance, long now) {
      if (distance >= 3.6 && me.field_6235 == 0 || now - Math.max(this.theirSwingAt, this.gotHitAt) > 1500L) {
         return true;
      }

      boolean thrown = now - this.ourHitAt < (this.eatsMore() ? 504L : 460L) && distance > (this.eatsMore() ? 2.4 : 2.5) && healthOf(me) > this.theirHit(me, true) * 2.0;
      return this.eatsUnderFire(me) && (thrown || this.retreating && now - this.retreatAt > 800L);
   }

   protected static boolean apple(class_1799 stack) {
      return stack.method_7909() == class_1802.field_8463 || stack.method_7909() == class_1802.field_8367;
   }

   private boolean using;
   private boolean snacking;
   private int apples;
   private float sentYaw;
   private float sentPitch;

   /** Holds the right button like a finger does: one press when it starts, one release when it ends, so everything that shows clicks shows this one. */
   protected final void use(boolean down) {
      class_304 key = this.mc.field_1690.field_1904;
      int button = Press.keyCode(key);
      if (down != this.using) {
         this.using = down;
         if (button >= 0 && button <= 7 && !Press.mouseHeld(button)) {
            Press.mouse(button, down ? 1 : 0);
         }
      }

      key.method_23481(down || this.physical(key));
   }

   private void stopEating() {
      if (this.eating) {
         this.eating = false;
         this.snacking = false;
         this.use(false);
      }
   }

   /** Wants to be alone for a moment: low, with something to eat. */
   protected final boolean hungry(class_746 me, long now) {
      return this.eats() && !this.finishes(me) && this.eatAt.getValue() > 0.0 && now >= this.eatNext && healthOf(me) <= this.eatsAt() && this.hotbar(me, SwordBot::apple) >= 0;
   }

   /** An axe through a raised shield. True while it is at it. */
   private boolean openShield(class_746 me, double distance, long now) {
      if (!this.breakShields.getValue() || !this.target.method_6039() || distance > 3.0) {
         return false;
      }

      if (me.method_6047().method_7909() instanceof class_1743) {
         if (now - this.axeAt > 60L && this.mc.field_1765 instanceof class_3966 at && at.method_17782() == this.target) {
            Press.key(this.mc.field_1690.field_1886);
            this.axeAt = now;
            this.swordAt = now + 70L;
         }

         return true;
      }

      int slot = this.hotbar(me, stack -> stack.method_7909() instanceof class_1743);
      if (slot < 0 || now - this.axeAt < 700L) {
         return false;
      }

      Press.hotbar(slot);
      this.axeAt = now;
      return true;
   }

   // What others show of it

   public String style() {
      return this.style.getMode().name();
   }

   @Override
   public void onRenderHud(HudListener.HudEvent event) {
      if (this.card.getValue()) {
         this.hud.draw(event.context, this.report());
      }
   }

   public static void edit(class_332 context) {
      for (Module module : FrTlean.INSTANCE.getModuleManager().getModules()) {
         if (module instanceof SwordBot bot && bot.isEnabled() && bot.card.getValue()) {
            bot.hud.edit(context);
         }
      }
   }

   private SwordBotHud.Report report() {
      class_746 me = this.mc.field_1724;
      class_1657 them = this.target;
      if (me == null || them == null) {
         return new SwordBotHud.Report(this.style(), null, 0.0, 0.0F, 0.0F, 0.0F, 0.0F, 0, 0, null, 0L, null, 0L, "", "", 0, 0);
      }

      SwordMind.Choice now = this.choice;
      String busy = this.doing();
      String next = busy != null ? busy : this.eating ? "Eating" : this.retreating ? "Stepping back" : this.order != null ? this.order.play().title : now == null ? "" : words(now.move());
      String why = busy != null ? this.because() : this.eating ? "Health first" : this.retreating ? "Recharges out of reach" : this.order != null ? this.order.play().why : now == null ? "" : now.why();
      return new SwordBotHud.Report(
         this.style(), them.method_5477().getString(), me.method_5739(them), healthOf(me), me.method_6063() + me.method_6067(), healthOf(them), them.method_6063() + them.method_6067(),
         this.mind.hitsLeft(healthOf(me), this.hitOf(them, me), true), this.mind.hitsLeft(healthOf(them), this.hitOf(me, them), false),
         this.dealt, this.dealtAt, this.took, this.tookAt, next, why, this.mind.landed, this.mind.landed + this.mind.missed
      );
   }

   public static String words(SwordBot.Move move) {
      return switch (move) {
         case SPRINT -> "Sprint hit";
         case CRIT, PCRIT -> "Crit";
         case UPPERCUT -> "Uppercut";
         case FALL_SPRINT -> "Falling hit";
         case HIT_SELECT -> "Counter hit";
         case DEFLECT -> "Deflect";
         case SIDESWEEP -> "Sweep";
      };
   }

   /** Where the server has him look: what the last tick told it. A block is only placed once that is on it too, so his head never points elsewhere. */
   protected final class_243 sentLook() {
      return class_243.method_1030(this.sentPitch, this.sentYaw);
   }

   @Override
   public void onTick() {
      this.tick();
      if (this.mc.field_1724 != null) {
         this.sentYaw = this.mc.field_1724.method_36454();
         this.sentPitch = this.mc.field_1724.method_36455();
      }
   }

   private void tick() {
      class_746 var1 = this.mc.field_1724;
      if (var1 == null || this.mc.field_1687 == null || var1.method_29504()) {
         this.idle();
      } else if (this.mc.field_1755 != null) {
         if (this.inScreen(var1)) {
            this.stand(var1);
            return;
         }

         this.screenWasOpen = true;
         this.idle();
      } else {
         if (this.screenWasOpen) {
            this.screenWasOpen = false;
            this.graceUntil = System.currentTimeMillis() + 500L;
            this.mouseX = Double.NaN;
         }

         if (this.stopHealth.getValue() > 0.0 && var1.method_6032() <= this.stopHealth.getValue()) {
            this.setEnabled(false);
         } else {
            this.target = this.pickTarget(var1);
            if (this.target == null) {
               if (this.warmUp(var1, System.currentTimeMillis())) {
                  return;
               }

               this.idle();
               this.quiet(var1, System.currentTimeMillis());
            } else {
               long var2 = System.currentTimeMillis();
               int var4 = var1.field_6235;
               if (var4 > this.prevHurt) {
                  this.theirStreak++;
                  this.ourStreak = 0;
                  this.gotHitAt = var2;
                  if (var1.method_5739(this.target) < 6.0F) {
                     this.theirBlowAt = var2;
                  }

                  this.hurtTicks = 2;
                  this.critOnUs = !this.target.method_24828() && motion(this.target).field_1351 < 0.0;
                  if (this.strafe.getValue()) {
                     this.strafeDir = this.strafeDir == 0 ? (Human.chance(0.5) ? -1 : 1) : -this.strafeDir;
                     this.strafeUntil = var2 + (long)Human.uniform(450.0, 900.0);
                     this.strafeSwitchAt = var2;
                  }

                  if (this.plan != null && (!this.jumped || var1.method_24828())) {
                     this.clearPlan();
                  }
               }

               this.prevHurt = var4;
               this.judge(var1, var2);
               if (!this.resetCounted && var2 - this.ourHitAt < 200L && !this.target.method_24828() && motion(this.target).field_1351 > 0.2) {
                  this.resetCounted = true;
                  this.theyJumpReset++;
               }

               class_1792 item = this.target.method_6047().method_7909();
               if (item != this.theirItem) {
                  // Another item in the hand empties the attack bar.
                  this.theirItem = item;
                  this.theirSwingAt = var2;
               }

               double var5 = var1.method_5739(this.target);
               if (this.target.field_6252 && this.target.field_6279 == 0) {
                  this.theirSwingAt = var2;
                  if (var5 > 3.1 && var5 < 4.6) {
                     this.missAt = var2;
                  }
               }

               if (this.retreating) {
                  // Back in as soon as the sword is ready and the health is no longer the problem
                  boolean ready = var5 > 4.8 && var1.method_7261(0.5F) >= 0.95F && var1.field_6235 == 0 && !this.hungry(var1, var2);
                  if (ready || this.finishes(var1) && !this.eating || var2 - this.retreatAt > 2500L) {
                     this.retreating = false;
                     this.theirStreak = 0;
                     this.clearPlan();
                  }
               } else if (this.hungry(var1, var2) && (this.theirStreak >= 3 || this.mind.leaves(this.scene(var1, var5, var2)))) {
                  // Walking backwards from somebody who runs only gives hits away; it is worth it for an apple alone.
                  this.retreating = true;
                  this.retreatAt = var2;
               }

               boolean busy = !this.eating && this.support(var1, var5, var2) || this.eat(var1, var5, var2) || this.openShield(var1, var5, var2);
               if (this.mc.field_1755 != null) {
                  // It has just opened its inventory. The game lets go of every key then, and pressed again they would stay down in there.
                  this.stand(var1);
                  return;
               }

               if (this.autoSword.getValue() && !busy) {
                  this.holdSword(var1);
               }

               if (this.waitTicks > 0) {
                  this.waitTicks--;
               }

               this.watch(var1, var2);

               double var8 = var1.method_5739(this.target);
               if (this.plan == SwordBot.Move.PCRIT && var1.method_24828() && var2 - this.planAt > 120L) {
                  // Landed without it. On the ground a jump would only come too late.
                  this.clearPlan();
               }

               if (this.plan == null || !this.jumped && var2 - this.planAt > 1600L) {
                  this.plan = this.choose(var1, var8, var2);
                  this.planAt = var2;
                  this.jumped = false;
                  this.sHold = (this.plan == SwordBot.Move.CRIT || this.plan == SwordBot.Move.PCRIT) && Human.chance(0.25);
                  if (this.plan == SwordBot.Move.SIDESWEEP) {
                     this.sideTicks = 3 + (int)Human.uniform(0.0, 2.99);
                     this.sideDir = Human.chance(0.5) ? -1 : 1;
                  }
               }

               this.sprintTicks = var1.method_5624() ? this.sprintTicks + 1 : 0;
               this.order = null;
               if (!this.plays.isMode(Plays.Classic) && !this.pinned() && !this.retreating && !this.eating && !this.backsOff(var1, var8)) {
                  Steer own = this.steer(var1, var8, var2);
                  if (own != null) {
                     this.press(var1, own);
                     this.book.forget();
                  } else {
                     this.play(var1, var8, var2, !busy);
                  }

                  return;
               }

               // Thrown up by their hit with the sword ready before the ground: the way down is a crit for free.
               if (!this.jumped && this.plan != SwordBot.Move.PCRIT && this.critsAllowed() && !this.crits.isMode(SwordBot.Crits.Never) && var8 < 3.8 && !var1.method_24828()
                  && var2 - this.gotHitAt < 500L && ticksTo(var1, 0.91F) <= 2.0F + Math.max(0.0, var1.method_18798().field_1351) * 24.0) {
                  this.plan = SwordBot.Move.PCRIT;
                  this.planAt = var2;
               }

               if (this.dives(var1, var8)) {
                  this.plan = SwordBot.Move.CRIT;
                  this.planAt = var2;
                  this.jumped = false;
                  this.sHold = false;
                  this.dive = true;
               }

               this.move(var1, var8, var2);
               if (!busy) {
                  this.attack(var1, var8, var2);
               }
            }
         }
      }
   }

   private void idle() {
      this.target = null;
      this.awaited = null;
      this.stopEating();
      this.tapTicks = 0;
      this.noKbTicks = 0;
      this.releaseKeys();
   }

   private class_1657 pickTarget(class_746 var1) {
      double var2 = this.range.getValue();
      long var4 = System.currentTimeMillis();
      if (this.target != null && this.valid(var1, this.target, var2 + 2.0)) {
         if (!this.seeOnly.getValue() || var1.method_6057(this.target)) {
            this.lostSince = 0L;
            return this.target;
         }

         if (this.lostSince == 0L) {
            this.lostSince = var4;
         }

         if (var4 - this.lostSince < 1500L) {
            return this.target;
         }
      }

      this.lostSince = 0L;
      class_1657 var6 = null;
      double var7 = Double.MAX_VALUE;
      class_243 var9 = var1.method_33571();

      for (class_1657 var11 : this.mc.field_1687.method_18456()) {
         if (this.valid(var1, var11, var2) && (!this.seeOnly.getValue() || var1.method_6057(var11))) {
            class_243 var12 = Mc.pos(var11).method_1031(0.0, var11.method_17682() * 0.6, 0.0);
            float[] var13 = rotationTo(var9, var12);
            double var14 = Math.abs(class_3532.method_15393(var13[0] - var1.method_36454())) + Math.abs(var13[1] - var1.method_36455());
            double var16 = var1.method_5739(var11) + var14 / 90.0;
            if (var16 < var7) {
               var7 = var16;
               var6 = var11;
            }
         }
      }

      if (var6 != this.target) {
         this.clearPlan();
         this.lastOnTarget = 0L;
         this.ourStreak = 0;
         this.theirStreak = 0;
         this.lastMove = null;
         this.theirItem = var6 == null ? null : var6.method_6047().method_7909();
         this.mind = var6 == null ? this.mind : this.minds.computeIfAbsent(var6.method_5667(), id -> new SwordMind());
         this.awaited = null;
         this.unseenHits = 0;
         this.theyPoppedAt = 0L;
         this.theyStrafedAt = 0L;
         this.theirWeapon = class_1799.field_8037;
         this.guess(20.0, System.currentTimeMillis());
         this.dealt = null;
         this.took = null;
         this.hurtTicks = 0;
         Arrays.fill(this.health, 0.0F);
      }

      return var6;
   }

   protected final boolean valid(class_746 var1, class_1657 var2, double var3) {
      if (var2 != null && var2 != var1 && var2.method_5805() && !var2.method_29504() && !var2.method_7325()) {
         return FrTlean.INSTANCE != null && FrTlean.INSTANCE.getFriendManager().isFriend(var2) ? false : var1.method_5739(var2) <= var3;
      } else {
         return false;
      }
   }

   private void holdSword(class_746 var1) {
      if (!Mc.isSword((var1.method_6047().method_7909()))) {
         long var2 = System.currentTimeMillis();
         if (var2 >= this.swordAt) {
            for (int var4 = 0; var4 < 9; var4++) {
               class_1799 var5 = var1.method_31548().method_5438(var4);
               if (Mc.isSword(var5.method_7909())) {
                  Press.hotbar(var4);
                  this.swordAt = var2 + Human.spreadMs(200.0, 0.25);
                  return;
               }
            }
         }
      }
   }

   /** Where to wait for the sword: closer when winning, further out when the next hits would lose it. */
   private double waits(class_746 me) {
      double wanted = this.waitDistance.getValue();
      return switch (this.style.getMode()) {
         case Pressure -> wanted - 0.25;
         case Counter -> wanted + 0.30;
         default -> wanted + Math.max(-0.1, Math.min(0.35, -0.45 * this.mind.lead(this.scene(me, me.method_5739(this.target), System.currentTimeMillis()))));
      };
   }

   private double theirTicks(long now) {
      double load = this.target != null && this.target.method_6047().method_7909() instanceof class_1743 ? 18.5 : 11.5;
      double left = Math.max(0.0, load - (now - this.theirSwingAt) / 50.0);
      return this.target != null && this.defenceless() ? Math.max(left, 12.0) : left;
   }

   /** They hold food, a potion or a block, or are in the middle of using something: no hit can come before they have changed back and loaded again. */
   protected final boolean defenceless() {
      class_1792 item = this.target.method_6047().method_7909();
      return !Mc.isSword(item) && !(item instanceof class_1743) && !Mc.spear(this.target.method_6047()) || this.target.method_6115() && !this.target.method_6039();
   }

   /** A full sword takes a sixth more than one at 0.91; the tick for it is free while they cannot answer. */
   private boolean charged(class_746 me, float charge, long now) {
      return charge >= 0.99F || charge >= this.needed() && this.theirTicks(now) < 1.5 && me.method_5739(this.target) < 3.4 && !this.comboing(now);
   }

   /** Since when the sight has stayed on them, near enough to be next. */
   private void watch(class_746 me, long now) {
      class_243 eye = me.method_33571();
      class_243 to = this.target.method_5829().method_1005().method_1020(eye);
      float[] angles = rotationTo(eye, eye.method_1019(to));
      boolean on = to.method_1033() < 7.0 && Math.abs(class_3532.method_15393(angles[0] - me.method_36454())) < 14.0F;
      if (!on) {
         this.watchedAt = 0L;
      } else if (this.watchedAt == 0L) {
         this.watchedAt = now;
      }
   }

   /**
    * Both run at each other and the sword is ready before they meet: a jump that starts now comes down on them, and the hit that would have been a plain trade is
    * a crit.
    */
   private boolean dives(class_746 me, double distance) {
      if (!this.critsAllowed() || this.dive || this.retreating || this.eating || !me.method_24828() || me.field_6235 > 0 || distance < 3.4 || distance > 9.0) {
         return false;
      }

      double closing = RUN + Math.max(-0.2, Math.min(0.32, -awaySpeed(me, this.target)));
      double meet = (distance - 3.0) / Math.max(0.08, closing);
      return meet >= DIVE_FROM && meet <= DIVE_TO && ticksTo(me, 0.95F) <= meet;
   }

   private void press(class_746 me, Steer keys) {
      class_315 options = this.mc.field_1690;
      this.held = true;
      this.tapTicks = 0;
      this.noKbTicks = 0;
      this.jumpNow = keys.jump() && me.method_24828();
      options.field_1894.method_23481(keys.forward());
      options.field_1881.method_23481(keys.back());
      options.field_1913.method_23481(keys.side() < 0);
      options.field_1849.method_23481(keys.side() > 0);
      options.field_1903.method_23481(keys.jump());
      if (keys.sprint() && keys.forward() && !me.method_5624() && !me.method_6115() && me.method_7344().method_7586() > 6 && !me.field_5976) {
         me.method_5728(true);
      } else if (!keys.sprint() && me.method_5624()) {
         me.method_5728(false);
      }
   }

   /** One tick by the book: the play for this moment, its keys, and the hit if it is time for one. */
   private void play(class_746 me, double distance, long now, boolean free) {
      class_243 to = Mc.pos(this.target).method_1020(Mc.pos(me)).method_18805(1.0, 0.0, 1.0).method_1029();
      class_243 theirs = motion(this.target);
      boolean fresh = me.field_6235 > 0 && me.field_6235 > this.jumpHurt;
      this.jumpHurt = me.field_6235;
      double up = me.method_18798().field_1351;
      double worth = this.hitOf(me, this.target, true) / this.hitOf(me, this.target);
      boolean heavy = this.plays.isMode(Plays.Punish_Crits) || this.plays.isMode(Plays.Auto) && Playbook.heavy(worth);
      boolean falling = !me.method_24828() && up < 0.0 && me.field_6017 > 0.0F;
      if (fresh) {
         this.book.linked(false);
      }

      // With a web due they have to come to rest first.
      this.book.run(this.comboing(now) && !this.steady(me, now) ? this.ourStreak : 0);
      this.book.pots(this.pots());
      this.order = this.book.next(
         new Playbook.Sight(
            distance, ticksTo(me, (float)this.needed()), this.theirTicks(now), me.method_24828(), up, this.height(me), falling, this.sprintTicks > 0, me.method_18798().method_1026(to), -theirs.method_1026(to),
            this.target.method_24828(), this.height(this.target), theirs.field_1351, fresh, worth, this.dives(me, distance), now - this.theyStrafedAt < 1200L
         ),
         heavy, this.uppercuts.getValue(), this.critsAllowed(), Human.chance(this.jumpReset.getValue() / 100.0)
      );
      boolean waits = this.order.play() == Playbook.Play.SPACING || this.order.play() == Playbook.Play.PRESSURE;
      boolean wall = me.method_24828() && this.order.forward() && me.field_5976;
      Steer keys = new Steer(this.order.forward(), this.order.back(), this.sideways(me, to, theirs, distance, now, waits), this.order.jump() || wall, this.order.sprint());
      this.press(me, keys);
      // Asked in every tick: whoever looks at them already needs no time to see them.
      boolean aimed = this.aims(me, now);
      if (free && aimed && this.order.hit() && !this.jumpNow && me.method_7261(0.5F) >= (this.fleeting(me, distance, now) ? Math.min(0.91, this.needed()) : this.needed())) {
         boolean crit = falling && this.sprintTicks == 0;
         this.hit(me, crit ? SwordBot.Move.PCRIT : me.method_24828() ? SwordBot.Move.SPRINT : up > 0.0 ? SwordBot.Move.UPPERCUT : SwordBot.Move.FALL_SPRINT);
         // What comes after the hit is the next play, not this one's business.
         this.press(me, keys);
         this.book.hit(distance, heavy, !this.tap.isMode(SwordBot.Tap.WTap), this.uppercuts.getValue());
      }
   }

   /** A chance that is gone in the next tick: they slip out of reach, or their sword comes first. */
   private boolean fleeting(class_746 me, double distance, long now) {
      return distance > 2.6 && awaySpeed(me, this.target) > 0.05 || distance < 3.4 && this.theirTicks(now) < 1.0;
   }

   /** Blocks between his feet and the ground. */
   private double height(class_1657 player) {
      if (player.method_24828()) {
         return 0.0;
      }

      class_243 feet = Mc.pos(player);
      class_3965 below = Look.between(feet.method_1031(0.0, 0.1, 0.0), feet.method_1031(0.0, -6.0, 0.0), class_3959.class_242.field_1348);
      return Math.max(0.0, feet.field_1351 - below.method_17784().field_1351);
   }

   /** Whether both fight with healing potions. */
   protected boolean pots() {
      return false;
   }

   /** Whether a step to the side would only cost him now. */
   protected boolean steady(class_746 me, long now) {
      return false;
   }

   /** Goes along with somebody who steps left and right, so they stay in front of him and in reach; else his own steps while he waits. */
   private int sideways(class_746 me, class_243 to, class_243 theirs, double distance, long now, boolean waits) {
      class_243 right = new class_243(-to.field_1350, 0.0, to.field_1352);
      double away = theirs.method_1026(right);
      this.theirSide = this.theirSide * 0.6 + away * 0.4;
      if (distance < 5.5 && Math.abs(this.theirSide) > 0.05) {
         this.theyStrafedAt = now;
         // Only as fast as they are.
         double own = me.method_18798().method_1026(right);
         double lacks = away - own;
         return Math.abs(lacks) < 0.03 ? 0 : lacks > 0.0 ? 1 : -1;
      }

      return waits ? this.side(me, distance, now) : 0;
   }

   /** To the side they have to follow, another one every now and then. */
   private int side(class_746 me, double distance, long now) {
      if (!this.strafe.getValue() || distance > 5.0 || this.steady(me, now)) {
         return 0;
      }

      if (now >= this.strafeUntil) {
         double luck = Human.uniform(0.0, 1.0);
         this.strafeDir = luck < 0.2 ? 0 : luck < 0.6 ? -1 : 1;
         this.strafeUntil = now + (long)Human.uniform(500.0, 1300.0);
      }

      return this.strafeDir;
   }

   /** Whether the crosshair is on them right now, and he has had the time to see it. */
   private boolean aims(class_746 me, long now) {
      // Where the crosshair is in this very tick: the last picture is a little old.
      this.mc.field_1773.method_3190(1.0F);
      if (this.waitTicks > 0 || me.method_6115() || !Mc.isSword(me.method_6047().method_7909()) || !(this.mc.field_1765 instanceof class_3966 at) || at.method_17782() != this.target) {
         return false;
      }

      if (now - this.lastOnTarget > 300L) {
         boolean expected = this.watchedAt > 0L && now - this.watchedAt > 250L;
         this.reactUntil = expected ? now : now + Human.reactionMs(this.reaction.getMinValue(), (this.reaction.getMinValue() + this.reaction.getMaxValue()) / 2.0 + 1.0);
      }

      this.lastOnTarget = now;
      return now >= this.reactUntil;
   }

   private boolean critPlan() {
      return this.plan == SwordBot.Move.CRIT || this.plan == SwordBot.Move.PCRIT;
   }

   private void move(class_746 var1, double var2, long var4) {
      class_315 var6 = this.mc.field_1690;
      Steer own = this.steer(var1, var2, var4);
      if (own != null) {
         this.press(var1, own);
         return;
      }

      float var7 = var1.method_7261(0.5F);
      boolean var8 = var1.method_24828();
      double var9 = var1.method_18798().field_1351;
      boolean var11 = false;
      boolean var12 = false;
      boolean var13 = false;
      boolean var14 = true;
      int var15 = 0;
      boolean var16 = this.critPlan() && !var8 && var9 < 0.25;
      boolean var17 = this.comboed(var4) && this.theirStreak >= 4 && var7 < 0.45F && !this.critPlan();
      if (this.tapTicks > 0) {
         this.tapTicks--;
         var12 = this.sTap;
         var14 = false;
      } else if (this.noKbTicks > 0) {
         this.noKbTicks--;
         var11 = true;
         var14 = false;
      } else if (var17 || this.retreating || this.eating || this.backsOff(var1, var2)) {
         var12 = true;
         var14 = false;
      } else if (!this.critPlan() && this.critThreat(var1, var2) && var7 < 0.91F) {
         var12 = true;
         var14 = false;
      } else if (this.plan != SwordBot.Move.CRIT && this.plan != SwordBot.Move.PCRIT) {
         if (this.plan == SwordBot.Move.UPPERCUT) {
            var11 = true;
            if (var8 && !this.jumped && var2 <= 3.9 && var2 >= 2.5 && ticksTo(var1, 0.91F) <= 1.5F) {
               var13 = true;
            }
         } else if (this.plan == SwordBot.Move.FALL_SPRINT) {
            var11 = true;
            if (var8 && !this.jumped && var2 <= 5.0 && var2 >= 3.0 && ticksTo(var1, 0.91F) <= 7.0F) {
               var13 = true;
            }
         } else if (this.plan == SwordBot.Move.SIDESWEEP) {
            if (this.sideTicks > 0) {
               this.sideTicks--;
               var15 = this.sideDir;
               var11 = var2 > 1.8;
            }

            var14 = false;
         } else if (this.plan == SwordBot.Move.DEFLECT) {
            var11 = var2 > 2.8;
            var12 = var2 < 1.4;
         } else if (this.plan == SwordBot.Move.HIT_SELECT) {
            var11 = var2 > 3.0;
            var12 = var2 < 1.8;
         } else if (var2 > 4.4) {
            var11 = true;
         } else if (var2 < 1.2) {
            var12 = true;
         } else if (var4 - this.missAt < 350L) {
            var11 = true;
         } else if (this.comboing(var4) && var2 > 2.6) {
            boolean var22 = var7 >= this.needed() - 0.22F;
            if (var22) {
               this.spacingBack = false;
               var11 = var2 > 1.5;
            } else {
               if (var2 < 2.7) {
                  this.spacingBack = true;
               } else if (var2 > 3.0) {
                  this.spacingBack = false;
               }

               var12 = this.spacingBack;
               var11 = !var12 && var2 > 3.3;
            }
         } else if (var7 < 0.15F) {
            double var18 = this.comboing(var4) ? 2.8 : this.waits(var1);
            if (var2 < var18 - 0.55) {
               this.spacingBack = true;
            } else if (var2 > var18 - 0.1) {
               this.spacingBack = false;
            }

            var12 = this.spacingBack;
            var11 = !var12 && var2 > var18 + 0.25;
         } else {
            this.spacingBack = false;
            var11 = true;
         }
      } else if (!var8) {
         var11 = var2 > 1.6;
         var14 = false;
         if (this.sHold && var9 < -0.25 && var2 < 2.4) {
            var11 = false;
            var12 = true;
         }
      } else {
         var11 = var2 > 2.4;
         var12 = var2 < 1.3;
         if (this.pinned() && ticksTo(var1, 0.91F) > 5.0F) {
            // They sit in a web: the sword loads where theirs does not reach.
            var11 = var2 > 3.7;
            var12 = var2 < 3.4;
         }

         if (this.dive) {
            this.dive = false;
            var11 = true;
            var13 = true;
         } else if (!this.jumped && ticksTo(var1, 0.91F) <= 5.0F && var2 <= 3.4 && var2 >= 1.2) {
            var13 = true;
         }
      }

      if (var15 == 0 && this.strafe.getValue() && var2 < 5.0) {
         boolean var23 = this.comboing(var4) || var17;
         if (var4 >= this.strafeUntil || var23 && this.strafeDir == 0) {
            double var19 = Human.uniform(0.0, 1.0);
            int var21 = this.strafeDir;
            this.strafeDir = var23 ? (this.strafeDir == 0 ? (var19 < 0.5 ? -1 : 1) : this.strafeDir) : (var19 < 0.12 ? 0 : (var19 < 0.56 ? -1 : 1));
            this.strafeUntil = var4 + (long)(var23 ? Human.uniform(1200.0, 2400.0) : Human.uniform(500.0, 1300.0));
            if (var23 && Human.chance(0.3)) {
               this.strafeDir = -this.strafeDir;
            }

            if (this.strafeDir != var21) {
               this.strafeSwitchAt = var4;
            }
         }

         var15 = this.strafeDir;
      }

      boolean fresh = false;
      if (var1.field_6235 == 0) {
         this.jumpRolled = false;
      } else if (!this.jumpRolled || var1.field_6235 > this.jumpHurt) {
         this.jumpRolled = true;
         fresh = true;
         double var24 = this.jumpReset.getValue() / 100.0;
         if (this.theirStreak >= 2) {
            var24 = Math.min(1.0, var24 + 0.1);
         } else {
            var24 *= 0.85;
         }

         // Only this tick counts: in the next one the hit has thrown him off the ground already.
         fresh = Human.chance(var24);
      }

      this.jumpHurt = var1.field_6235;
      if (var8 && fresh) {
         var13 = true;
      }

      if (var8 && var11 && var1.field_5976) {
         var13 = true;
      }

      if (this.target.field_6252
         && this.target.field_6279 == 0
         && var2 < 4.0
         && this.strafe.getValue()
         && var4 - this.strafeSwitchAt > 300L
         && Human.chance(0.6)) {
         this.strafeSwitchAt = var4;
         this.strafeDir = this.strafeDir == 0 ? (Human.chance(0.5) ? -1 : 1) : -this.strafeDir;
         this.strafeUntil = var4 + (long)Human.uniform(400.0, 900.0);
         if (var15 != 0) {
            var15 = this.strafeDir;
         }
      }

      if (var8 && var11 && !var12 && var2 > 6.0 && var1.method_5624() && Math.hypot(motion(this.target).field_1352, motion(this.target).field_1350) > 0.15) {
         var13 = true;
      }

      this.jumpNow = var13 && var8;
      if (var13) {
         this.jumped = true;
      }

      this.held = true;
      var6.field_1894.method_23481(var11);
      var6.field_1881.method_23481(var12);
      var6.field_1913.method_23481(var15 < 0);
      var6.field_1849.method_23481(var15 > 0);
      var6.field_1903.method_23481(var13);
      if ((var16 || this.plan == SwordBot.Move.SIDESWEEP && this.sideTicks <= 0) && var1.method_5624()) {
         var1.method_5728(false);
      } else if (var14 && var11 && !var12 && !var16 && !var1.method_5624() && !var1.method_6115() && var1.method_7344().method_7586() > 6 && !var1.field_5976) {
         var1.method_5728(true);
      }
   }

   private void attack(class_746 var1, double var2, long var4) {
      // Where the crosshair is in this very tick: the last picture is a little old.
      this.mc.field_1773.method_3190(1.0F);
      if (this.waitTicks <= 0 && !var1.method_6115() && Mc.isSword(var1.method_6047().method_7909())) {
         boolean var6 = this.mc.field_1765 instanceof class_3966 var7 && var7.method_17782() == this.target;
         if (var6) {
            // Somebody who was watched the whole way in is no surprise: the swing is already on its way.
            boolean expected = this.watchedAt > 0L && var4 - this.watchedAt > 250L;
            if (var4 - this.lastOnTarget > 300L && expected) {
               this.reactUntil = var4;
            } else if (var4 - this.lastOnTarget > 300L) {
               this.reactUntil = var4 + Human.reactionMs(this.reaction.getMinValue(), (this.reaction.getMinValue() + this.reaction.getMaxValue()) / 2.0 + 1.0);
            }

            this.lastOnTarget = var4;
            if (var4 >= this.reactUntil) {
               float var15 = var1.method_7261(0.5F);
               boolean var16 = var1.method_24828();
               double var9 = var1.method_18798().field_1351;
               boolean var11 = !var16 && var9 < 0.0;
               boolean var12 = var11 && var1.field_6017 > 0.0F && !var1.method_5624() && (var15 >= 0.99F || var15 >= 0.91F && var9 < -0.3);
               boolean var13 = this.charged(var1, var15, var4);
               SwordBot.Move var14 = this.plan == null ? SwordBot.Move.SPRINT : this.plan;
               if (!this.jumpNow
                  || var14 != SwordBot.Move.CRIT && var14 != SwordBot.Move.PCRIT && var14 != SwordBot.Move.UPPERCUT && var14 != SwordBot.Move.FALL_SPRINT) {
                  if (var16 && this.critThreat(var1, var2) && var15 >= 0.91F && var14 != SwordBot.Move.CRIT && var14 != SwordBot.Move.PCRIT) {
                     this.hit(var1, SwordBot.Move.DEFLECT);
                  } else {
                     switch (var14) {
                        case CRIT:
                        case PCRIT:
                           if (!var16) {
                              if (var9 > 0.08 && var15 >= 0.91F && var1.method_5624() && var2 < (var4 - Math.max(this.gotHitAt, this.ourHitAt) > OPENING ? 2.8 : 3.3) && this.theirTicks(var4) < 2.0) {
                                 // They came faster than thought: on the way up it still throws them.
                                 this.hit(var1, SwordBot.Move.UPPERCUT);
                              } else if (var12) {
                                 this.hit(var1, var14);
                              } else if (var11 && var1.field_6017 > 0.6F && var13 && var2 < 2.6 && this.target.field_6252) {
                                 this.hit(var1, SwordBot.Move.SPRINT);
                              }

                              return;
                           }

                           if (var13 && (this.jumped || var4 - this.planAt > 250L)) {
                              this.hit(var1, SwordBot.Move.SPRINT);
                           }
                           break;
                        case UPPERCUT:
                           if (!var16 && var15 >= 0.91F) {
                              this.hit(var1, var14);
                           } else if (var16 && var13 && (this.jumped || var4 - this.planAt > 250L)) {
                              this.hit(var1, SwordBot.Move.SPRINT);
                           }
                           break;
                        case FALL_SPRINT:
                           if (var11 && var15 >= 0.91F) {
                              this.hit(var1, var14);
                           } else if (var16 && var13 && (this.jumped || var4 - this.planAt > 250L)) {
                              this.hit(var1, SwordBot.Move.SPRINT);
                           }
                           break;
                        case HIT_SELECT:
                           if (var13 && (var4 - this.gotHitAt < 250L || var4 - this.planAt > 40L)) {
                              this.hit(var1, var14);
                           }
                           break;
                        case DEFLECT:
                           if (var13 && (this.target.method_24828() || var4 - this.planAt > 200L)) {
                              this.hit(var1, var14);
                           }
                           break;
                        case SIDESWEEP:
                           if (var13 && (this.sideTicks <= 0 && var16 && !var1.method_5624() || var4 - this.planAt > 350L)) {
                              this.hit(var1, var14);
                           }
                           break;
                        default:
                           if (var12) {
                              this.hit(var1, SwordBot.Move.CRIT);
                           } else if (var13 && this.runs(var2, var4)) {
                              this.hit(var1, var14);
                           }
                     }
                  }
               }
            }
         }
      }
   }

   /** A sprint hit without the sprint only pushes; one or two ticks for it are worth the wait, unless they are about to hit first. */
   private boolean runs(double distance, long now) {
      if (this.sprintTicks >= 1 || distance < 1.9 || !this.mc.field_1690.field_1894.method_1434()) {
         return true;
      }

      if (this.runAt == 0L) {
         this.runAt = now;
      }

      return now - this.runAt > 120L;
   }

   private boolean critThreat(class_746 var1, double var2) {
      class_1657 var4 = this.target;
      if (var4 != null && !var4.method_24828() && !(var2 > 4.2) && var4.field_6235 <= 0) {
         class_243 var5 = motion(var4);
         double var6 = var1.method_23317() - var4.method_23317();
         double var8 = var1.method_23321() - var4.method_23321();
         return var5.field_1352 * var6 + var5.field_1350 * var8 > -0.02;
      } else {
         return false;
      }
   }

   private void hit(class_746 var1, SwordBot.Move var2) {
      SwordTriggerBot.strike(this.target, true, true);
      long var3 = System.currentTimeMillis();
      this.waitTicks = 1;
      this.runAt = 0L;
      this.ourStreak++;
      this.theirStreak = 0;
      this.ourHitAt = var3;
      this.lastMove = var2;
      this.awaited = var2;
      this.awaitedAt = var3;
      this.awaitedTicks = 0;
      this.awaitedHit = this.hitOf(var1, this.target, var2 == SwordBot.Move.CRIT || var2 == SwordBot.Move.PCRIT);
      this.awaitedHealth = healthOf(this.target);
      this.awaitedDistance = var1.method_5739(this.target);
      this.resetCounted = false;
      if (var2 == SwordBot.Move.UPPERCUT) {
         this.theyJumpReset = 0;
      }

      if (var2 == SwordBot.Move.CRIT || var2 == SwordBot.Move.PCRIT) {
         this.noKbTicks = 3 + (int)Human.uniform(0.0, 2.99);
      } else if (var1.method_24828() && var2 != SwordBot.Move.SIDESWEEP) {
         double var5 = var1.method_5739(this.target);
         this.sTap = this.tap.isMode(SwordBot.Tap.STap) || this.tap.isMode(SwordBot.Tap.Mixed) && this.comboBreaking(var1, var5);
         this.mc.field_1690.field_1894.method_23481(false);
         this.mc.field_1690.field_1881.method_23481(this.sTap);
         this.tapTicks = this.sTap ? (var5 < 2.0 ? 2 : 1) + (Human.chance(0.35) ? 1 : 0) : (int)Human.uniform(0.0, 1.99);
      }

      this.clearPlan();
   }

   private boolean comboBreaking(class_746 var1, double var2) {
      class_1657 var4 = this.target;
      if (var2 <= 2.5 || System.currentTimeMillis() - this.gotHitAt < 400L) {
         return true;
      } else if (var2 > 2.95) {
         return false;
      } else {
         double var5 = Math.toDegrees(Math.atan2(var1.method_23321() - var4.method_23321(), var1.method_23317() - var4.method_23317())) - 90.0;
         float var7 = Math.abs(class_3532.method_15393((float)var5 - var4.method_36454()));
         return var7 < 35.0F && awaySpeed(var1, var4) < -0.08;
      }
   }

   /** Lets go of everything that moves him, as anybody has to who looks into his inventory. */
   private void stand(class_746 me) {
      class_315 keys = this.mc.field_1690;

      for (class_304 key : new class_304[]{keys.field_1894, keys.field_1881, keys.field_1913, keys.field_1849, keys.field_1903}) {
         key.method_23481(false);
      }

      if (me.method_5624()) {
         me.method_5728(false);
      }
   }

   private void releaseKeys() {
      if (this.held && this.mc.field_1690 != null) {
         class_315 var1 = this.mc.field_1690;

         for (class_304 var5 : new class_304[]{var1.field_1894, var1.field_1881, var1.field_1913, var1.field_1849, var1.field_1903}) {
            var5.method_23481(this.physical(var5));
         }

         this.held = false;
      }
   }

   protected final boolean physical(class_304 var1) {
      int var2 = Press.keyCode(var1);
      if (var2 < 0) {
         return false;
      } else {
         long var3 = this.mc.method_22683().method_4490();
         return var2 <= 7 ? GLFW.glfwGetMouseButton(var3, var2) == 1 : GLFW.glfwGetKey(var3, var2) == 1;
      }
   }

   @Override
   public void onMouseMove(MouseMoveListener.MouseMoveEvent var1) {
      long var2 = System.currentTimeMillis();
      if (this.stopOnInput.getValue() && this.target != null && this.mc.field_1755 == null && var2 >= this.graceUntil && !Double.isNaN(this.mouseX)) {
         if (var2 - this.mouseAt > 250L) {
            this.mouseMoved = 0.0;
         }

         this.mouseAt = var2;
         this.mouseMoved = this.mouseMoved + (Math.abs(var1.x - this.mouseX) + Math.abs(var1.y - this.mouseY));
         this.mouseX = var1.x;
         this.mouseY = var1.y;
         if (this.mouseMoved > 60.0) {
            this.setEnabled(false);
         }
      } else {
         this.mouseX = var1.x;
         this.mouseY = var1.y;
         this.mouseMoved = 0.0;
      }
   }

   @Override
   public void onButtonPress(ButtonListener.ButtonEvent var1) {
      this.hud.press(var1.button, var1.action);
      if (this.stopOnInput.getValue()
         && this.target != null
         && !Press.synthetic
         && var1.action == 1
         && var1.button != this.getKey()
         && this.mc.field_1755 == null) {
         class_315 var2 = this.mc.field_1690;

         for (class_304 var6 : new class_304[]{var2.field_1894, var2.field_1881, var2.field_1913, var2.field_1849, var2.field_1903}) {
            if (Press.keyCode(var6) == var1.button) {
               this.setEnabled(false);
               return;
            }
         }
      }
   }

   @Override
   public void onGameRender(GameRenderListener.GameRenderEvent var1) {
      float var2 = this.frameDelta();
      class_746 var3 = this.mc.field_1724;
      class_1657 var4 = this.target;
      if (var3 != null && var4 != null && this.mc.field_1755 == null) {
         long var5 = System.currentTimeMillis();
         if (var5 >= this.speedNext) {
            this.speedTarget = this.aimSpeed.getRandomValueFloat();
            this.speedNext = var5 + (long)Human.uniform(250.0, 600.0);
         }

         this.speed = approach(this.speed, this.speedTarget, var2, 4.0F);
         this.driftAim(var2, var5);
         float var7 = var1.delta;
         class_243 var8 = var3.method_30950(var7).method_1031(0.0, var3.method_33571().field_1351 - var3.method_23318(), 0.0);
         class_243 var9 = var4.method_30950(var7);
         // Where they are in the tick that hits: the picture is one behind.
         class_243 var12 = motion(var4);
         class_243 var11 = var9.method_1031(var12.field_1352 * 1.1, 0.0, var12.field_1350 * 1.1);
         class_243 var21 = this.aimPoint(var3, var4, var8, var11);
         float[] own = this.looksAt(var3, var8, var7);
         float[] var13 = own != null ? own : rotationTo(var8, var21);
         this.engage = approach(this.engage, 1.0F, var2, 7.0F);
         float var14 = class_3532.method_15393(var13[0] - var3.method_36454());
         float var15 = var13[1] - var3.method_36455();
         this.turn(var3, var14, var15, var2);
      } else {
         this.turnYaw = this.turnPitch = this.goalYaw = this.goalPitch = 0.0F;
         this.goalKnown = false;
         this.engage = approach(this.engage, 0.0F, var2, 9.0F);
      }
   }

   /**
    * Turns like a hand: it picks up speed, slows down before it is there and goes along with whoever moves, without a jerk when the goal changes. In small steps, so
    * that it is the same turn with few pictures a second and with many.
    */
   private void turn(class_746 me, float offYaw, float offPitch, float delta) {
      if (delta <= 0.0F) {
         return;
      }

      float atYaw = me.method_36454() + offYaw;
      float atPitch = me.method_36455() + offPitch;
      float byYaw = class_3532.method_15393(atYaw - this.lastYaw);
      float byPitch = atPitch - this.lastPitch;
      // Another goal is no movement of the one before.
      if (this.goalKnown && Math.abs(byYaw) < 20.0F && Math.abs(byPitch) < 20.0F) {
         this.goalYaw = approach(this.goalYaw, byYaw / delta, delta, 30.0F);
         this.goalPitch = approach(this.goalPitch, byPitch / delta, delta, 30.0F);
      } else {
         this.goalYaw = this.goalPitch = 0.0F;
      }

      this.goalKnown = true;
      this.lastYaw = atYaw;
      this.lastPitch = atPitch;
      int steps = Math.max(1, (int)Math.ceil(delta / 0.002F));
      float time = delta / steps;
      float yaw = 0.0F;
      float pitch = 0.0F;

      for (int i = 0; i < steps; i++) {
         this.turnYaw = this.pace(this.turnYaw, this.goalYaw, offYaw + this.goalYaw * time * i - yaw, time);
         this.turnPitch = this.pace(this.turnPitch, this.goalPitch, offPitch + this.goalPitch * time * i - pitch, time);
         yaw += this.turnYaw * time;
         pitch += this.turnPitch * time;
      }

      me.method_36456(me.method_36454() + yaw);
      me.method_36457(class_3532.method_15363(me.method_36455() + pitch, -90.0F, 90.0F));
   }

   /** The speed a moment later: that of the goal, and more the further it is away, but never more than can still be stopped in time. */
   private float pace(float speed, float goal, float off, float time) {
      float strong = this.speed * Math.max(0.1F, this.engage) * (this.hurries() ? 4.4F : 1.0F);
      float far = Math.abs(off);
      float wanted = goal + Math.signum(off) * Math.min(48.0F * strong, Math.min(1.3F * strong * far, (float)Math.sqrt(480.0F * strong * far)));
      float most = 480.0F * strong * time;
      return speed + Math.max(-most, Math.min(most, (wanted - speed) * (1.0F - (float)Math.exp(-60.0F * time))));
   }

   private class_243 aimPoint(class_746 var1, class_1657 var2, class_243 var3, class_243 var4) {
      double var5 = var2.method_17682() / 1.8;
      double var7 = var2.method_17681() / 2.0 - 0.12;
      double var9 = (this.aimAt.isMode(SwordBot.AimAt.Head) ? 1.25 : 1.0) * var5 + this.driftY * var5;
      var9 = clamp(var9, 0.35 * var5, 1.62 * var5);
      return new class_243(var4.field_1352 + clamp(this.driftX, -var7, var7), var4.field_1351 + var9, var4.field_1350 + clamp(this.driftZ, -var7, var7));
   }

   static float[] rotationTo(class_243 var0, class_243 var1) {
      double var2 = var1.field_1352 - var0.field_1352;
      double var4 = var1.field_1351 - var0.field_1351;
      double var6 = var1.field_1350 - var0.field_1350;
      double var8 = Math.sqrt(var2 * var2 + var6 * var6);
      float var10 = (float)(Math.toDegrees(Math.atan2(var6, var2)) - 90.0);
      float var11 = (float)(-Math.toDegrees(Math.atan2(var4, var8)));
      return new float[]{class_3532.method_15393(var10), class_3532.method_15363(var11, -90.0F, 90.0F)};
   }

   private static double clamp(double var0, double var2, double var4) {
      return var0 < var2 ? var2 : (var0 > var4 ? var4 : var0);
   }

   private void driftAim(float var1, long var2) {
      if (var2 >= this.driftNext) {
         this.driftTX = (float)Human.uniform(-0.17, 0.17);
         this.driftTY = (float)Human.uniform(-0.6, 0.4);
         this.driftTZ = (float)Human.uniform(-0.17, 0.17);
         this.driftNext = var2 + (long)Human.uniform(350.0, 750.0);
      }

      float var4 = 1.0F - (float)Math.exp(-3.0F * var1);
      this.driftX = this.driftX + (this.driftTX - this.driftX) * var4;
      this.driftY = this.driftY + (this.driftTY - this.driftY) * var4;
      this.driftZ = this.driftZ + (this.driftTZ - this.driftZ) * var4;
   }

   private float frameDelta() {
      long var1 = System.nanoTime();
      float var3 = this.lastNanos == 0L ? 0.0F : (float)(var1 - this.lastNanos) / 1.0E9F;
      this.lastNanos = var1;
      return Math.max(0.0F, Math.min(0.05F, var3));
   }

   private static float approach(float var0, float var1, float var2, float var3) {
      return var0 + (var1 - var0) * (1.0F - (float)Math.exp(-var3 * var2));
   }

   public static enum AimAt {
      Head,
      Chest;
   }

   public static enum Crits {
      Smart,
      Always,
      Never;
   }

   public static enum Move {
      SPRINT,
      CRIT,
      PCRIT,
      UPPERCUT,
      FALL_SPRINT,
      HIT_SELECT,
      DEFLECT,
      SIDESWEEP;
   }

   public static enum Plays {
      Auto,
      Uppercuts,
      Punish_Crits,
      Classic;
   }

   public static enum Style {
      Adaptive,
      Pressure,
      Counter,
      Combo;
   }

   public static enum Tap {
      Mixed,
      WTap,
      STap;
   }
}
