package dev.lvstrng.FrTlean.cosmetics;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.gui.ClickGui;
import dev.lvstrng.FrTlean.gui.CrosshairHud;
import dev.lvstrng.FrTlean.gui.KeystrokesHud;
import dev.lvstrng.FrTlean.gui.SoundCard;
import dev.lvstrng.FrTlean.gui.UiFont;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.cosmetics.Cosmetic;
import dev.lvstrng.FrTlean.module.modules.render.SwingAnimation;
import dev.lvstrng.FrTlean.module.modules.sword.SwordBot;
import dev.lvstrng.FrTlean.module.modules.vfx.Cape;
import dev.lvstrng.FrTlean.module.modules.vfx.Effect;
import dev.lvstrng.FrTlean.module.modules.vfx.Fullbright;
import dev.lvstrng.FrTlean.module.modules.vfx.Keystrokes;
import dev.lvstrng.FrTlean.module.modules.vfx.Light;
import dev.lvstrng.FrTlean.module.modules.vfx.Skies;
import dev.lvstrng.FrTlean.module.modules.vfx.SoundHud;
import flipperv2.rt.Draw;
import flipperv2.rt.Mc;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import net.minecraft.class_243;
import net.minecraft.class_2960;
import net.minecraft.class_332;
import net.minecraft.class_4587;
import net.minecraft.class_4587.class_4665;
import net.minecraft.class_8685;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The small stage in the menu: your own player showing one effect, with the settings it has right now. The effects are drawn by the same code as in the
 * world, so what is seen here is what it looks like there.
 */
public final class Stage {
   private static final int HEAD = 0;
   private static final int BODY = 1;
   private static final int RIGHT_ARM = 2;
   private static final int LEFT_ARM = 3;
   private static final int RIGHT_LEG = 4;
   private static final int LEFT_LEG = 5;
   /** Where the picture of each part and of what is worn over it starts on a skin. */
   static final int[][] SKIN = {{0, 0, 32, 0}, {16, 16, 16, 32}, {40, 16, 40, 32}, {32, 48, 48, 48}, {0, 16, 0, 32}, {16, 48, 0, 48}};
   private static final float DISTANCE = 6.0F;
   private static final class_2960[] OBSIDIAN = block("obsidian", "obsidian", "obsidian");
   private static final class_2960[] ANCHOR = block("respawn_anchor_top_off", "respawn_anchor_side0", "respawn_anchor_bottom");
   private static final class_2960[] END_STONE = block("end_stone", "end_stone", "end_stone");
   /** Where the outline goes, one after the other: the middle of the ground of each block */
   private static final double[][] BLOCKS = {{-1.22, -0.72}, {-0.08, 0.16}, {1.22, 0.58}};
   private static final class_2960[][] KINDS = {OBSIDIAN, ANCHOR, END_STONE};
   private static final class_2960[] STONE = block("deepslate_top", "deepslate", "deepslate_top");
   private static final class_2960[] DIAMOND = block("deepslate_diamond_ore", "deepslate_diamond_ore", "deepslate_diamond_ore");
   private static final class_2960[] GOLD = block("deepslate_gold_ore", "deepslate_gold_ore", "deepslate_gold_ore");
   private static final class_2960[] REDSTONE = block("deepslate_redstone_ore", "deepslate_redstone_ore", "deepslate_redstone_ore");
   /** A corner of a cave from its back left: the wall row by row from above, then the ground. */
   private static final String[] CAVE = {"SDSSS", "SSSGS", "RSSSD", "SSRSS", "SSSSS"};
   private static final class_2960 SWORD = class_2960.method_60655("minecraft", "textures/item/diamond_sword.png");
   private static final class_2960 RIVAL = class_2960.method_60655("minecraft", "textures/entity/player/wide/steve.png");
   private final Sheet sheet = new Sheet();
   private final Lights lights = new Lights();
   private final CapeSwing swing = new CapeSwing();
   private final Doll.Model her = new Doll.Model();
   private final List<Vfx.JumpEye> eyes = new ArrayList<>();
   private final Vfx.Frame frame = new Vfx.Frame();
   private final KeystrokesHud keys = new KeystrokesHud();
   private final SoundCard card = new SoundCard();
   /** How often the round has been played */
   private int rounds;
   private Module module;
   /** Seconds since this effect was opened, and within the round it plays over and over. */
   private double time;
   private double round;
   private class_243 at = class_243.field_1353;
   private double yaw;
   private double steps;
   private double pace;
   private double hurt;
   private double turned;
   private double spin;
   /** How many skin pixels the picture is high that is being drawn from; the picture of a cape has half as many as a skin. */
   private float tall = 64.0F;

   /** Whether this one can be shown here. */
   public static boolean fits(Module module) {
      return module.getCategory() == Category.VFX || doll(module) || module instanceof SwordBot || module instanceof SwingAnimation;
   }

   private static class_2960[] block(String top, String side, String bottom) {
      class_2960[] faces = new class_2960[3];
      String[] names = {top, side, bottom};

      for (int i = 0; i < 3; i++) {
         faces[i] = class_2960.method_60655("minecraft", "textures/block/" + names[i] + ".png");
      }

      return faces;
   }

   private static boolean doll(Module module) {
      return module instanceof Cosmetic;
   }

   /** Turned by hand, in degrees. */
   public void turn(double degrees) {
      this.turned += degrees;
      this.spin = degrees * 14.0;
   }

   private boolean passes(double moment, double before) {
      return before < moment && this.round >= moment;
   }

