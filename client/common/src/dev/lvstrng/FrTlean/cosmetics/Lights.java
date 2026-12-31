package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.GameRenderListener;
import dev.lvstrng.FrTlean.event.events.PacketReceiveListener;
import dev.lvstrng.FrTlean.event.events.PacketSendListener;
import dev.lvstrng.FrTlean.event.events.TickListener;
import dev.lvstrng.FrTlean.module.modules.vfx.Light;
import flipperv2.rt.Draw;
import flipperv2.rt.Mc;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.class_1268;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1511;
import net.minecraft.class_1657;
import net.minecraft.class_1747;
import net.minecraft.class_2338;
import net.minecraft.class_239.class_240;
import net.minecraft.class_243;
import net.minecraft.class_265;
import net.minecraft.class_2663;
import net.minecraft.class_2824;
import net.minecraft.class_2824.class_5908;
import net.minecraft.class_2846;
import net.minecraft.class_2885;
import net.minecraft.class_2960;
import net.minecraft.class_3965;
import net.minecraft.class_3966;
import net.minecraft.class_4588;
import net.minecraft.class_4597.class_4598;
import net.minecraft.class_746;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Draws the effects of the {@link Light} modules. Lines are painted, so they show on bright ground too, with added light around them. */
public final class Lights implements TickListener, GameRenderListener, PacketSendListener, PacketReceiveListener {
   private static final class_2960 BLOB = class_2960.method_60655("flipperv2", "textures/vfx/blob.png");
   private static final class_2960 PETAL = class_2960.method_60655("flipperv2", "textures/vfx/petal.png");
   private static final class_2960 FLAKE = class_2960.method_60655("flipperv2", "textures/vfx/flake.png");
   private static final double TURN = Math.PI * 2.0;
   private static final int ROOM = 24;
   private static Lights instance;
   private static long hitAt;
   private static boolean hitCritical;
   private final Random random = new Random();
   private final Deque<Step> steps = new ArrayDeque<>();
   private final List<Ring> rings = new ArrayList<>();
   private final List<Drop> drops = new ArrayList<>();
   private final List<Star> stars = new ArrayList<>();
   private final List<Pillar> pillars = new ArrayList<>();
   private final List<Flash> flashes = new ArrayList<>();
   private final Map<Integer, Long> fought = new HashMap<>();
   /** The free places where a block could go, as they were on the last tick: by the time the game reports a click, the block is there already. */
   private final List<class_2338> free = new ArrayList<>();
   private final List<Bubble> bubbles = new ArrayList<>();
   private final List<Pillar> totems = new ArrayList<>();
   /** Totems that popped, told by the thread that reads the network. */
   private final java.util.concurrent.ConcurrentLinkedQueue<class_2663> popped = new java.util.concurrent.ConcurrentLinkedQueue<>();
   private final List<class_2338> placing = new ArrayList<>();
   private class_2338 breaking;
   private int target = -1;
   private long targetAt;
   private float targetShown;
   private boolean grounded = true;
   private class_243 ground = class_243.field_1353;
   private Object world;
   private long lastFrame;
   // This frame's camera
   private Matrix4f camera = new Matrix4f();
   private class_243 eye = class_243.field_1353;
   private class_4598 buffers;
   private final Canvas air = new Canvas(false);
   private final Canvas heaven = new Canvas(true);
   private Canvas canvas = this.air;
   /** When and with which camera the sky was last drawn anew */
   private long heavenAt;
   private boolean heavenDomed;
   private Matrix4f heavenCamera = new Matrix4f();
   /** So slow is everything up there that nobody sees it stand still for this long. */
   private static final long HEAVEN = 40_000_000L;
   double now;
   /** Only for the one on the menu's stage: the effect it shows, and where it is drawn instead of the world. */
   private Light only;
   private boolean skyDrawn;
   private Sheet sheet;
   /** The air with particles in it: how wide it is before it repeats, and where its middle is; in the world that is the viewer. */
   private double room = ROOM;
   private class_243 middle;

   private record Step(class_243 at, long time, float ground) {
   }

   private record Ring(Light.Kind kind, class_243 at, long born) {
   }

   private record Pillar(class_243 at, long born) {
   }

   private record Bubble(class_243 at, long born, float size, float drift) {
   }

   private record Flash(double[] box, long born, boolean broken) {
   }

   private static final class Drop {
      class_243 at;
      class_243 speed;
      final float size;
      final float angle;
      long landed;

      Drop(class_243 at, class_243 speed, float size, float angle) {
         this.at = at;
         this.speed = speed;
         this.size = size;
         this.angle = angle;
      }
   }

   private static final class Star {
      class_243 at;
      class_243 speed;
      final long born = System.nanoTime();
      final float size;

      Star(class_243 at, class_243 speed, float size) {
         this.at = at;
         this.speed = speed;
         this.size = size;
      }
   }

   /** What another player wears, when these are drawn on that player. */
   private final Map<Light.Kind, Light> worn;

   Lights() {
      this(null);
   }

   Lights(Map<Light.Kind, Light> worn) {
      this.worn = worn;
   }

   private Light on(Light.Kind kind) {
      if (this.worn != null) {
         return this.worn.get(kind);
      }

      return this.sheet == null ? Light.on(kind) : this.only != null && this.only.kind() == kind ? this.only : null;
   }

   public static synchronized void ensure() {
      if (instance == null) {
         instance = new Lights();
         FrTlean.INSTANCE.getEventManager().add(TickListener.class, instance);
         FrTlean.INSTANCE.getEventManager().add(GameRenderListener.class, instance);
         FrTlean.INSTANCE.getEventManager().add(PacketSendListener.class, instance);
         FrTlean.INSTANCE.getEventManager().add(PacketReceiveListener.class, instance);
      }
   }

   /** Seconds since the last hit, for the hit marker. */
   public static double sinceHit() {
      return hitAt == 0L ? 99.0 : Vfx.age(hitAt);
   }

   public static boolean lastWasCritical() {
      return hitCritical;
   }

   // What happens

   @Override
   public void onPacketSend(PacketSendListener.PacketSendEvent event) {
      if (FrTlean.mc.field_1724 == null || FrTlean.mc.field_1687 == null) {
         return;
      }

      if (event.packet instanceof class_2824 attack) {
         attack.method_34209(new class_5908() {
            public void method_34219(class_1268 hand) {
            }

            public void method_34220(class_1268 hand, class_243 at) {
            }

            public void method_34218() {
               if (FrTlean.mc.field_1765 instanceof class_3966 hit) {
                  Lights.this.hit(hit.method_17782(), hit.method_17784());
               }
            }
         });
      } else if (event.packet instanceof class_2885 use && this.on(Light.Kind.BLOCKS) != null) {
         class_2338 at = use.method_12543().method_17777();
         if (FrTlean.mc.field_1724.method_5998(use.method_12546()).method_7909() instanceof class_1747) {
            for (class_2338 spot : new class_2338[]{at, at.method_10093(use.method_12543().method_17780())}) {
               if (this.free.contains(spot)) {
                  this.placing.add(spot.method_10062());
               }
            }
         }
      } else if (event.packet instanceof class_2846 action && this.on(Light.Kind.BLOCKS) != null) {
         this.breaking = action.method_12362().method_10062();
      }
   }

   @Override
   public void onPacketReceive(PacketReceiveListener.PacketReceiveEvent event) {
      if (event.packet instanceof class_2663 status && status.method_11470() == 35 && Light.on(Light.Kind.TOTEM) != null && this.popped.size() < 20) {
         this.popped.add(status);
      }
   }

   private void hit(class_1297 victim, class_243 at) {
      class_746 player = FrTlean.mc.field_1724;
      long time = System.nanoTime();
      if (victim instanceof class_1511) {
         // A crystal is aimed at whoever stands next to it.
         for (class_1657 other : FrTlean.mc.field_1687.method_18456()) {
            if (other != player && other.method_5858(victim) < 49.0) {
               this.fought.put(other.method_5628(), time);
            }
         }

         return;
      }

      if (!(victim instanceof class_1309)) {
         return;
      }

      hitAt = time;
      hitCritical = player.field_6017 > 0.0F && !player.method_24828() && !player.method_6101() && !player.method_5799() && player.method_7261(0.5F) > 0.9F;
      this.fought.put(victim.method_5628(), time);
      this.target = victim.method_5628();
      this.targetAt = time;
      class_243 foot = Mc.pos(victim);
      this.burst(at, at.method_1020(player.method_33571()).method_1029(), new class_243(foot.field_1352, this.floor(foot), foot.field_1350), hitCritical);
   }

   /** What flies off somebody who is hit: from where, which way, and where they stand. */
   private void burst(class_243 at, class_243 away, class_243 foot, boolean criticalHit) {
      Light splash = this.on(Light.Kind.SPLASH);
      if (splash != null && this.drops.size() < 400) {

         for (int i = 0; i < 12; i++) {
            class_243 speed = away.method_1021(1.2 + this.random.nextDouble() * 2.6).method_1031(this.random.nextGaussian() * 1.3, 1.4 + this.random.nextDouble() * 2.6, this.random.nextGaussian() * 1.3);
            this.drops.add(new Drop(at, speed, 0.10F + 0.32F * this.random.nextFloat() * this.random.nextFloat(), this.random.nextFloat() * 6.28F));
         }
      }

      Light critical = this.on(Light.Kind.CRITICAL);
      if (critical != null && criticalHit && this.stars.size() < 400) {
         for (int i = 0; i < Math.round(critical.size()); i++) {
            class_243 speed = new class_243(this.random.nextGaussian(), this.random.nextGaussian() * 0.8 + 0.5, this.random.nextGaussian()).method_1029().method_1021(1.5 + this.random.nextDouble() * 3.5);
            this.stars.add(new Star(at, speed, 0.10F + 0.16F * this.random.nextFloat()));
         }
      }

      if (this.on(Light.Kind.BUBBLES) != null && this.bubbles.size() < 24) {
         this.bubbles.add(new Bubble(at, System.nanoTime(), 0.85F + 0.3F * this.random.nextFloat(), this.random.nextFloat() * 6.28F));
      }

      if (this.sheet != null && this.on(Light.Kind.TOTEM) != null) {
         this.totems.add(new Pillar(foot, System.nanoTime()));
      }

      Light wave = this.on(Light.Kind.SHOCKWAVE);
      if (wave != null && wave.style() != Light.Burst.Kills) {
         this.ring(Light.Kind.SHOCKWAVE, foot);
      }
   }

   private void ring(Light.Kind kind, class_243 at) {
      if (this.rings.size() < 40) {
         this.rings.add(new Ring(kind, at, System.nanoTime()));
      }
   }

