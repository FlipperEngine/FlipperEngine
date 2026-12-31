package dev.lvstrng.FrTlean.module.setting;

import java.util.Arrays;

/** One colour, or a few that belong together. */
public final class ColorSetting extends Setting<ColorSetting> {
   private final int[] colors;
   private final int[] first;

   public ColorSetting(CharSequence name, int... colors) {
      super(name);
      this.colors = colors.clone();
      this.first = colors.clone();
   }

   public int size() {
      return this.colors.length;
   }

   /** Red, green and blue without a see-through part. */
   public int get(int index) {
      return this.colors[index];
   }

   public int get() {
      return this.colors[0];
   }

   public void set(int rgb) {
      this.set(0, rgb);
   }

   public void set(int index, int rgb) {
      this.colors[index] = rgb & 0xFFFFFF;
   }

   public void set(int[] all) {
      for (int i = 0; i < Math.min(all.length, this.colors.length); i++) {
         this.set(i, all[i]);
      }
   }

   @Override
   public void reset() {
      this.set(this.first);
   }

   public boolean same(int[] all) {
      return Arrays.equals(all, this.colors);
   }

   public String write() {
      StringBuilder text = new StringBuilder();

      for (int color : this.colors) {
         text.append(text.length() == 0 ? "" : "-").append(String.format("%06X", color));
      }

      return text.toString();
   }

   public void read(String text) {
      String[] parts = text.split("-");
      int[] wanted = new int[Math.min(parts.length, this.colors.length)];

      for (int i = 0; i < wanted.length; i++) {
         wanted[i] = Integer.parseInt(parts[i], 16);
      }

      this.set(wanted);
   }
}