   /** Call between Draw.begin and Draw.end. The place is in the units of the menu, scale is how many pixels of the screen one of them has. */
   public void draw(class_332 context, Module wanted, float x, float y, float width, float height, float scale, double delta, boolean held, float alpha) {
      if (this.module != wanted) {
         this.module = wanted;
         this.time = 0.0;
         this.round = 0.0;
         this.turned = 0.0;
         this.spin = 0.0;
         this.hurt = 0.0;
         this.at = class_243.field_1353;
         this.eyes.clear();
         this.frame.leave();
         this.rounds = 0;
      }

      this.time += delta;
      // These two lie flat on the screen in the game as well.
      if (wanted instanceof Keystrokes) {
         if (alpha > 0.6F) {
            this.keys.stage(context, x, y, width, height, delta);
         }

         return;
      }

      if (wanted instanceof SoundHud) {
         this.card.stage(context, x + 14.0F, y, width - 28.0F, height, scale, (float)delta, alpha);
         return;
      }

      if (!held) {
         this.turned += this.spin * delta;
         this.spin *= Math.exp(-3.5 * delta);
      }

      if (wanted instanceof SwordBot bot) {
         this.duel(context, bot, x, y, width, height, delta, alpha);
         return;
      }

      if (wanted instanceof SwingAnimation swings) {
         this.hands(context, swings, x, y, width, height, scale, delta, alpha);
         return;
      }

      Light light = wanted instanceof Light one ? one : wanted instanceof Skies skies ? skies.preview() : null;
      Effect effect = wanted instanceof Effect one ? one : null;
      Light.Kind kind = light == null ? null : light.kind();
      boolean cape = wanted instanceof Cape;
      boolean doll = doll(wanted);
      if (doll) {
         Doll.load();
      }

      boolean crystal = effect != null && effect.kind() == Effect.Kind.CRYSTAL;
      boolean outline = effect != null && effect.kind() == Effect.Kind.OUTLINE;
      boolean flash = kind == Light.Kind.BLOCKS;
      boolean cave = wanted instanceof Fullbright;
      boolean things = crystal || outline || flash;
      boolean runs = kind == Light.Kind.TRAIL;
      boolean jumps = kind == Light.Kind.JUMP_CIRCLE || effect != null && effect.kind() == Effect.Kind.JUMP_EYE;
      boolean falls = kind == Light.Kind.PILLAR || kind == Light.Kind.SHOCKWAVE && light.style() == Light.Burst.Kills;
      boolean hit = !falls && (kind == Light.Kind.SPLASH || kind == Light.Kind.CRITICAL || kind == Light.Kind.SHOCKWAVE || kind == Light.Kind.HIT_MARKER || kind == Light.Kind.BUBBLES || kind == Light.Kind.TOTEM) || effect != null && effect.kind() == Effect.Kind.HIT_COLOR;
      double whole = jumps ? 1.7 : falls ? 3.2 : outline ? 3.6 : flash ? 2.6 : 1.8;
      double before = this.round;
      this.round += delta;
      if (this.round > whole) {
         this.round -= whole;
         before = -1.0;
         this.rounds++;
      }

      double t = this.time;
      class_243 stood = this.at;
      double lift = 0.0;
      double tipped = 0.0;
      double wantedPace = 0.0;
      boolean seen = !things;
      this.yaw = 24.0 * Math.sin(t * 0.55);
      if (runs) {
         double a = t * 2.5;
         this.at = new class_243(Math.sin(a) * 1.25, 0.0, Math.cos(a) * 1.25);
         this.yaw = Math.toDegrees(Math.atan2(-Math.cos(a), -Math.sin(a)));
         wantedPace = 1.0;
      } else if (cape) {
         // Walks, runs, and stands for a moment; seen from behind.
         double part = t % 7.5;
         double speed = part < 2.2 ? 4.3 : part < 5.0 ? 5.6 : 0.0;
         wantedPace = speed / 5.6;
         this.yaw = 180.0 + 24.0 + 14.0 * Math.sin(t * 0.5);
         double facing = Math.toRadians(this.yaw);
         this.at = stood.method_1031(-Math.sin(facing) * 5.6 * this.pace * delta, 0.0, Math.cos(facing) * 5.6 * this.pace * delta);
      } else {
         this.at = class_243.field_1353;
         if (doll) {
            // Stands, walks and runs on the spot
            double part = t % 9.0;
            wantedPace = part < 2.6 ? 0.0 : part < 6.2 ? 0.76 : 1.0;
            this.yaw = 34.0 * Math.sin(t * 0.55);
            seen = false;
         }

         if (jumps) {
            double air = (this.round - 0.45) / 0.62;
            lift = air > 0.0 && air < 1.0 ? 1.25 * 4.0 * air * (1.0 - air) : 0.0;
         }
      }

      this.pace += (wantedPace - this.pace) * (1.0 - Math.exp(-7.0 * delta));
      this.steps += this.pace * delta * 13.3;
      this.hurt = Math.max(0.0, this.hurt - delta / 0.45);
      if (falls) {
         tipped = Math.min(1.0, Math.sqrt(Math.max(0.0, (this.round - 0.4) / 0.62)));
         seen = this.round < 1.5;
      }

      // The camera looks at them from a little above.
      float reach = doll ? 0.80F : runs ? 0.42F : jumps ? 0.46F : kind == Light.Kind.SHOCKWAVE ? 0.40F : kind == Light.Kind.HALO ? 0.68F : falls ? 0.50F : crystal ? 0.47F : outline ? 0.56F : flash ? 0.60F : cave ? 0.38F : kind == Light.Kind.PARTICLES ? 0.50F : 0.58F;
      double middle = doll ? 0.98 : runs ? 0.75 : jumps ? 1.25 : kind == Light.Kind.HALO ? 1.25 : falls ? 1.35 : crystal ? 0.56 : outline || flash ? 0.42 : cave ? 0.80 : 0.92;
      double down = Math.toRadians(kind == Light.Kind.HALO ? 25.0 : kind == Light.Kind.SHOCKWAVE || jumps || runs || outline || flash ? 21.0 : 13.0);
      class_243 centre = cape ? this.at : class_243.field_1353;
      class_243 eye = centre.method_1031(0.0, middle + Math.sin(down) * DISTANCE, Math.cos(down) * DISTANCE);
      // Turning by hand turns the whole scene, so the trail and the ground come along.
      Matrix4f camera = new Matrix4f().rotateX((float)down);
      // Things have corners, which are only seen from the side.
      double angle = Math.toRadians(this.turned + (things || cave ? 28.0 + 12.0 * Math.sin(t * 0.45) : 0.0));
      if (angle != 0.0) {
         camera.rotateY((float)angle);
         double flat = Math.cos(down) * DISTANCE;
         eye = centre.method_1031(-Math.sin(angle) * flat, middle + Math.sin(down) * DISTANCE, Math.cos(angle) * flat);
      }

      class_243 me = this.at.method_1031(0.0, lift, 0.0);
      class_8685 skin = Mc.ownSkin();
      boolean slim = Mc.slim(skin);
      Matrix4f[] parts = this.pose(camera, eye, me, tipped, lift > 0.0, kind == Light.Kind.HALO);
      Vfx.Box[] boxes = Vfx.boxes(slim);
      float[] depths = new float[6];

      for (int i = 0; i < 6; i++) {
         Vfx.Box box = boxes[i];
         depths[i] = seen ? middle(parts[i], box).z : -1000.0F;
      }

      float zoom = height * reach * DISTANCE / 1.8F;
      this.sheet.begin(x + width / 2.0F, y + height * 0.5F, zoom, depths);
      class_243 from = eye;
      Function<class_243, Vector3f> view = at -> camera.transformDirection(at.method_1020(from).method_46409());
      this.floor(camera, eye, new class_243(this.at.field_1352, 0.0, this.at.field_1350), seen || doll ? (float)(1.0 - lift * 0.5) : 0.0F);
      if (doll) {
         this.her.draw(this.sheet, parts[BODY], t, this.steps, this.pace, this.yaw);
      }

      if (seen) {
         class_2960 texture = Mc.skinTexture(skin);
         int tint = red(this.hurt > 0.0 || tipped > 0.0);

         for (int i = 0; i < 6; i++) {
            this.box(i, texture, parts[i], boxes[i], SKIN[i][0], SKIN[i][1], 0.0F, tint);
            this.box(i, texture, parts[i], boxes[i], SKIN[i][2], SKIN[i][3], i == HEAD ? 0.5F : 0.25F, tint);
         }
      }

      if (crystal) {
         this.cube(1, view, 0.0, -1.0, 0.0, OBSIDIAN, null);
         Vfx.crystal(this.sheet, camera, view, class_243.field_1353, (float)(t * 20.0), effect, System.nanoTime() / 1.0E9);
      } else if (outline) {
         this.outline(view, effect, 1.0F / (1.4F * zoom * scale / Math.max(1, FrTlean.mc.method_22683().method_4506())));
      } else if (flash && this.round > 0.3 && this.round < 1.7) {
         this.cube(1, view, 0.0, 0.0, 0.0, OBSIDIAN, null);
      } else if (cave) {
         this.cave(view, middle(parts[BODY], boxes[BODY]).z);
      }

      if (light != null) {
         this.lights.stage(this.sheet, light, camera, eye, me, (float)this.yaw, t, (float)delta);
      }

      double[] block = {-0.5, 0.0, -0.5, 0.5, 1.0, 0.5};
      if (flash && this.passes(0.3, before)) {
         this.lights.stageBlock(block, false);
      } else if (flash && this.passes(1.7, before)) {
         this.lights.stageBlock(block, true);
      } else if (jumps && this.passes(0.45, before)) {
         this.lights.stageJump(class_243.field_1353);
         this.eyes.add(new Vfx.JumpEye(class_243.field_1353, (float)this.yaw + 180.0F, System.nanoTime()));
      } else if (kind == Light.Kind.JUMP_CIRCLE && light.flag() && this.passes(1.07, before)) {
         this.lights.stageJump(class_243.field_1353);
      } else if (hit && this.passes(0.3, before)) {
         this.hurt = 1.0;
         this.lights.stageHit(class_243.field_1353, new class_243(0.9, 0.15, 0.35).method_1029());
      } else if (falls && this.passes(0.4, before)) {
         this.lights.stageFall(class_243.field_1353);
      }

      if (effect != null) {
         Vfx.Limbs limbs = (picture, painter) -> {
            for (int i = 0; i < 6; i++) {
               if (effect.kind() == Effect.Kind.HIT_COLOR) {
                  this.sheet.around(i);
               }

               painter.paint(this.sheet.pen(picture, true), entry(parts[i]), boxes[i]);
            }

            this.sheet.around(null);
         };
         switch (effect.kind()) {
            case GLOWY -> Vfx.glow(effect, false, limbs);
            case HIT_COLOR -> {
               double past = (this.round - 0.3) / effect.second();
               if (past > 0.0 && past < 1.0) {
                  Vfx.pour(effect, past, false, limbs);
               }
            }
            case JUMP_EYE -> {
               this.eyes.removeIf(one -> Vfx.age(one.born()) > effect.second());

               for (Vfx.JumpEye one : this.eyes) {
                  Vfx.ground(this.sheet, camera, eye, one, effect);
               }
            }
            default -> {
            }
         }
      }

      if (cape) {
         this.swing.follow(this.at, this.yaw, delta);
         this.box(BODY, ((Cape)wanted).texture(), this.swing.place(parts[BODY]), CapeSwing.BOX, 0, 0, 0.0F, -1);
      }

      this.sheet.draw(context, Draw.pose(context).method_23760().method_23761(), alpha);
      if (cave) {
         // The same place twice: as dark as it is, and what the module makes of it
         float line = x + width * (0.5F - 0.32F * (float)Math.sin(t * 0.9));
         ClickGui.rect(context, new Color(11, 11, 13, Math.round(230.0F * alpha)), x, y, line - x, height, 12.0F);
         ClickGui.rect(context, new Color(255, 255, 255, Math.round(230.0F * alpha)), line - 0.75F, y + 14.0F, 1.5F, height - 28.0F, 0.0F);
      } else if ((kind == Light.Kind.HIT_MARKER || kind == Light.Kind.CROSSHAIR) && alpha > 0.6F) {
         CrosshairHud.stage(context, light, x + width / 2.0F, y + height / 2.0F, 2.0F, this.round < 0.3 ? 1000.0 : this.round - 0.3, this.rounds % 2 == 1);
      }
   }

