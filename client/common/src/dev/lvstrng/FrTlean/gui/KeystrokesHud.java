package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.module.modules.vfx.Keystrokes;
import dev.lvstrng.FrTlean.utils.KeyUtils;
import dev.lvstrng.FrTlean.utils.Press;
import flipperv2.rt.Draw;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.class_304;
import net.minecraft.class_315;
import net.minecraft.class_332;
import net.minecraft.class_408;
import net.minecraft.class_4587;

/** The keyboard and the mouse of the Keystrokes module. */
public final class KeystrokesHud {
   /** Where the round corners of a key cap end, as a share of its picture. */
   private static final float CORNER = 0.25F;
   private static final Picture CAP = new Picture("vfx/cap.png");
   private static final Picture GLOW = new Picture("vfx/cap-glow.png");
   private static final Key[] KEYBOARD = rows(
      new String[]{"1:49 2:50 3:51 4:52 5:53 6:54 7:55 8:56 9:57 0:48", "Tab:258:1.35 Q:81 W:87 E:69 R:82 T:84 Y:89 U:85 I:73 O:79 P:80", "A:65 S:83 D:68 F:70 G:71 H:72 J:74 K:75 L:76", "Shift:340:2.15 Z:90 X:88 C:67 V:86 B:66 N:78 M:77", "Ctrl:341:1.6 Alt:342:1.35 Space:32:5.2"},
      new float[]{1.0F, 0.0F, 1.6F, 0.0F, 0.0F}
   );
   private static final Key[] MOVEMENT = rows(new String[]{"W:87", "A:65 S:83 D:68", "Shift:340:1.45 Space:32:1.45"}, new float[]{1.0F, 0.0F, 0.0F});

   private record Key(String name, int code, float x, float y, float width) {
   }

   private record Typed(String name, long at) {
   }

   private final HudBox keyboard = new HudBox(0.155F, 0.16F);
   private final HudBox mouse = new HudBox(0.355F, 0.165F);
   private final Map<Integer, Long> held = new HashMap<>();
   private final Set<Integer> walking = new HashSet<>();
   private final Map<Integer, Float> depth = new HashMap<>();
   private final Deque<Typed> typed = new ArrayDeque<>();
   private final Deque<Long> leftClicks = new ArrayDeque<>();
   private final Deque<Long> rightClicks = new ArrayDeque<>();
   /** What is pressed on the menu's stage, over and over: the button, and from when until when, in seconds. */
   private static final float[][] PLAY = {
      {87, 0.2F, 3.0F}, {68, 0.8F, 1.4F}, {32, 1.2F, 1.4F}, {0, 1.7F, 1.78F}, {0, 1.95F, 2.03F}, {0, 2.2F, 2.28F}, {65, 2.4F, 3.0F}, {340, 3.2F, 3.7F}, {1, 3.4F, 3.5F}
   };
   private static final double PLAYED = 4.4;
   private boolean plays;
   private double playing;
   private long lastFrame;
   private float delta;

   private static Key[] rows(String[] rows, float[] indent) {
      List<Key> keys = new ArrayList<>();

      for (int row = 0; row < rows.length; row++) {
         float x = indent[row];

         for (String entry : rows[row].split(" ")) {
            String[] parts = entry.split(":");
            float width = parts.length > 2 ? Float.parseFloat(parts[2]) : 1.0F;
            keys.add(new Key(parts[0], Integer.parseInt(parts[1]), x, row, width));
            x += width + 0.1F;
         }
      }

      return keys.toArray(new Key[0]);
   }

   public void reset() {
      this.keyboard.reset();
      this.mouse.reset();
   }

   public void press(int button, int action) {
      if (FrTlean.mc.field_1755 != null) {
         // Nothing typed into a screen is shown, it could be a password.
         this.held.clear();
         if (button == 0 && FrTlean.mc.field_1755 instanceof class_408) {
            if (action == 1) {
               this.grab();
            } else if (action == 0) {
               this.release();
            }
         }

         return;
      }

      this.release();
      this.take(button, action);
   }

