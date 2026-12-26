package flipperengine.injector;

import flipperengine.eye.EyeMotion;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.text.AttributedString;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.awt.event.ActionEvent;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.JWindow;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Owner control: a player lets the owner of FlipperEngine start the client for them.
 *
 * <p>It asks first, every time it is opened, and does nothing before a yes. After that it closes out of the way and keeps running; the player opens
 * the same program again to see what the owner did or to end it. It knows three orders: put the client in, take it out, put it in with the settings of a code. Before
 * anything goes into a game the player has ten seconds to refuse, unless they chose on the first page that it may start right away. That choice says what
 * it means, is never the one already made, and changes nothing else: the icon, the list of what happened and the way to end it stay.
 */
public final class OwnerControl extends JPanel {
   private static final int W = 700;
   private static final int H = 660;
   private static final int EYE = 340;
   private static final int EYE_Y = 118;
   private static final int SECONDS = 10;
   private static final long LOOK = 2_500L;
   /** How often the server is asked: quickly while there is a game the owner could do something with. */
   private static final long EVERY = 15_000L;
   private static final long EVERY_CLOSED = 60_000L;
   /** How old an order may be by the clock of this computer, which is allowed to be a little off. */
   private static final long FRESH = 10L * 60_000L;
   /** The panel forgets a computer that says nothing for 25 minutes. */
   private static final long REPORT = 10L * 60_000L;
   private static final int SIDE = 52;
   private static final int BUTTONS = H - 76;
   private static final Color INK = new Color(246, 246, 247);
   private static final Color QUIET = new Color(158, 159, 166);
   private static final Color DARK = new Color(12, 12, 14);
   private static final Font TITLE = Window.font("title", 27.0F);
   private static final Font STRONG = Window.font("strong", 16.0F);
   private static final Font TEXT = Window.font("text", 15.0F);
   private static final Font SMALL = Window.font("text", 13.0F);
   /** The fonts that come along have no Arabic letters. */
   private static final Font ARABIC = new Font(Font.SANS_SERIF, Font.PLAIN, 15);
   private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
   private static final String REFUSED = "Cancelled on the player's screen";

   private enum Page {
      ASK, SIGN_IN, ON, OVER
   }

   private record Event(String at, String text) {
   }

   private final JFrame frame;
   private final EyeMotion motion = new EyeMotion();
   private final Eye eye = new Eye(this.motion, Eye.SIZES[0]);
   private final Timer clock = new Timer(33, e -> this.tick());
   private final Button yes = new Button("Yes, I agree", "إي، موافق", true, this::agree);
   private final Button no = new Button("No", "لا", false, () -> System.exit(0));
   private final Choice ask = new Choice("Ask me first", "اسألني أول", "10 seconds to cancel before every start", "عندك 10 ثواني تلغي قبل كل تشغيل");
   private final Choice direct = new Choice("Start right away", "على طول", "No window, no sound. You may not notice it, even on a server that bans cheats", "بدون نافذة ولا صوت. ممكن ما تنتبه، حتى لو كنت في سيرفر يبنّد");
   private final Button signIn = new Button("Sign in", true, this::signIn);
   private final Button leave = new Button("Close", false, () -> System.exit(0));
   private final Button stop = new Button("Stop owner control", false, () -> System.exit(0));
   private final JTextField who = new JTextField();
   private final JPasswordField word = new JPasswordField();
   private final Deque<Event> events = new ArrayDeque<>();
   private Page page = Page.ASK;
   private String message = "";
   private boolean busy;
   private long last = System.nanoTime();
   private Point mouse = new Point(W / 2, H / 2);
   private Point dragFrom;

   /** Closed, open, other (a version the client does not fit) or in. */
   private volatile String game = "closed";
   private volatile String version = "";
   /** Whether the player gets the ten seconds. Theirs to choose, and only on the first page. */
   private volatile boolean asks = true;
   private volatile boolean offline;
   private volatile String note = "";
   private volatile Notice asking;
   private String done = "null";
   private long handled;
   private static FileLock lock;

