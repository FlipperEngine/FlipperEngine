package flipperengine.injector;

import flipperengine.eye.EyeMotion;
import flipperengine.license.License;
import flipperengine.news.Updates;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.LinearGradientPaint;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.nio.file.Path;
import java.util.Locale;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.RepaintManager;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.PlainDocument;

/** A black room with one eye in it and a ring around that. Injecting frightens it awake, and then it knows who you are. */
public final class Window extends JPanel {
   private static final int W = 960;
   private static final int H = 760;
   private static final int EYE_WIDTH = 690;
   private static final int EYE_X = W / 2;
   private static final int EYE_Y = 280;
   private static final double RING_WIDE = 412.0;
   private static final double RING_TALL = 118.0;
   private static final double TILT = 0.15;
   private static final int LEFT = 48;
   private static final int ROW_WIDTH = 540;
   private static final int ROW_HEIGHT = 48;
   private static final int ROW_STEP = 56;
   private static final int LIST_Y = 606;
   private static final Rectangle CLOSE = new Rectangle(W - 52, 16, 36, 36);
   private static final Rectangle MINIMIZE = new Rectangle(W - 92, 16, 36, 36);
   private static final Rectangle NEWS = new Rectangle(W - 208, 16, 104, 36);
   private static final Rectangle SIGN_OUT = new Rectangle(W - 316, 16, 104, 36);
   private static final Rectangle ACTION = new Rectangle(W - LEFT - 284, LIST_Y, 284, 104);
   /** Milliseconds between two frames: while something happens, at rest, while another window is in use, and after a while of that. */
   private static final int FAST = 10;
   private static final int CALM = 16;
   private static final int ASIDE = 33;
   private static final int FORGOTTEN = 100;
   private static final int CREDITS_X = 24;
   private static final String[][] CREDITS = {{"TrueEdgyy", "@fby5_"}};
   private static final String INVITE = "https://discord.gg/TmxWjUxgwX";
   private static final Rectangle JOIN = new Rectangle(CREDITS_X - 4, 96, 146, 28);
   private static final Rectangle ALWAYS = new Rectangle(CREDITS_X - 4, 132, 146, 26);
   /** The part of the page that stands still most of the time: title, games and button. */
   private static final int STILL_Y = 490;
   private static final int VERSION_Y = 190;
   /** Closer together the more versions there are, so that the last one stays above the line at the bottom. */
   private static final int VERSION_STEP = Math.min(50, (H - 60 - VERSION_Y) / Updates.ALL.size());
   private static final int NEWS_X = 256;
   private static final Color PAPER = Color.BLACK;
   private static final Color INK = new Color(246, 246, 247);
   private static final Color DARK = new Color(14, 14, 16);
   private static final int STARS = 110;
   private static final int NAME_LENGTH = 24;
   private static final String ENGLISH = "The name takes English letters only. Switch your keyboard with Alt + Shift.";
   private static final int WORD_LENGTH = 128;
   private static final Map<String, Font> FONTS = new HashMap<>();
   private final Font title = font("title", 50.0F);
   private final Font action = font("title", 31.0F);
   private final Font text = font("strong", 19.0F);
   private final Font small = font("text", 15.0F);
   private final Font plain = font("text", 23.0F);
   private final Font name = font("title", 88.0F);
   private final Font credit = font("text", 13.0F);
   private final Font creditName = font("strong", 16.0F);
   private final BufferedImage[] faces = {picture("credits/trueedgyy")};
   private final BufferedImage discord = white(picture("credits/discord"));
   private final Font version = font("title", 24.0F);
   private final Font ownerLine = font("strong", 18.0F);
   private final Font badge = font("title", 14.0F);
   private final Font entry = font("text", 20.0F);
   private final BufferedImage room = room();
   private final BufferedImage halo = halo();
   private final float[][] stars = new float[STARS][];
   private final JFrame frame;
   private final EyeMotion motion = new EyeMotion();
   private final Eye eye = new Eye(this.motion);
   private final Map<String, Double> eased = new HashMap<>();
   private final long born = System.nanoTime();
   private long last = System.nanoTime();
   private List<Injection.Game> games = List.of();
   private String selected;
   private Point mouse = new Point(-1, -1);
   private Point dragFrom;
   private Point moveTo;
   private boolean moving;
   private boolean busy;
   private boolean scared;
   private String message = "";
   private boolean failed;
   /** This copy was made for another computer. */
   private boolean foreign;
   /** Before anything else a person signs in; the two fields lie where the games come later. */
   private static final long RENEW = 5L * 60L * 1000L;
   private static final long RENEW_LATER = 60L * 60L * 1000L;
   private boolean signedIn;
   /** Until the server has said whether there is a newer program, nobody starts the client from an old one. */
   private volatile boolean checking = true;
   /** A newer program lies ready and takes over as soon as nothing is going on. */
   private volatile boolean renewed;
   /** Who signed in on this computer before. The server knows it by the note it left, so nobody types a password twice. */
   private String known = Account.remembered();
   private boolean pending;
   /** This window has made room for a newer program. */
   private volatile boolean gone;
   private final JTextField who = new JTextField();
   private final JPasswordField word = new JPasswordField();
   /** Seconds the eye stays open to greet somebody who just signed in. */
   private double welcome;
   private double leaving;
   private String player;
   private double greeting;
   /** How far the lights on the ring have gone, how fast they go and how much the ring shines. */
   private double along;
   private double speed = 0.35;
   private double shine;
   private boolean pressed;
   private double busyFor;
   /** The updates page, how far it has come in and the version it shows. */
   private boolean reading;
   private double news;
   private int newsAt;
   private BufferedImage canvas;
   private BufferedImage still;
   private String stillOf;
   private final Timer clock = new Timer(FAST, e -> this.tick());
   private long usedAt = System.nanoTime();