   // The fight on the stage of the sword bot

   /** When, who strikes (0 is you), whether it lands, how much of the other's health it takes, and what is written over it */
   private record Blow(double at, int who, boolean lands, float share, String word) {
   }

   private static final Blow[] FIGHT = {
      new Blow(0.85, 0, true, 0.20F, "Sprint hit"),
      new Blow(1.75, 1, false, 0.0F, "Dodged"),
      new Blow(2.55, 0, true, 0.32F, "Crit"),
      new Blow(3.45, 1, true, 0.17F, "Took a hit"),
      new Blow(4.05, 0, true, 0.20F, "Hits back"),
      new Blow(5.05, 0, true, 0.28F, "Finish")
   };
   private static final double FOUGHT = 6.8;

   private void duel(class_332 context, SwordBot bot, float x, float y, float width, float height, double delta, float alpha) {
      this.round += delta;
      if (this.round > FOUGHT) {
         this.round -= FOUGHT;
      }

      double t = this.round;
      double[] back = new double[2];
      double[] up = new double[2];
      double[] hurt = new double[2];
      double[] swing = new double[2];
      float[] health = {1.0F, 1.0F};
      Blow said = null;

      for (Blow blow : FIGHT) {
         double past = t - blow.at();
         int other = 1 - blow.who();
         if (past > -0.12 && past < 0.26) {
            swing[blow.who()] = Math.sin(Math.PI * (past + 0.12) / 0.38);
         }

         if (past > 0.0) {
            said = blow;
         }

         if (blow.lands() && past > 0.0) {
            health[other] -= blow.share() * (1.0F - (float)Math.exp(-past * 9.0));
            // Pushed away, and back in on foot
            back[other] += 0.62 * (1.0 - Math.exp(-past * 9.0)) * Math.exp(-Math.max(0.0, past - 0.25) * 3.4);
            double air = past / 0.36;
            up[other] = Math.max(up[other], air < 1.0 ? 0.30 * 4.0 * air * (1.0 - air) : 0.0);
            hurt[other] = Math.max(hurt[other], 1.0 - past / 0.42);
         } else if (!blow.lands()) {
            // One step out before it comes, one step in after it.
            back[other] += 0.55 * Math.max(0.0, 1.0 - Math.abs(past) / 0.42);
         }
      }

      for (double start : new double[]{2.10, 4.62}) {
         double air = (t - start) / 0.60;
         if (air > 0.0 && air < 1.0) {
            up[0] = Math.max(up[0], 0.95 * 4.0 * air * (1.0 - air));
         }
      }

      double end = FIGHT[FIGHT.length - 1].at();
      double fallen = Math.max(0.0, Math.min(1.0, (t - end - 0.18) / 0.5));
      double fade = t < 0.25 ? t / 0.25 : t > FOUGHT - 0.35 ? (FOUGHT - t) / 0.35 : 1.0;
      float shown = alpha * (float)Math.max(0.0, Math.min(1.0, fade));
      double close = 0.80 + 0.85 * Math.exp(-t * 3.2);
      double down = Math.toRadians(9.0);
      double middle = 1.18;
      class_243 eye = new class_243(0.0, middle + Math.sin(down) * DISTANCE, Math.cos(down) * DISTANCE);
      Matrix4f camera = new Matrix4f().rotateX((float)down);
      if (this.turned != 0.0) {
         double a = Math.toRadians(Math.max(-55.0, Math.min(55.0, this.turned)));
         camera.rotateY((float)a);
         eye = new class_243(-Math.sin(a) * Math.cos(down) * DISTANCE, middle + Math.sin(down) * DISTANCE, Math.cos(a) * Math.cos(down) * DISTANCE);
      }

      float zoom = height * 0.52F * DISTANCE / 1.8F;
      class_8685 mine = Mc.ownSkin();

      for (int who = 1; who >= 0; who--) {
         double side = who == 0 ? -1.0 : 1.0;
         class_243 at = new class_243(side * (close + back[who]), 0.0, 0.0);
         this.yaw = who == 0 ? -72.0 : 72.0;
         this.hurt = Math.max(0.0, hurt[who]);
         double moving = Math.min(1.0, Math.exp(-t * 3.2) * 2.0 + back[who] * 1.2 + 0.22);
         this.steps += moving * delta * 9.0;
         this.pace = moving * 0.55;
         this.at = at;
         double tipped = who == 1 ? fallen : 0.0;
         Matrix4f[] parts = this.pose(camera, eye, at.method_1031(0.0, up[who], 0.0), -tipped, up[who] > 0.05, false);
         class_243 away = at.method_1031(0.0, up[who], 0.0).method_1020(eye);
         Matrix4f root = new Matrix4f(camera)
            .translate((float)away.field_1352, (float)away.field_1351, (float)away.field_1350)
            .rotateY((float)Math.toRadians(180.0 - this.yaw))
            .rotateZ((float)(-tipped * Math.PI / 2.0))
            .scale(-0.9375F, -0.9375F, 0.9375F)
            .translate(0.0F, -1.501F, 0.0F);
         parts[RIGHT_ARM] = limb(root, -5.0F, 2.0F, -0.62 - 1.25 * swing[who], 0.10 - 0.35 * swing[who]);
         boolean slim = who == 0 && Mc.slim(mine);
         Vfx.Box[] boxes = Vfx.boxes(slim);
         float[] depths = new float[6];

         for (int i = 0; i < 6; i++) {
            depths[i] = middle(parts[i], boxes[i]).z;
         }

         this.sheet.begin(x + width / 2.0F, y + height * 0.56F, zoom, depths);
         this.sheet.around(Sheet.FLOOR);
         this.disc(camera, eye, at, 1.5F, Vfx.GLOW, true, Vfx.light(0.11F));
         this.disc(camera, eye, at, 0.62F, Vfx.SOFT, false, Math.round(150.0F * (float)Math.max(0.2, 1.0 - up[who] * 0.6)) << 24);
         this.sheet.around(null);
         class_2960 texture = who == 0 ? Mc.skinTexture(mine) : RIVAL;
         int tint = red(this.hurt > 0.0 || tipped > 0.05);

         for (int i = 0; i < 6; i++) {
            this.box(i, texture, parts[i], boxes[i], SKIN[i][0], SKIN[i][1], 0.0F, tint);
            this.box(i, texture, parts[i], boxes[i], SKIN[i][2], SKIN[i][3], i == HEAD ? 0.5F : 0.25F, tint);
         }

         this.blade(parts[RIGHT_ARM]);
         this.sheet.draw(context, Draw.pose(context).method_23760().method_23761(), shown);
      }

      this.hurt = 0.0;
      float[] now = {health[0], Math.max(0.0F, health[1])};
      float bar = (width - 14.0F * 2.0F - 26.0F) / 2.0F;

      for (int who = 0; who < 2; who++) {
         float left = who == 0 ? x + 14.0F : x + width - 14.0F - bar;
         String name = who == 0 ? "You" : "Enemy";
         float wide = UiFont.HOST.width(name, 15.0F);
         ClickGui.text(context, UiFont.HOST, name, who == 0 ? left : left + bar - wide, y + 17.0F, 15.0F, new Color(255, 255, 255, Math.round(190.0F * shown)));
         ClickGui.rect(context, new Color(255, 255, 255, Math.round(34.0F * shown)), left, y + 28.0F, bar, 6.0F, 3.0F);
         float full = bar * now[who];
         ClickGui.rect(context, who == 0 ? new Color(255, 255, 255, Math.round(235.0F * shown)) : new Color(255, 96, 96, Math.round(235.0F * shown)), who == 0 ? left : left + bar - full, y + 28.0F, full, 6.0F, 3.0F);
      }

      if (said != null) {
         float past = (float)(t - said.at());
         float seen = shown * Math.min(1.0F, past / 0.08F) * Math.max(0.0F, Math.min(1.0F, (0.95F - past) / 0.25F));
         if (seen > 0.02F) {
            float wide = UiFont.HOST_BOLD.width(said.word(), 18.0F);
            float top = y + 58.0F - 6.0F * Math.min(1.0F, past / 0.2F);
            ClickGui.rect(context, new Color(255, 255, 255, Math.round((said.who() == 0 ? 236.0F : 40.0F) * seen)), x + width / 2.0F - wide / 2.0F - 12.0F, top - 14.0F, wide + 24.0F, 28.0F, 14.0F);
            ClickGui.text(context, UiFont.HOST_BOLD, said.word(), x + width / 2.0F - wide / 2.0F, top, 18.0F, said.who() == 0 ? new Color(12, 12, 14, Math.round(255.0F * seen)) : new Color(255, 255, 255, Math.round(255.0F * seen)));
         }
      }

      String style = bot.style().replace('_', ' ');
      ClickGui.text(context, UiFont.HOST_BOLD, style, x + 14.0F, y + height - 17.0F, 16.0F, new Color(255, 255, 255, Math.round(170.0F * alpha)));
   }