   /** The top of the ground under a place, at most eight blocks down. */
   private double floor(class_243 at) {
      if (this.sheet != null) {
         return 0.0;
      }

      for (int i = 0; i < 9; i++) {
         class_2338 pos = new class_2338((int)Math.floor(at.field_1352), (int)Math.floor(at.field_1351 + 0.01) - i, (int)Math.floor(at.field_1350));
         class_265 shape = FrTlean.mc.field_1687.method_8320(pos).method_26220(FrTlean.mc.field_1687, pos);
         if (!shape.method_1110()) {
            double top = pos.method_10264() + shape.method_1107().field_1325;
            if (top <= at.field_1351 + 0.6) {
               return top;
            }
         }
      }

      return at.field_1351;
   }

   @Override
   public void onTick() {
      class_746 player = FrTlean.mc.field_1724;
      if (player == null || FrTlean.mc.field_1687 == null || this.world != FrTlean.mc.field_1687) {
         this.world = FrTlean.mc.field_1687;
         this.steps.clear();
         this.rings.clear();
         this.drops.clear();
         this.stars.clear();
         this.pillars.clear();
         this.flashes.clear();
         this.fought.clear();
         this.bubbles.clear();
         this.totems.clear();
         this.popped.clear();
         this.placing.clear();
         this.breaking = null;
         this.target = -1;
         return;
      }

      for (class_2663 status; (status = this.popped.poll()) != null; ) {
         class_1297 owner = status.method_11469(FrTlean.mc.field_1687);
         if (owner != null && this.totems.size() < 12) {
            this.totems.add(new Pillar(Mc.pos(owner), System.nanoTime()));
         }
      }

      Light jump = this.on(Light.Kind.JUMP_CIRCLE);
      boolean onGround = player.method_24828();
      if (jump != null && this.grounded != onGround) {
         if (!onGround && player.method_18798().field_1351 > 0.2 && player.field_6235 == 0) {
            this.ring(Light.Kind.JUMP_CIRCLE, this.ground);
         } else if (onGround && jump.flag()) {
            this.ring(Light.Kind.JUMP_CIRCLE, Mc.pos(player));
         }
      }

      this.grounded = onGround;
      this.ground = Mc.pos(player);
      this.placing.forEach(at -> {
         if (!FrTlean.mc.field_1687.method_8320(at).method_45474()) {
            this.flash(at, false);
         }
      });
      this.placing.clear();
      this.free.clear();
      if (FrTlean.mc.field_1765 instanceof class_3965 aimed && aimed.method_17783() == class_240.field_1332) {
         for (class_2338 spot : new class_2338[]{aimed.method_17777(), aimed.method_17777().method_10093(aimed.method_17780())}) {
            if (FrTlean.mc.field_1687.method_8320(spot).method_45474()) {
               this.free.add(spot.method_10062());
            }
         }
      }

      if (this.breaking != null && FrTlean.mc.field_1687.method_8320(this.breaking).method_26215()) {
         Light blocks = this.on(Light.Kind.BLOCKS);
         if (blocks != null && blocks.flag()) {
            this.flash(this.breaking, true);
         }

         this.breaking = null;
      }

      for (Iterator<Map.Entry<Integer, Long>> all = this.fought.entrySet().iterator(); all.hasNext(); ) {
         Map.Entry<Integer, Long> one = all.next();
         class_1297 entity = FrTlean.mc.field_1687.method_8469(one.getKey());
         if (entity instanceof class_1309 living && (living.method_29504() || living.method_6032() <= 0.0F)) {
            all.remove();
            class_243 at = Mc.pos(living);
            class_243 foot = new class_243(at.field_1352, floor(at), at.field_1350);
            if (this.on(Light.Kind.PILLAR) != null && this.pillars.size() < 20) {
               this.pillars.add(new Pillar(foot, System.nanoTime()));
            }

            Light wave = this.on(Light.Kind.SHOCKWAVE);
            if (wave != null && wave.style() != Light.Burst.Hits) {
               this.ring(Light.Kind.SHOCKWAVE, foot);
            }
         } else if (Vfx.age(one.getValue()) > 5.0) {
            all.remove();
         }
      }
   }

   private void flash(class_2338 at, boolean broken) {
      if (this.flashes.size() < 60) {
         int x = at.method_10263();
         int y = at.method_10264();
         int z = at.method_10260();
         this.flashes.add(new Flash(new double[]{x, y, z, x + 1.0, y + 1.0, z + 1.0}, System.nanoTime(), broken));
      }
   }

   // Drawing

   class_243 eye() {
      return this.eye;
   }

   /** The colour of the game's haze in the distance, or -1. */
   public static int haze() {
      return instance == null || FrTlean.mc.field_1687 == null ? -1 : Sky.haze(System.nanoTime() / 1.0E9 % 100000.0);
   }

   Vector3f view(double x, double y, double z) {
      return this.camera.transformDirection(new Vector3f((float)(x - this.eye.field_1352), (float)(y - this.eye.field_1351), (float)(z - this.eye.field_1350)));
   }

   Vector3f view(class_243 at) {
      return this.view(at.field_1352, at.field_1351, at.field_1350);
   }

   class_4588 added(class_2960 texture) {
      return this.sheet != null ? this.sheet.pen(texture, true) : this.canvas.pen(texture, true);
   }

   class_4588 painted(class_2960 texture) {
      return this.sheet != null ? this.sheet.pen(texture, false) : this.canvas.pen(texture, false);
   }

   /** While on, each piece lies over the one before it; otherwise light simply goes over paint, which is a lot less work for the graphics card. */
   void strict(boolean on) {
      if (this.sheet == null) {
         this.canvas.strict(on);
      }
   }

   void barrier() {
      if (this.sheet == null) {
         this.canvas.barrier();
      }
   }

   private void settle() {
      this.air.draw(this.buffers, null);
      this.buffers.method_22993();
      this.air.clear();
   }

   private void heaven(boolean dome) {
      long time = System.nanoTime();
      Matrix4f turn = this.camera.mul(this.heavenCamera.transpose(new Matrix4f()), new Matrix4f());
      // A quick look to the side would find the places empty that were behind the viewer.
      if (time - this.heavenAt > HEAVEN || this.heavenDomed != dome || turn.m22() < 0.94F || turn.m00() < 0.94F) {
         this.heavenAt = time;
         this.heavenDomed = dome;
         this.heavenCamera = new Matrix4f(this.camera);
         turn = null;
         this.heaven.clear();
         this.canvas = this.heaven;

         try {
            if (dome) {
               Sky.dome(this, this.eye, 1.0);
               this.barrier();
            }

            Sky.lights(this);
         } finally {
            this.canvas = this.air;
         }
      }

      this.heaven.draw(this.buffers, turn);
      Sky.quick(this);
      this.settle();
   }

   @Override
   public void onGameRender(GameRenderListener.GameRenderEvent event) {
      class_746 player = FrTlean.mc.field_1724;
      if (FrTlean.mc.field_1687 == null || player == null) {
         return;
      }

      float delta = this.open();
      boolean outside = !FrTlean.mc.field_1690.method_31044().method_31034();
      class_243 me = player.method_30950(event.delta);
      this.trail(me, outside);
      this.rings();
      this.splashes(delta);
      this.stars(delta);
      this.pillars();
      this.flashes();
      this.bubbles();
      this.totems();
      this.target(event.delta, delta);
      Light aura = this.on(Light.Kind.AURA);
      if (aura != null && (outside || aura.flag())) {
         this.aura(aura, me);
      }

      if (outside && !player.method_5767()) {
         this.body(player, me);
      }

      if (!this.skyDrawn && Sky.wanted()) {
         this.settle();
         this.heaven(false);
      }

      this.skyDrawn = false;
      Light lanterns = this.on(Light.Kind.LANTERNS);
      if (lanterns != null) {
         Sky.lanterns(this, lanterns, this.eye, 76.0, 1.0);
      }

      this.particles();
      this.settle();
   }

   /** The game has drawn its sky and nothing in front of it yet. */
   public static void sky(class_4598 own) {
      Lights lights = instance;
      if (lights == null || FrTlean.mc.field_1687 == null || FrTlean.mc.field_1724 == null || !Sky.wanted()) {
         return;
      }

      lights.now = System.nanoTime() / 1.0E9 % 100000.0;
      lights.eye = Mc.camPos(FrTlean.mc.field_1773.method_19418());
      lights.camera = new Matrix4f(KillEffects.at(lights.eye).method_23760().method_23761());
      lights.buffers = own;
      lights.heaven(true);
      lights.skyDrawn = true;
   }

   // The menu's stage

   /** Draws one effect around somebody who stands at a place in a world of their own, whose ground is at 0. */
   void stage(Sheet sheet, Light light, Matrix4f camera, class_243 eye, class_243 me, float yaw, double now, float delta) {
      this.sheet = sheet;
      if (this.only != light) {
         this.only = light;
         this.steps.clear();
         this.rings.clear();
         this.drops.clear();
         this.stars.clear();
         this.pillars.clear();
         this.flashes.clear();
         this.bubbles.clear();
         this.totems.clear();
      }

      this.camera = camera;
      this.eye = eye;
      this.now = now;
      this.trail(me, true);
      this.rings();
      this.splashes(delta);
      this.stars(delta);
      this.pillars();
      this.flashes();
      this.bubbles();
      this.totems();
      this.room = 7.0;
      this.middle = new class_243(0.0, 0.9, 0.0);
      this.particles();
      if (this.on(Light.Kind.TARGET) != null) {
         this.marker(light, me, 1.8, 0.65 * light.size(), 1.0F);
      } else if (this.on(Light.Kind.AURA) != null) {
         this.aura(light, me);
      } else if (this.on(Light.Kind.HALO) != null) {
         this.halo(light, yaw, 0.0F, 1.8, me);
      } else if (this.on(Light.Kind.WINGS) != null) {
         Wings.draw(this, light, yaw, me);
      } else if (this.on(Light.Kind.HAT) != null) {
         this.hat(light, yaw, 0.0F, 1.8, me);
      } else if (this.on(Light.Kind.AURORA) != null) {
         Sky.aurora(this, light, new class_243(0.0, -0.4, 0.0), 0.04);
      } else if (this.on(Light.Kind.GALAXY) != null) {
         Sky.galaxy(this, light, new class_243(0.0, -0.4, 0.0), 0.04);
      } else if (this.on(Light.Kind.METEORS) != null) {
         Sky.meteors(this, light, new class_243(0.0, -1.5, 0.0), 0.04);
      } else if (this.on(Light.Kind.MOON) != null) {
         Sky.moon(this, light, new class_243(1.15, 2.05, -1.6), 0.55 * light.size());
      } else if (this.on(Light.Kind.SKY) != null) {
         Sky.dome(this, light, null, new class_243(0.0, 0.4, 0.0), 0.045);
      } else if (this.on(Light.Kind.LANTERNS) != null) {
         Sky.lanterns(this, light, new class_243(0.0, 1.2, 0.0), 6.0, 0.35);
      }
   }