   private void take(int button, int action) {
      long now = System.nanoTime();
      if (action == 1) {
         this.held.put(button, now);
         String name = button == 0 ? "Left click" : button == 1 ? "Right click" : String.valueOf(KeyUtils.getKey(button));
         if (this.typed.isEmpty() || !this.typed.peekLast().name().equals(name)) {
            this.typed.addLast(new Typed(name, now));
         } else {
            this.typed.pollLast();
            this.typed.addLast(new Typed(name, now));
         }

         if (this.typed.size() > 6) {
            this.typed.pollFirst();
         }

         if (button < 2 && button >= 0) {
            (button == 0 ? this.leftClicks : this.rightClicks).addLast(now);
         }
      } else if (action == 0) {
         this.held.remove(button);
      }
   }

   private static int perSecond(Deque<Long> clicks) {
      long now = System.nanoTime();

      while (!clicks.isEmpty() && now - clicks.peekFirst() > 1_000_000_000L) {
         clicks.pollFirst();
      }

      return clicks.size();
   }

   /** How far down a key is, from 0 to 1. A click that is over within a frame still shows. */
   private float depth(int code) {
      Long since = this.held.get(code);
      boolean down = since != null;
      boolean walks = !this.plays && this.walking.contains(code);
      if (down && !walks && !this.plays && System.nanoTime() - since > 300_000_000L && !KeyUtils.isKeyPressed(code)) {
         // Its release went to another window.
         this.held.remove(code);
         down = false;
      }

      down |= walks;

      float at = this.depth.getOrDefault(code, 0.0F);
      at += ((down ? 1.0F : 0.0F) - at) * (1.0F - (float)Math.exp(-(down ? 48.0F : 13.0F) * this.delta));
      this.depth.put(code, at);
      return at;
   }

   /** The keys he walks with right now, whoever holds them: the player or a module. */
   private void walks() {
      this.walking.clear();
      class_315 options = FrTlean.mc.field_1690;

      for (class_304 key : new class_304[]{options.field_1894, options.field_1881, options.field_1913, options.field_1849, options.field_1903}) {
         if (key.method_1434()) {
            this.walking.add(Press.keyCode(key));
         }
      }
   }

   public void draw(class_332 context) {
      if (FrTlean.mc.field_1755 != null && !(FrTlean.mc.field_1755 instanceof class_408)) {
         return;
      }

      long now = System.nanoTime();
      this.delta = this.lastFrame == 0L ? 0.016F : Math.min(0.05F, (now - this.lastFrame) / 1.0E9F);
      this.lastFrame = now;
      this.walks();
      float windowHeight = HudBox.windowHeight();
      Draw.begin(context);
      Key[] keys = keys();
      float columns = columns(keys);
      float rows = keys[keys.length - 1].y() * 1.1F + 1.0F;
      float unit = Math.round(windowHeight * 0.038F * this.keyboard.scale);
      float words = Keystrokes.last.getValue() ? unit * 0.95F : 0.0F;
      this.keyboard.place(columns * unit, rows * unit + words);
      this.board(context, keys, this.keyboard.left, this.keyboard.top, unit, words, now);
      if (Keystrokes.mouse.getValue()) {
         unit = Math.round(windowHeight * 0.038F * this.mouse.scale);
         this.mouse.place(unit * 4.0F, unit * 5.4F);
         this.mouse(context, this.mouse.left, this.mouse.top, unit);
      }

      Draw.end(context);
   }

   private static Key[] keys() {
      return Keystrokes.layout.getMode() == Keystrokes.Layout.Movement ? MOVEMENT : KEYBOARD;
   }

   private static float columns(Key[] keys) {
      float columns = 0.0F;

      for (Key key : keys) {
         columns = Math.max(columns, key.x() + key.width());
      }

      return columns;
   }