   // The hand on the stage of the swing animation

   private static final class_2960 CRYSTAL = class_2960.method_60655("minecraft", "textures/item/end_crystal.png");
   private static final class_2960 PICKAXE = class_2960.method_60655("minecraft", "textures/item/diamond_pickaxe.png");
   private static final class_2960[] MINED = block("stone", "stone", "stone");
   /** The three things a swing is seen at, and how long each of them takes. */
   private static final String[] SHOWN = {"Fighting", "Crystals", "Mining"};
   private static final double LONG = 3.6;

   /** Out of the player's own eyes: a rival, then crystals, then a block, each hit with the style and the speed that are set right now. */
   private void hands(class_332 context, SwingAnimation swings, float x, float y, float width, float height, float scale, double delta, float alpha) {
      this.round = (this.round + delta) % (LONG * SHOWN.length);
      int what = (int)(this.round / LONG);
      double t = this.round - what * LONG;
      double lasts = swings.lasts();
      // While mining the hand never stops; otherwise there is a pause between the hits
      double every = what == 2 ? lasts : Math.max(what == 0 ? 0.85 : 0.45, lasts + 0.12);
      double since = t - 0.35;
      int hits = since < 0.0 ? 0 : (int)(since / every);
      double past = since < 0.0 ? 9.0 : since - hits * every;
      float swing = past < lasts ? (float)(past / lasts) : 0.0F;
      float shown = alpha * (float)Math.max(0.0, Math.min(1.0, Math.min(t / 0.18, (LONG - t) / 0.18)));
      class_243 eye = new class_243(0.0, 1.62, 0.0);
      double down = Math.toRadians(what == 0 ? 6.0 : what == 1 ? 11.0 : 24.0);
      Matrix4f camera = new Matrix4f().rotateX((float)down);
      if (this.turned != 0.0) {
         camera.rotateY((float)Math.toRadians(Math.max(-25.0, Math.min(25.0, this.turned))));
      }

      Function<class_243, Vector3f> view = at -> camera.transformDirection(at.method_1020(eye).method_46409());
      float zoom = height * 0.80F;
      float middleX = x + width / 2.0F;
      float middleY = y + height * 0.5F;
      if (what == 0) {
         // He is hit at the start of a swing, as in the game: red, and thrown back a little
         double struck = since < 0.0 ? 9.0 : past;
         double back = 0.55 * (1.0 - Math.exp(-struck * 9.0)) * Math.exp(-Math.max(0.0, struck - 0.18) * 5.0);
         double air = struck / 0.32;
         class_243 him = new class_243(0.0, air < 1.0 ? 0.24 * 4.0 * air * (1.0 - air) : 0.0, -2.55 - back);
         this.yaw = 0.0;
         this.hurt = Math.max(0.0, 1.0 - struck / 0.42);
         this.steps += delta * 6.0;
         this.pace = 0.30;
         Matrix4f[] parts = this.pose(camera, eye, him, 0.0, air < 1.0, false);
         Vfx.Box[] boxes = Vfx.boxes(false);
         float[] depths = new float[6];

         for (int i = 0; i < 6; i++) {
            depths[i] = middle(parts[i], boxes[i]).z;
         }

         this.sheet.begin(middleX, middleY, zoom, depths);
         this.sheet.around(Sheet.FLOOR);
         this.disc(camera, eye, new class_243(0.0, 0.0, -2.55), 1.9F, Vfx.GLOW, true, Vfx.light(0.16F));
         this.disc(camera, eye, new class_243(0.0, 0.0, him.field_1350), 0.62F, Vfx.SOFT, false, 0x90000000);
         this.sheet.around(null);
         int tint = red(this.hurt > 0.0);

         for (int i = 0; i < 6; i++) {
            this.box(i, RIVAL, parts[i], boxes[i], SKIN[i][0], SKIN[i][1], 0.0F, tint);
            this.box(i, RIVAL, parts[i], boxes[i], SKIN[i][2], SKIN[i][3], i == HEAD ? 0.5F : 0.25F, tint);
         }
      } else {
         float[] none = new float[6];
         Arrays.fill(none, -1000.0F);
         this.sheet.begin(middleX, middleY, zoom, none);
         class_243 at = new class_243(-0.15, 0.0, what == 1 ? -2.75 : -2.35);
         this.sheet.around(Sheet.FLOOR);
         this.disc(camera, eye, at, 2.0F, Vfx.GLOW, true, Vfx.light(0.16F));
         this.sheet.around(null);
         if (what == 2) {
            this.cube(1, view, at.field_1352, 0.0, at.field_1350, MINED, null);
         } else {
            this.cube(1, view, at.field_1352, 0.0, at.field_1350, OBSIDIAN, null);
            // One swing puts a crystal down, the next one blows it up
            boolean stands = since >= 0.0 && hits % 2 == 0;
            if (stands) {
               this.standing(camera, view, at.method_1031(0.0, 1.0, 0.0), 0.85F);
            } else if (since >= 0.0 && past < 0.30) {
               float gone = (float)(past / 0.30);
               this.sheet.at(12);
               Vfx.billboard(this.sheet.pen(Vfx.GLOW, true), view.apply(at.method_1031(0.0, 1.55, 0.0)), 0.7F + 1.5F * gone, 0.0F, Vfx.light(0.85F * (1.0F - gone)));
               this.sheet.around(null);
            }
         }
      }

      this.sheet.draw(context, Draw.pose(context).method_23760().method_23761(), shown);
      this.held(context, swings, what == 0 ? SWORD : what == 1 ? CRYSTAL : PICKAXE, swing, middleX - width * 0.07F, middleY, height * 0.714F, shown);
      ClickGui.text(context, UiFont.HOST_BOLD, SHOWN[what], x + 14.0F, y + height - 17.0F, 16.0F, new Color(255, 255, 255, Math.round(170.0F * shown)));
   }