   void stageJump(class_243 at) {
      if (this.on(Light.Kind.JUMP_CIRCLE) != null) {
         this.ring(Light.Kind.JUMP_CIRCLE, at);
      }
   }

   /** A block between two corners, that is placed or broken. */
   void stageBlock(double[] box, boolean broken) {
      if (this.on(Light.Kind.BLOCKS) != null && (!broken || this.only.flag())) {
         this.flashes.add(new Flash(box, System.nanoTime(), broken));
      }
   }

   void stageHit(class_243 at, class_243 away) {
      this.burst(at.method_1031(0.0, 1.25, 0.0), away, at, true);
   }

   void stageFall(class_243 at) {
      if (this.on(Light.Kind.PILLAR) != null) {
         this.pillars.add(new Pillar(at, System.nanoTime()));
      }

      if (this.on(Light.Kind.SHOCKWAVE) != null && this.only.style() == Light.Burst.Kills) {
         this.ring(Light.Kind.SHOCKWAVE, at);
      }
   }

   /** One soft dot: a bright middle and the light around it. */
   private void dot(Light light, Vector3f at, float half, float strength, double phase) {
      Vfx.billboard(this.painted(Vfx.SOFT), at, half, 0.0F, Vfx.paint(light.tint(), strength, phase));
      if (light.glow() > 0.0F) {
         Vfx.billboard(this.added(Vfx.GLOW), at, half * 4.0F, 0.0F, Vfx.light(light.tint(), strength * light.glow() * 0.55F, phase));
      }
   }

   interface Along {
      double at(float t);
   }

   /** A line of light through points in camera space, as wide as given in blocks. */
   private void line(Light light, List<Vector3f> points, double half, Along strength, Along phase) {
      if (light.glow() > 0.0F) {
         this.ribbon(this.added(Vfx.GLOW), points, half * 4.5, t -> strength.at(t) * light.glow() * 0.5, phase, light.tint(), true);
      }

      this.ribbon(this.painted(Vfx.SOFT), points, half, strength, phase, light.tint(), false);
   }

   void ribbon(class_4588 out, List<Vector3f> points, double half, Along strength, Along phase, Light.Tint tint, boolean added) {
      int count = points.size();
      Vector3f before = null;
      int beforeTint = 0;

      for (int i = 0; i < count; i++) {
         Vector3f p = points.get(i);
         Vector3f along = new Vector3f(points.get(Math.min(count - 1, i + 1))).sub(points.get(Math.max(0, i - 1)));
         Vector3f side = along.cross(p, new Vector3f());
         float t = count < 2 ? 0.0F : i / (count - 1.0F);
         float bright = (float)strength.at(t);
         int now = added ? Vfx.light(tint, bright, phase.at(t)) : Vfx.paint(tint, bright, phase.at(t));
         if (side.lengthSquared() < 1.0E-10F || p.z > -0.05F) {
            before = null;
            continue;
         }

         side.normalize((float)half);
         if (before != null) {
            Vector3f q = points.get(i - 1);
            Vector3f[] corners = {new Vector3f(q).sub(before), new Vector3f(p).sub(side), new Vector3f(p).add(side), new Vector3f(q).add(before)};
            Vfx.quad(out, Vfx.flat(), corners, new float[]{0.5F, 0.0F, 0.5F, 0.0F, 0.5F, 1.0F, 0.5F, 1.0F}, new int[]{beforeTint, now, now, beforeTint}, 0);
         }

         before = side;
         beforeTint = now;
      }
   }

   /** Looks through this frame's camera. Returns the seconds since the last one. */
   private float open() {
      long time = System.nanoTime();
      float delta = this.lastFrame == 0L ? 0.016F : Math.min(0.05F, (time - this.lastFrame) / 1.0E9F);
      this.lastFrame = time;
      this.now = time / 1.0E9 % 100000.0;
      this.eye = Mc.camPos(FrTlean.mc.field_1773.method_19418());
      this.camera = new Matrix4f(KillEffects.at(this.eye).method_23760().method_23761());
      this.buffers = FrTlean.mc.method_22940().method_23000();
      return delta;
   }

   /** Every tick, for another player: rings where that one jumps and lands. */
   void follow(class_1657 player) {
      if (this.world != FrTlean.mc.field_1687) {
         this.world = FrTlean.mc.field_1687;
         this.steps.clear();
         this.rings.clear();
         this.grounded = player.method_24828();
      }

      class_243 at = Mc.pos(player);
      boolean onGround = player.method_24828();
      Light jump = this.on(Light.Kind.JUMP_CIRCLE);
      if (jump != null && this.grounded != onGround && !player.method_5767()) {
         if (!onGround && at.field_1351 > this.ground.field_1351 + 0.1) {
            this.ring(Light.Kind.JUMP_CIRCLE, this.ground);
         } else if (onGround && jump.flag()) {
            this.ring(Light.Kind.JUMP_CIRCLE, at);
         }
      }

      this.grounded = onGround;
      this.ground = at;
   }

   /** Draws what another player wears on that player. */
   void wear(class_1657 player, float partial) {
      this.open();
      class_243 at = player.method_30950(partial);
      this.trail(at, true);
      this.rings();
      Light aura = this.on(Light.Kind.AURA);
      if (aura != null) {
         this.aura(aura, at);
      }

      this.body(player, at);
      this.settle();
   }

   private void body(class_1657 player, class_243 me) {
      Light halo = this.on(Light.Kind.HALO);
      if (halo != null) {
         this.halo(halo, player.method_36454(), player.method_36455(), player.method_17682(), me);
      }

      Light wings = this.on(Light.Kind.WINGS);
      if (wings != null) {
         this.strict(true);
         Wings.draw(this, wings, player.field_6283, me);
         this.strict(false);
      }

      Light hat = this.on(Light.Kind.HAT);
      if (hat != null) {
         this.hat(hat, player.method_36454(), player.method_36455(), player.method_17682(), me);
      }
   }

   private void trail(class_243 me, boolean outside) {
      Light trail = this.on(Light.Kind.TRAIL);
      if (trail == null) {
         this.steps.clear();
         return;
      }

      long time = System.nanoTime();
      Step last = this.steps.peekLast();
      if (last != null && last.at().method_1025(me) > 100.0) {
         this.steps.clear();
         last = null;
      }

      if (last == null || last.at().method_1025(me) > 0.0025) {
         this.steps.addLast(new Step(me, time, (float)(floor(me) - me.field_1351)));
      }

      while (!this.steps.isEmpty() && (Vfx.age(this.steps.peekFirst().time()) > trail.time() || this.steps.size() > 600)) {
         this.steps.removeFirst();
      }

      if (this.steps.size() < 2 || !outside && !trail.flag()) {
         return;
      }

      Light.Trail style = trail.style();
      List<Step> steps = new ArrayList<>(this.steps);
      float size = trail.size();
      float[] left = new float[steps.size()];

      for (int i = 0; i < left.length; i++) {
         left[i] = Vfx.smooth(0.0, 1.0, 1.0 - Vfx.age(steps.get(i).time()) / trail.time());
      }

      Along fade = t -> left[Math.round(t * (left.length - 1))] * 0.9F;
      Along phase = t -> t - this.now * 0.35;
      switch (style) {
         case Line -> {
            List<Vector3f> points = new ArrayList<>();
            steps.forEach(step -> points.add(this.view(step.at().method_1031(0.0, 0.9, 0.0))));
            this.line(trail, points, 0.07F * size, fade, phase);
         }
         case Path -> {
            List<Vector3f> points = new ArrayList<>();
            steps.forEach(step -> points.add(this.view(step.at().method_1031(0.0, step.ground() + 0.03, 0.0))));
            this.carpet(this.added(Vfx.GLOW), steps, 0.75F * size, i -> Vfx.light(trail.tint(), left[i] * trail.glow() * 0.7F, phase.at((float)i / left.length)));
            this.carpet(this.painted(Vfx.SOFT), steps, 0.22F * size, i -> Vfx.paint(trail.tint(), left[i] * 0.85F, phase.at((float)i / left.length)));
         }
         case Helix -> {
            for (int thread = 0; thread < 2; thread++) {
               List<Vector3f> points = new ArrayList<>();

               for (int i = 0; i < steps.size(); i++) {
                  class_243 at = steps.get(i).at();
                  double turn = steps.get(i).time() / 1.0E9 % 1000.0 * 7.0 + thread * Math.PI;
                  double wide = 0.42 * size;
                  points.add(this.view(at.field_1352 + Math.cos(turn) * wide, at.field_1351 + 0.95 + Math.sin(turn * 1.0) * wide * 0.8, at.field_1350 + Math.sin(turn) * wide));
               }

               this.line(trail, points, 0.035F * size, fade, phase);
            }
         }
         case Veil -> this.veil(trail, steps, left, phase);
         case Motes -> {
            for (int i = 0; i < steps.size(); i += 2) {
               long seed = steps.get(i).time() >> 12;
               double age = Vfx.age(steps.get(i).time());
               class_243 at = steps.get(i).at();
               double x = at.field_1352 + (Vfx.hash(seed) - 0.5) * 0.8 * size;
               double z = at.field_1350 + (Vfx.hash(seed + 7L) - 0.5) * 0.8 * size;
               this.dot(trail, this.view(x, at.field_1351 + 0.1 + age * (0.35 + 0.6 * Vfx.hash(seed + 3L)), z), 0.05F * size, left[i], Vfx.hash(seed + 5L));
            }
         }
      }
   }

   /** A curtain as tall as you are: bright along its two edges, thin in the middle. */
   private void veil(Light light, List<Step> steps, float[] left, Along phase) {
      class_4588 out = this.added(Vfx.GLOW);
      double tall = 1.75 * Math.min(1.4, light.size());
      int count = steps.size();
      Vector3f[] before = null;
      int[] tints = null;
      List<Vector3f> low = new ArrayList<>(count);
      List<Vector3f> high = new ArrayList<>(count);

      for (int i = 0; i < count; i++) {
         class_243 at = steps.get(i).at();
         Vector3f[] row = new Vector3f[4];

         for (int k = 0; k < 4; k++) {
            row[k] = this.view(at.field_1352, at.field_1351 + 0.05 + tall * k / 3.0, at.field_1350);
         }

         double turn = phase.at((float)i / count);
         // Folds run along it like in a curtain.
         float fold = 0.78F + 0.22F * (float)Math.sin(steps.get(i).time() / 1.0E9 % 1000.0 * 14.0);
         int edge = Vfx.light(light.tint(), left[i] * 0.42F * fold, turn);
         int thin = Vfx.light(light.tint(), left[i] * 0.10F * fold, turn + 0.12);
         int[] now = {edge, thin, thin, edge};
         low.add(row[0]);
         high.add(row[3]);
         if (before != null) {
            for (int k = 0; k < 3; k++) {
               this.flat(
                  out, new Vector3f[]{before[k], row[k], row[k + 1], before[k + 1]}, new float[]{0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F},
                  new int[]{tints[k], now[k], now[k + 1], tints[k + 1]}
               );
            }
         }

         before = row;
         tints = now;
      }

      Along fade = t -> left[Math.round(t * (left.length - 1))] * 0.9F;
      this.line(light, low, 0.016, fade, phase);
      this.line(light, high, 0.016, fade, phase);
   }

