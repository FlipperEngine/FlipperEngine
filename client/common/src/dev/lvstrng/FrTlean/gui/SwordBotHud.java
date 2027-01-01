package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.client.Colors;
import dev.lvstrng.FrTlean.module.modules.sword.SwordMind;
import flipperv2.rt.Draw;
import java.awt.Color;
import java.util.Locale;
import net.minecraft.class_332;
import net.minecraft.class_408;

/** The fight on a small card: both healths, what the last two hits were worth, and what the bot does next and why. */
public final class SwordBotHud {
   private final String title;
   /** The numbers of hits are how many each side still survives. */
   public record Report(
      String style, String enemy, double distance, float health, float most, float theirHealth, float theirMost, int hitsLeft, int theirHitsLeft,
      SwordMind.Mark dealt, long dealtAt, SwordMind.Mark took, long tookAt, String next, String why, int landed, int swung
   ) {
   }

   private static final float WIDTH = 268.0F;
   private static final float TALL = 158.0F;
   private static final float SMALL = 52.0F;
   private final HudBox box = new HudBox(0.13F, 0.62F);
   private float mine;
   private float theirs;
   private float open;
   private long lastFrame;

   public SwordBotHud(String title) {
      this.title = title;
   }

   public void press(int button, int action) {
      if (button == 0) {
         if (action == 1 && FrTlean.mc.field_1755 instanceof class_408) {
            this.box.grab();
         } else {
            this.box.release();
         }
      }
   }

   public void edit(class_332 context) {
      Draw.begin(context);
      this.box.edit(context, this.box.isGrabbed());
      Draw.end(context);
   }

