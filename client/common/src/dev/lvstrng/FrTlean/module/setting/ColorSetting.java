package dev.lvstrng.FrTlean.module.setting;

import java.util.Locale;

/** One colour, without a see-through part. */
public final class ColorSetting extends Setting<ColorSetting> {
   private final int first;
   private int color;

   public ColorSetting(CharSequence name, int color) {
      super(name);
      this.first = color;
      this.color = color;
   }

   public int get() {
      return this.color;
   }

   public void set(int rgb) {
      this.color = rgb & 0xFFFFFF;
   }

   @Override
   public void reset() {
      this.color = this.first;
   }

   public String write() {
      return String.format(Locale.ROOT, "%06X", this.color);
   }

   public void read(String text) {
      this.set(Integer.parseInt(text, 16));
   }
}