   private interface Paint {
      int at(int index);
   }

   /** A flat strip along the ground. */
   private void carpet(class_4588 out, List<Step> steps, float half, Paint paint) {
      Vector3f[] before = null;

      for (int i = 0; i < steps.size(); i++) {
         class_243 a = steps.get(Math.max(0, i - 1)).at();
         class_243 b = steps.get(Math.min(steps.size() - 1, i + 1)).at();
         double dx = b.field_1352 - a.field_1352;
         double dz = b.field_1350 - a.field_1350;
         double length = Math.sqrt(dx * dx + dz * dz);
         if (length < 1.0E-4) {
            continue;
         }

         class_243 at = steps.get(i).at();
         double y = at.field_1351 + steps.get(i).ground() + 0.02;
         Vector3f[] here = {
            this.view(at.field_1352 - dz / length * half, y, at.field_1350 + dx / length * half), this.view(at.field_1352 + dz / length * half, y, at.field_1350 - dx / length * half)
         };
         if (before != null) {
            int from = paint.at(i - 1);
            int to = paint.at(i);
            this.flat(out, new Vector3f[]{before[0], here[0], here[1], before[1]}, new float[]{0.5F, 0.0F, 0.5F, 0.0F, 0.5F, 1.0F, 0.5F, 1.0F}, new int[]{from, to, to, from});
         }

         before = here;
      }
   }

   void flat(class_4588 out, Vector3f[] corners, float[] uv, int[] tint) {
      for (Vector3f corner : corners) {
         if (corner.z > 0.5F) {
            return;
         }
      }

      Vfx.quad(out, Vfx.flat(), corners, uv, tint, 0);
   }

   private interface Bright {
      float at(double turn);
   }

   /** A ring between two radii around a place, bright in its middle. The axes say how it lies. */
   private void annulus(Light light, class_243 at, class_243 u, class_243 v, double radius, double half, Bright bright, double phase) {
      for (int pass = light.glow() > 0.0F ? 0 : 1; pass < 2; pass++) {
         class_4588 out = pass == 0 ? this.added(Vfx.GLOW) : this.painted(Vfx.SOFT);
         double wide = pass == 0 ? half * 4.5 : half;
         int parts = 56;
         Vector3f[] before = null;
         int beforeTint = 0;

         for (int i = 0; i <= parts; i++) {
            double turn = TURN * i / parts;
            double c = Math.cos(turn);
            double s = Math.sin(turn);
            Vector3f[] here = new Vector3f[2];

            for (int k = 0; k < 2; k++) {
               double r = Math.max(0.0, radius + (k == 0 ? -wide : wide));
               here[k] = this.view(
                  at.field_1352 + (u.field_1352 * c + v.field_1352 * s) * r, at.field_1351 + (u.field_1351 * c + v.field_1351 * s) * r, at.field_1350 + (u.field_1350 * c + v.field_1350 * s) * r
               );
            }

            float strength = bright.at((double)i / parts);
            int tint = pass == 0 ? Vfx.light(light.tint(), strength * light.glow() * 0.6F, phase + (double)i / parts) : Vfx.paint(light.tint(), strength, phase + (double)i / parts);
            if (before != null) {
               this.flat(out, new Vector3f[]{before[0], here[0], here[1], before[1]}, new float[]{0.5F, 0.0F, 0.5F, 0.0F, 0.5F, 1.0F, 0.5F, 1.0F}, new int[]{beforeTint, tint, tint, beforeTint});
            }

            before = here;
            beforeTint = tint;
         }
      }
   }

   private static final class_243 EAST = new class_243(1.0, 0.0, 0.0);
   private static final class_243 SOUTH = new class_243(0.0, 0.0, 1.0);

   private void rings() {
      this.rings.removeIf(ring -> this.on(ring.kind()) == null || Vfx.age(ring.born()) > this.on(ring.kind()).time());

      for (Ring ring : this.rings) {
         Light light = this.on(ring.kind());
         double t = Vfx.age(ring.born()) / light.time();
         float open = Vfx.easeOut(t);
         float fade = 1.0F - Vfx.smooth(0.35, 1.0, t);
         class_243 at = ring.at().method_1031(0.0, 0.04, 0.0);
         double spin = t * 0.35;
         if (ring.kind() == Light.Kind.SHOCKWAVE) {
            double radius = light.size() * open;
            this.annulus(light, at, EAST, SOUTH, radius, 0.10 + 0.25 * (1.0 - t), turn -> fade * 0.9F, 0.0);
            // A low wall of light that rides on the ring
            this.wall(light, at, radius, 0.55 * (1.0 - t), fade * 0.45F);
            continue;
         }

         Light.Jump style = light.style();
         switch (style) {
            case Ring -> this.annulus(light, at, EAST, SOUTH, light.size() * open, 0.05, turn -> fade * (0.55F + 0.45F * (float)Math.cos((turn - spin * 3.0) * TURN)), spin);
            case Ripple -> {
               for (int i = 0; i < 3; i++) {
                  double late = Math.max(0.0, Math.min(1.0, (t - i * 0.16) / 0.68));
                  float soft = (float)Math.sin(Math.PI * Math.sqrt(late));
                  this.annulus(light, at, EAST, SOUTH, light.size() * Vfx.easeOut(late), 0.035, turn -> soft * 0.9F, spin + i * 0.2);
               }
            }
            case Dashes -> this.annulus(light, at, EAST, SOUTH, light.size() * open, 0.07, turn -> fade * Vfx.smooth(0.0, 0.5, Math.cos((turn + spin) * TURN * 8.0)), spin);
            case Portal -> {
               // Threads of light that chase each other round the ring, some a little inside, some outside.
               for (int i = 0; i < 9; i++) {
                  double seed = Vfx.hash(i * 5L + 2L);
                  double head = TURN * (i / 9.0) + t * (4.5 + 3.0 * seed);
                  double long_ = 1.5 + 1.6 * Vfx.hash(i * 5L + 3L);
                  List<Vector3f> points = new ArrayList<>(25);

                  for (int k = 0; k <= 24; k++) {
                     double a = head - long_ * k / 24.0;
                     double r = light.size() * open * (0.90 + 0.17 * seed + 0.07 * Math.sin(a * 2.0 + i * 1.7) - 0.10 * k / 24.0);
                     points.add(this.view(at.field_1352 + Math.cos(a) * r, at.field_1351 + 0.10 * seed, at.field_1350 + Math.sin(a) * r));
                  }

                  double shade = i / 9.0;
                  this.line(light, points, 0.012 + 0.016 * seed, x -> fade * (1.0 - x) * Math.min(1.0, x * 9.0 + 0.2), x -> shade + x * 0.3);
               }

               this.annulus(light, at, EAST, SOUTH, light.size() * open * 0.98, 0.025, turn -> fade * 0.45F, spin);
            }
            case Star -> {
               this.annulus(light, at, EAST, SOUTH, light.size() * open, 0.04, turn -> fade, spin);

               for (int i = 0; i < 5; i++) {
                  double a = TURN * (i / 5.0 + spin * 0.4);
                  double b = TURN * ((i + 2) / 5.0 + spin * 0.4);
                  double r = light.size() * open;
                  List<Vector3f> points = List.of(
                     this.view(at.field_1352 + Math.cos(a) * r, at.field_1351, at.field_1350 + Math.sin(a) * r), this.view(at.field_1352 + Math.cos(b) * r, at.field_1351, at.field_1350 + Math.sin(b) * r)
                  );
                  double phase = i / 5.0;
                  this.line(light, points, 0.03, x -> fade, x -> phase);
               }
            }
         }
      }
   }

   private void wall(Light light, class_243 at, double radius, double tall, float strength) {
      class_4588 out = this.added(Vfx.GLOW);
      int parts = 48;

      for (int i = 0; i < parts; i++) {
         double a = TURN * i / parts;
         double b = TURN * (i + 1) / parts;
         int low = Vfx.light(light.tint(), strength, (double)i / parts);
         Vector3f[] corners = {
            this.view(at.field_1352 + Math.cos(a) * radius, at.field_1351, at.field_1350 + Math.sin(a) * radius),
            this.view(at.field_1352 + Math.cos(b) * radius, at.field_1351, at.field_1350 + Math.sin(b) * radius),
            this.view(at.field_1352 + Math.cos(b) * radius, at.field_1351 + tall, at.field_1350 + Math.sin(b) * radius),
            this.view(at.field_1352 + Math.cos(a) * radius, at.field_1351 + tall, at.field_1350 + Math.sin(a) * radius)
         };
         this.flat(out, corners, new float[]{0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.0F, 0.5F, 0.0F}, new int[]{low, low, 0xFF000000, 0xFF000000});
      }
   }

   private void splashes(float delta) {
      Light light = this.on(Light.Kind.SPLASH);
      if (light == null) {
         this.drops.clear();
         return;
      }

      this.drops.removeIf(drop -> drop.landed != 0L && Vfx.age(drop.landed) > light.time() || drop.at.field_1351 < this.eye.field_1351 - 60.0);

      for (Drop drop : this.drops) {
         if (drop.landed == 0L) {
            class_243 next = drop.at.method_1019(drop.speed.method_1021(delta));
            double floor = drop.speed.field_1351 < 0.0 ? floor(new class_243(next.field_1352, drop.at.field_1351, next.field_1350)) : -1.0E9;
            drop.speed = drop.speed.method_1031(0.0, -13.0 * delta, 0.0);
            if (next.field_1351 <= floor && floor < drop.at.field_1351) {
               drop.landed = System.nanoTime();
               // Each a hair higher than the last, or they would flicker where they overlap.
               drop.at = new class_243(next.field_1352, floor + 0.012 + 0.012 * Vfx.hash((long)(drop.angle * 1.0E6)), next.field_1350);
            } else {
               drop.at = next;
            }

            Vfx.billboard(this.painted(Vfx.SOFT), this.view(drop.at), drop.size * 0.42F * light.size(), 0.0F, Vfx.paint(light.tint(), 1.0F, drop.angle));
         } else {
            double age = Vfx.age(drop.landed);
            float half = drop.size * 2.1F * light.size() * (0.35F + 0.65F * Vfx.easeOut(age / 0.18));
            float alpha = 1.0F - Vfx.smooth(light.time() * 0.7, light.time(), age);
            this.lay(this.painted(BLOB), drop.at, half, drop.angle, Vfx.paint(light.tint(), alpha * 0.92F, drop.angle));
         }
      }
   }