   /** The game's own crystal, two frames and a core that turn in each other. */
   private void standing(Matrix4f camera, Function<class_243, Vector3f> view, class_243 at, float size) {
      Vector3f from = view.apply(at.method_1031(0.0, 0.62 + 0.08 * Math.sin(this.time * 4.0), 0.0));
      class_4587 pose = new class_4587();
      pose.method_34425(new Matrix4f().translation(from).mul(new Matrix4f().set3x3(camera)).scale(size));
      Vfx.plainCrystal(this.sheet, pose, (float)(this.time * 20.0));
   }

   /** The item in the hand: its picture, a pixel thick, moved by the very same code as in the game. */
   private void held(class_332 context, SwingAnimation swings, class_2960 texture, float swing, float x, float y, float zoom, float alpha) {
      class_4587 pose = new class_4587();
      swings.hold(pose, swing);
      Matrix4f at = pose.method_23760().method_23761();
      float[] none = new float[6];
      this.sheet.begin(x, y, zoom, none);
      int slices = 14;
      // The slices one behind the other look like one solid thing; the farthest comes first
      Vector3f centre = at.transformPosition(new Vector3f());
      boolean front = at.transformDirection(new Vector3f(0.0F, 0.0F, 1.0F)).dot(centre) < 0.0F;

      for (int i = 0; i < slices; i++) {
         float z = ((float)i / (slices - 1) - 0.5F) / 16.0F * (front ? 1.0F : -1.0F);
         boolean last = i == slices - 1;
         int grey = last ? 255 : 150;

         for (int k = 0; k < 4; k++) {
            int c = front ? k : (4 - k) % 4;
            float u = c == 0 || c == 3 ? 0.0F : 1.0F;
            float v = c < 2 ? 1.0F : 0.0F;
            Vector3f p = at.transformPosition(new Vector3f(u - 0.5F, 0.5F - v, z));
            this.sheet.over(texture, p.x, p.y, p.z, u, v, 0xFF000000 | grey << 16 | grey << 8 | grey);
         }
      }

      this.sheet.draw(context, Draw.pose(context).method_23760().method_23761(), alpha);
   }

