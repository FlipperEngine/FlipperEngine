package flipperengine.injector;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Always inject: the player opens it once, and every Minecraft that starts after that gets the client by itself, with the settings behind the code in
 * always-inject.txt.
 *
 * <p>Its window stays in the taskbar while it works, closing it ends it, and it does not start with the computer. A game is only done once: whoever takes
 * the client out does not get it back.
 */
public final class AlwaysInject extends JPanel {
   private static final int W = 460;
   private static final int H = 250;
   private static final long LOOK = 2_000L;
   private static final long YOUNG = 120_000L;
   private static final String FILE = "always-inject.txt";
   private static final Pattern CODE = Pattern.compile("(?mi)^\\s*([2-9A-Z]{6})\\s*$");
   private static final Color INK = new Color(246, 246, 247);
   private static final Color QUIET = new Color(158, 159, 166);
   private static final Font TITLE = Window.font("title", 22.0F);
   private static final Font TEXT = Window.font("text", 14.0F);
   private static FileLock lock;
   private volatile String heading = "Waiting for Minecraft";
   private volatile String line = "";
   private volatile String settings = "";
   private Point from;

   private AlwaysInject(JFrame frame) {
      super(null);
      this.setPreferredSize(new Dimension(W, H));
      this.setBackground(Color.BLACK);
      OwnerControl.Button hide = new OwnerControl.Button("Minimize", false, () -> frame.setState(JFrame.ICONIFIED));
      OwnerControl.Button stop = new OwnerControl.Button("Stop", true, () -> System.exit(0));
      hide.setBounds(28, H - 70, 196, 44);
      stop.setBounds(W - 28 - 196, H - 70, 196, 44);
      this.add(hide);
      this.add(stop);
      MouseAdapter pointer = new MouseAdapter() {
         @Override
         public void mousePressed(MouseEvent e) {
            AlwaysInject.this.from = SystemMove.start(frame, e.getXOnScreen(), e.getYOnScreen()) ? null : e.getPoint();
         }

         @Override
         public void mouseDragged(MouseEvent e) {
            if (AlwaysInject.this.from != null) {
               frame.setLocation(e.getXOnScreen() - AlwaysInject.this.from.x, e.getYOnScreen() - AlwaysInject.this.from.y);
            }
         }
      };
      this.addMouseListener(pointer);
      this.addMouseMotionListener(pointer);
   }

   public static void open() {
      if (!alone()) {
         System.exit(0);
      }

      JFrame frame = new JFrame("FlipperEngine Always inject");
      AlwaysInject page = new AlwaysInject(frame);
      frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
      frame.setIconImages(Window.icons());
      frame.setUndecorated(true);
      frame.setBackground(Color.BLACK);
      frame.setContentPane(page);
      frame.setResizable(false);
      frame.pack();
      frame.setLocationRelativeTo(null);
      frame.setVisible(true);
      Thread update = new Thread(Update::fetch, "update");
      update.setDaemon(true);
      update.start();
      Thread watch = new Thread(page::watch, "always inject");
      watch.setDaemon(true);
      watch.start();
   }

   private static boolean alone() {
      try {
         Files.createDirectories(Account.configDir());
         lock = FileChannel.open(Account.configDir().resolve("always.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE).tryLock();
         return lock != null;
      } catch (IOException | OverlappingFileLockException e) {
         // Two of them do no harm: a game that has the client is left alone.
         return true;
      }
   }

   private static Path file() {
      return Path.of(System.getProperty(Update.BASE)).resolveSibling(FILE);
   }

   /** The code in the file, or "" for none. Read before every start, so a new one counts at once. */
   private static String code() {
      try {
         Matcher code = CODE.matcher(Files.readString(file()));
         return code.find() ? code.group(1).toUpperCase(Locale.ROOT) : "";
      } catch (IOException e) {
         return "";
      }
   }

   private void say(String heading, String line) {
      this.heading = heading;
      this.line = line;
      SwingUtilities.invokeLater(this::repaint);
   }

   private void watch() {
      Set<String> done = new HashSet<>();

      while (true) {
         try {
            this.look(done);
            Thread.sleep(LOOK);
         } catch (InterruptedException e) {
            return;
         } catch (Throwable e) {
            System.err.println("Always inject: " + e);
            this.say("Something went wrong", String.valueOf(e.getMessage()));
         }
      }
   }

   private void look(Set<String> done) throws InterruptedException {
      String code = code();
      this.settings = code.isEmpty() ? "No code in " + FILE + ": it starts with the usual settings" : "Settings: " + code;
      List<Injection.Game> games = Injection.games();
      done.removeIf(pid -> games.stream().noneMatch(game -> game.pid().equals(pid)));
      if (games.isEmpty()) {
         this.say("Waiting for Minecraft", "Open your game, Flipper goes in by itself");
         return;
      }

      for (Injection.Game game : games) {
         if (!done.contains(game.pid())) {
            this.start(game, code, done);
            return;
         }
      }

      SwingUtilities.invokeLater(this::repaint);
   }

   private void start(Injection.Game game, String code, Set<String> done) throws InterruptedException {
      if (game.injected()) {
         done.add(game.pid());
         this.say("Flipper is in your game", "");
      } else if (!game.supported()) {
         done.add(game.pid());
         this.say("Minecraft " + game.version() + " does not fit", "Flipper works with 1.21.1 and 1.21.11");
      } else {
         Account.Status status = Account.resume();
         if (!status.approved()) {
            // Tried again: he may sign in, or come back online, while this is open.
            this.say("Not signed in", status.state().equals("signed_out") ? "Open FlipperEngine once and sign in, this goes on by itself" : Account.words(status.state()));
            return;
         }

         this.say("Minecraft " + game.version() + " is open", "Starting Flipper...");
         long until = System.currentTimeMillis() + YOUNG;

         while (true) {
            Injection.Result result = Injection.run(game, false, code);
            // A game that has just been opened needs a while before anything can go in.
            if (!result.ok() && result.message().contains("Minecraft isn't loaded") && System.currentTimeMillis() < until) {
               Thread.sleep(LOOK);
               continue;
            }

            done.add(game.pid());
            String came = result.settings();
            this.say(
               result.ok() ? "Flipper is in your game" : "Flipper could not start",
               !result.ok() ? result.message() : code.isEmpty() ? "" : came.startsWith("OK ") ? came.substring(3) : "Without your settings. " + came
            );
            return;
         }
      }
   }

   private void write(Graphics2D g, String text, Font font, Color color, int base) {
      String shown = text;
      g.setFont(font);
      g.setColor(color);

      while (shown.length() > 4 && g.getFontMetrics().stringWidth(shown) > W - 48) {
         shown = shown.substring(0, shown.length() - 4) + "...";
      }

      g.drawString(shown, (W - g.getFontMetrics().stringWidth(shown)) / 2.0F, base);
   }

   @Override
   protected void paintComponent(Graphics graphics) {
      Graphics2D g = OwnerControl.smooth(graphics);
      g.setColor(Color.BLACK);
      g.fillRect(0, 0, W, H);
      g.setColor(new Color(255, 255, 255, 40));
      g.drawRect(0, 0, W - 1, H - 1);
      this.write(g, "Always inject", TEXT, QUIET, 40);
      this.write(g, this.heading, TITLE, INK, 82);
      this.write(g, this.line, TEXT, INK, 114);
      this.write(g, this.settings, TEXT, QUIET, 144);
      g.dispose();
   }
}