   /** A picture lying on the ground. */
   private void lay(class_4588 out, class_243 at, float half, float angle, int tint) {
      double c = Math.cos(angle) * half;
      double s = Math.sin(angle) * half;
      Vector3f[] corners = {
         this.view(at.field_1352 - c + s, at.field_1351, at.field_1350 - s - c), this.view(at.field_1352 + c + s, at.field_1351, at.field_1350 + s - c),
         this.view(at.field_1352 + c - s, at.field_1351, at.field_1350 + s + c), this.view(at.field_1352 - c - s, at.field_1351, at.field_1350 - s + c)
      };
      this.flat(out, corners, new float[]{0, 1, 1, 1, 1, 0, 0, 0}, new int[]{tint, tint, tint, tint});
   }

   private void stars(float delta) {
      Light light = this.on(Light.Kind.CRITICAL);
      if (light == null) {
         this.stars.clear();
         return;
      }

      this.stars.removeIf(star -> Vfx.age(star.born) > light.time());

      for (Star star : this.stars) {
         double t = Vfx.age(star.born) / light.time();
         star.at = star.at.method_1019(star.speed.method_1021(delta));
         star.speed = star.speed.method_1021(Math.exp(-3.2 * delta)).method_1031(0.0, -1.6 * delta, 0.0);
         float shine = Vfx.smooth(0.0, 0.08, t) * (1.0F - Vfx.smooth(0.4, 1.0, t));
         Vfx.billboard(this.added(Vfx.GLINT), this.view(star.at), star.size * (0.7F + 0.6F * shine), (float)(t * 1.2 + star.size * 40.0F), Vfx.light(light.tint(), shine, star.size * 5.0F));
      }
   }

   private void pillars() {
      Light light = this.on(Light.Kind.PILLAR);
      if (light == null) {
         this.pillars.clear();
         return;
      }

      this.pillars.removeIf(pillar -> Vfx.age(pillar.born()) > light.time());

      for (Pillar pillar : this.pillars) {
         double t = Vfx.age(pillar.born()) / light.time();
         double tall = 26.0 * Vfx.easeOut(t / 0.25);
         float fade = 1.0F - Vfx.smooth(0.55, 1.0, t);
         float thin = 1.0F - 0.75F * Vfx.smooth(0.6, 1.0, t);
         List<Vector3f> points = new ArrayList<>();

         for (int i = 0; i <= 14; i++) {
            points.add(this.view(pillar.at().method_1031(0.0, tall * i / 14.0, 0.0)));
         }

         Along rise = x -> fade * Math.pow(1.0 - x, 0.8) * Math.min(1.0, 0.25 + x * 14.0) * 0.85;
         this.line(light, points, 0.32F * light.size() * thin, rise, x -> x * 0.5);
         this.annulus(light, pillar.at().method_1031(0.0, 0.04, 0.0), EAST, SOUTH, light.size() * (0.5 + 0.9 * Vfx.easeOut(t)), 0.05, turn -> fade * 0.8F, t);

         for (int i = 0; i < 14; i++) {
            double life = (this.now * (0.35 + 0.3 * Vfx.hash(i)) + Vfx.hash(i + 40L)) % 1.0;
            double a = TURN * (Vfx.hash(i + 9L) + life * 0.6);
            double r = light.size() * (0.35 + 0.4 * Vfx.hash(i + 17L));
            this.dot(light, this.view(pillar.at().method_1031(Math.cos(a) * r, life * 4.5, Math.sin(a) * r)), 0.045F, fade * (float)Math.sin(life * Math.PI), life);
         }
      }
   }

   /** Round rings that always face the viewer, with a shine on them, that burst into drops. */
   private void bubbles() {
      Light light = this.on(Light.Kind.BUBBLES);
      if (light == null) {
         this.bubbles.clear();
         return;
      }

      this.bubbles.removeIf(bubble -> Vfx.age(bubble.born()) > light.time() + 0.35F);

      for (Bubble bubble : this.bubbles) {
         double age = Vfx.age(bubble.born());
         double t = age / light.time();
         Vector3f middle = this.view(bubble.at().method_1031(0.06 * Math.sin(age * 2.0 + bubble.drift()), 0.35 * age, 0.06 * Math.cos(age * 2.0 + bubble.drift())));
         if (middle.z > -0.3F) {
            continue;
         }

         Vector3f[] axes = facing(middle);
         double r = 0.42 * light.size() * bubble.size() * (0.25 + 0.75 * Vfx.easeOut(t / 0.35));
         double phase = bubble.drift();
         if (t < 1.0) {
            float shine = Vfx.smooth(0.0, 0.08, t);
            // It wobbles, more at first.
            double wobble = 0.07 * Math.exp(-2.5 * t) + 0.015;
            List<Vector3f> edge = new ArrayList<>(33);

            for (int i = 0; i <= 32; i++) {
               double a = TURN * i / 32.0;
               double wide = r * (1.0 + wobble * Math.sin(2.0 * a + age * 9.0));
               edge.add(on(axes, Math.cos(a) * wide, Math.sin(a) * wide));
            }

            Vfx.billboard(this.added(Vfx.GLOW), middle, (float)(r * 1.5), 0.0F, Vfx.light(light.tint(), shine * (0.10F + 0.22F * light.glow()), phase));
            this.ribbon(this.painted(Vfx.SOFT), edge, 0.030 * light.size(), k -> shine * (0.55 + 0.40 * Math.sin(k * TURN + phase)), k -> phase + k * 0.8, light.tint(), false);
            List<Vector3f> gleam = new ArrayList<>(8);

            for (int i = 0; i <= 7; i++) {
               double a = 1.95 + 0.85 * i / 7.0;
               gleam.add(on(axes, Math.cos(a) * r * 0.74, Math.sin(a) * r * 0.74));
            }

            this.ribbon(this.painted(Vfx.SOFT), gleam, 0.032 * light.size(), k -> shine * 0.95 * Math.sin(Math.PI * k), k -> 0.0, Light.Tint.White, false);
         } else {
            double out = (age - light.time()) / 0.35;
            float left = 1.0F - (float)out;

            for (int i = 0; i < 12; i++) {
               double a = TURN * (i + Vfx.hash(i + 3L) * 0.6) / 12.0;
               double away = r * (1.0 + 0.55 * Vfx.easeOut(out) * (0.6 + 0.8 * Vfx.hash(i + 11L)));
               this.dot(light, on(axes, Math.cos(a) * away, Math.sin(a) * away - 0.12 * out * out), 0.028F * light.size() * (0.4F + 0.6F * left), left, phase + i / 12.0);
            }
         }
      }
   }

   /** Two rings that run up around somebody and a fountain of sparks. */
   private void totems() {
      Light light = this.on(Light.Kind.TOTEM);
      if (light == null) {
         this.totems.clear();
         return;
      }

      this.totems.removeIf(totem -> Vfx.age(totem.born()) > light.time());

      for (Pillar totem : this.totems) {
         double t = Vfx.age(totem.born()) / light.time();
         float fade = 1.0F - Vfx.smooth(0.5, 1.0, t);
         float size = light.size();

         for (int i = 0; i < 2; i++) {
            double late = Math.max(0.0, Math.min(1.0, (t - i * 0.12) / 0.7));
            float soft = (float)Math.sin(Math.PI * Math.sqrt(late));
            this.annulus(light, totem.at().method_1031(0.0, 0.1 + 2.1 * late, 0.0), EAST, SOUTH, size * (0.45 + 0.75 * Vfx.easeOut(late)), 0.045, turn -> soft * 0.9F, i * 0.3 + t);
         }

         long seed = totem.born() >> 10;
         class_4588 out = this.added(Vfx.GLINT);

         for (int i = 0; i < 44; i++) {
            double a = TURN * Vfx.hash(seed + i * 7L);
            double fast = 0.5 + 0.9 * Vfx.hash(seed + i * 11L);
            double away = size * 1.5 * fast * Vfx.easeOut(t);
            double up = 1.0 + size * (3.6 * fast * t - 3.4 * t * t) + 0.7 * Vfx.hash(seed + i * 13L);
            float blink = 0.6F + 0.4F * (float)Math.sin(t * 40.0 + i * 1.9);
            Vfx.billboard(
               out, this.view(totem.at().method_1031(Math.cos(a + t) * away, up, Math.sin(a + t) * away)), (float)(0.10 + 0.13 * Vfx.hash(seed + i * 17L)) * size, (float)(t * 2.0 + i),
               Vfx.light(light.tint(), fade * blink, i / 44.0)
            );
         }
      }
   }

   private void flashes() {
      Light light = this.on(Light.Kind.BLOCKS);
      if (light == null) {
         this.flashes.clear();
         return;
      }

      this.flashes.removeIf(flash -> Vfx.age(flash.born()) > light.time() * (flash.broken() ? 2.0F : 1.0F));

      for (Flash flash : this.flashes) {
         double t = Vfx.age(flash.born()) / (light.time() * (flash.broken() ? 2.0F : 1.0F));
         double[] b = flash.box();
         if (flash.broken()) {
            class_243 middle = new class_243((b[0] + b[3]) / 2.0, b[1] + 0.05, (b[2] + b[5]) / 2.0);
            float fade = 1.0F - (float)t;
            this.annulus(light, middle, EAST, SOUTH, 0.2 + 1.0 * Vfx.easeOut(t), 0.04, turn -> fade * 0.85F, t);
            continue;
         }

         double grow = 0.004;
         Vector3f[] c = new Vector3f[8];

         for (int i = 0; i < 8; i++) {
            c[i] = this.view(
               (i & 1) == 0 ? b[0] - grow : b[3] + grow, (i & 2) == 0 ? b[1] - grow : b[4] + grow, (i & 4) == 0 ? b[2] - grow : b[5] + grow
            );
         }

         float fade = (float)Math.pow(1.0 - t, 2.0);
         int tint = Vfx.light(light.tint(), fade * (0.12F + 0.35F * light.glow()), t);
         class_4588 out = this.added(Vfx.WHITE);

         for (int[] face : new int[][]{{0, 1, 3, 2}, {5, 4, 6, 7}, {4, 0, 2, 6}, {1, 5, 7, 3}, {2, 3, 7, 6}, {4, 5, 1, 0}}) {
            Vector3f[] corners = {c[face[0]], c[face[1]], c[face[2]], c[face[3]]};
            Vector3f normal = new Vector3f(corners[1]).sub(corners[0]).cross(new Vector3f(corners[2]).sub(corners[0]));
            Vector3f middle = new Vector3f(corners[0]).add(corners[2]).mul(0.5F);
            Vector3f centre = new Vector3f(c[0]).add(c[7]).mul(0.5F);
            // Only the sides that face the viewer
            if (new Vector3f(middle).sub(centre).dot(middle) < 0.0F && normal.lengthSquared() > 0.0F) {
               this.flat(out, corners, null, new int[]{tint, tint, tint, tint});
            }
         }
      }
   }