   private static Color color(int rgb, float alpha) {
      return new Color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, alpha))));
   }

   public void draw(class_332 context, Report now) {
      if (FrTlean.mc.field_1755 != null && !(FrTlean.mc.field_1755 instanceof class_408)) {
         return;
      }

      long time = System.nanoTime();
      float delta = this.lastFrame == 0L ? 0.016F : Math.min(0.05F, (time - this.lastFrame) / 1.0E9F);
      this.lastFrame = time;
      boolean fights = now.enemy() != null;
      this.open += ((fights ? 1.0F : 0.0F) - this.open) * (1.0F - (float)Math.exp(-14.0F * delta));
      if (fights) {
         this.mine += (part(now.health(), now.most()) - this.mine) * (1.0F - (float)Math.exp(-10.0F * delta));
         this.theirs += (part(now.theirHealth(), now.theirMost()) - this.theirs) * (1.0F - (float)Math.exp(-10.0F * delta));
      }

      float u = HudBox.windowHeight() / 810.0F * this.box.scale;
      float tall = SMALL + (TALL - SMALL) * this.open;
      this.box.place(WIDTH * u, tall * u);
      float x = this.box.left;
      float y = this.box.top;
      int accent = Colors.active() ? Colors.main().getRGB() & 0xFFFFFF : 0xFFFFFF;
      Draw.begin(context);
      ClickGui.rect(context, color(0xFFFFFF, 0.14F), x - u, y - u, (WIDTH + 2.0F) * u, (tall + 2.0F) * u, 15.0F * u);
      ClickGui.rect(context, color(0x0A0A0C, 0.86F), x, y, WIDTH * u, tall * u, 14.0F * u);
      this.words(context, UiFont.HOST_BOLD, this.title, x + 14 * u, y + 18 * u, 17 * u, 0xFFFFFF, 1.0F);
      this.right(context, UiFont.HOST, now.style().replace('_', ' '), x + (WIDTH - 14) * u, y + 18 * u, 14 * u, accent, 0.9F);
      float shown = Math.max(0.0F, this.open * 1.4F - 0.4F);
      if (!fights) {
         this.words(context, UiFont.HOST, "Looking for a player", x + 14 * u, y + 37 * u, 13 * u, 0xFFFFFF, 0.55F * (1.0F - this.open));
         Draw.end(context);
         return;
      }

      this.words(context, UiFont.HOST, now.enemy(), x + 14 * u, y + 37 * u, 13 * u, 0xFFFFFF, 0.6F * shown);
      this.right(context, UiFont.HOST, String.format(Locale.ROOT, "%.1f m", now.distance()), x + (WIDTH - 14) * u, y + 37 * u, 13 * u, 0xFFFFFF, 0.6F * shown);
      this.bar(context, "You", now.health(), this.mine, now.hitsLeft(), x, y + 55 * u, u, accent, shown);
      this.bar(context, "Them", now.theirHealth(), this.theirs, now.theirHitsLeft(), x, y + 75 * u, u, 0xFF6060, shown);
      this.mark(context, "Dealt", now.dealt(), now.dealtAt(), x + 14 * u, y + 101 * u, u, accent, shown);
      this.mark(context, "Took", now.took(), now.tookAt(), x + (WIDTH / 2.0F + 4) * u, y + 101 * u, u, 0xFF6060, shown);
      this.words(context, UiFont.HOST_BOLD, now.next(), x + 14 * u, y + 125 * u, 15 * u, 0xFFFFFF, shown);
      this.words(context, UiFont.HOST, now.why(), x + 14 * u, y + 142 * u, 13 * u, 0xFFFFFF, 0.6F * shown);
      if (now.swung() > 0) {
         this.right(context, UiFont.HOST, Math.round(100.0F * now.landed() / now.swung()) + "% land", x + (WIDTH - 14) * u, y + 142 * u, 13 * u, 0xFFFFFF, 0.6F * shown);
      }

      Draw.end(context);
   }

   private static float part(float health, float most) {
      return Math.max(0.0F, Math.min(1.0F, health / Math.max(1.0F, most)));
   }

   private void words(class_332 context, UiFont font, String text, float x, float y, float size, int rgb, float alpha) {
      font.draw(context, text, x, y, size, color(rgb, alpha).getRGB());
   }

   private void right(class_332 context, UiFont font, String text, float x, float y, float size, int rgb, float alpha) {
      this.words(context, font, text, x - font.width(text, size), y, size, rgb, alpha);
   }

   private void bar(class_332 context, String name, float health, float full, int hits, float x, float y, float u, int rgb, float alpha) {
      this.words(context, UiFont.HOST, name, x + 14 * u, y, 13 * u, 0xFFFFFF, 0.75F * alpha);
      float from = x + 54 * u;
      float wide = 112 * u;
      ClickGui.rect(context, color(0xFFFFFF, 0.13F * alpha), from, y - 3 * u, wide, 6 * u, 3 * u);
      ClickGui.rect(context, color(rgb, alpha), from, y - 3 * u, wide * full, 6 * u, 3 * u);
      String left = String.format(Locale.ROOT, "%.1f", health) + "  " + (hits > 99 ? "99+" : hits) + (hits == 1 ? " hit" : " hits");
      this.right(context, UiFont.HOST, left, x + (WIDTH - 14) * u, y, 13 * u, 0xFFFFFF, 0.75F * alpha);
   }

   private void mark(class_332 context, String name, SwordMind.Mark mark, long at, float x, float y, float u, int rgb, float alpha) {
      float fresh = Math.max(0.0F, 1.0F - (System.currentTimeMillis() - at) / 500.0F);
      ClickGui.rect(context, color(mark == null ? 0xFFFFFF : rgb, (0.09F + 0.30F * (mark == null ? 0.0F : fresh)) * alpha), x, y - 11 * u, 116 * u, 22 * u, 7 * u);
      this.words(context, UiFont.HOST, name, x + 8 * u, y, 12 * u, 0xFFFFFF, 0.6F * alpha);
      String text = mark == null ? "none" : mark.score() == 0 ? mark.word() : mark.word() + " " + String.format(Locale.ROOT, "%.1f", mark.damage());
      this.right(context, UiFont.HOST_BOLD, text, x + 108 * u, y, 13 * u, 0xFFFFFF, (mark == null ? 0.4F : 1.0F) * alpha);
   }
}
