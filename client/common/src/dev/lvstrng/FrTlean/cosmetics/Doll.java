package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.boost.Shaders;
import dev.lvstrng.FrTlean.module.modules.cosmetics.Cosmetic;
import flipperv2.rt.Draw;
import flipperv2.rt.Mc;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.class_1011;
import net.minecraft.class_1268;
import net.minecraft.class_1297;
import net.minecraft.class_1306;
import net.minecraft.class_1309;
import net.minecraft.class_243;
import net.minecraft.class_2960;
import net.minecraft.class_4050;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_4608;
import net.minecraft.class_591;
import net.minecraft.class_630;
import net.minecraft.class_742;
import net.minecraft.class_4587.class_4665;
import org.joml.Matrix4f;

/** The doll in the game: reads what the player does, and draws her in the player's place, in the inventory and as the arm in front of the eyes. */
public final class Doll {
   private static final class_2960 TEXTURE = class_2960.method_60655("flipperv2", "textures/cosmetics/doll.png");
   private static final int LEVELS = 5;
   private static final DollPose.In IN = new DollPose.In();
   private static volatile boolean loading;
   private static DollMesh mesh;
   private static DollPose pose;
   private static boolean broken;
   private static double blinks;

   private Doll() {
   }

   public static boolean ready() {
      return mesh != null;
   }

   /** Only reads her when somebody wants her, and away from the game's own thread. */
   public static void load() {
      if (loading || mesh != null) {
         return;
      }

      loading = true;
      Thread reader = new Thread(() -> {
         try (InputStream shape = Doll.class.getResourceAsStream("/assets/flipperv2/cosmetics/doll.bin");
            InputStream picture = Doll.class.getResourceAsStream("/assets/flipperv2/textures/cosmetics/doll.png")) {
            DollMesh read = new DollMesh(shape);
            class_1011[] levels = levels(class_1011.method_4309(picture));
            FrTlean.mc.execute(() -> {
               try {
                  FrTlean.mc.method_1531().method_4616(TEXTURE, Draw.layered("doll", levels));
                  pose = new DollPose(read.pivots, read.parents);
                  mesh = read;
               } catch (Throwable e) {
                  // Silent
               }
            });
         } catch (IOException | RuntimeException e) {
            // Silent
         }
      }, "Render worker");
      reader.setDaemon(true);
      reader.start();
   }

   static class_1011[] levels(class_1011 image) {
      class_1011[] all = new class_1011[LEVELS];
      all[0] = image;

      for (int i = 1; i < LEVELS; i++) {
         class_1011 from = all[i - 1];
         int width = from.method_4307() / 2;
         int height = from.method_4323() / 2;
         class_1011 to = new class_1011(width, height, false);

         for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
               int a = Draw.pixel(from, x * 2, y * 2);
               int b = Draw.pixel(from, x * 2 + 1, y * 2);
               int c = Draw.pixel(from, x * 2, y * 2 + 1);
               int d = Draw.pixel(from, x * 2 + 1, y * 2 + 1);
               int out = 0;

               for (int shift = 0; shift < 32; shift += 8) {
                  out |= ((a >>> shift & 255) + (b >>> shift & 255) + (c >>> shift & 255) + (d >>> shift & 255) + 2) / 4 << shift;
               }

               Draw.pixel(to, x, y, out);
            }
         }