   private void target(float partial, float delta) {
      Light light = this.on(Light.Kind.TARGET);
      class_1297 entity = light == null || this.target < 0 ? null : FrTlean.mc.field_1687.method_8469(this.target);
      boolean wanted = entity instanceof class_1309 living && !living.method_29504() && living.method_6032() > 0.0F && Vfx.age(this.targetAt) < light.time();
      this.targetShown += ((wanted ? 1.0F : 0.0F) - this.targetShown) * (1.0F - (float)Math.exp(-9.0F * delta));
      if (entity == null || this.targetShown < 0.02F) {
         if (!wanted) {
            this.targetShown = 0.0F;
         }

         return;
      }

      float shown = this.targetShown;
      class_243 at = entity.method_30950(partial);
      double tall = entity.method_17682();
      this.marker(light, at, tall, (entity.method_17681() * 0.5 + 0.35) * light.size() * (1.35 - 0.35 * shown), shown);
   }

   /** How much is left of a light so close to the eyes: what flies right past them would cover the whole view. */
   private static float clear(Vector3f spot) {
      float far = Math.max(0.0F, Math.min(1.0F, (spot.length() - 0.8F) / 1.7F));
      return far * far * (3.0F - 2.0F * far);
   }

   private void marker(Light light, class_243 at, double tall, double wide, float shown) {
      Light.Marker style = light.style();
      switch (style) {
         case Ring -> {
            // It sweeps up and down, and leaves a curtain of light on the side it comes from.
            double sweep = 0.5 - 0.5 * Math.cos(this.now * 2.2);
            double speed = Math.sin(this.now * 2.2);
            class_243 ring = at.method_1031(0.0, tall * sweep, 0.0);
            this.annulus(light, ring, EAST, SOUTH, wide, 0.035, turn -> shown, this.now * 0.2);
            this.wall(light, ring, wide, -speed * 0.55, shown * 0.55F);
         }
         case Orbit -> {
            for (int i = 0; i < 3; i++) {
               this.comet(light, at, wide, tall, i, shown, 2.6);
            }
         }
         case Souls -> {
            // Three round lights on crossing paths, each with a long tail that thins out.
            class_4588 out = this.added(Vfx.GLOW);

            for (int i = 0; i < 3; i++) {
               for (int k = 0; k < 30; k++) {
                  double when = this.now * 3.1 - k * 0.055;
                  double a = when + TURN * i / 3.0;
                  double lift = tall * (0.5 + 0.36 * Math.sin(when * 0.83 + i * TURN / 3.0));
                  float left = 1.0F - k / 30.0F;
                  Vector3f spot = this.view(at.method_1031(Math.cos(a) * wide, lift, Math.sin(a) * wide));
                  Vfx.billboard(out, spot, (float)(0.03 + 0.11 * left) * light.size(), 0.0F, Vfx.light(light.tint(), shown * clear(spot) * left * left * 0.24F, i / 3.0 + k * 0.012));
               }

               double a = this.now * 3.1 + TURN * i / 3.0;
               Vector3f head = this.view(at.method_1031(Math.cos(a) * wide, tall * (0.5 + 0.36 * Math.sin(this.now * 3.1 * 0.83 + i * TURN / 3.0)), Math.sin(a) * wide));
               Vfx.billboard(out, head, 0.07F * light.size(), 0.0F, Vfx.light(shown * clear(head)));
            }
         }
         case Helix -> {
            for (int thread = 0; thread < 2; thread++) {
               List<Vector3f> points = new ArrayList<>();
               double turned = this.now * 2.4 + thread * Math.PI;

               for (int i = 0; i <= 40; i++) {
                  double t = i / 40.0;
                  points.add(this.view(at.method_1031(Math.cos(turned + t * TURN) * wide, tall * t, Math.sin(turned + t * TURN) * wide)));
               }

               this.line(light, points, 0.035, t -> shown * Math.sin(Math.PI * t), t -> t);
            }
         }
         case Crystals -> {
            for (int i = 0; i < 6; i++) {
               double a = this.now * 1.3 + TURN * i / 6.0;
               class_243 spot = at.method_1031(Math.cos(a) * wide, tall * (0.5 + 0.32 * Math.sin(this.now * 1.7 + i * 2.1)), Math.sin(a) * wide);
               this.crystal(light, spot, 0.085, this.now * 2.0 + i, shown, i / 6.0);
            }
         }
         case Brackets -> {
            Vector3f middle = this.view(at.method_1031(0.0, tall * 0.5, 0.0));
            if (middle.z < -0.4F) {
               double turn = Math.sin(this.now * 1.6) * 0.35;
               double r = Math.max(wide, tall * 0.42 * light.size()) * (1.0 + 0.05 * Math.sin(this.now * 3.2));
               Vector3f right = new Vector3f(0.0F, 1.0F, 0.0F).cross(new Vector3f(middle).negate()).normalize();
               Vector3f up = new Vector3f(middle).negate().cross(right).normalize();
               Vector3f front = new Vector3f(middle).mul(1.0F - 0.5F / middle.length());

               for (int i = 0; i < 4; i++) {
                  double a = turn + Math.PI / 4.0 + i * Math.PI / 2.0;
                  List<Vector3f> points = new ArrayList<>();

                  for (int k = -1; k <= 1; k++) {
                     // Two arms that meet in the corner
                     double x = Math.cos(a) * r - (k == 0 ? 0.0 : Math.cos(a + k * Math.PI / 4.0) * r * 0.35);
                     double y = Math.sin(a) * r - (k == 0 ? 0.0 : Math.sin(a + k * Math.PI / 4.0) * r * 0.35);
                     points.add(new Vector3f(front).add(new Vector3f(right).mul((float)x)).add(new Vector3f(up).mul((float)y)));
                  }

                  double phase = i / 4.0;
                  this.line(light, points, 0.03, t -> shown, t -> phase);
               }
            }
         }
         case Triangle -> {
            // Like the brackets, with three corners.
            this.corners(light, at, tall, wide, shown, 3, Math.PI / 3.0, 0.42, Math.sin(this.now * 1.6) * 0.35 + Math.PI / 2.0);
         }
         case Star -> {
            // Two triangles that turn against each other.
            this.corners(light, at, tall, wide, shown, 3, Math.PI / 3.0, 1.0, this.now * 0.7);
            this.corners(light, at, tall, wide, shown, 3, Math.PI / 3.0, 1.0, Math.PI - this.now * 0.7);
         }
         case Scan -> {
            // Rings run up one after the other.
            for (int i = 0; i < 4; i++) {
               double life = (this.now * 0.55 + i / 4.0) % 1.0;
               float shine = shown * (float)Math.sin(Math.PI * life);
               double phase = i / 4.0;
               this.annulus(light, at.method_1031(0.0, tall * life, 0.0), EAST, SOUTH, wide * (0.85 + 0.15 * Math.sin(Math.PI * life)), 0.022, turn -> shine, phase);
            }
         }
         case Cage -> {
            // The corners of a box around him.
            double turned = this.now * 0.5;
            double r = wide * 0.92;

            for (int i = 0; i < 4; i++) {
               double a = turned + i * Math.PI / 2.0;
               double phase = i / 4.0;

               for (int end = 0; end < 2; end++) {
                  double y = end == 0 ? 0.02 : tall + 0.08;
                  double up = (end == 0 ? 1.0 : -1.0) * tall * 0.22;
                  class_243 corner = at.method_1031(Math.cos(a) * r, y, Math.sin(a) * r);
                  class_243 before = at.method_1031(Math.cos(a - Math.PI / 2.0) * r, y, Math.sin(a - Math.PI / 2.0) * r);
                  class_243 after = at.method_1031(Math.cos(a + Math.PI / 2.0) * r, y, Math.sin(a + Math.PI / 2.0) * r);
                  this.line(light, List.of(this.view(corner.method_35590(before, 0.26)), this.view(corner), this.view(corner.method_35590(after, 0.26))), 0.024, t -> shown, t -> phase);
                  this.line(light, List.of(this.view(corner), this.view(corner.method_1031(0.0, up, 0.0))), 0.024, t -> shown, t -> phase);
               }
            }
         }
         case Arrows -> {
            // Three arrow heads that point at him from around and breathe in and out.
            Vector3f middle = this.view(at.method_1031(0.0, tall * 0.5, 0.0));
            if (middle.z < -0.4F) {
               Vector3f[] axes = facing(middle);
               double r = Math.max(wide, tall * 0.42 * light.size()) * (1.12 + 0.14 * Math.sin(this.now * 4.0));
               double head = r * 0.30;

               for (int i = 0; i < 3; i++) {
                  double a = this.now * 0.9 + TURN * i / 3.0;
                  double phase = i / 3.0;
                  List<Vector3f> points = new ArrayList<>();

                  for (int k = -1; k <= 1; k++) {
                     double away = r + (k == 0 ? 0.0 : head * 0.8);
                     double aside = k * head * 0.75;
                     points.add(on(axes, Math.cos(a) * away - Math.sin(a) * aside, Math.sin(a) * away + Math.cos(a) * aside));
                  }

                  this.line(light, points, 0.034, t -> shown, t -> phase);
               }
            }
         }
      }
   }

   /** Right, up and a place a little in front of somebody, as the viewer sees him. */
   private static Vector3f[] facing(Vector3f middle) {
      Vector3f right = new Vector3f(0.0F, 1.0F, 0.0F).cross(new Vector3f(middle).negate()).normalize();
      Vector3f up = new Vector3f(middle).negate().cross(right).normalize();
      return new Vector3f[]{right, up, new Vector3f(middle)};
   }

   private static Vector3f on(Vector3f[] axes, double x, double y) {
      return new Vector3f(axes[2]).add(new Vector3f(axes[0]).mul((float)x)).add(new Vector3f(axes[1]).mul((float)y));
   }

