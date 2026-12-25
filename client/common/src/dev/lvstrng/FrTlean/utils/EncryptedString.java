package dev.lvstrng.FrTlean.utils;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

public class EncryptedString implements CharSequence {
   char[] key;
   char[] value;

   public EncryptedString(String s) {
      int i = s.length();
      char[] achar = new char[Math.min(i, 64)];
      ThreadLocalRandom threadlocalrandom = ThreadLocalRandom.current();

      for (int j = 0; j < achar.length; j++) {
         achar[j] = (char)threadlocalrandom.nextInt(65535);
      }

      char[] achar1 = s.toCharArray();
      doIter(achar1, achar, 0, achar1.length);
      this.key = achar;
      this.value = achar1;
   }

   public static EncryptedString of(String s) {
      return new EncryptedString(s);
   }

   public static EncryptedString of(String encrypted, String key) {
      return new EncryptedString(encrypted.toCharArray(), key.toCharArray());
   }

   private static void doIter(char[] c, char[] v, int offset, int length) {
      for (int i = offset; i < offset + length; i++) {
         c[i] ^= v[i % v.length];
      }
   }

   public EncryptedString(char[] value, char[] key) {
      this.key = key;
      this.value = value;
   }

   @Override
   public int length() {
      return this.value.length;
   }

   @Override
   public char charAt(int index) {
      return (char)(this.value[index] ^ this.key[index % this.key.length]);
   }

   @Override
   public String toString() {
      char[] achar = Arrays.copyOf(this.value, this.value.length);
      doIter(achar, this.key, 0, achar.length);
      return new String(achar).intern();
   }

   @Override
   public CharSequence subSequence(int start, int end) {
      int i = end - start;
      char[] achar = new char[i];
      char[] achar1 = new char[i];
      System.arraycopy(this.value, start, achar, 0, i);

      for (int j = 0; j < i; j++) {
         achar1[j] = this.key[(start + j) % this.key.length];
      }

      return new EncryptedString(achar, achar1);
   }
}
