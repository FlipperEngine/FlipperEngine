package dev.lvstrng.FrTlean.utils;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/**
 * Keeps the game's log clean of the client. Every line the game writes to its output is looked at first: a line that names the client, or the
 * warning the Java machine prints when an agent is attached, is dropped before it reaches the log. The game's own lines pass through unchanged.
 *
 * <p>It wraps the output the moment the client is first injected and stays for as long as the game runs, so a later inject, Remove or Self Destruct
 * writes nothing either. The one line it cannot stop is the machine's warning on the very first inject, which is printed before any client code runs.
 */
public final class LogHush {
   private static final String[] MARKS = {"flipperv2", "FrTlean", "lvstrng", "FlipperEngine", "A Java agent has been loaded dynamically"};
   private static volatile boolean on;

   private LogHush() {
   }

   public static synchronized void install() {
      if (on) {
         return;
      }

      on = true;
      System.setOut(wrap(System.out));
      System.setErr(wrap(System.err));
   }

   private static PrintStream wrap(PrintStream under) {
      return new PrintStream(new OutputStream() {
         private final ByteArrayOutputStream line = new ByteArrayOutputStream(192);

         @Override
         public synchronized void write(int b) {
            this.line.write(b);
            if (b == '\n') {
               this.end();
            }
         }

         @Override
         public synchronized void write(byte[] bytes, int off, int len) {
            for (int i = 0; i < len; i++) {
               this.write(bytes[off + i]);
            }
         }

         @Override
         public synchronized void flush() {
            // A line still being written is held, so half of it is never judged and let through by mistake.
            under.flush();
         }

         private void end() {
            byte[] bytes = this.line.toByteArray();
            this.line.reset();
            if (clean(new String(bytes, StandardCharsets.UTF_8))) {
               under.write(bytes, 0, bytes.length);
               under.flush();
            }
         }
      }, true, StandardCharsets.UTF_8);
   }

   private static boolean clean(String text) {
      for (String mark : MARKS) {
         if (text.contains(mark)) {
            return false;
         }
      }

      return true;
   }
}