   /**
    * The corners of a shape that faces the viewer.
    *
    * @param half half the angle in a corner, part how much of each side is drawn; 1 closes the shape
    */
   private void corners(Light light, class_243 at, double tall, double wide, float shown, int count, double inside, double part, double turn) {
      Vector3f middle = this.view(at.method_1031(0.0, tall * 0.5, 0.0));
      if (middle.z >= -0.4F) {
         return;
      }

      // Nearer to the viewer and as much smaller: it looks the same, but no head or chestplate can stick through it.
      double near = 1.0 - Math.min(0.5, (0.6 + 0.9 * wide) / middle.length());
      middle.mul((float)near);
      Vector3f[] axes = facing(middle);
      // A triangle needs more room than a square around the same body.
      double r = near * Math.max(wide, tall * 0.42 * light.size()) * 1.35 * (1.0 + 0.05 * Math.sin(this.now * 3.2));
      double side = 2.0 * r * Math.sin(Math.PI / count) * part / 2.0;

      for (int i = 0; i < count; i++) {
         double a = turn + TURN * i / count;
         double x = Math.cos(a) * r;
         double y = Math.sin(a) * r;
         List<Vector3f> points = new ArrayList<>();

         for (int k = -1; k <= 1; k++) {
            double back = a + Math.PI + k * inside / 2.0;
            points.add(k == 0 ? on(axes, x, y) : on(axes, x + Math.cos(back) * side, y + Math.sin(back) * side));
         }

         double phase = (double)i / count;
         this.line(light, points, 0.03 * near, t -> shown, t -> phase);
      }
   }

   /** A light that circles somebody and draws a fading tail. */
   private void comet(Light light, class_243 at, double wide, double tall, int index, float shown, double speed) {
      List<Vector3f> points = new ArrayList<>();

      for (int i = 0; i <= 22; i++) {
         double then = this.now - (22 - i) * 0.028;
         double a = then * speed + TURN * index / 3.0;
         double y = tall * (0.5 + 0.34 * Math.sin(then * speed * 0.61 + index * 2.1));
         points.add(this.view(at.method_1031(Math.cos(a) * wide, y, Math.sin(a) * wide)));
      }

      double phase = index / 3.0;
      this.line(light, points, 0.035, t -> shown * t * t * 0.9, t -> phase);
      this.dot(light, points.get(points.size() - 1), 0.095F, shown, phase);
   }

   private void crystal(Light light, class_243 at, double half, double turn, float strength, double phase) {
      Vector3f top = this.view(at.method_1031(0.0, half * 2.0, 0.0));
      Vector3f low = this.view(at.method_1031(0.0, -half * 2.0, 0.0));
      class_4588 out = this.painted(Vfx.WHITE);

      for (int i = 0; i < 4; i++) {
         double a = turn + i * Math.PI / 2.0;
         double b = a + Math.PI / 2.0;
         Vector3f p = this.view(at.method_1031(Math.cos(a) * half, 0.0, Math.sin(a) * half));
         Vector3f q = this.view(at.method_1031(Math.cos(b) * half, 0.0, Math.sin(b) * half));
         int bright = Vfx.paint(light.tint(), strength * (0.55F + 0.12F * i), phase);
         this.flat(out, new Vector3f[]{p, q, top, new Vector3f(top)}, null, new int[]{bright, bright, bright, bright});
         this.flat(out, new Vector3f[]{q, p, low, new Vector3f(low)}, null, new int[]{bright, bright, bright, bright});
      }

      if (light.glow() > 0.0F) {
         Vfx.billboard(this.added(Vfx.GLOW), this.view(at), (float)half * 5.0F, 0.0F, Vfx.light(light.tint(), strength * light.glow() * 0.5F, phase));
      }
   }

   private void aura(Light light, class_243 me) {
      double reach = 0.75 * light.size();
      double time = this.now * light.time();
      Light.Aura style = light.style();
      switch (style) {
         case Orbit -> {
            double kept = this.now;
            this.now = time;

            for (int i = 0; i < 3; i++) {
               this.comet(light, me, reach, 1.8, i, 0.95F, 2.0);
            }

            this.now = kept;
         }
         case Fireflies -> {
            for (int i = 0; i < 26; i++) {
               double a = TURN * Vfx.hash(i) + time * (0.25 + 0.35 * Vfx.hash(i + 50L));
               double r = reach * (0.7 + 0.7 * Vfx.hash(i + 90L)) + 0.12 * Math.sin(time * 1.3 + i);
               double y = 0.1 + 1.9 * Vfx.hash(i + 130L) + 0.18 * Math.sin(time * 0.9 + i * 1.7);
               float shine = 0.25F + 0.75F * (float)Math.pow(0.5 + 0.5 * Math.sin(time * 1.6 + i * 2.3), 2.0);
               this.dot(light, this.view(me.method_1031(Math.cos(a) * r, y, Math.sin(a) * r)), 0.032F, shine, i / 26.0);
            }
         }
         case Constellation -> {
            Vector3f[] stars = new Vector3f[11];

            for (int i = 0; i < stars.length; i++) {
               double a = TURN * i / stars.length + time * 0.35;
               double r = reach * (1.0 + 0.25 * Math.sin(i * 2.7));
               stars[i] = this.view(me.method_1031(Math.cos(a) * r, 1.0 + 0.45 * Math.sin(i * 2.399), Math.sin(a) * r));
               this.dot(light, stars[i], 0.045F, 0.75F + 0.25F * (float)Math.sin(time * 2.0 + i * 1.9), i / 11.0);
            }

            for (int i = 0; i < stars.length; i++) {
               double phase = i / 11.0;
               this.line(light, List.of(stars[i], stars[(i + 1) % stars.length]), 0.010, t -> 0.45, t -> phase);
            }
         }
         case Rising -> {
            for (int i = 0; i < 5; i++) {
               double life = (time * 0.32 + i / 5.0) % 1.0;
               List<Vector3f> points = new ArrayList<>();

               for (int k = 0; k <= 18; k++) {
                  double at = life - (18 - k) * 0.012;
                  double a = TURN * (i / 5.0 + at * 1.4);
                  double r = reach * (1.0 - 0.45 * Math.max(0.0, at));
                  points.add(this.view(me.method_1031(Math.cos(a) * r, at * 2.7, Math.sin(a) * r)));
               }

               float shine = (float)Math.sin(Math.PI * life);
               double phase = i / 5.0;
               this.line(light, points, 0.024, t -> shine * t, t -> phase);
            }
         }
      }
   }

   private void halo(Light light, float yawDegrees, float pitchDegrees, double height, class_243 me) {
      double sway = light.flag() ? Math.sin(this.now * 1.5) * 0.035 : 0.0;
      double yaw = Math.toRadians(yawDegrees);
      double pitch = Math.toRadians(Math.max(-60.0F, Math.min(60.0F, pitchDegrees))) + (light.flag() ? Math.sin(this.now * 1.1) * 0.05 : 0.0);
      class_243 forward = new class_243(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
      class_243 right = new class_243(-Math.cos(yaw), 0.0, -Math.sin(yaw));
      class_243 up = new class_243(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));
      // It turns with the head, about the neck.
      class_243 neck = me.method_1031(0.0, height - 0.42, 0.0);
      class_243 at = neck.method_1019(up.method_1021(0.55 + light.time() * 0.6 + sway));
      double r = 0.30 * light.size();
      Light.Halo style = light.style();
      switch (style) {
         case Ring -> this.annulus(light, at, right, forward, r, 0.028, turn -> 0.95F, this.now * 0.15);
         case Double -> {
            this.annulus(light, at, right, forward, r * 0.8, 0.020, turn -> 0.95F, 0.0);
            this.annulus(light, at, right, forward, r * 1.25, 0.020, turn -> 0.9F * Vfx.smooth(-0.35, 0.1, Math.cos((turn + this.now * 0.12) * TURN * 4.0)), 0.3);
         }
         case Crown -> {
            this.annulus(light, at, right, forward, r, 0.018, turn -> 0.95F, 0.0);

            for (int i = 0; i < 12; i++) {
               double a = TURN * i / 12.0;
               class_243 foot = at.method_1019(right.method_1021(Math.cos(a) * r)).method_1019(forward.method_1021(Math.sin(a) * r));
               double tall = (i % 3 == 0 ? 0.20 : 0.11) * light.size() * (1.0 + 0.25 * Math.sin(this.now * 3.0 - i * TURN / 12.0));
               double phase = i / 12.0;
               this.line(light, List.of(this.view(foot), this.view(foot.method_1019(up.method_1021(tall)))), 0.018, t -> 0.95 * (1.0 - 0.8 * t), t -> phase);
            }
         }
         case Stars -> {
            for (int i = 0; i < 16; i++) {
               double a = TURN * i / 16.0 + this.now * 0.5;
               double wide = r * (1.0 + 0.10 * Math.sin(i * 2.4));
               class_243 spot = at.method_1019(right.method_1021(Math.cos(a) * wide)).method_1019(forward.method_1021(Math.sin(a) * wide)).method_1019(up.method_1021(0.03 * Math.sin(i * 1.7)));
               float shine = 0.45F + 0.55F * (float)Math.pow(0.5 + 0.5 * Math.sin(this.now * 2.6 + i * 2.1), 2.0);
               Vfx.billboard(this.added(Vfx.GLINT), this.view(spot), 0.085F, i, Vfx.light(light.tint(), shine, i / 16.0));
               this.dot(light, this.view(spot), 0.018F, shine, i / 16.0);
            }
         }
         case Eclipse -> {
            this.annulus(light, at, right, forward, r * 1.06, 0.045, turn -> 0.55F + 0.4F * (float)Math.pow(0.5 + 0.5 * Math.cos((turn - this.now * 0.18) * TURN), 3.0), 0.0);
            this.barrier();

            this.dark(at.method_1019(up.method_1021(0.004)), right, forward, r);
            this.barrier();
         }
         case Broken -> {
            for (int i = 0; i < 5; i++) {
               int piece = i;
               double drift = 0.035 + 0.02 * Math.sin(this.now * 1.2 + i * 1.9);
               double a = TURN * (i + 0.5) / 5.0;
               class_243 moved = at.method_1019(right.method_1021(Math.cos(a) * drift)).method_1019(forward.method_1021(Math.sin(a) * drift)).method_1019(up.method_1021(0.03 * Math.sin(this.now + i * 2.6)));
               this.annulus(light, moved, right, forward, r, 0.026, turn -> turn * 5.0 >= piece + 0.08 && turn * 5.0 <= piece + 0.92 ? 0.95F : 0.0F, 0.0);
            }
         }
      }
   }

