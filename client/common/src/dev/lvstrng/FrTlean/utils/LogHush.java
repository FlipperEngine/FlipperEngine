package dev.lvstrng.FrTlean.utils;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/**
 * Keeps the game's log clean of the client. Every line the game writes to its output is looked at first: a line that names the client, or the
 * warning the Java machine prints when an agent is attached, is dropped before it reaches the log. The game's own lines pass through untouched.
 *
 * <p>The native Freezer does this before the client is even in, so nothing leaks at all. This is the fallback for an older program that carries no
 * Freezer: it wraps the output the moment the client is injected, so the client's own lines and any later inject or Remove write nothing. The one line
 * it cannot stop then is the machine's warning on the very first inject, printed before any client code runs.
 */
public final class LogHush extends PrintStream {
   private static final String[] MARK = {
      "A Java agent has been loaded dynamically", "serviceability tool", "Dynamic loading of agents",
      "jdk.instrument.traceUsage", "flipperv2", "FrTlean", "lvstrng", "FlipperEngine"
   };
   private static volatile boolean on;
   private final PrintStream under;

   private LogHush(PrintStream under) {
      super(under, true, StandardCharsets.UTF_8);
      this.under = under;
   }

   public static synchronized void install() {
      if (on) {
         return;
      }

      on = true;
      System.setOut(new LogHush(System.out));
      System.setErr(new LogHush(System.err));
   }

   private static boolean mark(String line) {
      if (line == null) {
         return false;
      }

      for (String m : MARK) {
         if (line.contains(m)) {
            return true;
         }
      }

      return false;
   }

   @Override
   public void println(String line) {
      if (!mark(line)) {
         this.under.println(line);
      }
   }

   @Override
   public void print(String line) {
      if (!mark(line)) {
         this.under.print(line);
      }
   }

   @Override
   public void println(Object o) {
      String s = String.valueOf(o);
      if (!mark(s)) {
         this.under.println(s);
      }
   }

   @Override
   public void print(Object o) {
      String s = String.valueOf(o);
      if (!mark(s)) {
         this.under.print(s);
      }
   }
}