   /** The sword that this arm holds, the blade pointing ahead. */
   private void blade(Matrix4f arm) {
      Vector3f grip = new Vector3f(-1.0F / 16.0F, 9.6F / 16.0F, 0.02F);
      Vector3f along = new Vector3f(0.0F, 0.34F, -1.0F).normalize().mul(1.12F);
      Vector3f across = new Vector3f(0.0F, 1.0F, 0.34F).normalize().mul(0.56F);
      Vector3f low = new Vector3f(grip).sub(new Vector3f(along).mul(0.16F));
      Vector3f tip = new Vector3f(low).add(along);
      Vector3f mid = new Vector3f(low).add(tip).mul(0.5F);
      Vector3f[] corners = {low, new Vector3f(mid).add(across), tip, new Vector3f(mid).sub(across)};
      this.sheet.around(RIGHT_ARM);
      net.minecraft.class_4588 pen = this.sheet.pen(SWORD, false);

      for (int k = 0; k < 4; k++) {
         Vector3f p = arm.transformPosition(new Vector3f(corners[k]));
         pen.method_22912(p.x, p.y, p.z).method_39415(0xFFFFFFFF).method_22913(k == 0 || k == 3 ? 0.0F : 1.0F, k < 2 ? 1.0F : 0.0F);
      }

      this.sheet.around(null);
   }