   private static class_243 mix(class_243 at, class_243 out, double a, class_243 up, double b, class_243 back, double c) {
      return at.method_1019(out.method_1021(a)).method_1019(up.method_1021(b)).method_1019(back.method_1021(c));
   }

   private void hat(Light light, float yawDegrees, float pitchDegrees, double height, class_243 me) {
      double yaw = Math.toRadians(yawDegrees);
      double pitch = Math.toRadians(Math.max(-60.0F, Math.min(60.0F, pitchDegrees)));
      class_243 forward = new class_243(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
      class_243 right = new class_243(-Math.cos(yaw), 0.0, -Math.sin(yaw));
      class_243 up = new class_243(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));
      class_243 brim = me.method_1031(0.0, height - 0.42, 0.0).method_1019(up.method_1021(0.50));
      class_243 top = brim.method_1019(up.method_1021(light.time() + 0.08));
      double r = 0.62 * light.size();
      Vector3f tip = this.view(top);
      class_4588 out = this.painted(Vfx.WHITE);
      int parts = 48;

      for (int i = 0; i < parts; i++) {
         double a = TURN * i / parts;
         double b = TURN * (i + 1) / parts;
         double turn = this.now * 0.1;
         Vector3f left = this.view(mix(brim, right, Math.cos(a) * r, forward, Math.sin(a) * r, up, 0.0));
         Vector3f next = this.view(mix(brim, right, Math.cos(b) * r, forward, Math.sin(b) * r, up, 0.0));
         int low = Vfx.paint(light.tint(), 0.34F, (double)i / parts + turn);
         int after = Vfx.paint(light.tint(), 0.34F, (i + 1.0) / parts + turn);
         int high = Vfx.paint(light.tint(), 0.75F, (double)i / parts + turn);
         this.flat(out, new Vector3f[]{left, next, tip, tip}, new float[]{0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F}, new int[]{low, after, high, high});
      }

      this.annulus(light, brim, right, forward, r, 0.018, turn -> 0.95F, this.now * 0.1);
   }

   private void dark(class_243 at, class_243 u, class_243 v, double radius) {
      class_4588 out = this.painted(Vfx.WHITE);
      int parts = 32;
      Vector3f middle = this.view(at);

      for (int i = 0; i < parts; i++) {
         double a = TURN * i / parts;
         double b = TURN * (i + 1) / parts;
         Vector3f p = this.view(at.method_1019(u.method_1021(Math.cos(a) * radius)).method_1019(v.method_1021(Math.sin(a) * radius)));
         Vector3f q = this.view(at.method_1019(u.method_1021(Math.cos(b) * radius)).method_1019(v.method_1021(Math.sin(b) * radius)));
         this.flat(out, new Vector3f[]{middle, p, q, new Vector3f(q)}, null, new int[]{0xE0000000, 0xE0000000, 0xE0000000, 0xE0000000});
      }
   }

   /** The air around the viewer is a room that repeats: whatever leaves it on one side comes back on the other. */
   private void particles() {
      Light light = this.on(Light.Kind.PARTICLES);
      if (light == null) {
         return;
      }

      Light.Drift style = light.style();
      double time = this.now * light.time();
      class_243 middle = this.middle == null ? this.eye : this.middle;
      class_243 away = middle.method_1020(this.eye);
      class_2960 picture = style == Light.Drift.Snow ? FLAKE : style == Light.Drift.Petals ? PETAL : style == Light.Drift.Hearts ? heart() : null;
      class_4588 out = picture != null ? this.painted(picture) : this.added(style == Light.Drift.Glints ? Vfx.GLINT : style == Light.Drift.Shapes ? Vfx.SOFT : Vfx.GLOW);
      boolean links = style == Light.Drift.Links;
      // Every dot looks at every other one, so there are never more than a hundred.
      int count = Math.round(light.size());
      count = links ? Math.min(100, count) : count;
      Vector3f[] dots = links ? new Vector3f[count] : null;
      float[] shines = links ? new float[count] : null;

      for (int i = 0; i < count; i++) {
         double fall = style == Light.Drift.Snow ? -0.9 : style == Light.Drift.Petals ? -0.7 : style == Light.Drift.Hearts ? 0.35 : 0.10;
         double x = Vfx.hash(i * 3L + 1L) * this.room + 0.7 * Math.sin(time * 0.6 + i) + (picture != null ? time * 0.35 : 0.0);
         double y = Vfx.hash(i * 3L + 2L) * this.room + time * fall * (0.7 + 0.6 * Vfx.hash(i + 900L));
         double z = Vfx.hash(i * 3L + 3L) * this.room + 0.7 * Math.cos(time * 0.5 + i * 1.3);
         double dx = this.wrap(x - middle.field_1352);
         double dy = this.wrap(y - middle.field_1351);
         double dz = this.wrap(z - middle.field_1350);
         double far = Math.sqrt(dx * dx + dy * dy + dz * dz);
         float near = (this.middle == null ? Vfx.smooth(1.2, 2.6, far) : 1.0F) * (1.0F - Vfx.smooth(this.room * 0.36, this.room * 0.5, far));
         if (near < 0.12F) {
            continue;
         }

         Vector3f at = this.camera.transformDirection(new Vector3f((float)(dx + away.field_1352), (float)(dy + away.field_1351), (float)(dz + away.field_1350)));
         float blink = (float)Math.pow(0.5 + 0.5 * Math.sin(time * 1.4 + i * 2.1), 2.0);
         float size = 0.6F + 0.8F * (float)Vfx.hash(i + 300L);
         if (links) {
            dots[i] = at;
            shines[i] = near;
            Vfx.billboard(out, at, 0.10F * size, 0.0F, Vfx.light(light.tint(), near, i * 0.13));
            continue;
         }

         if (style == Light.Drift.Shapes) {
            this.shape(light, out, at, i, time, near, 0.17F * size);
            continue;
         }

         if (style == Light.Drift.Hearts) {
            Vfx.billboard(out, at, 0.13F * size, (float)(0.35 * Math.sin(time * 1.1 + i)), Vfx.paint(light.tint(), near * 0.95F, i * 0.13));
            continue;
         }

         if (picture != null) {
            Vfx.billboard(out, at, (style == Light.Drift.Petals ? 0.085F : 0.06F) * size, (float)(time * (Vfx.hash(i + 60L) - 0.5) * 2.0 + i), Vfx.paint(light.tint(), near * 0.9F, i * 0.13));
         } else {
            Vfx.billboard(out, at, (style == Light.Drift.Glints ? 0.10F : 0.085F) * size, i, Vfx.light(light.tint(), near * (0.15F + 0.85F * blink), i * 0.13));
         }
      }

      if (links) {
         this.links(light, dots, shines);
      }
   }

   private static final float[][] CUBE = {{-1, -1, -1}, {1, -1, -1}, {1, -1, 1}, {-1, -1, 1}, {-1, 1, -1}, {1, 1, -1}, {1, 1, 1}, {-1, 1, 1}};
   private static final int[][] CUBE_EDGES = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
   private static final float[][] PYRAMID = {{-1.2F, -0.9F, -1.2F}, {1.2F, -0.9F, -1.2F}, {1.2F, -0.9F, 1.2F}, {-1.2F, -0.9F, 1.2F}, {0, 1.3F, 0}};
   private static final int[][] PYRAMID_EDGES = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {0, 4}, {1, 4}, {2, 4}, {3, 4}};

   /** The edges of a small cube or pyramid that tumbles. */
   private void shape(Light light, class_4588 out, Vector3f at, int index, double time, float strength, float half) {
      if (at.z > -0.3F) {
         return;
      }

      boolean cube = index % 2 == 0;
      Vector3f[] ends = new Vector3f[cube ? 8 : 5];
      float spin = (float)(time * (0.5 + 0.7 * Vfx.hash(index + 70L)) + index);

      for (int i = 0; i < ends.length; i++) {
         float[] from = cube ? CUBE[i] : PYRAMID[i];
         Vector3f end = new Vector3f(from[0], from[1], from[2]).mul(half).rotateX(spin * 0.7F).rotateY(spin);
         ends[i] = this.camera.transformDirection(end).add(at);
      }

      int tint = Vfx.light(light.tint(), strength * 0.9F, index * 0.13);

      for (int[] edge : cube ? CUBE_EDGES : PYRAMID_EDGES) {
         Vfx.beam(out, ends[edge[0]], ends[edge[1]], 1.8F, tint, tint);
      }
   }

   private static class_2960 heart;

   private static class_2960 heart() {
      if (heart == null) {
         java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(64, 64, java.awt.image.BufferedImage.TYPE_INT_ARGB);
         java.awt.Graphics2D g = image.createGraphics();
         g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
         java.awt.geom.Path2D.Float path = new java.awt.geom.Path2D.Float();
         path.moveTo(32.0, 56.0);
         path.curveTo(10.0, 41.0, 4.0, 29.0, 6.0, 20.0);
         path.curveTo(9.0, 7.0, 26.0, 5.0, 32.0, 17.0);
         path.curveTo(38.0, 5.0, 55.0, 7.0, 58.0, 20.0);
         path.curveTo(60.0, 29.0, 54.0, 41.0, 32.0, 56.0);
         g.setPaint(new java.awt.GradientPaint(0.0F, 8.0F, java.awt.Color.WHITE, 0.0F, 58.0F, new java.awt.Color(0xC8C0D0)));
         g.fill(path);
         g.dispose();
         heart = class_2960.method_60655("flipperv2", "drawn/heart");
         FrTlean.mc.method_1531().method_4616(heart, Draw.texture("heart", dev.lvstrng.FrTlean.gui.SoundCard.image(image, false), true));
      }

      return heart;
   }

   /** Thin lines between dots that are close to each other, three for each at most. */
   private void links(Light light, Vector3f[] dots, float[] shines) {
      class_4588 out = this.added(Vfx.SOFT);
      float reach = (float)this.room * 0.17F;

      for (int i = 0; i < dots.length; i++) {
         Vector3f a = dots[i];
         int lines = 0;

         for (int k = i + 1; a != null && k < dots.length && lines < 3; k++) {
            Vector3f b = dots[k];
            float far = b == null ? reach * reach : a.distanceSquared(b);
            if (far < reach * reach && a.z < -0.1F && b.z < -0.1F) {
               lines++;
               float bright = 0.55F * Math.min(shines[i], shines[k]) * (1.0F - (float)Math.sqrt(far) / reach);
               Vfx.beam(out, a, b, 1.6F, Vfx.light(light.tint(), bright, i * 0.13), Vfx.light(light.tint(), bright, k * 0.13));
            }
         }
      }
   }

   private double wrap(double at) {
      return at - Math.floor(at / this.room + 0.5) * this.room;
   }
}