         all[i] = to;
      }

      return all;
   }

   /** Whether this one is drawn as the doll. */
   public static boolean is(Object player) {
      return player != null && mesh != null && !broken && (player == FrTlean.mc.field_1724 ? Cosmetic.on() : Looks.doll(player));
   }

   /** Asked by the game before it draws flames around somebody: porcelain does not burn. */
   public static boolean burns(boolean own, class_1297 who) {
      return own && !is(who);
   }

   private static DollPose pose(class_742 player) {
      DollPose other = Looks.pose(player, () -> new DollPose(mesh.pivots, mesh.parents));
      return other == null ? pose : other;
   }

   private static float[] bones(class_742 player, class_591 model) {
      read(player, model);
      float[] bones = new float[DollPose.BONES * 12];
      pose(player).pose(IN, bones);
      return bones;
   }

   public static void draw(class_4587 at, CosmeticsDraw.Out out, int light, class_742 player, class_591 model) {
      float[] bones = bones(player, model);
      boolean hurt = player.field_6235 > 0 || player.field_6213 > 0;
      int overlay = class_4608.method_23625(class_4608.method_23210(0.0F), class_4608.method_23212(hurt));
      boolean blink = player.method_18376() == class_4050.field_18078 || player.field_6213 > 0 || blinks();
      out.draw(at, Draw.meshLayer(TEXTURE), (entry, pen) -> paint(entry, pen, bones, null, blink, inside(player, entry) ? DollMesh.HEADLESS : 0, light, overlay));
   }

   /** Whether the look goes out of her own eyes: some mods show your body then, and her hair would hang before everything. */
   private static boolean inside(class_742 player, class_4665 entry) {
      Matrix4f at = entry.method_23761();
      boolean world = at.m00() * at.m00() + at.m01() * at.m01() + at.m02() * at.m02() < 16.0F;
      return world && FrTlean.mc.field_1690.method_31044().method_31034() && FrTlean.mc.method_1560() == player && !player.method_6113() && !Shaders.shadows();
   }

   /** Every few seconds, sometimes twice. */
   private static boolean blinks() {
      double now = System.nanoTime() / 1.0E9;
      if (now > blinks + 0.12) {
         blinks = now + (Math.random() < 0.18 ? 0.16 : 2.2 + Math.random() * 3.6);
      }

      return now >= blinks;
   }

   private static void paint(class_4665 entry, class_4588 pen, float[] bones, Matrix4f more, boolean blink, int only, int light, int overlay) {
      Matrix4f m = new Matrix4f(entry.method_23761());
      if (more != null) {
         m.mul(more);
      }

      float s = 1.0F / 16.0F;
      float[] view = {
         m.m00() * s, m.m10() * s, m.m20() * s, m.m30(), m.m01() * s, m.m11() * s, m.m21() * s, m.m31(), m.m02() * s, m.m12() * s, m.m22() * s, m.m32()
      };
      // In the inventory she is many times larger than in the world, and seen straight on
      boolean level = m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02() > 16.0F;
      mesh.draw(bones, view, level, blink, only, (x, y, z, color, u, v, nx, ny, nz) -> pen.method_23919(x, y, z, color, u, v, overlay, light, nx, ny, nz));
   }

   /** A doll of her own, with nobody inside, and only once she has been read. */
   static DollPose another() {
      return mesh == null ? null : new DollPose(mesh.pivots, mesh.parents);
   }

   /** Draws that one, her feet on the origin and her front to -z. */
   static void stand(class_4587 at, class_4597 buffers, int light, DollPose own, DollPose.In in) {
      float[] bones = new float[DollPose.BONES * 12];
      own.pose(in, bones);
      at.method_22903();
      at.method_22905(-0.9375F, -0.9375F, 0.9375F);
      at.method_22904(0.0, -1.501, 0.0);
      paint(at.method_23760(), Draw.buffer(buffers, Draw.meshLayer(TEXTURE)), bones, null, blinks(), 0, light, class_4608.field_21444);
      at.method_22909();
   }

   /** The bare arm in front of the eyes: her sleeve, arm and hand, ending where the game's arm would. */
   public static void arm(class_4587 at, CosmeticsDraw.Out out, int light, boolean right) {
      float[] bones = new float[DollPose.BONES * 12];

      for (int i = 0; i < DollPose.BONES; i++) {
         bones[i * 12] = bones[i * 12 + 5] = bones[i * 12 + 10] = 1.0F;
      }

      float side = right ? -1.0F : 1.0F;
      Matrix4f place = new Matrix4f().translation(side * 6.0F / 16.0F, 12.2F / 16.0F, 0.0F).rotateZ(-side * 0.1F).scale(1.25F).translate(side * -2.75F / 16.0F, -10.1F / 16.0F, 0.0F);
      out.draw(at, Draw.meshLayer(TEXTURE), (entry, pen) -> paint(entry, pen, bones, place, false, right ? DollMesh.RIGHT_ARM : DollMesh.LEFT_ARM, light, class_4608.field_21444));
   }

   /** Puts what she holds into her hand. */
   public static void hold(class_742 player, class_591 model, class_1306 side, class_4587 at) {
      bones(player, model);
      float[] g = new float[12];
      pose(player).grip(side == class_1306.field_6183, g);
      float s = 1.0F / 16.0F;
      at.method_34425(new Matrix4f(g[0], g[4], g[8], 0.0F, g[1], g[5], g[9], 0.0F, g[2], g[6], g[10], 0.0F, g[3] * s, g[7] * s, g[11] * s, 1.0F));
   }

   /** Her on the small stage of the menu. The menu keeps no depths, so her faces are put in order here, the farthest first. */
   static final class Model {
      private final DollPose.In in = new DollPose.In();
      private final float[] bones = new float[DollPose.BONES * 12];
      private DollPose own;
      private float[] at = new float[0];
      private int[] tint = new int[0];
      private int[] order = new int[0];
      private int count;

      void draw(Sheet sheet, Matrix4f root, double seconds, double steps, double pace, double yaw) {
         if (mesh == null) {
            return;
         }

         if (this.own == null) {
            this.own = new DollPose(mesh.pivots, mesh.parents);
            this.at = new float[mesh.faces * 20];
            this.tint = new int[mesh.faces * 4];
            this.order = new int[mesh.faces];
         }

         this.in.seconds = seconds;
         this.in.limb = (float)(steps / 0.6662);
         this.in.pace = (float)pace;
         this.in.forward = (float)(5.6 * pace);
         this.in.sprint = pace > 0.9;
         this.in.ground = true;
         this.in.bodyYaw = (float)Math.toRadians(yaw);
         this.in.headYaw = (float)(0.16 * Math.sin(seconds * 0.8));
         this.own.pose(this.in, this.bones);
         float s = 1.0F / 16.0F;
         float[] view = {
            root.m00() * s, root.m10() * s, root.m20() * s, root.m30(), root.m01() * s, root.m11() * s, root.m21() * s, root.m31(), root.m02() * s, root.m12() * s, root.m22() * s, root.m32()
         };
         this.count = 0;
         mesh.draw(this.bones, view, false, blinks(), 0, this::corner);
         this.sort();

         for (int f = 0; f < this.count / 4; f++) {
            this.face(sheet, this.order[f]);
         }
      }

      private void corner(float x, float y, float z, int color, float u, float v, float nx, float ny, float nz) {
         int i = this.count * 5;
         this.at[i] = x;
         this.at[i + 1] = y;
         this.at[i + 2] = z;
         this.at[i + 3] = u;
         this.at[i + 4] = v;
         // Two lamps, as over the player in the inventory
         float bright = Math.min(1.0F, 0.46F + 0.54F * (Math.max(0.0F, nx * -0.30F + ny * 0.76F + nz * 0.58F) + Math.max(0.0F, nx * 0.62F + ny * 0.55F + nz * 0.56F)));
         this.tint[this.count++] = 0xFF000000 | Math.round((color >> 16 & 0xFF) * bright) << 16 | Math.round((color >> 8 & 0xFF) * bright) << 8 | Math.round((color & 0xFF) * bright);
      }

      private float depth(int face) {
         int i = face * 20 + 2;
         return this.at[i] + this.at[i + 5] + this.at[i + 10] + this.at[i + 15];
      }

      private void sort() {
         int faces = this.count / 4;
         float low = Float.MAX_VALUE;
         float high = -Float.MAX_VALUE;

         for (int f = 0; f < faces; f++) {
            float z = this.depth(f);
            low = Math.min(low, z);
            high = Math.max(high, z);
         }

         int[] starts = new int[8194];
         float fine = 8191.0F / Math.max(1.0E-4F, high - low);

         for (int f = 0; f < faces; f++) {
            starts[(int)((this.depth(f) - low) * fine) + 1]++;
         }

         for (int i = 1; i < starts.length; i++) {
            starts[i] += starts[i - 1];
         }

         for (int f = 0; f < faces; f++) {
            this.order[starts[(int)((this.depth(f) - low) * fine)]++] = f;
         }
      }

      private void face(Sheet sheet, int face) {
         float turned = 0.0F;

         for (int k = 0; k < 4; k++) {
            int i = (face * 4 + k) * 5;
            int j = (face * 4 + (k + 1) % 4) * 5;
            turned += this.at[i] / this.at[i + 2] * this.at[j + 1] / this.at[j + 2] - this.at[j] / this.at[j + 2] * this.at[i + 1] / this.at[i + 2];
         }

         // The newer game leaves away whatever runs the wrong way round
         for (int k = 0; k < 4; k++) {
            int c = face * 4 + (turned > 0.0F ? k : (4 - k) % 4);
            int i = c * 5;
            sheet.over(TEXTURE, this.at[i], this.at[i + 1], this.at[i + 2], this.at[i + 3], this.at[i + 4], this.tint[c]);
         }
      }
   }

   private static void read(class_742 player, class_591 model) {
      DollPose.In in = IN;
      float part = Mc.part();
      class_1309 body = player;
      in.seconds = System.nanoTime() / 1.0E9;
      in.limb = body.field_42108.method_48572(part);
      in.pace = Math.min(1.0F, body.field_42108.method_48570(part));
      in.headYaw = model.field_3398.field_3675;
      in.headPitch = model.field_3398.field_3654;
      float before = body.field_6220;
      double yaw = Math.toRadians(before + wrap(body.field_6283 - before) * part);
      in.bodyYaw = (float)yaw;
      class_243 speed = player.method_18798();
      double sin = Math.sin(yaw);
      double cos = Math.cos(yaw);
      in.forward = (float)((speed.field_1350 * cos - speed.field_1352 * sin) * 20.0);
      in.side = (float)((speed.field_1352 * cos + speed.field_1350 * sin) * 20.0);
      in.ground = player.method_24828();
      in.up = in.ground ? 0.0F : (float)(speed.field_1351 * 20.0);
      in.sprint = player.method_5624();
      in.sneak = player.method_18276();
      in.sit = player.method_5765();
      class_4050 kind = player.method_18376();
      in.flat = kind == class_4050.field_18077 || kind == class_4050.field_18078 || kind == class_4050.field_18079 || kind == class_4050.field_18080;
      in.kick = kind == class_4050.field_18079 ? Math.min(1.0F, 0.3F + in.pace) : kind == class_4050.field_18077 ? 0.25F : 0.0F;
      if (in.flat || in.sit) {
         in.up = 0.0F;
      }

      boolean mainRight = player.method_6068() == class_1306.field_6183;
      in.rightItem = !(mainRight ? player.method_6047() : player.method_6079()).method_7960();
      in.leftItem = !(mainRight ? player.method_6079() : player.method_6047()).method_7960();
      in.swing = player.method_6055(part);
      in.swingRight = mainRight == (player.field_6266 != class_1268.field_5810);
      copy(model.field_3401, in.rightArm);
      copy(model.field_27433, in.leftArm);
      boolean uses = player.method_6115();
      if (in.swing <= 0.0F || uses) {
         double step = in.limb * 0.6662;
         float down = in.sneak ? 0.4F : 0.0F;
         in.rightHeld = busy(in.rightArm, (float)(Math.cos(step + Math.PI) * in.pace), down, in.sit && !uses);
         in.leftHeld = busy(in.leftArm, (float)(Math.cos(step) * in.pace), down, in.sit && !uses);
      }
   }

   /** Whether the game has this arm do something else than hang, swing or carry. */
   private static float busy(float[] arm, float swings, float down, boolean rests) {
      if (rests) {
         return 0.0F;
      }

      float off = Math.min(Math.abs(arm[0] - down - swings), Math.abs(arm[0] - down - (swings * 0.5F - 0.314F)));
      return Math.max(0.0F, Math.min(1.0F, Math.max((off - 0.25F) / 0.25F, (Math.abs(arm[1]) - 0.12F) / 0.15F)));
   }

   private static void copy(class_630 part, float[] out) {
      out[0] = part.field_3654;
      out[1] = part.field_3675;
      out[2] = part.field_3674;
   }

   private static float wrap(float degrees) {
      return degrees - 360.0F * Math.round(degrees / 360.0F);
   }
}