   /** Three blocks, and the outline on its way from one to the next. */
   private void outline(Function<class_243, Vector3f> view, Effect effect, float wider) {
      int target = Math.min(2, (int)(this.round / 1.2));
      double[][] at = BLOCKS;
      this.frame.follow(target, new double[]{at[target][0] - 0.5, 0.0, at[target][1] - 0.5, at[target][0] + 0.5, 1.0, at[target][1] + 0.5}, effect.first());

      for (int i = 0; i < 3; i++) {
         float depth = view.apply(new class_243(at[i][0], 0.5, at[i][1])).z;
         int layer = 1;

         for (double[] other : at) {
            layer += view.apply(new class_243(other[0], 0.5, other[1])).z < depth ? 2 : 0;
         }

         this.cube(layer, view, at[i][0], 0.0, at[i][1], KINDS[i], null);
         if (i == target) {
            this.sheet.at(layer + 1);
            Vfx.lines(texture -> this.sheet.pen(texture, true), texture -> this.sheet.pen(texture, false), view, this.frame, effect, wider, true, () -> {
            });
            this.sheet.around(null);
         }
      }
   }

   /**
    * A block that stands on a place.
    *
    * @param open which sides are free: above, below, front, back, right and left; null for all
    */
   private void cube(int layer, Function<class_243, Vector3f> view, double x, double y, double z, class_2960[] faces, boolean[] open) {
      Vector3f[] c = new Vector3f[8];

      for (int i = 0; i < 8; i++) {
         c[i] = view.apply(new class_243(x + (i & 1) - 0.5, y + (i >> 1 & 1), z + (i >> 2 & 1) - 0.5));
      }

      // Bottom left, bottom right, top right, top left, seen from outside
      int[][] sides = {{6, 7, 3, 2}, {0, 1, 5, 4}, {4, 5, 7, 6}, {1, 0, 2, 3}, {5, 1, 3, 7}, {0, 4, 6, 2}};
      float[] bright = {1.0F, 0.5F, 0.8F, 0.8F, 0.62F, 0.62F};
      this.sheet.at(layer);

      for (int i = 0; i < 6; i++) {
         Vector3f[] p = {c[sides[i][0]], c[sides[i][1]], c[sides[i][2]], c[sides[i][3]]};
         Vector3f normal = new Vector3f(p[1]).sub(p[0]).cross(new Vector3f(p[2]).sub(p[0]));
         if (open != null && !open[i] || normal.dot(p[0]) >= 0.0F) {
            continue;
         }

         int grey = Math.round(255.0F * bright[i]);
         net.minecraft.class_4588 pen = this.sheet.pen(faces[i == 0 ? 0 : i == 1 ? 2 : 1], false);

         for (int k = 0; k < 4; k++) {
            pen.method_22912(p[k].x, p[k].y, p[k].z).method_39415(0xFF000000 | grey << 16 | grey << 8 | grey).method_22913(k == 0 || k == 3 ? 0.0F : 1.0F, k < 2 ? 1.0F : 0.0F);
         }
      }

      this.sheet.around(null);
   }

   /** A corner of a cave with somebody in it. What stands closer than they do covers them. */
   private void cave(Function<class_243, Vector3f> view, float depth) {
      for (int row = 0; row < CAVE.length; row++) {
         for (int i = 0; i < 5; i++) {
            boolean wall = row < 3;
            int px = i - 2;
            int py = wall ? 2 - row : -1;
            int pz = wall ? -1 : row - 3;
            class_2960[] faces = switch (CAVE[row].charAt(i)) {
               case 'D' -> DIAMOND;
               case 'G' -> GOLD;
               case 'R' -> REDSTONE;
               default -> STONE;
            };
            boolean[] open = {
               !wall || row == 0, true, wall || row == 4, wall || row == 3, i == 4, i == 0
            };
            this.cube(view.apply(new class_243(px, py + 0.5, pz)).z > depth ? 12 : 0, view, px, py, pz, faces, open);
         }
      }
   }

   private static int red(boolean hurt) {
      return hurt ? 0xFFFF9A9A : -1;
   }

   private static class_4665 entry(Matrix4f matrix) {
      class_4587 pose = new class_4587();
      pose.method_34425(matrix);
      return pose.method_23760();
   }

   private static Vector3f middle(Matrix4f part, Vfx.Box box) {
      return part.transformPosition(new Vector3f(box.x() + box.w() / 2.0F, box.y() + box.h() / 2.0F, box.z() + box.d() / 2.0F).div(16.0F));
   }

