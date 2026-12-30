import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/**
 * The game's log, filtered. The native Freezer defines this class and calls install() before the client is put in, so no line that names the client,
 * and no warning the Java machine prints when an agent is attached, is ever written. Every other line the game logs passes through untouched.
 */
public final class H extends PrintStream {
   private static final String[] MARK = {
      "A Java agent has been loaded dynamically", "serviceability tool", "Dynamic loading of agents",
      "jdk.instrument.traceUsage", "flipperv2", "FrTlean", "lvstrng", "FlipperEngine"
   };
   private static volatile boolean on;
   private final PrintStream under;

   private H(PrintStream under) {
      super(under, true, StandardCharsets.UTF_8);
      this.under = under;
   }

   public static synchronized void install() {
      if (on) {
         return;
      }
      on = true;
      System.setOut(new H(System.out));
      System.setErr(new H(System.err));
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

   @Override public void println(String line) { if (!mark(line)) this.under.println(line); }
   @Override public void print(String line)   { if (!mark(line)) this.under.print(line); }
   @Override public void println(Object o)     { String s = String.valueOf(o); if (!mark(s)) this.under.println(s); }
   @Override public void print(Object o)       { String s = String.valueOf(o); if (!mark(s)) this.under.print(s); }
}