   private Window(JFrame frame) {
      super(null);
      this.frame = frame;
      this.setPreferredSize(new Dimension(W, H));
      this.setBackground(PAPER);
      RepaintManager.currentManager(this).setDoubleBufferingEnabled(false);
      Random random = new Random(5);

      for (int i = 0; i < STARS; i++) {
         float near = random.nextFloat();
         this.stars[i] = new float[]{random.nextFloat(), random.nextFloat(), near * near * near, random.nextFloat() * 6.28F};
      }

      MouseAdapter pointer = new MouseAdapter() {
         @Override
         public void mouseMoved(MouseEvent e) {
            Window.this.mouse = e.getPoint();
            Window.this.wake();
            Window.this.setCursor(Cursor.getPredefinedCursor(Window.this.targetAt(e.getPoint()) ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
         }

         @Override
         public void mouseExited(MouseEvent e) {
            Window.this.mouse = new Point(-1, -1);
         }

         @Override
         public void mousePressed(MouseEvent e) {
            Window.this.pressed = !Window.this.reading && ACTION.contains(e.getPoint());
            if (!Window.this.press(e.getPoint())) {
               Window.this.dragFrom = e.getPoint();
            }
         }

         @Override
         public void mouseReleased(MouseEvent e) {
            Window.this.pressed = false;
            Window.this.dragFrom = null;
            Window.this.moving = false;
         }

         @Override
         public void mouseDragged(MouseEvent e) {
            Point from = Window.this.dragFrom;
            if (from == null || !Window.this.moving && from.distance(e.getPoint()) < 3.0) {
               return;
            }

            if (!Window.this.moving && SystemMove.start(frame, e.getXOnScreen(), e.getYOnScreen())) {
               Window.this.dragFrom = null;
               return;
            }

            // Only the newest place counts; tick() goes there once per frame.
            Window.this.moving = true;
            Window.this.moveTo = new Point(e.getXOnScreen() - from.x, e.getYOnScreen() - from.y);
         }
      };
      this.addMouseListener(pointer);
      this.addMouseMotionListener(pointer);
      this.field(this.who, 0, NAME_LENGTH, pointer);
      this.field(this.word, 1, WORD_LENGTH, pointer);
      this.word.setEchoChar(this.entry.canDisplay('\u2022') ? '\u2022' : '*');
      this.setFocusable(true);
      this.addKeyListener(new KeyAdapter() {
         @Override
         public void keyPressed(KeyEvent e) {
            Window.this.wake();
            boolean reading = Window.this.reading;
            switch (e.getKeyCode()) {
               case KeyEvent.VK_ESCAPE -> {
                  if (!reading) {
                     System.exit(0);
                  }

                  Window.this.reading = false;
               }
               case KeyEvent.VK_ENTER -> {
                  if (!reading) {
                     Window.this.act();
                  }
               }
               case KeyEvent.VK_U -> Window.this.read(!reading);
               case KeyEvent.VK_UP, KeyEvent.VK_DOWN -> {
                  int by = e.getKeyCode() == KeyEvent.VK_UP ? -1 : 1;
                  if (reading) {
                     Window.this.newsAt = Math.max(0, Math.min(Updates.ALL.size() - 1, Window.this.newsAt + by));
                  } else {
                     Window.this.step(by);
                  }
               }
               default -> {
               }
            }
         }
      });
      frame.addWindowFocusListener(new WindowAdapter() {
         @Override
         public void windowGainedFocus(WindowEvent e) {
            Window.this.wake();
         }
      });
      this.clock.start();
      Thread scan = new Thread(this::scan, "game scan");
      scan.setDaemon(true);
      scan.start();
      if (!this.known.isEmpty() && License.fits()) {
         this.who.setText(this.known);
         this.signIn(Account::resume);
      }

      Thread update = new Thread(this::update, "update");
      update.setDaemon(true);
      update.start();
   }

   /** One line to type in. Swing does the typing; the look comes from {@link #paintLogin} and the text is drawn into the frame with everything else. */
   private void field(JTextField field, int index, int longest, MouseAdapter pointer) {
      Rectangle at = row(index);
      field.setDocument(new PlainDocument() {
         @Override
         public void insertString(int offset, String text, AttributeSet look) throws BadLocationException {
            if (text != null) {
               // The font has no letters for other scripts: they would be in the line and nobody would see them.
               if (field == Window.this.who) {
                  text = text.strip();
                  boolean fits = text.matches("[a-zA-Z0-9_.-]*");
                  if (!fits || ENGLISH.equals(Window.this.message)) {
                     Window.this.failed = !fits;
                     Window.this.message = fits ? "" : ENGLISH;
                     Window.this.wake();
                  }

                  if (!fits) {
                     return;
                  }
               }

               super.insertString(offset, text.substring(0, Math.min(text.length(), longest - this.getLength())), look);
            }
         }
      });
      field.setBounds(at.x + 20, at.y + 2, at.width - 130, at.height - 4);
      field.setOpaque(false);
      field.setBorder(BorderFactory.createEmptyBorder());
      field.setFont(this.entry);
      field.setForeground(INK);
      field.setCaretColor(INK);
      field.setSelectionColor(new Color(90, 90, 96));
      field.setSelectedTextColor(INK);
      field.addMouseMotionListener(new MouseAdapter() {
         @Override
         public void mouseMoved(MouseEvent e) {
            Window.this.mouse = SwingUtilities.convertPoint(field, e.getPoint(), Window.this);
            Window.this.wake();
         }
      });
      field.addFocusListener(new FocusAdapter() {
         @Override
         public void focusGained(FocusEvent e) {
            Window.this.wake();
         }
      });
      field.addKeyListener(new KeyAdapter() {
         @Override
         public void keyPressed(KeyEvent e) {
            Window.this.wake();
            if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
               System.exit(0);
            } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
               if (field == Window.this.who && Window.this.word.getPassword().length == 0) {
                  Window.this.word.requestFocusInWindow();
               } else {
                  Window.this.act();
               }
            } else if (e.getKeyCode() == KeyEvent.VK_UP || e.getKeyCode() == KeyEvent.VK_DOWN) {
               (field == Window.this.who ? Window.this.word : Window.this.who).requestFocusInWindow();
            }
         }
      });
      this.add(field);
   }

   /** The fields are part of the frame that paintFrame makes; drawn a second time on the screen they would flicker. */
   @Override
   protected void paintChildren(Graphics graphics) {
   }

   private boolean asks() {
      return !this.signedIn && !this.foreign;
   }

   /** The fields only take keys while they can be seen. */
   private void showFields() {
      boolean on = this.asks() && !this.reading;
      if (this.who.isVisible() != on) {
         this.who.setVisible(on);
         this.word.setVisible(on);
         if (on) {
            this.who.requestFocusInWindow();
         } else {
            this.requestFocusInWindow();
         }
      }

      this.who.setEditable(!this.busy);
      this.word.setEditable(!this.busy);
   }

   public static void open() {
      System.setProperty("sun.java2d.uiScale.enabled", "true");
      JFrame frame = new JFrame(Updates.NAME);
      frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
      frame.setUndecorated(true);
      frame.setBackground(PAPER);
      frame.setIconImages(icons());
      frame.setContentPane(new Window(frame));
      frame.setResizable(false);
      frame.pack();
      frame.setLocationRelativeTo(null);
      frame.setVisible(true);
      ((Window)frame.getContentPane()).who.requestFocusInWindow();
   }

   static List<BufferedImage> icons() {
      List<BufferedImage> icons = new ArrayList<>();

      for (int size : new int[]{16, 32, 48, 64, 128}) {
         try (InputStream in = Window.class.getResourceAsStream("/mark/mark-" + size + ".png")) {
            icons.add(ImageIO.read(in));
         } catch (IOException | IllegalArgumentException e) {
            // The window works without an icon.
         }
      }

      return icons;
   }