   /** Every part of the body as the game would place it, seen from the camera. */
   private Matrix4f[] pose(Matrix4f camera, class_243 eye, class_243 me, double tipped, boolean airborne, boolean looks) {
      class_243 away = me.method_1020(eye);
      Matrix4f root = new Matrix4f(camera)
         .translate((float)away.field_1352, (float)away.field_1351, (float)away.field_1350)
         .rotateY((float)Math.toRadians(180.0 - this.yaw))
         .rotateZ((float)(tipped * Math.PI / 2.0))
         .scale(-0.9375F, -0.9375F, 0.9375F)
         .translate(0.0F, -1.501F, 0.0F);
      double swing = Math.cos(this.steps) * this.pace;
      double breath = this.time * 1.6;
      double back = this.hurt * 0.35;
      Matrix4f[] parts = new Matrix4f[6];
      parts[HEAD] = new Matrix4f(root)
         .rotateY((float)(looks ? 0.35 * Math.sin(this.time * 0.9) : 0.10 * Math.sin(this.time * 0.8)))
         .rotateX((float)(-back + (looks ? 0.18 * Math.sin(this.time * 0.7) : 0.0)));
      parts[BODY] = root;
      double out = 0.05 + 0.05 * Math.cos(breath) + (airborne ? 0.35 : 0.0) + back;
      parts[RIGHT_ARM] = limb(root, -5.0F, 2.0F, -swing, out);
      parts[LEFT_ARM] = limb(root, 5.0F, 2.0F, swing, -out);
      parts[RIGHT_LEG] = limb(root, -1.9F, 12.0F, swing * 1.4 + (airborne ? 0.45 : 0.0), airborne ? 0.08 : 0.0);
      parts[LEFT_LEG] = limb(root, 1.9F, 12.0F, -swing * 1.4 - (airborne ? 0.25 : 0.0), airborne ? -0.08 : 0.0);
      return parts;
   }

   private static Matrix4f limb(Matrix4f root, float x, float y, double forward, double out) {
      return new Matrix4f(root).translate(x / 16.0F, y / 16.0F, 0.0F).rotateZ((float)out).rotateX((float)forward);
   }

   /** A pool of light to stand in, and a shadow under the feet. */
   private void floor(Matrix4f camera, class_243 eye, class_243 at, float shadow) {
      this.sheet.around(Sheet.FLOOR);
      this.disc(camera, eye, class_243.field_1353.method_1019(at.method_1021(this.module instanceof Cape ? 1.0 : 0.0)), 2.3F, Vfx.GLOW, true, Vfx.light(0.20F));
      if (shadow > 0.05F) {
         this.disc(camera, eye, at, 0.62F, Vfx.SOFT, false, Math.round(170.0F * shadow) << 24);
      }

      this.sheet.around(null);
   }

   private void disc(Matrix4f camera, class_243 eye, class_243 at, float half, class_2960 texture, boolean light, int tint) {
      net.minecraft.class_4588 pen = this.sheet.pen(texture, light);

      for (int i = 0; i < 4; i++) {
         float x = i == 0 || i == 3 ? -half : half;
         float z = i < 2 ? half : -half;
         Vector3f p = camera.transformDirection(new Vector3f((float)(at.field_1352 + x - eye.field_1352), (float)(at.field_1351 - eye.field_1351), (float)(at.field_1350 + z - eye.field_1350)));
         pen.method_22912(p.x, p.y, p.z).method_39415(tint).method_22913(x < 0.0F ? 0.0F : 1.0F, z > 0.0F ? 1.0F : 0.0F);
      }
   }

   /** The sides of one part that can be seen, cut from the skin. */
   private void box(int part, class_2960 texture, Matrix4f matrix, Vfx.Box box, int u, int v, float loose, int tint) {
      float x1 = (box.x() - loose) / 16.0F;
      float y1 = (box.y() - loose) / 16.0F;
      float z1 = (box.z() - loose) / 16.0F;
      float x2 = (box.x() + box.w() + loose) / 16.0F;
      float y2 = (box.y() + box.h() + loose) / 16.0F;
      float z2 = (box.z() + box.d() + loose) / 16.0F;
      float w = box.w();
      float h = box.h();
      float d = box.d();
      this.tall = box == CapeSwing.BOX ? 32.0F : 64.0F;
      // Bottom left, bottom right, top right, top left, as on the picture of a skin
      this.side(part, texture, matrix, tint, 0.92F, u + d, v + d, w, h, x1, y2, z1, x2, y2, z1, x2, y1, z1, x1, y1, z1);
      this.side(part, texture, matrix, tint, 0.92F, u + d + w + d, v + d, w, h, x2, y2, z2, x1, y2, z2, x1, y1, z2, x2, y1, z2);
      this.side(part, texture, matrix, tint, 0.70F, u, v + d, d, h, x1, y2, z2, x1, y2, z1, x1, y1, z1, x1, y1, z2);
      this.side(part, texture, matrix, tint, 0.70F, u + d + w, v + d, d, h, x2, y2, z1, x2, y2, z2, x2, y1, z2, x2, y1, z1);
      this.side(part, texture, matrix, tint, 1.00F, u + d, v, w, d, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
      this.side(part, texture, matrix, tint, 0.50F, u + d + w, v, w, d, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1);
   }

   private void side(int part, class_2960 texture, Matrix4f matrix, int tint, float bright, float u, float v, float w, float h, float... at) {
      Vector3f[] corners = Vfx.points(at);

      for (Vector3f corner : corners) {
         matrix.transformPosition(corner);
      }

      Vector3f normal = new Vector3f(corners[1]).sub(corners[0]).cross(new Vector3f(corners[2]).sub(corners[0]));
      if (normal.dot(corners[0]) >= 0.0F) {
         return;
      }

      float left = u / 64.0F;
      float right = (u + w) / 64.0F;
      float top = v / this.tall;
      float bottom = (v + h) / this.tall;
      int argb = 0xFF000000 | Math.round((tint >> 16 & 0xFF) * bright) << 16 | Math.round((tint >> 8 & 0xFF) * bright) << 8 | Math.round((tint & 0xFF) * bright);
      this.sheet.skin(part, texture, corners, new float[]{left, bottom, right, bottom, right, top, left, top}, argb);
   }
}
