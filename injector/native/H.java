import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * The game's log, filtered. The native Freezer defines this class and calls install() before the client is put in, so no line that names the client,
 * and no warning the Java machine prints when an agent is attached, is ever written. Every other line the game logs passes through untouched.
 *
 * <p>All PrintStream methods are covered (println, print, write, format, append) so nothing slips through raw byte writes.
 * Log4j2's logging context also gets a filter via reflection, so lines that go straight to latest.log are dropped too.
 */
public final class H extends PrintStream {
   private static final String[] MARK = {
      "A Java agent has been loaded dynamically", "serviceability tool", "Dynamic loading of agents",
      "jdk.instrument.traceUsage",
      "flipperv2", "FrTlean", "lvstrng",
      "FlipperEngine", "flipperengine"
   };
   private static volatile boolean on;
   private final PrintStream under;

   private H(PrintStream under) {
      super(new OutputStream() {
         @Override public void write(int b) {}
      }, true, StandardCharsets.UTF_8);
      this.under = under;
   }

   public static synchronized void install() {
      if (on) {
         return;
      }
      on = true;
      System.setOut(new H(System.out));
      System.setErr(new H(System.err));
      hushLog4j();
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

   // --- String-level ---

   @Override public void println(String line) { if (!mark(line)) this.under.println(line); }
   @Override public void print(String line)   { if (!mark(line)) this.under.print(line); }
   @Override public void println(Object o)     { String s = String.valueOf(o); if (!mark(s)) this.under.println(s); }
   @Override public void print(Object o)       { String s = String.valueOf(o); if (!mark(s)) this.under.print(s); }

   // --- Byte-level (Log4j ConsoleAppender + launcher pipe) ---

   @Override public void write(byte[] buf, int off, int len) {
      String s = new String(buf, off, len, StandardCharsets.UTF_8);
      if (!mark(s)) { try { this.under.write(buf, off, len); } catch (Exception e) {} }
   }
   @Override public void write(byte[] buf) { write(buf, 0, buf.length); }
   @Override public void write(int b) { this.under.write(b); }

   // --- Format / printf / append ---

   @Override public PrintStream format(String fmt, Object... a) { String s = String.format(fmt, a); if (!mark(s)) this.under.print(s); return this; }
   @Override public PrintStream format(java.util.Locale l, String fmt, Object... a) { String s = String.format(l, fmt, a); if (!mark(s)) this.under.print(s); return this; }
   @Override public PrintStream printf(String fmt, Object... a) { return format(fmt, a); }
   @Override public PrintStream printf(java.util.Locale l, String fmt, Object... a) { return format(l, fmt, a); }
   @Override public PrintStream append(CharSequence c) { String s = String.valueOf(c); if (!mark(s)) this.under.append(c); return this; }
   @Override public PrintStream append(CharSequence c, int i, int j) { String s = String.valueOf(c).substring(i, j); if (!mark(s)) this.under.append(c, i, j); return this; }

   @Override public void flush() { this.under.flush(); }
   @Override public void close() { this.under.close(); }

   // --- Log4j2 filter ---

   @SuppressWarnings({"unchecked", "rawtypes"})
   private static void hushLog4j() {
      try {
         Class<?> lm = find("org.apache.logging.log4j.LogManager");
         if (lm == null) return;
         ClassLoader cl = lm.getClassLoader();
         Object ctx = lm.getMethod("getContext", boolean.class).invoke(null, false);
         Object cfg = ctx.getClass().getMethod("getConfiguration").invoke(ctx);
         Class<?> res = Class.forName("org.apache.logging.log4j.core.Filter$Result", false, cl);
         Object DENY = Enum.valueOf((Class) res, "DENY");
         Object NEUTRAL = Enum.valueOf((Class) res, "NEUTRAL");
         Class<?> rf = Class.forName("org.apache.logging.log4j.core.filter.RegexFilter", false, cl);
         String regex = "(?s).*(flipperv2|FrTlean|lvstrng|FlipperEngine|flipperengine).*";
         Object f;
         try { f = rf.getMethod("createFilter", String.class, String[].class, boolean.class, res, res).invoke(null, regex, null, false, DENY, NEUTRAL); }
         catch (NoSuchMethodException e) { try { f = rf.getMethod("createFilter", String.class, res, res).invoke(null, regex, DENY, NEUTRAL); } catch (NoSuchMethodException e2) { return; } }
         Class<?> fi = Class.forName("org.apache.logging.log4j.core.Filter", false, cl);
         Map<String, ?> apps = (Map<String, ?>) cfg.getClass().getMethod("getAppenders").invoke(cfg);
         for (Object a : apps.values()) { try { a.getClass().getMethod("addFilter", fi).invoke(a, f); } catch (Exception ignored) {} }
         try { Object rl = cfg.getClass().getMethod("getRootLogger").invoke(cfg); rl.getClass().getMethod("addFilter", fi).invoke(rl, f); } catch (Exception ignored) {}
         ctx.getClass().getMethod("updateLoggers").invoke(ctx);
      } catch (Throwable ignored) {}
   }

   private static Class<?> find(String name) {
      for (ClassLoader cl : new ClassLoader[]{ Thread.currentThread().getContextClassLoader(), ClassLoader.getSystemClassLoader(), H.class.getClassLoader() }) {
         if (cl == null) continue;
         try { return Class.forName(name, false, cl); } catch (ClassNotFoundException ignored) {}
      }
      return null;
   }
}