   /** On the menu's stage, pressed by nobody. Call between Draw.begin and Draw.end. */
   public void stage(class_332 context, float x, float y, float width, float height, double delta) {
      this.plays = true;
      this.delta = (float)delta;
      this.playing = (this.playing + delta) % PLAYED;

      for (float[] press : PLAY) {
         int code = (int)press[0];
         boolean down = false;

         for (float[] other : PLAY) {
            down |= (int)other[0] == code && this.playing >= other[1] && this.playing < other[2];
         }

         if (down != this.held.containsKey(code)) {
            this.take(code, down ? 1 : 0);
         }
      }

      Key[] keys = keys();
      boolean mouse = Keystrokes.mouse.getValue();
      float columns = columns(keys);
      float rows = keys[keys.length - 1].y() * 1.1F + 1.0F;
      float across = columns + (mouse ? 4.8F : 0.0F);
      float unit = Math.min(Math.min(width / (across + 1.2F), height / (Math.max(rows + 0.95F, 5.4F) + 1.0F)), 26.0F);
      float words = Keystrokes.last.getValue() ? unit * 0.95F : 0.0F;
      float left = x + (width - across * unit) / 2.0F;
      float middle = y + height / 2.0F;
      this.board(context, keys, left, middle - (rows * unit + words) / 2.0F, unit, words, System.nanoTime());
      if (mouse) {
         this.mouse(context, left + (columns + 0.8F) * unit, middle - 2.7F * unit, unit);
      }
   }

   private void board(class_332 context, Key[] keys, float left, float top, float unit, float words, long now) {
      if (words > 0.0F) {
         this.words(context, left, top + words * 0.42F, unit, now);
      }

      float[] down = new float[keys.length];

      for (int i = 0; i < keys.length; i++) {
         down[i] = this.depth(keys[i].code());
      }

      for (Part part : Part.values()) {
         for (int i = 0; i < keys.length; i++) {
            Key key = keys[i];
            float x = left + key.x() * unit;
            float y = top + words + key.y() * 1.1F * unit;
            this.key(context, part, key.name(), x, y, key.width() * unit, unit, down[i], unit * (key.name().length() > 1 ? 0.52F : 0.64F));
         }
      }
   }

   private void words(class_332 context, float x, float y, float unit, long now) {
      this.typed.removeIf(word -> now - word.at() > 1_900_000_000L);

      for (Typed word : this.typed) {
         double age = (now - word.at()) / 1.0E9;
         float alpha = (float)Math.max(0.0, Math.min(1.0, (1.9 - age) / 0.5));
         float size = unit * 0.80F;
         HudBox.shadowed(context, word.name(), x, y, size, alpha);
         x += UiFont.HOST_BOLD.width(word.name(), size) + unit * 0.42F;
      }
   }

   /** All keys get one of these before the next one's turn: every change of the picture is an order of its own to the graphics card. */
   private enum Part { GLOW, CAP, NAME }

   private void key(class_332 context, Part part, String name, float x, float y, float width, float height, float down, float size) {
      float shrink = 1.0F - 0.07F * down;
      class_4587 pose = Draw.pose(context);
      pose.method_22903();
      pose.method_46416(x + width / 2.0F, y + height / 2.0F + height * 0.05F * down, 0.0F);
      pose.method_22905(shrink, shrink, 1.0F);
      float w = width / 2.0F;
      float h = height / 2.0F;
      if (part == Part.GLOW) {
         float light = Keystrokes.glow.getValueFloat() / 10.0F;
         float reach = height * (0.30F + 0.26F * down);
         slices(context, GLOW, -w - reach, -h - reach, width + reach * 2.0F, height + reach * 2.0F, height * 0.42F + reach, 0.5F, light * (0.30F + 0.70F * down));
      } else if (part == Part.CAP) {
         slices(context, CAP, -w, -h, width, height, height * 0.32F, CORNER, 0.66F + 0.34F * down);
      } else if (name != null) {
         UiFont.HOST_BOLD.draw(context, name, -UiFont.HOST_BOLD.width(name, size) / 2.0F, 0.0F, size, down > 0.5F ? 0xFF000000 : 0xFF2A2A2A);
      }

      pose.method_22909();
   }