   private OwnerControl(JFrame frame) {
      super(null);
      this.frame = frame;
      this.setPreferredSize(new Dimension(W, H));
      this.setBackground(Color.BLACK);
      this.field(this.who, 292, "Name");
      this.field(this.word, 352, "Password");
      this.place(this.no, SIDE, BUTTONS, 200);
      this.place(this.yes, W - SIDE - 380, BUTTONS, 380);
      ButtonGroup way = new ButtonGroup();
      way.add(this.ask);
      way.add(this.direct);
      this.ask.setSelected(true);
      this.ask.setBounds(SIDE, 442, (W - 2 * SIDE - 16) / 2, 118);
      this.direct.setBounds(W - SIDE - (W - 2 * SIDE - 16) / 2, 442, (W - 2 * SIDE - 16) / 2, 118);
      this.add(this.ask);
      this.add(this.direct);
      this.place(this.leave, SIDE, BUTTONS, 200);
      this.place(this.signIn, W - SIDE - 380, BUTTONS, 380);
      this.place(this.stop, (W - 300) / 2, BUTTONS, 300);
      this.who.addActionListener(e -> this.word.requestFocusInWindow());
      this.word.addActionListener(e -> this.signIn());
      MouseAdapter pointer = new MouseAdapter() {
         @Override
         public void mouseMoved(MouseEvent e) {
            OwnerControl.this.mouse = e.getPoint();
         }

         @Override
         public void mousePressed(MouseEvent e) {
            if (!SystemMove.start(frame, e.getXOnScreen(), e.getYOnScreen())) {
               OwnerControl.this.dragFrom = e.getPoint();
            }
         }

         @Override
         public void mouseDragged(MouseEvent e) {
            Point from = OwnerControl.this.dragFrom;
            if (from != null) {
               frame.setLocation(e.getXOnScreen() - from.x, e.getYOnScreen() - from.y);
            }
         }

         @Override
         public void mouseReleased(MouseEvent e) {
            OwnerControl.this.dragFrom = null;
         }
      };
      this.addMouseListener(pointer);
      this.addMouseMotionListener(pointer);
      // On the running page, Escape puts it away again without stopping it.
      this.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "hide");
      this.getActionMap().put("hide", new AbstractAction() {
         @Override
         public void actionPerformed(ActionEvent e) {
            if (OwnerControl.this.page == Page.ON) {
               OwnerControl.this.hideAway();
            }
         }
      });
      this.show(Page.ASK, "");
   }

   public static void open() {
      if (!alone()) {
         System.exit(0);
      }

      JFrame frame = new JFrame("FlipperEngine Owner control");
      OwnerControl control = new OwnerControl(frame);
      frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
      frame.addWindowListener(new WindowAdapter() {
         @Override
         public void windowClosing(WindowEvent e) {
            // Once somebody agreed, the cross only puts it away; the button that ends it is right there.
            if (control.page == Page.ON) {
               control.hideAway();
            } else {
               System.exit(0);
            }
         }

         @Override
         public void windowIconified(WindowEvent e) {
            control.clock.stop();
         }

         @Override
         public void windowDeiconified(WindowEvent e) {
            control.clock.start();
         }
      });
      frame.setIconImages(Window.icons());
      frame.setUndecorated(true);
      frame.setBackground(Color.BLACK);
      frame.setContentPane(control);
      frame.setResizable(false);
      frame.pack();
      frame.setLocationRelativeTo(null);
      frame.setVisible(true);
      control.no.requestFocusInWindow();
      control.clock.start();
      Thread update = new Thread(Update::fetch, "update");
      update.setDaemon(true);
      update.start();
   }

   // --- one of it at a time -------------------------------------------------------

   private static Path wake() {
      return Account.configDir().resolve("owner.show");
   }

   /** @return whether this is the only one; otherwise the one that runs is asked to come forward */
   private static boolean alone() {
      try {
         Files.createDirectories(Account.configDir());
         FileChannel file = FileChannel.open(Account.configDir().resolve("owner.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
         lock = file.tryLock();
         if (lock == null) {
            Files.writeString(wake(), "");
            return false;
         }

         Files.deleteIfExists(wake());
      } catch (IOException | OverlappingFileLockException e) {
         // Without a lock there may be two of them, which does no harm: each order is carried out once per game.
      }

      return true;
   }

   // --- the pages -------------------------------------------------------------------

   private void show(Page page, String message) {
      this.page = page;
      this.message = message;
      this.busy = false;
      this.yes.setVisible(page == Page.ASK);
      this.no.setVisible(page == Page.ASK);
      this.ask.setVisible(page == Page.ASK);
      this.direct.setVisible(page == Page.ASK);
      this.who.setVisible(page == Page.SIGN_IN);
      this.word.setVisible(page == Page.SIGN_IN);
      this.signIn.setVisible(page == Page.SIGN_IN);
      this.leave.setVisible(page == Page.SIGN_IN || page == Page.OVER);
      this.stop.setVisible(page == Page.ON);
      this.wait(false);
   }

   private void wait(boolean busy) {
      this.busy = busy;
      this.yes.setEnabled(!busy);
      this.signIn.setEnabled(!busy);
      this.who.setEnabled(!busy);
      this.word.setEnabled(!busy);
   }

   private void agree() {
      this.asks = !this.direct.isSelected();
      this.enter(Account::resume);
   }

   private void signIn() {
      String name = this.who.getText().trim();
      String password = new String(this.word.getPassword());
      if (!name.matches("[a-zA-Z0-9_.-]{3,24}")) {
         this.message = "A name has 3 to 24 letters or numbers.";
      } else if (password.isEmpty() && !(name.equalsIgnoreCase(Account.remembered()))) {
         this.message = "Type your password.";
      } else {
         this.enter(password.isEmpty() ? Account::resume : () -> Account.login(name, password));
      }
   }

   /** Signs in, tells the server about the yes and starts to listen. */
   private void enter(Supplier<Account.Status> way) {
      if (this.busy) {
         return;
      }

      this.wait(true);
      this.message = "One moment...";
      Thread worker = new Thread(() -> {
         Account.Status status = way.get();
         String pass = "";
         if (status.approved()) {
            this.look();

            try {
               pass = Account.field(Account.agree(status, this.report()), "token");
            } catch (Exception e) {
               status = new Account.Status("offline", "", 0L);
            }
         }

         String state = status.state();
         String helper = pass;
         SwingUtilities.invokeLater(() -> {
            if (!helper.isEmpty()) {
               this.word.setText("");
               this.show(Page.ON, "");
               this.start(helper);
               return;
            }

            this.show(Page.SIGN_IN, state.equals("signed_out") && Account.remembered().isEmpty() ? ""
               : state.equals("pending") ? "Your request reached the owner. Press Sign in again once you are approved." : Account.words(state));
            if (this.who.getText().isEmpty()) {
               this.who.setText(Account.remembered());
            }

            (this.who.getText().isEmpty() ? this.who : this.word).requestFocusInWindow();
         });
      }, "sign in");
      worker.setDaemon(true);
      worker.start();
   }

   private void over(String message) {
      SwingUtilities.invokeLater(() -> {
         if (this.asking != null) {
            this.asking.answer(false);
         }

         this.show(Page.OVER, message);
         this.comeForward();
      });
   }

   // --- listening -------------------------------------------------------------------

   private void start(String pass) {
      Runtime.getRuntime().addShutdownHook(new Thread(() -> {
         try {
            // So that the owner sees at once that it is off.
            Account.tell("/api/helper/stop", "{\"token\":" + Account.quote(pass) + "}", 3);
         } catch (Exception e) {
            // Then the panel notices by itself.
         }
      }));
      Thread listener = new Thread(() -> this.listen(pass), "owner control");
      listener.setDaemon(true);
      listener.start();
      // Agreed: it goes out of the way and keeps watching. Opening the program again brings it back.
      this.hideAway();
   }

   private void listen(String pass) {
      String told = this.report();
      long toldAt = System.currentTimeMillis();
      long next = 0L;

      while (true) {
         try {
            Thread.sleep(LOOK);
         } catch (InterruptedException e) {
            return;
         }

         this.look();
         this.lookForAnother();
         String report = this.report();
         long now = System.currentTimeMillis();
         boolean news = !report.equals(told) || now - toldAt > REPORT;
         if (!news && now < next) {
            continue;
         }

         try {
            String answer = Account.tell("/api/helper/beat", "{\"token\":" + Account.quote(pass) + (news ? ",\"report\":" + report : "") + "}", 15);
            String state = Account.field(answer, "state");
            if (state.equals("blocked") || state.equals("ended")) {
               this.over(state.equals("blocked") ? Account.words("blocked") : "Your sign-in or your subscription has ended. Open Owner control again.");
               return;
            } else if (!state.equals("ok")) {
               throw new IOException("Not an answer of the server");
            }

            this.offline = false;
            if (news && !answer.contains("\"again\":true")) {
               told = report;
               toldAt = now;
            }

            long order = Account.number(answer, "order");
            if (order > this.handled) {
               this.handled = order;
               this.carryOut(order, Account.field(answer, "what"), Account.field(answer, "code"), Account.field(answer, "signature"));
               continue;
            }
         } catch (Exception e) {
            this.offline = true;
         }

         next = System.currentTimeMillis() + (this.game.equals("closed") ? EVERY_CLOSED : EVERY);
      }
   }

   private void look() {
      try {
         List<Injection.Game> games = Injection.games();
         Injection.Game best = games.stream().filter(Injection.Game::injected).findFirst()
            .or(() -> games.stream().filter(Injection.Game::supported).findFirst()).or(() -> games.stream().findFirst()).orElse(null);
         String now = best == null ? "closed" : best.injected() ? "in" : best.supported() ? "open" : "other";
         this.version = best == null ? "" : best.version();
         this.game = now;
      } catch (Throwable e) {
         System.err.println("Could not look for games: " + e);
      }
   }

   private void lookForAnother() {
      try {
         if (Files.deleteIfExists(wake())) {
            SwingUtilities.invokeLater(this::comeForward);
         }
      } catch (IOException e) {
         // It stays where it is.
      }
   }

   private String report() {
      return "{\"game\":\"" + this.game + "\",\"asks\":" + this.asks + ",\"version\":" + Account.quote(this.version) + ",\"done\":" + this.done + "}";
   }

   /** The three things the owner can ask for. Anything else is refused, whoever sends it. */
   private void carryOut(long id, String what, String code, String signature) {
      // Signed by the owner for this account, and just now: an order from before cannot be sent a second time.
      boolean real = Trust.order(id, Account.remembered().toLowerCase(java.util.Locale.ROOT), what, code, signature);
      boolean now = Math.abs(System.currentTimeMillis() - id) < FRESH;
      Injection.Result result = !real ? new Injection.Result(false, "This order is not signed by the owner", "")
         : !now ? new Injection.Result(false, "The clock of this computer is wrong, so the order could not be checked", "")
         : switch (what) {
         case "inject" -> this.inject("");
         case "config" -> code.matches("[2-9A-Z]{6}") ? this.inject(code) : new Injection.Result(false, "That is no code", "");
         case "remove" -> this.remove();
         default -> new Injection.Result(false, "Owner control does not do that", "");
      };
      this.look();
      this.done = "{\"id\":" + id + ",\"ok\":" + result.ok() + ",\"text\":" + Account.quote(result.message()) + "}";
      String line = switch (what) {
         case "inject", "config" -> result.ok() ? "The owner started Flipper" + (code.isEmpty() ? "" : " with the settings " + code)
            : result.message().equals(REFUSED) ? "You cancelled what the owner wanted to start" : "The owner wanted to start Flipper: " + result.message();
         case "remove" -> result.ok() ? "The owner took Flipper out" : "The owner wanted to take Flipper out: " + result.message();
         default -> result.message();
      };
      SwingUtilities.invokeLater(() -> {
         this.events.addFirst(new Event(LocalTime.now().format(CLOCK), line));
         while (this.events.size() > 6) {
            this.events.removeLast();
         }
      });
   }

   private static Injection.Result closed() {
      return Injection.games().isEmpty()
         ? new Injection.Result(false, "Minecraft is closed", "")
         : new Injection.Result(false, "Flipper does not work with the Minecraft version that is open", "");
   }

   private Injection.Result inject(String code) {
      List<Injection.Game> games = Injection.games().stream().filter(Injection.Game::supported).toList();
      if (games.isEmpty()) {
         return closed();
      }

      if (code.isEmpty() && games.stream().allMatch(Injection.Game::injected)) {
         return new Injection.Result(true, "Flipper was already in", "");
      }

      if (!this.mayI(code)) {
         return new Injection.Result(false, REFUSED, "");
      }

      this.note = "Starting Flipper...";

      try {
         Injection.Result result = closed();
         String settings = "";

         for (Injection.Game game : Injection.games()) {
            if (game.supported() && (!code.isEmpty() || !game.injected())) {
               result = this.patiently(game, code);
               settings = result.settings();
               if (!result.ok()) {
                  return result;
               }
            }
         }

         if (!result.ok() || code.isEmpty()) {
            return result.ok() ? new Injection.Result(true, "Started", "") : result;
         }

         // In, but without what was asked for, is not a success.
         return settings.startsWith("OK ") ? new Injection.Result(true, "Started with " + code + ". " + settings.substring(3), "")
            : new Injection.Result(false, "Started, but without the settings. " + settings, "");
      } finally {
         this.note = "";
      }
   }

   /** A game that has just been opened needs a while before anything can go in. */
   private Injection.Result patiently(Injection.Game game, String code) {
      long until = System.currentTimeMillis() + 60_000L;

      while (true) {
         Injection.Result result = Injection.run(game, false, code);
         if (result.ok() || !result.message().contains("Minecraft isn't loaded") || System.currentTimeMillis() > until) {
            return result;
         }

         try {
            Thread.sleep(3_000L);
         } catch (InterruptedException e) {
            return result;
         }
      }
   }

   private Injection.Result remove() {
      List<Injection.Game> games = Injection.games().stream().filter(Injection.Game::injected).toList();
      for (Injection.Game game : games) {
         Injection.Result result = Injection.run(game, true);
         if (!result.ok()) {
            return result;
         }
      }

      return new Injection.Result(true, games.isEmpty() ? "It was not in" : "Taken out", "");
   }

   /** Ten seconds in which the player can refuse, or nothing at all if that is what they chose. */
   private boolean mayI(String code) {
      if (!this.asks) {
         return true;
      }

      CompletableFuture<Boolean> answer = new CompletableFuture<>();
      SwingUtilities.invokeLater(() -> {
         try {
            this.asking = new Notice(code, answer);
         } catch (RuntimeException e) {
            // Nobody could have seen it, so nobody could have refused.
            answer.complete(false);
         }
      });
      ring();

      try {
         return answer.get(SECONDS + 20L, TimeUnit.SECONDS);
      } catch (Exception e) {
         return false;
      } finally {
         this.asking = null;
      }
   }

   /** Two short tones, for somebody whose game covers the whole screen. */
   private static void ring() {
      Thread sound = new Thread(() -> {
         AudioFormat format = new AudioFormat(44100.0F, 16, 1, true, false);

         try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format);
            line.start();
            byte[] data = new byte[(int)(44100 * 0.62) * 2];

            for (int i = 0; i < data.length / 2; i++) {
               double at = i / 44100.0;
               double tone = tone(at, 0.0, 660.0) + tone(at, 0.17, 880.0);
               short value = (short)(tone * 9000.0);
               data[i * 2] = (byte)value;
               data[i * 2 + 1] = (byte)(value >> 8);
            }

            line.write(data, 0, data.length);
            line.drain();
         } catch (Exception | LinkageError e) {
            java.awt.Toolkit.getDefaultToolkit().beep();
         }
      }, "ring");
      sound.setDaemon(true);
      sound.start();
   }

   private static double tone(double at, double from, double pitch) {
      double t = at - from;
      return t < 0.0 ? 0.0 : Math.min(1.0, t * 200.0) * Math.exp(-t * 9.0) * Math.sin(2.0 * Math.PI * pitch * t);
   }

   // --- staying out of the way ------------------------------------------------------

   /** Out of the way, still watching. The program opened again (same file) brings it back. */
   private void hideAway() {
      this.frame.setVisible(false);
      this.clock.stop();
      // It may stay like this for hours next to a game: what the pages needed goes back to the system.
      System.gc();
   }

   private void comeForward() {
      this.frame.setVisible(true);
      this.frame.setState(JFrame.NORMAL);
      this.frame.toFront();
      this.clock.start();
   }

   // --- drawing ---------------------------------------------------------------------

   private String heading() {
      return switch (this.game) {
         case "in" -> "Flipper is in your game";
         case "open" -> "Minecraft " + this.version + " is open";
         case "other" -> "Minecraft " + this.version + " does not fit";
         default -> "Waiting for Minecraft";
      };
   }

   private void tick() {
      long now = System.nanoTime();
      double delta = Math.min(0.12, (now - this.last) / 1.0E9);
      this.last = now;
      boolean on = this.page == Page.ON;
      this.motion.set(on && this.game.equals("in") || this.page == Page.ASK ? EyeMotion.Mood.CALM
         : on && this.game.equals("open") || this.busy ? EyeMotion.Mood.STIRRING : EyeMotion.Mood.ASLEEP);
      this.motion.update(delta, (this.mouse.x - W / 2.0) / 300.0, (this.mouse.y - EYE_Y) / 260.0);
      this.repaint();
   }

   private static Graphics2D smooth(Graphics graphics) {
      Graphics2D g = (Graphics2D)graphics.create();
      g.setRenderingHints(Map.of(
         RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON,
         RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON,
         RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON,
         RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE,
         RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR
      ));
      return g;
   }

   @Override
   protected void paintComponent(Graphics graphics) {
      Graphics2D g = smooth(graphics);
      g.setPaint(new RadialGradientPaint(W / 2.0F, EYE_Y, 420.0F, new float[]{0.0F, 1.0F}, new Color[]{new Color(30, 30, 33), Color.BLACK}));
      g.fillRect(0, 0, W, H);
      this.eye.paint(g, (W - EYE) / 2.0, EYE_Y - EYE / 3.0, EYE);
      switch (this.page) {
         case ASK -> this.paintAsk(g);
         case SIGN_IN -> {
            middle(g, "Sign in to Flipper", TITLE, INK, 256);
            paragraph(g, this.message, SMALL, QUIET, SIDE, 416, W - 2 * SIDE, 0);
         }
         case ON -> this.paintOn(g);
         case OVER -> {
            middle(g, "Owner control is off", TITLE, INK, 292);
            paragraph(g, this.message, TEXT, QUIET, 120, 316, W - 240, 0);
         }
      }

      g.setColor(new Color(255, 255, 255, 34));
      g.drawRect(0, 0, W - 1, H - 1);
      g.dispose();
   }

   private void paintAsk(Graphics2D g) {
      int half = (W - 2 * SIDE - 36) / 2;
      int right = W - SIDE - half;
      paragraph(g, "Let the owner control your Flipper?", STRONG.deriveFont(20.0F), INK, SIDE, 212, half, -1);
      paragraph(g, "تخلي الأونر يتحكم في فليبر حقك؟", ARABIC.deriveFont(Font.BOLD, 20.0F), INK, right, 212, half, 1);
      String[] english = {"Start Flipper in your Minecraft", "Take it out again", "Start it with settings they pick"};
      String[] arabic = {"يشغّل فليبر في ماينكرافت عندك", "يشيله من اللعبة", "يشغّله بإعدادات يختارها"};
      int y = 278;

      for (int i = 0; i < 3; i++) {
         g.setColor(INK);
         g.fillOval(SIDE + 1, y + 7, 5, 5);
         g.fillOval(W - SIDE - 6, y + 7, 5, 5);
         paragraph(g, english[i], TEXT, INK, SIDE + 18, y, half - 18, -1);
         paragraph(g, arabic[i], ARABIC, INK, right, y, half - 18, 1);
         y += 25;
      }

      paragraph(g, "Nothing else on your computer, and you can stop this at any time. Some servers ban players who cheat.", SMALL.deriveFont(14.0F), QUIET, SIDE, y + 8, half, -1);
      paragraph(g, "ما يقدر يسوي أي شي ثاني في جهازك، وتقدر توقف التحكم متى ما تبي. بعض السيرفرات تبنّد اللي يستخدم هاكات.", ARABIC.deriveFont(14.0F), QUIET, right, y + 8, half, 1);
   }

   private void paintOn(Graphics2D g) {
      middle(g, this.heading(), TITLE, INK, 262);
      String line = this.offline ? "No answer from the server. Trying again." : !this.note.isEmpty() ? this.note
         : this.game.equals("closed") ? "Owner control is on. Open Minecraft whenever you like."
         : "Owner control is on. Close this window and it keeps watching." + (this.asks ? " You are asked before every start." : " The owner can start Flipper without asking you again.");
      middle(g, line, TEXT, QUIET, 290);
      int y = 338;
      if (this.events.isEmpty()) {
         middle(g, "What the owner does shows up here.", SMALL, QUIET, y + 22);
      }

      for (Event event : this.events) {
         g.setFont(SMALL);
         g.setColor(QUIET);
         g.drawString(event.at(), SIDE, y + 13);
         y = Math.min(550, paragraph(g, event.text(), SMALL.deriveFont(14.0F), INK, SIDE + 54, y, W - 2 * SIDE - 54, -1) + 8);
      }
   }

   private static void middle(Graphics2D g, String text, Font font, Color color, int base) {
      g.setFont(font);
      g.setColor(color);
      g.drawString(text, (float)((W - g.getFontMetrics().getStringBounds(text, g).getWidth()) / 2.0), base);
   }

   /** @param side -1 left, 0 middle, 1 right @return where the text ends */
   private static int paragraph(Graphics2D g, String text, Font font, Color color, int x, int y, int width, int side) {
      if (text.isEmpty()) {
         return y;
      }

      AttributedString styled = new AttributedString(text, Map.of(TextAttribute.FONT, font));
      LineBreakMeasurer lines = new LineBreakMeasurer(styled.getIterator(), g.getFontRenderContext());
      float at = y;
      g.setColor(color);

      while (lines.getPosition() < text.length()) {
         TextLayout line = lines.nextLayout(width);
         // From right to left the space at the end of a line lies on its left, inside the line.
         float space = width - (side > 0 ? line.getAdvance() : line.getVisibleAdvance());
         line.draw(g, x + (side < 0 ? 0.0F : side == 0 ? space / 2.0F : space), at + font.getSize2D());
         at += font.getSize2D() * 1.42F;
      }

      return Math.round(at);
   }

   private void place(Button button, int x, int y, int width) {
      button.setBounds(x, y, width, 46);
      this.add(button);
   }

   private void field(JTextField field, int y, String name) {
      field.setBounds(170, y, W - 340, 46);
      field.setFont(TEXT.deriveFont(17.0F));
      field.setForeground(INK);
      field.setBackground(DARK);
      field.setCaretColor(INK);
      field.setDisabledTextColor(QUIET);
      field.setSelectionColor(new Color(90, 90, 96));
      field.setSelectedTextColor(INK);
      field.putClientProperty(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      field.getAccessibleContext().setAccessibleName(name);
      field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(62, 62, 68)), BorderFactory.createEmptyBorder(0, 16, 0, 16)));
      JComponent label = new JComponent() {
         @Override
         protected void paintComponent(Graphics graphics) {
            if (field.getDocument().getLength() == 0) {
               Graphics2D g = smooth(graphics);
               g.setFont(field.getFont());
               g.setColor(QUIET);
               g.drawString(name, 0, 29);
               g.dispose();
            }
         }

         @Override
         public boolean contains(int x, int y) {
            return false;
         }
      };
      label.setBounds(17, 0, 200, 46);
      field.setLayout(null);
      field.add(label);
      this.add(field);
   }

   /** White when it is the way on, only an outline otherwise. */
   private static final class Button extends JButton {
      private final boolean main;
      private final String arabic;

      Button(String text, boolean main, Runnable action) {
         this(text, "", main, action);
      }

      Button(String text, String arabic, boolean main, Runnable action) {
         super(text);
         this.arabic = arabic;
         this.main = main;
         this.setFont(STRONG);
         this.setOpaque(false);
         this.setContentAreaFilled(false);
         this.setBorder(BorderFactory.createEmptyBorder());
         this.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
         this.addActionListener(e -> action.run());
      }

      @Override
      protected void paintComponent(Graphics graphics) {
         Graphics2D g = smooth(graphics);
         boolean over = this.getModel().isRollover() || this.isFocusOwner();
         double in = this.getModel().isPressed() ? 1.5 : 0.5;
         RoundRectangle2D shape = new RoundRectangle2D.Double(in, in, this.getWidth() - 2.0 * in, this.getHeight() - 2.0 * in, 14.0, 14.0);
         g.setColor(!this.main ? new Color(255, 255, 255, over ? 24 : 8) : !this.isEnabled() ? new Color(120, 120, 126) : over ? Color.WHITE : new Color(226, 226, 229));
         g.fill(shape);
         if (!this.main || this.isFocusOwner()) {
            g.setColor(this.main ? new Color(130, 131, 140) : new Color(255, 255, 255, over ? 150 : 70));
            g.draw(shape);
         }

         g.setFont(this.getFont());
         g.setColor(this.main ? DARK : INK);
         double wide = g.getFontMetrics().getStringBounds(this.getText(), g).getWidth();
         Font other = ARABIC.deriveFont(Font.BOLD, 16.0F);
         double both = this.arabic.isEmpty() ? wide : wide + 18.0 + g.getFontMetrics(other).getStringBounds(this.arabic, g).getWidth();
         float x = (float)((this.getWidth() - both) / 2.0);
         g.drawString(this.getText(), x, this.getHeight() / 2.0F + 5.5F);
         g.setFont(other);
         g.drawString(this.arabic, (float)(x + wide + 18.0), this.getHeight() / 2.0F + 5.5F);
         g.dispose();
      }
   }

   /** One of two ways, with what it means in both languages. */
   private static final class Choice extends JToggleButton {
      private final String arabic;
      private final String means;
      private final String meansArabic;

      Choice(String text, String arabic, String means, String meansArabic) {
         super(text);
         this.arabic = arabic;
         this.means = means;
         this.meansArabic = meansArabic;
         this.getAccessibleContext().setAccessibleDescription(means);
         this.setOpaque(false);
         this.setContentAreaFilled(false);
         this.setBorder(BorderFactory.createEmptyBorder());
         this.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
      }

      @Override
      protected void paintComponent(Graphics graphics) {
         Graphics2D g = smooth(graphics);
         boolean on = this.isSelected();
         boolean over = this.getModel().isRollover() || this.isFocusOwner();
         int width = this.getWidth();
         RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, width - 1.0, this.getHeight() - 1.0, 14.0, 14.0);
         g.setColor(new Color(255, 255, 255, on ? 22 : over ? 14 : 5));
         g.fill(shape);
         g.setColor(new Color(255, 255, 255, on ? 210 : over ? 110 : 48));
         g.draw(shape);
         g.setColor(on ? INK : QUIET);
         g.drawOval(15, 15, 13, 13);
         if (on) {
            g.fillOval(18, 18, 8, 8);
         }

         paragraph(g, this.getText(), STRONG.deriveFont(15.0F), on ? INK : QUIET, 38, 11, width - 54, -1);
         paragraph(g, this.arabic, ARABIC.deriveFont(Font.BOLD, 15.0F), on ? INK : QUIET, 38, 10, width - 54, 1);
         int next = paragraph(g, this.means, SMALL.deriveFont(12.5F), QUIET, 16, 37, width - 32, -1);
         paragraph(g, this.meansArabic, ARABIC.deriveFont(12.5F), QUIET, 16, next + 1, width - 32, 1);
         g.dispose();
      }
   }

   /** The ten seconds. It lies over everything else and never takes the keyboard away from the game. */
   private static final class Notice extends JWindow {
      private static final int WIDE = 440;
      private static final int TALL = 186;
      private final CompletableFuture<Boolean> answer;
      private final long until = System.nanoTime() + SECONDS * 1_000_000_000L;
      private final Timer clock = new Timer(50, e -> this.tick());
      private final Button cancel = new Button("", "إلغاء", false, () -> this.answer(false));

      Notice(String code, CompletableFuture<Boolean> answer) {
         this.answer = answer;
         JPanel page = new JPanel(null) {
            @Override
            protected void paintComponent(Graphics graphics) {
               Graphics2D g = smooth(graphics);
               g.setColor(DARK);
               g.fillRect(0, 0, WIDE, TALL);
               g.setColor(new Color(255, 255, 255, 60));
               g.drawRect(0, 0, WIDE - 1, TALL - 1);
               paragraph(g, "The owner is starting Flipper", STRONG.deriveFont(19.0F), INK, 24, 20, WIDE - 48, -1);
               paragraph(g, "الأونر بيشغّل فليبر عندك", ARABIC.deriveFont(Font.BOLD, 17.0F), INK, 24, 50, WIDE - 48, 1);
               paragraph(g, (code.isEmpty() ? "" : "Settings " + code + ". ") + "Esc in the game frees your mouse.", SMALL.deriveFont(14.0F), QUIET, 24, 84, WIDE - 48, -1);
               g.setColor(new Color(255, 255, 255, 28));
               g.fillRect(1, TALL - 5, WIDE - 2, 4);
               g.setColor(INK);
               g.fillRect(1, TALL - 5, (int)((WIDE - 2) * Notice.this.left() / SECONDS), 4);
               g.dispose();
            }
         };
         this.cancel.setBounds(24, 118, WIDE - 48, 44);
         page.add(this.cancel);
         this.setLayout(new BorderLayout());
         this.add(page);
         this.setSize(WIDE, TALL);
         this.setAlwaysOnTop(true);
         this.setFocusableWindowState(false);
         GraphicsConfiguration screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
         Insets edge = this.getToolkit().getScreenInsets(screen);
         Rectangle room = screen.getBounds();
         this.setLocation(room.x + room.width - edge.right - WIDE - 24, room.y + edge.top + 24);
         this.tick();
         this.setVisible(true);
         this.clock.start();
      }

      private double left() {
         return Math.max(0.0, (this.until - System.nanoTime()) / 1.0E9);
      }

      private void tick() {
         double left = this.left();
         this.cancel.setText("Cancel (" + (int)Math.ceil(left) + ")");
         this.repaint();
         if (left <= 0.0) {
            this.answer(true);
         }
      }

      void answer(boolean yes) {
         this.clock.stop();
         this.dispose();
         this.answer.complete(yes);
      }
   }
}
