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
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.PlainDocument;

/**
 * Always inject: the player opens it once, and every Minecraft that starts after that gets the client by itself, with the settings behind the code
 * typed into its window.
 *
 * <p>Hide puts its window away and it goes on working; opening it again brings the window back, where Stop ends it. It does not start with the computer. A game is only done once: whoever takes
 * the client out does not get it back.
 */
public final class AlwaysInject extends JPanel {
   private static final int W = 460;
   private static final int H = 300;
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
   private volatile String code;
   private final JTextField field = new JTextField();
   private Point from;

   private AlwaysInject(JFrame frame) {
      super(null);
      this.setPreferredSize(new Dimension(W, H));
      this.setBackground(Color.BLACK);
      PushButton hide = new PushButton("Hide", false, () -> frame.setVisible(false));
      PushButton stop = new PushButton("Stop", true, () -> System.exit(0));
      hide.setBounds(28, H - 70, 196, 44);
      stop.setBounds(W - 28 - 196, H - 70, 196, 44);
      this.add(hide);
      this.add(stop);
      this.code = saved();
      this.field.setDocument(new PlainDocument() {
         @Override
         public void insertString(int offset, String text, AttributeSet look) throws BadLocationException {
            if (text != null) {
               String fits = text.toUpperCase(Locale.ROOT).replaceAll("[^2-9A-Z]", "");
               super.insertString(offset, fits.substring(0, Math.min(fits.length(), 6 - this.getLength())), look);
            }
         }
      });
      this.field.setText(this.code);
      this.field.setFont(TITLE);
      this.field.setHorizontalAlignment(JTextField.CENTER);
      this.field.setForeground(INK);
      this.field.setCaretColor(INK);
      this.field.setBackground(new Color(20, 20, 23));
      this.field.setBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 70)));
      this.field.setBounds(W / 2 - 80, 168, 160, 40);
      this.field.getDocument().addDocumentListener(new DocumentListener() {
         @Override
         public void insertUpdate(DocumentEvent e) {
            AlwaysInject.this.typed();
         }

         @Override
         public void removeUpdate(DocumentEvent e) {
            AlwaysInject.this.typed();
         }

         @Override
         public void changedUpdate(DocumentEvent e) {
         }
      });
      this.add(this.field);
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
      this.explain();
      this.addMouseListener(pointer);
      this.addMouseMotionListener(pointer);
   }

   public static void open() {
      if (!alone()) {
         System.exit(0);
      }

      JFrame frame = new JFrame("FlipperEngine Always inject");
      AlwaysInject page = new AlwaysInject(frame);
      frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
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
      Thread again = new Thread(() -> page.waitForAnother(frame), "always inject window");
      again.setDaemon(true);
      again.start();
      Thread watch = new Thread(page::watch, "always inject");
      watch.setDaemon(true);
      watch.start();
   }

   private static Path wake() {
      return Account.configDir().resolve("always.show");
   }

   /** Opened a second time while this one runs: the window that was put away comes back. */
   private void waitForAnother(JFrame frame) {
      while (true) {
         try {
            Thread.sleep(400L);
            if (Files.deleteIfExists(wake())) {
               SwingUtilities.invokeLater(() -> {
                  frame.setVisible(true);
                  frame.setState(JFrame.NORMAL);
                  frame.toFront();
                  this.repaint();
               });
            }
         } catch (InterruptedException e) {
            return;
         } catch (IOException e) {
            // Tried again in a moment.
         }
      }
   }

   private static boolean alone() {
      try {
         Files.createDirectories(Account.configDir());
         lock = FileChannel.open(Account.configDir().resolve("always.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE).tryLock();
         if (lock == null) {
            // One runs already: it is asked to show its window.
            Files.writeString(wake(), "");
            return false;
         }

         Files.deleteIfExists(wake());
         return true;
      } catch (IOException | OverlappingFileLockException e) {
         // Two of them do no harm: a game that has the client is left alone.
         return true;
      }
   }

   private static Path file() {
      return Account.configDir().resolve(FILE);
   }

   /** The code from last time, or "" for none. Before there was a field for it, it stood in a file next to the program. */
   private static String saved() {
      for (Path file : new Path[]{file(), Path.of(System.getProperty(Update.BASE)).resolveSibling(FILE)}) {
         try {
            Matcher code = CODE.matcher(Files.readString(file));
            return code.find() ? code.group(1).toUpperCase(Locale.ROOT) : "";
         } catch (IOException e) {
            // Not there: the next one.
         }
      }

      return "";
   }

   /** Counts at once when it is a whole code or none, half a code is still being typed. */
   private void typed() {
      String text = this.field.getText();
      if (text.length() == 6 || text.isEmpty()) {
         this.code = text;

         try {
            Files.writeString(file(), text);
         } catch (IOException e) {
            System.err.println("Always inject: the code was not kept: " + e);
         }
      }

      this.explain();
   }

   private void explain() {
      int length = this.field.getText().length();
      this.settings = length == 6 ? "Your settings:" : length > 0 ? "A code has six letters:" : "No code: usual settings. Get one in Client, Config Share:";
      this.repaint();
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
      String code = this.code;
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
      Graphics2D g = PushButton.smooth(graphics);
      g.setColor(Color.BLACK);
      g.fillRect(0, 0, W, H);
      g.setColor(new Color(255, 255, 255, 40));
      g.drawRect(0, 0, W - 1, H - 1);
      this.write(g, "Always inject", TEXT, QUIET, 40);
      this.write(g, this.heading, TITLE, INK, 82);
      this.write(g, this.line, TEXT, INK, 114);
      this.write(g, this.settings, TEXT, QUIET, 154);
      g.dispose();
   }
}