   /** A picture whose corners keep their shape while its middle is stretched. */
   private static void slices(class_332 context, Picture picture, float x, float y, float width, float height, float corner, float share, float alpha) {
      if (alpha <= 0.01F) {
         return;
      }

      corner = Math.min(corner, Math.min(width, height) / 2.0F);
      float[] xs = {x, x + corner, x + width - corner, x + width};
      float[] ys = {y, y + corner, y + height - corner, y + height};
      float[] uv = {0.0F, share, 1.0F - share, 1.0F};

      for (int row = 0; row < 3; row++) {
         for (int column = 0; column < 3; column++) {
            float w = xs[column + 1] - xs[column];
            float h = ys[row + 1] - ys[row];
            if (w > 0.0F && h > 0.0F) {
               picture.draw(context, xs[column], ys[row], w, h, uv[column], uv[row], uv[column + 1], uv[row + 1], 0.0F, alpha);
            }
         }
      }
   }

   private void mouse(class_332 context, float x, float y, float unit) {
      float width = unit * 4.0F;
      float left = this.depth(0);
      float right = this.depth(1);
      float wheel = this.depth(2);

      for (Part part : new Part[]{Part.GLOW, Part.CAP}) {
         this.key(context, part, null, x, y, unit * 1.95F, unit * 2.35F, left, 0.0F);
         this.key(context, part, null, x + unit * 2.05F, y, unit * 1.95F, unit * 2.35F, right, 0.0F);
         this.key(context, part, null, x, y + unit * 2.45F, width, unit * 2.95F, 0.0F, 0.0F);
      }

      // The wheel sits in the gap between both buttons.
      slices(context, CAP, x + unit * 1.72F, y + unit * 0.55F, unit * 0.56F, unit * 1.15F, unit * 0.26F, CORNER, 1.0F);
      HudBox.rect(context, x + unit * 1.86F, y + unit * (0.72F + 0.05F * wheel), unit * 0.28F, unit * 0.81F, wheel > 0.5F ? 0xFF000000 : 0xFF3A3A3A);
      count(context, x + unit * 1.0F, y + unit * 3.55F, unit, perSecond(this.leftClicks));
      count(context, x + unit * 3.0F, y + unit * 3.55F, unit, perSecond(this.rightClicks));
      String label = "CPS";
      UiFont.HOST_BOLD.draw(context, label, x + width / 2.0F - UiFont.HOST_BOLD.width(label, unit * 0.62F) / 2.0F, y + unit * 4.72F, unit * 0.62F, 0xFF2A2A2A);
   }

   private static void count(class_332 context, float x, float y, float unit, int clicks) {
      String text = String.valueOf(clicks);
      float size = unit * 1.35F;
      UiFont.HOST_BOLD.draw(context, text, x - UiFont.HOST_BOLD.width(text, size) / 2.0F, y, size, 0xFF000000);
   }

   // Moving and resizing while the chat is open

   private HudBox[] boxes() {
      return Keystrokes.mouse.getValue() ? new HudBox[]{this.mouse, this.keyboard} : new HudBox[]{this.keyboard};
   }

   private void grab() {
      for (HudBox box : this.boxes()) {
         if (box.grab()) {
            return;
         }
      }
   }

   private void release() {
      this.keyboard.release();
      this.mouse.release();
   }

   public void edit(class_332 context) {
      Draw.begin(context);

      for (HudBox box : this.boxes()) {
         box.edit(context, this.keyboard.isGrabbed() || this.mouse.isGrabbed());
      }

      Draw.end(context);
   }
}