   static Font font(String name, float size) {
      return FONTS.computeIfAbsent(name, wanted -> {
         try (InputStream in = Window.class.getResourceAsStream("/fonts/" + wanted + ".ttf")) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
         } catch (Exception e) {
            return new Font(Font.SERIF, Font.PLAIN, 12);
         }
      }).deriveFont(size);
   }

   /** Full speed again, at once. */
   private void wake() {
      this.usedAt = System.nanoTime();
      if (this.clock.getDelay() > FAST) {
         this.clock.setDelay(FAST);
         this.clock.setInitialDelay(0);
         this.clock.restart();
      }
   }

   /** The window sits next to the game, so it only works as hard as somebody looks. */
   private int pace(long now) {
      double rest = (now - this.usedAt) / 1.0E9;
      boolean happens = this.busy || this.scared || this.player != null || this.news > 0.0 && this.news < 1.0 || (now - this.born) / 1.0E9 < 2.0;
      if ((this.frame.getExtendedState() & JFrame.ICONIFIED) != 0) {
         return this.busy ? ASIDE : FORGOTTEN * 5;
      } else if (happens || rest < 1.5) {
         return FAST;
      } else if (this.frame.isFocused() || this.mouse.x >= 0 && rest < 10.0) {
         return CALM;
      } else {
         return rest < 10.0 ? ASIDE : FORGOTTEN;
      }
   }

   private void read(boolean on) {
      this.reading = on && !this.busy && !this.scared;
   }

   /** Drawn at half size, so it stays sharp on dense screens. */
   private static BufferedImage picture(String name) {
      try (InputStream in = Window.class.getResourceAsStream("/" + name + ".png")) {
         BufferedImage source = ImageIO.read(in);
         BufferedImage image = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB_PRE);
         Graphics2D g = image.createGraphics();
         g.drawImage(source, 0, 0, null);
         g.dispose();
         return image;
      } catch (IOException | IllegalArgumentException e) {
         return new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB_PRE);
      }
   }

   private void scan() {
      if (!License.fits()) {
         String computer = License.thisComputer();
         SwingUtilities.invokeLater(() -> {
            this.foreign = true;
            this.failed = true;
            this.message = "This computer: " + computer;
         });
         return;
      }

      for (int turn = 1; !this.gone; turn++) {
         if (turn % 20 == 0) {
            SwingUtilities.invokeLater(this::knock);
         }

         try {
            List<Injection.Game> found = Injection.games();
            SwingUtilities.invokeLater(() -> {
               this.show(found);
               this.renew();
            });
         } catch (Throwable e) {
            System.err.println("Could not look for games: " + e);
         }

         try {
            Thread.sleep(1000L);
         } catch (InterruptedException e) {
            return;
         }
      }
   }

   /** While a request waits for the owner, the eye looks now and then whether it went through. */
   private void knock() {
      if (this.pending && !this.busy && this.asks() && this.word.getPassword().length == 0) {
         Thread worker = new Thread(() -> {
            Account.Status status = Account.resume();
            SwingUtilities.invokeLater(() -> {
               if (this.pending && !this.busy && this.asks() && !"offline".equals(status.state())) {
                  this.answer(status);
               }
            });
         }, "knock");
         worker.setDaemon(true);
         worker.start();
      }
   }

   /** Looks for a newer program at the start and then every few minutes. The sign-in is kept, so the new one opens signed in. */
   private void update() {
      while (!this.gone) {
         boolean found = Update.fetch();
         SwingUtilities.invokeLater(() -> {
            this.renewed |= found;
            this.checking = false;
            this.renew();
         });

         try {
            Thread.sleep(found ? RENEW_LATER : RENEW);
         } catch (InterruptedException e) {
            return;
         }
      }
   }

   /** The newer program takes this window's place, unless somebody is in the middle of something. Then it waits for that. */
   private void renew() {
      if (!this.renewed || this.gone || this.busy || this.scared || this.player != null || this.word.getPassword().length > 0) {
         return;
      }

      this.renewed = false;
      Point place = this.frame.getLocation();
      if (Update.openSaved(Window.class.getName())) {
         this.gone = true;
         this.clock.stop();
         for (java.awt.Window window : java.awt.Window.getWindows()) {
            if (window != this.frame && window.isDisplayable()) {
               window.setLocation(place);
            }
         }

         this.frame.dispose();
      }
   }

   private void show(List<Injection.Game> found) {
      if (this.busy) {
         return;
      }

      this.games = found;
      if (this.chosen() == null) {
         this.selected = found.stream().filter(Injection.Game::supported).findFirst().map(Injection.Game::pid).orElse(null);
      }
   }

   private Injection.Game chosen() {
      return this.games.stream().filter(game -> game.pid().equals(this.selected)).findFirst().orElse(null);
   }

   /** A slow connection holds nobody up for longer than a minute; the update then waits for a quiet moment. */
   private boolean updating() {
      return (this.checking || this.renewed) && System.nanoTime() - this.born < 60_000_000_000L;
   }

   private boolean canAct() {
      if (this.asks()) {
         return !this.busy && !this.who.getText().isBlank() && (this.word.getPassword().length > 0 || this.isKnown());
      }

      Injection.Game game = this.chosen();
      return !this.foreign && !this.busy && !this.updating() && !this.scared && game != null && game.supported();
   }

   /** The name in the first line signed in here before, so the second one may stay empty. */
   private boolean isKnown() {
      return !this.known.isEmpty() && this.who.getText().trim().equalsIgnoreCase(this.known);
   }

   private boolean canLeave() {
      return this.signedIn && !this.reading && !this.busy && !this.scared && this.player == null;
   }

   private int rows() {
      return this.asks() ? 0 : Math.min(2, this.games.size());
   }

   private static Rectangle row(int index) {
      return new Rectangle(LEFT, LIST_Y + index * ROW_STEP, ROW_WIDTH, ROW_HEIGHT);
   }

   private static Rectangle version(int index) {
      return new Rectangle(LEFT - 16, VERSION_Y + index * VERSION_STEP, 150, VERSION_STEP - 6);
   }

   /** Opens Always inject as a program of its own. It stays when this window is closed. */
   private void openAlways() {
      try {
         boolean windows = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
         String java = Path.of(System.getProperty("java.home"), "bin", windows ? "javaw.exe" : "java").toString();
         new ProcessBuilder(java, "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-Xmx96m", "-jar", System.getProperty(Update.BASE), "always")
            .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
         this.failed = false;
         this.message = "Opening Always inject...";
      } catch (IOException e) {
         this.failed = true;
         this.message = "Always inject could not open: " + e.getMessage();
      }
   }

   private boolean targetAt(Point at) {
      if (CLOSE.contains(at) || MINIMIZE.contains(at) || !this.reading && (JOIN.contains(at) || ALWAYS.contains(at)) || NEWS.contains(at) && !this.busy && !this.scared || SIGN_OUT.contains(at) && this.canLeave()) {
         return true;
      }

      if (this.reading) {
         for (int i = 0; i < Updates.ALL.size(); i++) {
            if (version(i).contains(at)) {
               return true;
            }
         }

         return false;
      }

      if (this.canAct() && ACTION.contains(at)) {
         return true;
      }

      for (int i = 0; i < this.rows(); i++) {
         if (row(i).contains(at)) {
            return true;
         }
      }

      return false;
   }

   private boolean press(Point at) {
      if (CLOSE.contains(at)) {
         System.exit(0);
      }

      if (MINIMIZE.contains(at)) {
         this.frame.setState(JFrame.ICONIFIED);
         return true;
      }

      if (!this.reading && JOIN.contains(at)) {
         openInvite();
         return true;
      }

      if (!this.reading && ALWAYS.contains(at)) {
         this.openAlways();
         return true;
      }

      if (NEWS.contains(at)) {
         this.read(!this.reading);
         return true;
      }

      if (SIGN_OUT.contains(at) && this.canLeave()) {
         this.signOut();
         return true;
      }

      if (this.reading) {
         for (int i = 0; i < Updates.ALL.size(); i++) {
            if (version(i).contains(at)) {
               this.newsAt = i;
               return true;
            }
         }

         return false;
      }

      for (int i = 0; i < this.rows(); i++) {
         if (row(i).contains(at) && !this.busy) {
            this.selected = this.games.get(i).pid();
            this.message = "";
            return true;
         }
      }

      if (ACTION.contains(at)) {
         this.act();
         return true;
      }

      return false;
   }

   private void step(int by) {
      if (this.rows() > 0 && !this.busy) {
         int index = Math.max(0, this.games.indexOf(this.chosen()));
         this.selected = this.games.get(Math.floorMod(index + by, this.rows())).pid();
      }
   }

   private void act() {
      if (!this.canAct()) {
         return;
      }

      if (this.asks()) {
         this.signIn();
         return;
      }

      Injection.Game game = this.chosen();
      boolean remove = game.injected();
      this.busy = true;
      this.failed = false;
      this.message = "";
      this.scared = !remove;
      long started = System.currentTimeMillis();
      Thread worker = new Thread(() -> {
         Injection.Result result = Injection.run(game, remove);

         try {
            // Give the fright time to land before a quick failure shuts the eye.
            Thread.sleep(Math.max(0L, (remove ? 300L : 1500L) - (System.currentTimeMillis() - started)));
         } catch (InterruptedException e) {
            return;
         }

         List<Injection.Game> now = Injection.games();
         SwingUtilities.invokeLater(() -> this.finish(result, remove, now));
      }, "inject");
      worker.setDaemon(true);
      worker.start();
   }

   private void signIn() {
      String name = this.who.getText().trim();
      String password = new String(this.word.getPassword());
      if (password.isEmpty() && this.isKnown()) {
         this.signIn(Account::resume);
         return;
      }

      this.failed = true;
      if (!name.matches("[a-zA-Z0-9_.-]{3,24}")) {
         this.message = "A name has 3 to 24 letters or numbers. Dots, dashes and underscores are fine too.";
         this.who.requestFocusInWindow();
         return;
      }

      if (password.isEmpty()) {
         this.message = "Type your password.";
         this.word.requestFocusInWindow();
         return;
      }

      this.signIn(() -> Account.login(name, password));
   }

   private void signIn(Supplier<Account.Status> way) {
      this.busy = true;
      this.failed = false;
      this.message = "";
      Thread worker = new Thread(() -> {
         Account.Status status = way.get();
         SwingUtilities.invokeLater(() -> {
            this.busy = false;
            this.answer(status);
         });
      }, "sign in");
      worker.setDaemon(true);
      worker.start();
   }

   private void answer(Account.Status status) {
      this.known = Account.remembered();
      this.pending = "pending".equals(status.state());
      this.failed = !status.approved() && !this.pending;
      this.message = Account.words(status.state());
      if (status.approved()) {
         this.signedIn = true;
         this.welcome = 2.4;
      }

      if (status.approved() || this.pending) {
         this.word.setText("");
      } else if ("bad".equals(status.state())) {
         this.word.selectAll();
         this.word.requestFocusInWindow();
      }
   }

   private void signOut() {
      Account.signOut();
      this.known = "";
      this.signedIn = false;
      this.failed = false;
      this.message = "";
      this.who.setText("");
      this.word.setText("");
   }

   private void finish(Injection.Result result, boolean remove, List<Injection.Game> now) {
      this.busy = false;
      this.failed = !result.ok();
      this.message = result.message();
      this.show(now);
      if (remove || !result.ok()) {
         this.scared = false;
      } else {
         this.player = result.player();
      }
   }

   private void tick() {
      if (this.moveTo != null) {
         this.frame.setLocation(this.moveTo);
         this.moveTo = null;
      }

      long now = System.nanoTime();
      double delta = Math.min(0.12, (now - this.last) / 1.0E9);
      this.last = now;
      int pace = this.pace(now);
      if (pace != this.clock.getDelay()) {
         this.clock.setDelay(pace);
      }

      this.showFields();
      this.news = Math.max(0.0, Math.min(1.0, this.news + (this.reading ? delta : -delta) / 0.2));
      Injection.Game game = this.chosen();
      // While somebody signs in, Tab also stops at the button, and it lights up for that.
      boolean hover = !this.reading && this.canAct() && (ACTION.contains(this.mouse) || this.asks() && this.isFocusOwner());
      this.welcome = Math.max(0.0, this.welcome - delta);
      EyeMotion.Mood mood = EyeMotion.Mood.ASLEEP;
      if (this.player != null && this.greeting > 0.9) {
         mood = EyeMotion.Mood.CALM;
      } else if (this.scared) {
         mood = EyeMotion.Mood.TERRIFIED;
      } else if (game != null && game.injected()) {
         mood = EyeMotion.Mood.CALM;
      } else if (this.welcome > 0.0) {
         mood = EyeMotion.Mood.CALM;
      } else if (hover || this.asks() && !this.word.isFocusOwner() && !this.who.getText().isEmpty() || this.asks() && this.busy) {
         // It stirs at a name, and keeps its lids shut while a password is typed.
         mood = EyeMotion.Mood.STIRRING;
      }

      this.motion.set(mood);
      boolean away = this.mouse.x < 0;
      this.motion.update(delta, away ? 0.0 : (this.mouse.x - W / 2.0) / 380.0, away ? 0.0 : (this.mouse.y - EYE_Y) / 300.0);
      if (this.player != null) {
         this.greeting += delta;
         if (this.greeting > 6.0 && this.leaving == 0.0) {
            this.leaving = 0.001;
         }
      }

      if (this.leaving > 0.0) {
         this.leaving += delta / 0.55;
         if (this.leaving >= 1.0) {
            System.exit(0);
         }
      }

      boolean works = this.busy || this.scared && this.player == null;
      this.busyFor = works ? this.busyFor + delta : 0.0;
      this.speed += ((works ? 7.5 : this.player != null ? 1.1 : 0.35) - this.speed) * (1.0 - Math.exp(-delta * 2.6));
      this.shine += ((works ? 1.0 : hover || this.player != null ? 0.5 : 0.0) - this.shine) * (1.0 - Math.exp(-delta * 5.0));
      this.along += this.speed * delta;
      this.ease("ready", this.canAct() ? 1.0 : 0.0, delta);
      this.ease("hover", hover ? 1.0 : 0.0, delta);
      this.ease("press", hover && this.pressed ? 1.0 : 0.0, delta * 2.0);
      this.ease("who", this.who.isFocusOwner() ? 1.0 : (row(0).contains(this.mouse) ? 0.75 : 0.42), delta);
      this.ease("word", this.word.isFocusOwner() ? 1.0 : (row(1).contains(this.mouse) ? 0.75 : 0.42), delta);
      for (int i = 0; i < this.rows(); i++) {
         boolean on = this.games.get(i).pid().equals(this.selected);
         this.ease("row" + i, on ? 1.0 : (!this.reading && row(i).contains(this.mouse) ? 0.75 : 0.42), delta);
      }

      if (this.news > 0.0) {
         for (int i = 0; i < Updates.ALL.size(); i++) {
            this.ease("version" + i, i == this.newsAt ? 1.0 : (version(i).contains(this.mouse) ? 0.8 : 0.5), delta);
         }
      }

      this.ease("news", NEWS.contains(this.mouse) || this.reading ? 1.0 : 0.0, delta);
      this.ease("out", SIGN_OUT.contains(this.mouse) && this.canLeave() ? 1.0 : 0.0, delta);
      this.ease("inside", this.signedIn && !this.reading ? 1.0 : 0.0, delta);

      this.repaint();
   }

   private void ease(String key, double target, double delta) {
      double value = this.eased.getOrDefault(key, target);
      this.eased.put(key, value + (target - value) * (1.0 - Math.exp(-delta * 14.0)));
   }

   private static Color ink(double alpha) {
      return tone(INK, alpha);
   }

   private static Color tone(Color color, double alpha) {
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), (int)Math.round(255.0 * clamp(alpha)));
   }

   private static double clamp(double value) {
      return Math.max(0.0, Math.min(1.0, value));
   }

   private static double easeOut(double t) {
      return 1.0 - Math.pow(1.0 - clamp(t), 4.0);
   }

   private static BufferedImage white(BufferedImage image) {
      for (int y = 0; y < image.getHeight(); y++) {
         for (int x = 0; x < image.getWidth(); x++) {
            image.setRGB(x, y, image.getRGB(x, y) | 0xFFFFFF);
         }
      }

      return image;
   }

   /** Black with a little light behind the eye. The noise hides the steps between so few shades. */
   private static BufferedImage room() {
      BufferedImage image = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
      int[] pixels = ((DataBufferInt)image.getRaster().getDataBuffer()).getData();
      IntStream.range(0, H).parallel().forEach(y -> {
         SplittableRandom random = new SplittableRandom(9L + y * 31L);

         for (int x = 0; x < W; x++) {
            double wide = (x - EYE_X) / 560.0;
            double tall = (y - EYE_Y) / 400.0;
            double light = 27.0 * Math.exp(-(wide * wide + tall * tall) * 1.7) + 1.5 + random.nextDouble() - 0.5;
            int grey = (int)Math.max(0.0, light);
            pixels[y * W + x] = grey << 16 | grey << 8 | Math.min(255, grey + (grey > 5 ? 2 : 0));
         }
      });

      return image;
   }

   private static BufferedImage halo() {
      BufferedImage image = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB_PRE);

      for (int y = 0; y < 128; y++) {
         for (int x = 0; x < 128; x++) {
            double far = Math.hypot(x - 63.5, y - 63.5) / 64.0;
            image.setRGB(x, y, (int)(255.0 * clamp((Math.exp(-far * far * 3.2) - 0.0408) / 0.9592)) << 24 | 0xFFFFFF);
         }
      }

      return image;
   }

   /** The frame is made in memory and handed to the screen in one go. Drawing on the screen piece by piece costs several times as much. */
   @Override
   protected void paintComponent(Graphics graphics) {
      double dense = ((Graphics2D)graphics).getTransform().getScaleX();
      int width = (int)Math.ceil(W * dense);
      int height = (int)Math.ceil(H * dense);
      if (this.canvas == null || this.canvas.getWidth() != width || this.canvas.getHeight() != height) {
         this.canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
      }

      Graphics2D g = this.canvas.createGraphics();
      g.scale(dense, dense);
      this.paintFrame(g);
      g.dispose();
      graphics.drawImage(this.canvas, 0, 0, W, H, null);
      // Without this, X11 collects several frames and shows them at once.
      this.getToolkit().sync();
   }

   private void paintFrame(Graphics2D g) {
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
      g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      double age = (System.nanoTime() - this.born) / 1.0E9;
      double shake = this.motion.shake();
      g.drawImage(this.room, 0, 0, null);
      this.paintStars(g, age);
      if (this.news < 1.0) {
         double open = easeOut((age - 0.15) / 1.1);
         this.paintRing(g, false, open);
         double x = EYE_X - EYE_WIDTH / 2.0 + shake * Math.sin(age * 83.0);
         double y = EYE_Y - EYE_WIDTH / 3.0 + shake * Math.cos(age * 71.0);
         this.eye.paint(g, x, y, EYE_WIDTH);
         this.paintRing(g, true, open);
         double old = this.player == null ? 1.0 : 1.0 - this.greeting / 0.45;
         if (old >= 1.0 && age > 2.0 && !this.busy && !this.scared) {
            this.paintStill(g, age);
         } else if (old > 0.0) {
            Graphics2D page = (Graphics2D)g.create();
            page.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float)Math.min(1.0, old)));
            this.paintTitle(page, age);
            this.paintGames(page);
            this.paintAction(page, age);
            this.paintCredits(page);
            page.dispose();
         }

         if (this.asks()) {
            this.paintTyped(g, this.who);
            this.paintTyped(g, this.word);
         }

         if (this.player != null) {
            this.paintGreeting(g);
         }
      }

      if (this.news > 0.0) {
         this.paintNews(g);
      }

      this.paintControls(g);
      g.setColor(ink(0.13));
      g.setStroke(new BasicStroke(1.0F));
      g.draw(new Rectangle2D.Double(0.5, 0.5, W - 1.0, H - 1.0));
      double cover = Math.max(this.leaving, 1.0 - age / 0.6);
      if (cover > 0.0) {
         g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float)Math.min(1.0, cover)));
         g.setColor(PAPER);
         g.fillRect(0, 0, W, H);
      }
   }

   /** Title, games, button and credits as one picture that is only made again when something in it changes. */
   private void paintStill(Graphics2D g, double age) {
      double dense = g.getTransform().getScaleX();
      double ready = this.eased.getOrDefault("ready", 0.0);
      StringBuilder looks = new StringBuilder(this.message).append(this.failed).append(this.foreign).append(this.selected).append(this.games).append(this.updating()).append(dense);
      if (this.asks()) {
         looks.append(" asks").append(this.isKnown()).append(this.who.getText().isEmpty()).append(this.word.getPassword().length == 0)
            .append(Math.round(this.eased.getOrDefault("who", 0.42) * 100.0)).append(' ').append(Math.round(this.eased.getOrDefault("word", 0.42) * 100.0));
      }

      for (int i = 0; i < this.rows(); i++) {
         looks.append(' ').append(Math.round(this.eased.getOrDefault("row" + i, 0.42) * 100.0));
      }

      looks.append(' ').append(Math.round(ready * 100.0)).append(' ').append(Math.round(this.eased.getOrDefault("hover", 0.0) * 100.0))
         .append(' ').append(Math.round(this.eased.getOrDefault("press", 0.0) * 100.0)).append(' ').append(ready > 0.01 ? Math.round(this.motion.lookY() * 24.0) : 0L);
      String now = looks.toString();
      if (this.still == null || !now.equals(this.stillOf)) {
         int width = (int)Math.ceil(W * dense);
         int height = (int)Math.ceil((H - STILL_Y) * dense);
         if (this.still == null || this.still.getWidth() != width || this.still.getHeight() != height) {
            this.still = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);
         }

         Graphics2D page = this.still.createGraphics();
         page.setComposite(AlphaComposite.Clear);
         page.fillRect(0, 0, width, height);
         page.setComposite(AlphaComposite.SrcOver);
         page.setRenderingHints(g.getRenderingHints());
         page.scale(dense, dense);
         page.translate(0, -STILL_Y);
         this.paintTitle(page, age);
         this.paintGames(page);
         this.paintAction(page, age);
         page.dispose();
         this.stillOf = now;
      }

      g.drawImage(this.still, 0, STILL_Y, W, H - STILL_Y, null);
      this.paintCredits(g);
   }

   /** What Vfx Lite says in the place of a list. */
   private static final BufferedImage SAYING = saying();

   private static BufferedImage saying() {
      try (InputStream in = Window.class.getResourceAsStream("/news/lite.png")) {
         return ImageIO.read(in);
      } catch (IOException | IllegalArgumentException e) {
         return null;
      }
   }

   /** What every version added and changed. It comes over the room, with the stars still going by. */
   private void paintNews(Graphics2D g) {
      float in = (float)easeOut(this.news);
      if (this.news < 1.0) {
         Graphics2D room = (Graphics2D)g.create();
         room.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, in));
         room.drawImage(this.room, 0, 0, null);
         room.dispose();
      }

      Graphics2D page = (Graphics2D)g.create();
      page.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, in));
      page.translate(0.0, 14.0 * (1.0 - in));
      page.setColor(INK);
      page.setFont(this.title);
      page.drawString("Updates", LEFT, 132);

      for (int i = 0; i < Updates.ALL.size(); i++) {
         Rectangle at = version(i);
         double alpha = this.eased.getOrDefault("version" + i, 0.5);
         double on = clamp((alpha - 0.8) / 0.2);
         float size = Math.min(this.version.getSize2D(), VERSION_STEP * 0.92F);
         float base = (float)at.getCenterY() + size * 0.36F;
         if (on > 0.0) {
            this.glow(page, at.x + 4.0, at.getCenterY(), 40.0, 0.7 * on);
            page.setColor(ink(on));
            page.fill(new Ellipse2D.Double(at.x, at.getCenterY() - 4.0, 8.0, 8.0));
         }

         page.setFont(this.version.deriveFont(size));
         page.setColor(ink(alpha));
         page.drawString(Updates.ALL.get(i).version(), at.x + 16, base);
      }

      Updates shown = Updates.ALL.get(this.newsAt);
      float y = VERSION_Y + VERSION_STEP / 2.0F + 5.0F;
      if (shown.isSaying() && SAYING != null) {
         page.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
         int wide = W - LEFT - NEWS_X;
         page.drawImage(SAYING, NEWS_X, (int)y - 30, wide, wide * SAYING.getHeight() / SAYING.getWidth(), null);
      }

      y = this.paintEntries(page, "Added", shown.added(), y);
      this.paintEntries(page, "Changed", shown.changed(), y + 26.0F);
      page.setFont(this.small);
      page.setColor(ink(0.6));
      page.drawString("Up and Down: other versions      Esc: back", LEFT, H - 34);
      page.dispose();
   }

   private float paintEntries(Graphics2D g, String heading, List<String> entries, float y) {
      if (entries.isEmpty()) {
         return y;
      }

      g.setFont(this.version);
      g.setColor(INK);
      g.drawString(heading, NEWS_X, y);
      y += 38.0F;
      g.setFont(this.entry);

      for (String entry : entries) {
         g.setColor(ink(0.75));
         g.fill(new Ellipse2D.Double(NEWS_X + 2.0, y - 9.0, 5.0, 5.0));
         g.setColor(ink(0.88));
         String line = "";

         for (String word : entry.split(" ")) {
            String longer = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && g.getFontMetrics().stringWidth(longer) > W - LEFT - NEWS_X - 24) {
               g.drawString(line, NEWS_X + 24, y);
               y += 27.0F;
               line = word;
            } else {
               line = longer;
            }
         }

         g.drawString(line, NEWS_X + 24, y);
         y += 37.0F;
      }

      return y;
   }

   private void paintStars(Graphics2D g, double age) {
      for (float[] star : this.stars) {
         double near = 0.25 + 0.75 * star[2];
         double x = star[0] - (this.motion.lookX() * 0.010 + this.along * 0.006) * near;
         double y = star[1] - this.motion.lookY() * 0.010 * near;
         x -= Math.floor(x);
         double size = 1.1 + 1.7 * star[2];
         g.setColor(ink((0.16 + 0.6 * star[2]) * (0.7 + 0.3 * Math.sin(age * (0.6 + star[2]) + star[3]))));
         g.fill(new Ellipse2D.Double(x * W, y * H, size, size));
      }
   }

   private static double ringX(double angle) {
      return EYE_X + Math.sin(angle) * RING_WIDE;
   }

   private static double ringY(double angle) {
      return EYE_Y + 6.0 + Math.cos(angle) * RING_TALL - Math.sin(angle) * RING_WIDE * TILT;
   }

   /** One half of the ring with the lights that run along it; the eye is drawn between the halves. */
   private void paintRing(Graphics2D g, boolean front, double open) {
      int steps = 40;

      for (int i = 0; i < steps; i++) {
         double from = (front ? -0.5 : 0.5) * Math.PI + Math.PI * i / steps;
         double to = from + Math.PI / steps;
         double middle = (from + to) / 2.0;
         // It is drawn from the front to the back when the window opens.
         double there = clamp((open * 1.15 - Math.abs(Math.IEEEremainder(middle, Math.PI * 2.0)) / Math.PI) * 8.0);
         double near = (Math.cos(middle) + 1.0) / 2.0;
         g.setStroke(new BasicStroke((float)(0.9 + 0.7 * near), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
         g.setColor(ink((0.10 + (0.42 + 0.38 * this.shine) * near * near) * there));
         g.draw(new Line2D.Double(ringX(from), ringY(from), ringX(to), ringY(to)));
      }

      for (int light = 0; light < 3; light++) {
         double head = -this.along + light * Math.PI * 2.0 / 3.0;
         double tail = 0.10 + this.speed * 0.13;

         for (int i = 15; i >= 0; i--) {
            double angle = head + tail * i / 15.0;
            double deep = Math.cos(angle);
            if (deep >= 0.0 == front) {
               double near = (deep + 1.0) / 2.0;
               double fade = Math.pow(1.0 - i / 16.0, 2.0) * (0.35 + 0.65 * near) * open;
               double size = (1.6 + 2.0 * near) * (1.0 - 0.6 * i / 15.0);
               if (i == 0) {
                  this.glow(g, ringX(angle), ringY(angle), size * 13.0, (0.35 + 0.45 * this.shine) * fade);
               }

               g.setColor(ink(fade));
               if (i == 0) {
                  g.fill(new Ellipse2D.Double(ringX(angle) - size / 2.0, ringY(angle) - size / 2.0, size, size));
               } else {
                  double next = angle - tail / 15.0;
                  g.setStroke(new BasicStroke((float)size * 0.8F, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
                  g.draw(new Line2D.Double(ringX(angle), ringY(angle), ringX(next), ringY(next)));
               }
            }
         }
      }
   }

   private void glow(Graphics2D g, double x, double y, double size, double alpha) {
      this.glow(g, x - size / 2.0, y - size / 2.0, size, size, alpha);
   }

   private void glow(Graphics2D g, double x, double y, double width, double height, double alpha) {
      if (alpha > 0.01) {
         Graphics2D light = (Graphics2D)g.create();
         AlphaComposite now = (AlphaComposite)light.getComposite();
         light.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float)clamp(alpha * now.getAlpha())));
         AffineTransform place = AffineTransform.getTranslateInstance(x, y);
         place.scale(width / 128.0, height / 128.0);
         light.drawImage(this.halo, place, null);
         light.dispose();
      }
   }

   private void paintCredits(Graphics2D g) {
      if (License.personal()) {
         this.paintOwner(g);
      }

      g.setFont(this.credit);
      g.setColor(ink(0.62));
      g.drawString("Credits belong to", CREDITS_X, 38);

      for (int i = 0; i < CREDITS.length; i++) {
         int y = 52 + i * 48;
         Graphics2D face = (Graphics2D)g.create();
         face.drawImage(this.faces[i], CREDITS_X, y, 38, 38, null);
         face.dispose();
         g.setColor(ink(0.30));
         g.setStroke(new BasicStroke(1.0F));
         g.draw(new Ellipse2D.Double(CREDITS_X - 0.5, y - 0.5, 39.0, 39.0));
         g.setFont(this.creditName);
         g.setColor(ink(1.0));
         g.drawString(CREDITS[i][0], CREDITS_X + 50, y + 16);
         g.drawImage(this.discord, CREDITS_X + 50, y + 22, 15, 15, null);
         g.setFont(this.credit);
         g.setColor(ink(0.70));
         g.drawString(CREDITS[i][1], CREDITS_X + 70, y + 34);
      }

      boolean over = !this.reading && JOIN.contains(this.mouse);
      g.drawImage(this.discord, CREDITS_X, JOIN.y + 6, 15, 15, null);
      g.setFont(this.credit);
      g.setColor(ink(over ? 1.0 : 0.70));
      g.drawString("Join our Discord", CREDITS_X + 22, JOIN.y + 18);
      if (over) {
         g.fillRect(CREDITS_X + 22, JOIN.y + 21, g.getFontMetrics().stringWidth("Join our Discord"), 1);
      }

      over = !this.reading && ALWAYS.contains(this.mouse);
      g.setColor(ink(over ? 1.0 : 0.70));
      g.drawString("Always inject", CREDITS_X + 22, ALWAYS.y + 18);
      g.drawOval(CREDITS_X + 4, ALWAYS.y + 10, 6, 6);
      if (over) {
         g.fillOval(CREDITS_X + 4, ALWAYS.y + 10, 6, 6);
         g.fillRect(CREDITS_X + 22, ALWAYS.y + 21, g.getFontMetrics().stringWidth("Always inject"), 1);
      }
   }

   /** Opens the invite in the browser of this computer. */
   private static void openInvite() {
      boolean windows = System.getProperty("os.name").toLowerCase().contains("win");
      ProcessBuilder open = windows ? new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", INVITE) : new ProcessBuilder("xdg-open", INVITE);

      try {
         open.redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
      } catch (IOException e) {
         System.err.println("No browser opened. The invite is " + INVITE);
      }
   }

   /** Whose copy this is, with the subscription on a small metal plate. */
   private void paintOwner(Graphics2D g) {
      String words = License.owner() + " who using this";
      String plan = License.plan();
      double wide = g.getFontMetrics(this.ownerLine).stringWidth(words);
      Rectangle2D size = this.badge.createGlyphVector(g.getFontRenderContext(), plan).getVisualBounds();
      int plate = (int)Math.ceil(size.getWidth()) + 28;
      int x = (int)Math.round((W - wide - 14 - plate) / 2.0);
      g.setFont(this.ownerLine);
      g.setColor(ink(0.95));
      g.drawString(words, x, 40);
      Rectangle at = new Rectangle(x + (int)Math.ceil(wide) + 14, 20, plate, 28);
      this.glow(g, at.x - 24.0, at.y - 22.0, at.width + 48.0, at.height + 44.0, 0.30);
      g.setPaint(new LinearGradientPaint(
         at.x, at.y, at.x + 8.0F, at.y + at.height, new float[]{0.0F, 0.6F, 0.75F, 1.0F},
         new Color[]{Color.WHITE, new Color(196, 197, 201), new Color(228, 228, 231), new Color(248, 248, 250)}
      ));
      g.fill(pill(at, 0.0, 14.0));
      g.setFont(this.badge);
      g.setColor(DARK);
      g.drawString(plan, (float)(at.getCenterX() - size.getCenterX()), (float)(at.getCenterY() - size.getCenterY()));
   }

   private void paintTitle(Graphics2D g, double age) {
      String words = Updates.NAME;
      Rectangle2D size = this.title.createGlyphVector(g.getFontRenderContext(), words).getVisualBounds();
      this.write(g, this.title, words, (W - size.getWidth()) / 2.0, 552, easeOut((age - 0.45) / 1.3));
   }

   /** Plain words first; then light runs along the name and leaves it behind. */
   private void paintGreeting(Graphics2D g) {
      double soft = easeOut((this.greeting - 0.5) / 0.8);
      boolean named = !this.player.isBlank();
      String words = named ? "I see how it is," : "I see how it is.";
      g.setFont(this.plain);
      g.setColor(ink(0.85 * soft));
      g.drawString(words, (float)((W - this.plain.getStringBounds(words, g.getFontRenderContext()).getWidth()) / 2.0), (float)(540.0 + 12.0 * (1.0 - soft)));
      if (named) {
         Font font = this.name;
         Rectangle2D size = font.createGlyphVector(g.getFontRenderContext(), this.player).getVisualBounds();
         if (size.getWidth() > W - 2 * LEFT) {
            font = font.deriveFont((float)(font.getSize2D() * (W - 2 * LEFT) / size.getWidth()));
            size = font.createGlyphVector(g.getFontRenderContext(), this.player).getVisualBounds();
         }

         double t = clamp((this.greeting - 1.2) / 1.1);
         this.glow(g, W / 2.0 - size.getWidth() * 0.75, 530.0, size.getWidth() * 1.5, 190.0, 0.13 * easeOut((this.greeting - 1.4) / 1.4));
         this.write(g, font, this.player, (W - size.getWidth()) / 2.0, 628.0 + size.getHeight() * 0.12, t * t * (3.0 - 2.0 * t));
      }

      String hint = "Press Right Shift in the game";
      g.setFont(this.small);
      g.setColor(ink(0.7 * clamp((this.greeting - 2.6) / 0.5)));
      g.drawString(hint, (float)((W - this.small.getStringBounds(hint, g.getFontRenderContext()).getWidth()) / 2.0), H - 34);
   }

   /** Letters come out from left to right behind a bright front. {@code x} is where the ink of the first one starts. */
   private void write(Graphics2D g, Font font, String words, double x, double y, double written) {
      if (written <= 0.0) {
         return;
      }

      Shape line = font.createGlyphVector(g.getFontRenderContext(), words).getOutline();
      Rectangle bounds = line.getBounds();
      Graphics2D pen = (Graphics2D)g.create();
      pen.translate(x - bounds.x, y);
      if (written < 1.0) {
         float edge = (float)(bounds.x + (bounds.width + 130.0) * written);
         pen.setPaint(new GradientPaint(edge - 130.0F, 0.0F, INK, edge, 0.0F, ink(0.0)));
         double height = bounds.height * 2.6;
         this.glow(pen, edge - 65.0, bounds.y + bounds.height / 2.0, height, 0.34 * Math.sin(Math.PI * written));
      } else {
         pen.setPaint(INK);
      }

      pen.fill(line);
      pen.dispose();
   }

   private static RoundRectangle2D pill(Rectangle at, double grow, double radius) {
      return new RoundRectangle2D.Double(at.x - grow, at.y - grow, at.width + grow * 2.0, at.height + grow * 2.0, (radius + grow) * 2.0, (radius + grow) * 2.0);
   }

   /** Dark glass with a lit rim. */
   private static void glass(Graphics2D g, Rectangle at, double radius, double rim) {
      g.setColor(tone(new Color(22, 22, 25), 0.88));
      g.fill(pill(at, 0.0, radius));
      g.setPaint(new GradientPaint(0.0F, at.y, ink(rim), 0.0F, at.y + at.height, ink(rim * 0.35)));
      g.setStroke(new BasicStroke(1.2F));
      g.draw(pill(at, -0.6, radius));
   }

   private void paintTyped(Graphics2D g, JTextField field) {
      Graphics2D line = (Graphics2D)g.create(field.getX(), field.getY(), field.getWidth(), field.getHeight());
      field.paint(line);
      line.dispose();
   }

   /** The two lines to type in, with what belongs there. */
   private void paintLogin(Graphics2D g, int index, String key, String words, boolean empty) {
      Rectangle at = row(index);
      double alpha = this.eased.getOrDefault(key, 0.42);
      int base = (int)at.getCenterY();
      glass(g, at, 16.0, 0.16 + 0.62 * clamp((alpha - 0.42) / 0.58));
      g.setFont(empty ? this.entry : this.small);
      g.setColor(ink(empty ? 0.62 : 0.2 + 0.45 * alpha));
      if (empty) {
         g.drawString(words, at.x + 21, base + 7);
      } else {
         g.drawString(words, at.x + at.width - 22 - g.getFontMetrics().stringWidth(words), base + 5);
      }
   }

   private void paintGames(Graphics2D g) {
      if (this.asks()) {
         this.paintLogin(g, 0, "who", "Name", this.who.getText().isEmpty());
         this.paintLogin(g, 1, "word", this.isKnown() ? "Remembered, leave this empty" : "Password", this.word.getPassword().length == 0);
      } else if (this.games.isEmpty()) {
         Rectangle at = new Rectangle(LEFT, LIST_Y, ROW_WIDTH, ACTION.height);
         glass(g, at, 18.0, 0.20);
         g.setFont(this.text);
         g.setColor(ink(0.95));
         g.drawString(this.foreign ? "This copy belongs to " + License.owner() : "No game is open", LEFT + 24, LIST_Y + 46);
         g.setFont(this.small);
         g.setColor(ink(0.62));
         g.drawString(this.foreign ? "It works on one computer only, and this is another one." : "Open Minecraft 1.21.1 or 1.21.11 with Fabric and it appears here.", LEFT + 24, LIST_Y + 71);
      }

      for (int i = 0; i < this.rows(); i++) {
         Injection.Game game = this.games.get(i);
         double alpha = this.eased.getOrDefault("row" + i, 0.42);
         double on = clamp((alpha - 0.42) / 0.58);
         Rectangle at = row(i);
         glass(g, at, 16.0, 0.16 + 0.62 * on);
         double middle = at.y + at.height / 2.0;
         double light = game.injected() ? 1.0 : game.supported() ? 0.75 : 0.25;
         if (game.injected()) {
            this.glow(g, at.x + 25.0, middle, 34.0, 0.7 * alpha);
         }

         g.setColor(ink(light * alpha));
         Ellipse2D dot = new Ellipse2D.Double(at.x + 21.0, middle - 4.0, 8.0, 8.0);
         if (game.injected()) {
            g.fill(dot);
         } else {
            g.setStroke(new BasicStroke(1.6F));
            g.draw(dot);
         }

         g.setFont(this.text);
         g.setColor(ink(0.25 + 0.75 * alpha));
         g.drawString("Minecraft " + game.version(), at.x + 44, (int)middle + 7);
         String state = game.injected() ? "injected" : game.supported() ? "ready" : "not supported";
         g.setFont(this.small);
         g.setColor(ink(0.2 + 0.55 * alpha));
         g.drawString(state, at.x + at.width - 22 - g.getFontMetrics().stringWidth(state), (int)middle + 5);
      }

      if (!this.message.isEmpty()) {
         g.setFont(this.small);
         g.setColor(ink(this.failed ? 1.0 : 0.8));
         String line = this.message;

         while (line.length() > 4 && g.getFontMetrics().stringWidth(line) > W - LEFT * 2) {
            line = line.substring(0, line.length() - 4) + "...";
         }

         g.drawString(line, LEFT + 2, H - 20);
      }
   }

   private void paintAction(Graphics2D g, double age) {
      Injection.Game game = this.chosen();
      boolean works = this.busy || this.scared;
      double ready = works ? 0.0 : this.eased.getOrDefault("ready", 0.0);
      double hover = this.eased.getOrDefault("hover", 0.0);
      double size = 1.0 + 0.015 * hover - 0.035 * this.eased.getOrDefault("press", 0.0);
      Graphics2D button = (Graphics2D)g.create();
      button.translate(ACTION.getCenterX(), ACTION.getCenterY());
      button.scale(size, size);
      button.translate(-ACTION.getCenterX(), -ACTION.getCenterY());
      this.glow(button, ACTION.x - 60.0, ACTION.y - 50.0, ACTION.width + 120.0, ACTION.height + 100.0, ready * (0.14 + 0.26 * hover));
      glass(button, ACTION, 26.0, 0.26);
      if (ready > 0.01) {
         Graphics2D metal = (Graphics2D)button.create();
         AlphaComposite now = (AlphaComposite)metal.getComposite();
         metal.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float)clamp(ready * now.getAlpha())));
         // The dark band is a horizon mirrored in the metal; it moves a little with the mouse.
         float band = (float)(0.60 + 0.05 * this.motion.lookY());
         metal.setPaint(new LinearGradientPaint(
            ACTION.x, ACTION.y, ACTION.x + 26.0F, ACTION.y + ACTION.height,
            new float[]{0.0F, 0.30F, band, band + 0.12F, 1.0F},
            new Color[]{Color.WHITE, new Color(236, 236, 238), new Color(176, 177, 181), new Color(226, 226, 229), new Color(248, 248, 250)}
         ));
         metal.fill(pill(ACTION, 0.0, 26.0));
         metal.setPaint(new GradientPaint(0.0F, ACTION.y, Color.WHITE, 0.0F, ACTION.y + ACTION.height * 0.5F, tone(Color.WHITE, 0.0)));
         metal.setStroke(new BasicStroke(1.6F));
         metal.draw(pill(ACTION, -0.8, 26.0));
         metal.dispose();
      }

      if (works) {
         // A reflection runs across the glass for as long as it takes.
         Graphics2D sweep = (Graphics2D)button.create();
         sweep.clip(pill(ACTION, 0.0, 26.0));
         double at = this.busyFor * 0.9 % 1.0;
         this.glow(sweep, ACTION.x - 170.0 + (ACTION.width + 170.0) * at, ACTION.y - 60.0, 170.0, ACTION.height + 120.0, 0.42 * Math.sin(Math.PI * at));
         sweep.dispose();
      }

      boolean remove = game != null && game.injected() && !this.scared;
      String word = this.asks() ? works ? "Signing in" : "Sign in" : works ? remove ? "Removing" : "Injecting" : this.updating() ? "Updating" : remove ? "Remove" : "Inject";
      Rectangle2D bounds = this.action.createGlyphVector(button.getFontRenderContext(), word).getVisualBounds();
      double light = 0.38 + 0.62 * (works ? 1.0 : ready);
      button.setColor(works || ready < 0.5 ? ink(light) : tone(DARK, light));
      button.setFont(this.action);
      button.drawString(word, (float)(ACTION.getCenterX() - bounds.getCenterX()), (float)(ACTION.getCenterY() + 11.0));
      button.dispose();
   }

   private void paintLink(Graphics2D g, Rectangle at, String word, double lit, double there) {
      g.setColor(ink(0.14 * lit * there));
      g.fill(pill(at, 0.0, 18.0));
      g.setFont(this.small);
      g.setColor(ink((0.72 + 0.28 * lit) * there));
      g.drawString(word, (float)(at.getCenterX() - g.getFontMetrics().stringWidth(word) / 2.0), (float)at.getCenterY() + 5.0F);
   }

   private void paintControls(Graphics2D g) {
      double there = this.player != null ? 1.0 - this.greeting / 0.45 : this.busy || this.scared ? 0.35 : 1.0;
      if (there > 0.0) {
         this.paintLink(g, NEWS, this.reading ? "Back" : "Updates", this.eased.getOrDefault("news", 0.0), there);
         this.paintLink(g, SIGN_OUT, "Sign out", this.eased.getOrDefault("out", 0.0), there * this.eased.getOrDefault("inside", 0.0));
      }

      g.setStroke(new BasicStroke(1.5F, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

      for (Rectangle at : new Rectangle[]{CLOSE, MINIMIZE}) {
         boolean over = at.contains(this.mouse);
         g.setColor(ink(over ? 0.14 : 0.0));
         g.fill(new Ellipse2D.Double(at.x, at.y, at.width, at.height));
         g.setColor(ink(over ? 1.0 : 0.6));
         double x = at.getCenterX();
         double y = at.getCenterY();
         if (at == CLOSE) {
            g.draw(new Line2D.Double(x - 5.5, y - 5.5, x + 5.5, y + 5.5));
            g.draw(new Line2D.Double(x + 5.5, y - 5.5, x - 5.5, y + 5.5));
         } else {
            g.draw(new Line2D.Double(x - 6.0, y, x + 6.0, y));
         }
      }
   }
}
