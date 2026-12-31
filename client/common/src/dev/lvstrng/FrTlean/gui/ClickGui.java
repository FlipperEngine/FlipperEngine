package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.cosmetics.Stage;
import dev.lvstrng.FrTlean.module.Category;
import dev.lvstrng.FrTlean.module.Module;
import dev.lvstrng.FrTlean.module.modules.client.AnimationPreview;
import dev.lvstrng.FrTlean.module.modules.client.ClickGUI;
import dev.lvstrng.FrTlean.module.modules.client.Colors;
import dev.lvstrng.FrTlean.module.modules.client.Community;
import dev.lvstrng.FrTlean.module.modules.misc.PanicKey;
import dev.lvstrng.FrTlean.module.modules.vfx.Light;
import dev.lvstrng.FrTlean.module.modules.sword.AutoElytra;
import dev.lvstrng.FrTlean.module.setting.ActionSetting;
import dev.lvstrng.FrTlean.module.setting.BooleanSetting;
import dev.lvstrng.FrTlean.module.setting.ColorSetting;
import dev.lvstrng.FrTlean.module.setting.KeybindSetting;
import dev.lvstrng.FrTlean.module.setting.MinMaxSetting;
import dev.lvstrng.FrTlean.module.setting.ModeSetting;
import dev.lvstrng.FrTlean.module.setting.NumberSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.module.setting.StringSetting;
import dev.lvstrng.FrTlean.utils.KeyUtils;
import dev.lvstrng.FrTlean.utils.RenderUtils;
import flipperengine.eye.EyeMotion;
import flipperengine.news.Updates;
import flipperv2.rt.BaseScreen;
import flipperv2.rt.Draw;
import flipperv2.rt.Warp;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.class_2561;
import net.minecraft.class_332;
import net.minecraft.class_4587;
import org.joml.Matrix4f;

/**
 * The menu. The sections circle the eye on a ring that turns; opening one stretches the ring into the row of sections at the top, with the eye beside it
 * and the section's modules below. A module's card turns solid while it is on, and its settings open on the right.
 */
public final class ClickGui extends BaseScreen {
   static final float WIDTH = 1160.0F;
   static final float HEIGHT = 736.0F;
   static final float MIDDLE = WIDTH / 2.0F;
   /** The ring around the eye. */
   private static final float RING_Y = 286.0F;
   private static final float RING_WIDE = 500.0F;
   private static final float RING_TALL = 150.0F;
   private static final float TILT = 0.15F;
   /** The row of sections the ring turns into. */
   private static final float ROW_X = 272.0F;
   private static final float ROW_STEP = 80.0F;
   private static final float ROW_Y = 42.0F;
   private static final float EYE_X = 88.0F;
   private static final float EYE_Y = 46.0F;
   static final float INDEX_TOP = 170.0F;
   static final float INDEX_BOTTOM = HEIGHT - 44.0F;
   private static final float CARD = 74.0F;
   private static final float GAP = 10.0F;
   private static final float ROW = CARD + GAP;
   private static final float WIDE = (WIDTH - 2.0F * GAP) / 3.0F;
   static final float SEARCH = 212.0F;
   static final float NEWS = 128.0F;
   static final float COMMUNITY = 152.0F;
   private static final float PALETTE = 150.0F;
   /** The height of the square of shades in a colour setting. */
   private static final float SQUARE = 130.0F;
   private static final float NEWS_X = 210.0F;
   static final float PANE_WIDTH = 336.0F;
   static final float PANE = WIDTH - PANE_WIDTH - 22.0F;
   static final float PANE_TOP = 112.0F;
   static final float STAGE = 214.0F;
   private static final String SEARCH_HINT = "Type to search";
   static final Section[] SECTIONS = {
      new Section("Crystal", "Crystals, anchors and totems", Category.COMBAT),
      new Section("Misc", "Small helpers that work on their own", Category.MISC),
      new Section("Render", "See the players others miss", Category.RENDER),
      new Section("VFX", "Light, crystals and everything that shines", Category.VFX),
      new Section("Client", "The menu, the community and your friends", Category.CLIENT),
      new Section("Combats", "Swords, buckets, webs and wings", Category.SWORD),
      new Section("SpearMace", "Spear, mace, pearls and wings", Category.SPEAR_MACE),
      new Section("Kill Effects", "What the world does when someone falls", Category.KILL_EFFECTS)
   };
   /** The angle between two neighbours on the ring. */
   private static final double RING_STEP = 2.0 * Math.PI / SECTIONS.length;
   private static final int CLIENT_SECTION = 4;
   private static final int SWITCH_FRAMES = 12;
   private static final Picture FLAT = new Picture("cosmetics/white.png");
   private static final Picture SWITCH = new Picture("gui/switch-chrome.png");
   private static final Picture DOT = new Picture("gui/dot.png");
   static final Picture GLOW = new Picture("gui/halo.png");
   static final Picture LINE = new Picture("gui/line.png");
   static final Picture ORB = new Picture("gui/orb.png");
   static final Picture ORB_ON = new Picture("gui/orb-on.png");
   static final Picture CARD_ON = new Picture("gui/card-on.png");
   private static final String TURN_HINT = "Scroll or drag to turn      Enter to open      Type to search";
   private static final Picture ICONS = new Picture("gui/sections.png");
   private static final Picture SAYING = new Picture("gui/lite.png");
   private static final Picture CRYSTAL = Picture.item("end_crystal");
   private static final int ICON_COUNT = 13;
   static final int SEARCH_ICON = 9;
   static final int NEWS_ICON = 10;
   static final int COMMUNITY_ICON = 11;
   private static final int CLEAR_ICON = 12;
   public static int logoIndex = 0;

   record Section(String name, String about, Category category) {
   }

   enum Kind {
      SECTION, MODULE, SETTING, SLIDER, CHOICE, SEARCH, CLOSE, HOME, NEWS, STAGE, RUN, DRAG
   }

   record Hit(float x, float y, float w, float h, Kind kind, Object target, int index) {
      boolean contains(double px, double py) {
         return px >= this.x && px < this.x + this.w && py >= this.y && py < this.y + this.h;
      }
   }

   /** A value on a spring that never swings past its goal, so it can be sent elsewhere at any moment. */
   private static final class Spring {
      private double at;
      private double speed;

      float to(double goal, double pull, double delta) {
         if (still()) {
            this.at = goal;
            this.speed = 0.0;
         } else {
            pull *= pace();
            double away = this.at - goal;
            double rest = Math.exp(-pull * delta);
            double part = (this.speed + pull * away) * delta;
            this.at = goal + (away + part) * rest;
            this.speed = (this.speed - pull * part) * rest;
         }

         return (float)this.at;
      }
   }

   final EyeMotion eye = new EyeMotion();
   private final Hanger hanger = new Hanger();
   private final Stage stage = new Stage();
   private boolean turningStage;
   private double stagedAt;
   private final StarRoom stars = new StarRoom();
   /** 0 while the ring is open, 1 when a section is. */
   private final Spring depth = new Spring();
   private boolean inside;
   /** The list of updates is open in place of a section. */
   private boolean news;
   /** The search was begun on the ring and goes back there when it is emptied. */
   private boolean passing;
   private final Spring turn = new Spring();
   /** Which section should be in front; it keeps counting past the last one so that the ring never turns the long way round. */
   private double facing;
   private boolean turning;
   private double grabbedAt;
   private double grabbedFacing;
   private final Map<Object, Float> anim = new HashMap<>();
   private final Map<Object, float[]> springs = new HashMap<>();
   final List<Hit> hits = new ArrayList<>();
   int section;
   long switchedAt;
   /** The module the keyboard is on. */
   Module selected;
   /** The module whose settings are open, and the one still shown while they close. */
   Module opened;
   private Module shown;
   Module hovered;
      float[] tipAt;
   private List<String> tipLines;
   private String titled;
   private long titledAt;
   String search = "";
   boolean searching;
   double scroll;
   double scrollTarget;
   double paneScroll;
   double paneScrollTarget;
   Setting<?> dragging;
   private boolean draggingMax;
   private KeybindSetting listening;
   /** When a key was bound; its letter follows right after and is not meant for the search. */
   private long boundAt;
   private Module listeningOwner;
   private StringSetting editing;
   boolean keyboard;
   long openedAt;
   private final ColorsPage colors = new ColorsPage(this);
   private final CommunityPage community = new CommunityPage(this);
   private final SlideView slide = new SlideView(this);
   private final IrisView iris = new IrisView(this);
   private final PhoneView phone = new PhoneView(this);
   private final BookView book = new BookView(this);
   /** What is drawn inside of this is cut off at its edges, whatever cuts it makes itself. */
   float[] within;
   /** Where the settings that are being drawn start; the page of the colours has two columns of them. */
   float px = PANE;
   /** The same for the bar that is held. */
   private float heldX = PANE;
   private Runnable pulling;
   /** Which way the sections were changed, for the cards to come in from that side. */
   private int cameFrom = 1;
   private double wander;
   private final Map<Module, Long> pressedAt = new HashMap<>();
   private long lastFrame;
   float delta = 0.016F;
   private float k = 1.0F;
   float width;
   private float height;
   /** Where the glass starts on the screen. */
   private float left;
   private float top;
   double mx;
   double my;
   MenuStyle style = MenuStyle.current();

   public ClickGui() {
      super(class_2561.method_43473());
   }

   // Colours and motion

   static Color fade(Color color, float alpha) {
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, alpha))));
   }

   static Color mix(Color a, Color b, float t) {
      return new Color(
         Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
         Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
         Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t)
      );
   }

   static boolean still() {
      return ClickGUI.animationMode.isMode(ClickGUI.AnimationMode.Off);
   }

   static float pace() {
      return ClickGUI.animationMode.isMode(ClickGUI.AnimationMode.Fast) ? 1.8F : 1.0F;
   }

   static float easeOut(double t) {
      if (still()) {
         return 1.0F;
      }

      double rest = 1.0 - Math.max(0.0, Math.min(1.0, t));
      return (float)(1.0 - rest * rest * rest * rest);
   }

   static float since(long moment, double millis) {
      return easeOut((System.currentTimeMillis() - moment) / millis * pace());
   }

   /** Moves a remembered value towards its target; a value seen for the first time is there at once. */
   float glide(Object key, float target, float speed) {
      float at = this.anim.getOrDefault(key, target);
      at = still() || Math.abs(target - at) < 0.003F ? target : at + (target - at) * (1.0F - (float)Math.exp(-speed * pace() * this.delta));
      this.anim.put(key, at);
      return at;
   }

   /** Like glide, but at the same speed all the way: so many whole steps a second. */
   float steady(Object key, float target, float speed) {
      float at = this.anim.getOrDefault(key, target);
      float step = speed * pace() * this.delta;
      at = still() || Math.abs(target - at) <= step ? target : at + Math.signum(target - at) * step;
      this.anim.put(key, at);
      return at;
   }

   /** Like glide, but it swings a little past its target. */
   float spring(Object key, float target) {
      float[] at = this.springs.computeIfAbsent(key, any -> new float[]{target, 0.0F});
      if (still()) {
         at[0] = target;
         at[1] = 0.0F;
      }

      for (int i = 0; i < 4; i++) {
         float step = this.delta * pace() / 4.0F;
         at[1] += ((target - at[0]) * 260.0F - at[1] * 21.0F) * step;
         at[0] += at[1] * step;
      }

      return at[0];
   }

   // Shapes

   static Matrix4f matrix(class_332 context) {
      return Draw.pose(context).method_23760().method_23761();
   }

   public static void rect(class_332 context, Color color, float x, float y, float w, float h, float radius) {
      if (w > 0.0F && h > 0.0F && color.getAlpha() > 0) {
         radius = Math.min(radius, Math.min(w, h) / 2.0F);
         if (Warp.on && h < 5.0F && w > 40.0F) {
            // A thin bar that leans would break into steps; this one has soft edges.
            LINE.draw(context, x, y - h * 0.7F, w, h * 2.4F, 0.48F, 0.0F, 0.52F, 1.0F, 0.0F, color.getRGB());
         } else if (radius < 0.5F) {
            Draw.fan(matrix(context), new float[]{x, y, x, y + h, x + w, y + h, x + w, y}, 4, color);
         } else {
            RenderUtils.renderRoundedQuad(Draw.pose(context), color, x, y, x + w, y + h, radius, Math.max(5.0, radius));
         }
      }
   }

   static void dot(class_332 context, Color color, float x, float y, float radius) {
      DOT.draw(context, x - radius, y - radius, radius * 2.0F, radius * 2.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, color.getRGB());
   }

   /** A line through points with a width that can taper towards its ends. */
   static void stroke(class_332 context, Color color, float[] xy, int count, float middle, float ends) {
      float[] strip = new float[count * 4];

      for (int i = 0; i < count; i++) {
         int before = Math.max(0, i - 1) * 2;
         int after = Math.min(count - 1, i + 1) * 2;
         float dx = xy[after] - xy[before];
         float dy = xy[after + 1] - xy[before + 1];
         float length = Math.max(1.0E-4F, (float)Math.sqrt(dx * dx + dy * dy));
         float half = (ends + (middle - ends) * (float)Math.sin(Math.PI * i / (count - 1))) / 2.0F;
         strip[i * 4] = xy[i * 2] + dy / length * half;
         strip[i * 4 + 1] = xy[i * 2 + 1] - dx / length * half;
         strip[i * 4 + 2] = xy[i * 2] - dy / length * half;
         strip[i * 4 + 3] = xy[i * 2 + 1] + dx / length * half;
      }

      Draw.strip(matrix(context), strip, count * 2, color);
   }

   /** The switch: an eye that opens, shut it is a line of lashes. */
   void eyeSwitch(class_332 context, float x, float y, float w, float open, Color ink, float alpha) {
      if (this.style.themed && Colors.toggle.isMode(Colors.Toggle.Classic)) {
         open = Math.max(0.0F, Math.min(1.0F, open));
         float box = w * 0.62F;
         float at = x + w - box;
         rect(context, fade(mix(this.style.quiet, ink, open), alpha), at, y - box / 2.0F, box, box, box * 0.26F);
         rect(context, fade(mix(this.style.paper, this.style.ink, 0.06F), alpha * (1.0F - open)), at + 1.5F, y - box / 2.0F + 1.5F, box - 3.0F, box - 3.0F, box * 0.22F);
         if (open > 0.02F) {
            // The tick writes itself.
            Color mark = fade(ink.getGreen() * 0.7F + ink.getRed() * 0.3F > 127.0F ? new Color(0x0D0D0F) : Color.WHITE, alpha * open);
            float half = Math.min(1.0F, open * 2.0F);
            float rest = Math.max(0.0F, open * 2.0F - 1.0F);
            float[] a = {at + box * 0.24F, y + box * 0.02F};
            float[] b = {at + box * 0.43F, y + box * 0.21F};
            float[] c = {at + box * 0.77F, y - box * 0.20F};
            stroke(context, mark, new float[]{a[0], a[1], a[0] + (b[0] - a[0]) * half, a[1] + (b[1] - a[1]) * half}, 2, 2.4F, 2.4F);
            if (rest > 0.0F) {
               stroke(context, mark, new float[]{b[0], b[1], b[0] + (c[0] - b[0]) * rest, b[1] + (c[1] - b[1]) * rest}, 2, 2.4F, 2.4F);
            }
         }

         return;
      }

      if (this.style.themed && Colors.toggle.isMode(Colors.Toggle.Modern)) {
         open = Math.max(0.0F, Math.min(1.0F, open));
         float h = w * 0.58F;
         float in = h * 0.12F;
         // The knob is always the opposite of the colour the switch has when it is on.
         Color knob = ink.getGreen() > 127 ? new Color(0x0D0D0F) : Color.WHITE;
         rect(context, fade(mix(mix(this.style.paper, this.style.ink, 0.30F), ink, open), alpha), x, y - h / 2.0F, w, h, h / 2.0F);
         dot(context, fade(mix(this.style.paper, knob, open), alpha), x + h / 2.0F + (w - h) * open, y, h / 2.0F - in);
         return;
      }

      peek(context, x, y, w, open, fade(ink, alpha));
   }

   /** The small painted eye, open as far as it is told. */
   static void peek(class_332 context, float x, float y, float w, float open, Color color) {
      float at = Math.max(0.0F, Math.min(1.0F, open)) * (SWITCH_FRAMES - 1);
      int frame = Math.round(at);
      SWITCH.draw(context, x, y - w / 2.0F, w, w, (float)frame / SWITCH_FRAMES, 0.0F, (frame + 1.0F) / SWITCH_FRAMES, 1.0F, 0.0F, color.getRGB());
   }

   public static void text(class_332 context, UiFont font, CharSequence text, float x, float y, float size, Color color) {
      font.draw(context, text, x, y, size, color.getRGB());
   }

   static String fit(UiFont font, CharSequence text, float size, float space) {
      String whole = text.toString();
      if (font.width(whole, size) <= space) {
         return whole;
      }

      while (whole.length() > 1 && font.width(whole + "…", size) > space) {
         whole = whole.substring(0, whole.length() - 1);
      }

      return whole.stripTrailing() + "…";
   }

   static List<String> wrap(UiFont font, String text, float size, float space) {
      List<String> lines = new ArrayList<>();
      String line = "";

      for (String word : text.split(" ")) {
         String longer = line.isEmpty() ? word : line + " " + word;
         if (!line.isEmpty() && font.width(longer, size) > space) {
            lines.add(line);
            line = word;
         } else {
            line = longer;
         }
      }

      lines.add(line);
      return lines;
   }

   void scissor(float x, float y, float w, float h) {
      if (Warp.on) {
         // The edge leans, the cut cannot: as much as is needed to have all of it.
         float[] xs = new float[4];
         float[] ys = new float[4];

         for (int i = 0; i < 4; i++) {
            float px = (x + (i & 1) * w + this.left) * this.k;
            float py = (y + (i >> 1) * h + this.top) * this.k;
            xs[i] = Warp.x(px, py);
            ys[i] = Warp.y(px, py);
         }

         int from = Math.round(Math.min(Math.min(xs[0], xs[1]), Math.min(xs[2], xs[3])));
         int above = Math.round(Math.min(Math.min(ys[0], ys[1]), Math.min(ys[2], ys[3])));
         int to = Math.round(Math.max(Math.max(xs[0], xs[1]), Math.max(xs[2], xs[3])));
         int below = Math.round(Math.max(Math.max(ys[0], ys[1]), Math.max(ys[2], ys[3])));
         Draw.scissor(from, above, to - from, below - above);
         return;
      }

      if (this.within != null) {
         float right = Math.min(x + w, this.within[0] + this.within[2]);
         float under = Math.min(y + h, this.within[1] + this.within[3]);
         x = Math.max(x, this.within[0]);
         y = Math.max(y, this.within[1]);
         w = Math.max(0.0F, right - x);
         h = Math.max(0.0F, under - y);
      }

      Draw.scissor(Math.round((x + this.left) * this.k), Math.round((y + this.top) * this.k), Math.round(w * this.k), Math.round(h * this.k));
   }

   private void toDesign(double x, double y) {
      double scale = FrTlean.mc.method_22683().method_4495();
      double[] at = Warp.under(x * scale, y * scale);
      this.mx = at[0] / this.k - this.left;
      this.my = at[1] / this.k - this.top;
   }

   // What is on the page

   private List<Module> modules() {
      List<Module> result = new ArrayList<>();
      String wanted = this.search.trim().toLowerCase(Locale.ROOT);
      Category category = SECTIONS[this.section].category();

      for (Module module : FrTlean.INSTANCE.getModuleManager().getModules()) {
         boolean fits = wanted.isEmpty()
            ? belongs(module, category)
            : module.getName().toString().toLowerCase(Locale.ROOT).contains(wanted);
         if (fits) {
            result.add(module);
         }
      }

      if (!wanted.isEmpty()) {
         // Names that begin with what was typed come first.
         result.sort(Comparator.comparing(module -> !module.getName().toString().toLowerCase(Locale.ROOT).startsWith(wanted)));
      }

      return result;
   }

   private void show(int wanted) {
      this.cameFrom = wanted < this.section ? -1 : 1;
      this.face(wanted);
      this.passing = false;
      if (this.paged() && wanted == this.section) {
         this.openSettings(this.opened);
         return;
      }

      if (!this.inside || wanted != this.section || !this.search.isEmpty() || this.news) {
         this.inside = true;
         this.news = false;
         this.section = wanted;
         this.switchedAt = this.keyboard ? 0L : System.currentTimeMillis();
         this.search = "";
         this.searching = false;
         this.scroll = 0.0;
         this.scrollTarget = 0.0;
         this.selected = null;
         if (this.opened != null) {
            this.openSettings(this.opened);
         }
      }
   }

   /** The large eye, the phone or the book, if the menu is one of them right now. The updates and the pages keep the row of sections above them. */
   private View view() {
      return this.news || this.paged() ? null : this.shape();
   }

   private View shape() {
      return switch (ClickGUI.guiStyle.getMode()) {
         case Eye_Bloob -> this.iris;
         case Eye_Phone -> this.phone;
         case Eye_Book -> this.book;
         default -> null;
      };
   }

   /** Back to the ring. */
   private void home() {
      this.inside = false;
      this.news = false;
      this.passing = false;
      this.search = "";
      this.searching = false;
      this.selected = null;
      if (this.opened != null) {
         this.openSettings(this.opened);
      }
   }

   void openNews() {
      this.inside = true;
      this.news = true;
      this.switchedAt = System.currentTimeMillis();
      this.scroll = 0.0;
      this.scrollTarget = 0.0;
      this.selected = null;
   }

   /** Turns the ring to a section the short way round. */
   private void face(int wanted) {
      double away = wanted - this.facing;
      this.facing += away - SECTIONS.length * Math.rint(away / SECTIONS.length);
   }

   private void turnBy(int steps) {
      this.facing = Math.rint(this.facing) + steps;
      this.section = Math.floorMod((int)this.facing, SECTIONS.length);
   }

   /** The pages of Colors and Community take the whole width instead of a pane beside the cards. */
   private boolean paged() {
      return paged(this.opened);
   }

   private static boolean paged(Module module) {
      return module instanceof Community || module instanceof Colors;
   }

   void openColors() {
      this.show(CLIENT_SECTION);
      if (!(this.opened instanceof Colors)) {
         this.openSettings(FrTlean.INSTANCE.getModuleManager().getModule(Colors.class));
      }
   }

   void openCommunity() {
      this.show(CLIENT_SECTION);
      if (!(this.opened instanceof Community)) {
         this.openSettings(FrTlean.INSTANCE.getModuleManager().getModule(Community.class));
      }
   }

   private void enter() {
      if (this.view() != null) {
         this.view().enter();
      }
   }

   void openSettings(Module module) {
      Module before = this.opened;
      this.opened = this.opened == module ? null : module;
      if ((paged(before) || this.paged()) && before != this.opened) {
         this.scroll = 0.0;
         this.scrollTarget = 0.0;
         this.switchedAt = System.currentTimeMillis();
         if (this.opened instanceof Community) {
            this.news = false;
            this.community.open();
         } else if (this.opened instanceof Colors) {
            this.colors.open();
         }
      }

      if (this.opened != null) {
         this.shown = this.opened;
         this.paneScroll = 0.0;
         this.paneScrollTarget = 0.0;
      }

      this.editing = null;
      this.stopListening();
   }

   private void stopListening() {
      if (this.listening != null) {
         this.listening.setListening(false);
         this.listening = null;
         this.listeningOwner = null;
      }
   }

   public void method_25420(class_332 context, int mouseX, int mouseY, float tick) {
   }

   public void method_25394(class_332 context, int mouseX, int mouseY, float tick) {
      if (FrTlean.mc.field_1755 != this) {
         return;
      }

      if (PanicKey.hidden) {
         FrTlean.mc.method_1507(null);
         return;
      }

      if (FrTlean.INSTANCE.previousScreen != null && !ClickGUI.background.getValue()) {
         FrTlean.INSTANCE.previousScreen.method_25394(context, 0, 0, tick);
      }

      long now = System.nanoTime();
      this.delta = this.lastFrame == 0L ? 0.016F : Math.min(0.05F, (now - this.lastFrame) / 1.0E9F);
      this.lastFrame = now;
      float windowWidth = FrTlean.mc.method_22683().method_4489();
      float windowHeight = FrTlean.mc.method_22683().method_4506();
      this.k = Math.max(0.3F, Math.min(windowWidth / 1440.0F, windowHeight / 810.0F));
      this.width = windowWidth / this.k;
      this.height = windowHeight / this.k;
      this.left = Math.round((this.width - WIDTH) / 2.0F);
      this.top = Math.round((this.height - HEIGHT) / 2.0F);
      this.lean();
      Warp.on = false;
      this.toDesign(mouseX, mouseY);
      this.scroll += (this.scrollTarget - this.scroll) * (1.0 - Math.exp(-20.0F * this.delta));
      this.paneScroll += (this.paneScrollTarget - this.paneScroll) * (1.0 - Math.exp(-20.0F * this.delta));
      Colors.follow();
      this.style = MenuStyle.current();
      this.hits.clear();
      if (ClickGUI.background.getValue()) {
         this.blur(context, tick);
      }

      Draw.begin(context);
      class_4587 pose = Draw.pose(context);
      pose.method_22903();
      pose.method_22905(this.k, this.k, 1.0F);
      try {
         this.page(context, since(this.openedAt, 220.0));
      } catch (RuntimeException e) {
         Draw.clearScissor();
         this.within = null;
      }

      Warp.on = false;
      pose.method_22909();
      Draw.end(context);
   }

   /** Places the sheet the menu is drawn on: how it comes in when it opens. */
   private void lean() {
      float in = since(this.openedAt, 460.0);
      double wide = 1.0;
      double tall = 1.0;
      double flip = 0.0;
      if (in < 1.0F) {
         // A little past its place and back again
         double over = Math.sin(Math.PI * in) * 0.018;
         switch (Colors.opening.getMode()) {
            case Rise -> wide = tall = 0.955 + 0.045 * in + over * 0.4;
            case Zoom -> wide = tall = 0.72 + 0.28 * in + over;
            case Flip -> flip = -72.0 * (1.0 - in);
            case Unfold -> {
               wide = Math.min(1.0, 0.03 + 0.97 * Math.min(1.0, in * 1.5)) + over * 0.5;
               tall = Math.max(0.012, Math.min(1.0, (in - 0.45) / 0.55));
            }
         }
      }

      Warp.set((this.left + MIDDLE) * this.k, (this.top + HEIGHT / 2.0F) * this.k, 1750.0 * this.k, 0.0, flip, wide, tall);
   }

   private void page(class_332 context, float alpha) {
      class_4587 pose = Draw.pose(context);
      MenuStyle style = this.style;
      float pane = this.glide("pane", this.opened != null ? 1.0F : 0.0F, 18.0F);
      if (pane == 0.0F) {
         this.shown = null;
      }

      if (ClickGUI.guiStyle.isMode(ClickGUI.GuiStyle.Slide_Down)) {
         this.slideDown(context, alpha);
         return;
      }

      this.slide.leave();
      View view = this.view();
      if (view != null) {
         // There is no ring to come from: a section is always open.
         this.inside = true;
         this.passing = false;
         this.depth.at = 1.0;
         this.depth.speed = 0.0;
         this.backdrop(context, alpha, 1.0F, 0.0F);
         Warp.on = true;
         pose.method_22903();
         pose.method_46416(this.left, this.top, 0.0F);
         view.draw(context, this.modules(), paged(this.shown) ? null : this.shown, paged(this.shown) ? 0.0F : pane, since(this.openedAt, 620.0), since(this.switchedAt, 300.0), alpha);
         this.hang(context, alpha);
         this.showTip(context);
         pose.method_22909();
         return;
      }

      float in = Math.max(0.0F, Math.min(1.0F, this.depth.to(this.inside ? 1.0 : 0.0, 17.0, this.delta)));
      float ring = this.turn.to(this.facing, this.turning ? 45.0 : 13.0, this.delta);
      List<Module> modules = this.modules();
      this.hovered = null;
      this.watch(this.hitUnder(modules) != null, in);
      this.backdrop(context, alpha, in, ring);
      Warp.on = true;
      pose.method_22903();
      pose.method_46416(this.left, this.top + (Colors.opening.isMode(Colors.Opening.Rise) ? (1.0F - since(this.openedAt, 460.0)) * 46.0F : 0.0F), 0.0F);
      this.hang(context, alpha);
      this.ring(context, alpha, in, ring);
      this.head(context, alpha, in);
      float list = Math.max(0.0F, in * 2.0F - 1.0F);
      if (list > 0.0F) {
         float turned = since(this.switchedAt, 260.0);
         if (paged(this.shown) && !this.news) {
            if (this.paged()) {
               this.paper(context, alpha * turned * list, (1.0F - turned) * 30.0F);
            } else {
               this.index(context, modules, alpha * turned * list, (1.0F - list) * 26.0F);
            }
         } else if (this.news) {
            this.news(context, alpha * turned * list, (1.0F - list) * 26.0F);
         } else {
            this.index(context, modules, alpha * turned * list, (1.0F - list) * 26.0F);
         }

         if (this.shown != null && !paged(this.shown)) {
            this.settings(context, this.shown, pane, alpha * pane * list);
         }
      }

      this.showTip(context);

      pose.method_22909();
   }

   private void hang(class_332 context, float alpha) {
      if (AnimationPreview.active()) {
         // A beam comes in from the edge of the screen, and he hangs from it.
         float room = this.left - 12.0F;
         float at = WIDTH + Math.min(74.0F, room * 0.5F);
         rect(context, fade(style.accent, alpha), at - 26.0F, 128.0F, room + 60.0F, 5.0F, 2.5F);
         this.hanger.draw(context, AnimationPreview.pose.getMode(), still() ? 0.0 : this.delta, at, 131.0F, 5.6F, Math.max(-1.0, Math.min(1.0, (this.mx - at) / 420.0)), fade(style.accent, alpha));
      } else {
         this.hanger.hide();
      }
   }

   private void showTip(class_332 context) {
      if (this.tipAt != null) {
         rect(context, fade(style.ink, this.tipAt[4]), this.tipAt[0], this.tipAt[1], this.tipAt[2], this.tipAt[3], 10.0F);

         for (int i = 0; i < this.tipLines.size(); i++) {
            text(context, style.text, this.tipLines.get(i), this.tipAt[0] + 14.0F, this.tipAt[1] + 20.0F + i * 22.0F, 17.0F, fade(style.paper, this.tipAt[4]));
         }

         this.tipAt = null;
      }
   }

   /** The whole menu in the style Slide Down. */
   private void slideDown(class_332 context, float alpha) {
      class_4587 pose = Draw.pose(context);
      // Switched off, the ring opens at the section this module is in.
      this.inside = true;
      this.section = CLIENT_SECTION;
      this.hovered = null;
      this.hanger.hide();
      this.eye.focus(this.dragging != null ? 0.72 : this.slide.interested() ? 0.86 : 1.06);
      this.eye.update(this.delta, (this.mx - MIDDLE) / 620.0, (this.my - EYE_Y) / 380.0);
      this.backdrop(context, alpha, 0.5F, 0.0F);
      pose.method_22903();
      pose.method_46416(this.left, this.top, 0.0F);
      if (this.news || this.paged()) {
         float turned = since(this.switchedAt, 260.0) * alpha;
         this.eye(context, MIDDLE, EYE_Y, 88.0F, alpha, 1.0F);
         this.hits.add(new Hit(MIDDLE - 80.0F, 0.0F, 160.0F, 92.0F, Kind.HOME, null, 0));
         text(context, this.style.display, this.news ? "Updates" : this.opened.getName(), 2.0F, 134.0F, 34.0F, fade(this.style.ink, turned));
         if (this.news) {
            this.news(context, turned, 0.0F);
         } else {
            this.paper(context, turned, 0.0F);
         }
      } else {
         this.slide.draw(context, alpha);
      }

      this.showTip(context);
      pose.method_22909();
   }

   private void paper(class_332 context, float alpha, float slide) {
      if (this.opened instanceof Colors) {
         this.colors.draw(context, alpha, slide);
      } else {
         this.community.draw(context, alpha, slide);
      }
   }

   /** What stands above the columns: the name, the eye, the search, the colours and the news. */
   void top(class_332 context, float start, float total, float alpha, String help) {
      MenuStyle style = this.style;
      this.eye(context, MIDDLE, EYE_Y, 88.0F, alpha, 1.0F);
      text(context, style.display, "FlipperEngine", start + 4.0F, 34.0F, 27.0F, fade(style.ink, alpha));
      long on = FrTlean.INSTANCE.getModuleManager().getModules().stream().filter(Module::isEnabled).count();
      text(context, style.text, on + (on == 1 ? " module on" : " modules on"), start + 4.0F, 62.0F, 16.0F, fade(style.quiet, alpha));
      float right = start + total;
      this.searchBox(context, right - SEARCH, 24.0F, alpha);
      this.palette(context, right - SEARCH - 12.0F - PALETTE, 24.0F, alpha, true);
      this.newsButton(context, start + 28.0F + style.display.width("FlipperEngine", 27.0F), 24.0F, alpha, true);
      this.communityButton(context, start + 40.0F + NEWS + style.display.width("FlipperEngine", 27.0F), 24.0F, alpha, true);
      center(context, style.text, help, this.lowest() + 14.0F, 15.0F, fade(style.quiet, 0.8F * alpha));
   }

   /** How far down the columns may reach. */
   float lowest() {
      return HEIGHT + this.top - 26.0F;
   }

   /** The explanation of the setting under the mouse, beside the column it is in. */
   void explain(class_332 context, float from, float to, float alpha) {
      Hit hit = this.hitAt(Kind.SETTING);
      if (hit != null && ((Setting<?>)((Object[])hit.target())[1]).getDescription() != null && ClickGUI.showDescription.getValue()) {
         this.tip(context, ((Setting<?>)((Object[])hit.target())[1]).getDescription().toString(), hit, from - 12.0F, to + 12.0F, alpha);
      }
   }

   private void backdrop(class_332 context, float alpha, float in, float ring) {
      MenuStyle style = this.style;
      float moved = still() ? 0.0F : this.delta;
      float dark = style.themed ? Math.min(0.985F, 1.0F - Colors.seeThrough.getValueFloat() / 100.0F + 0.05F * in) : ClickGUI.background.getValue() ? 0.62F + 0.08F * in : 0.90F;
      rect(context, fade(style.paper, dark * alpha), 0.0F, 0.0F, this.width, this.height, 0.0F);
      // The corners fall away into the dark.
      for (int i = 0; i < 2 && style.dark(); i++) {
         float x = i == 0 ? -this.width * 0.42F : this.width * 0.72F;
         GLOW.draw(context, x, -this.height * 0.25F, this.width * 0.7F, this.height * 1.5F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, fade(Color.BLACK, 0.55F * alpha).getRGB());
      }

      if (style.themed && Colors.ambient.getValue()) {
         this.ambient(context, alpha);
      }

      if (ClickGUI.stars.getValue() && style.dark()) {
         this.stars.draw(context, this.width, this.height, moved, (float)this.eye.lookX(), (float)this.eye.lookY(), ring, alpha);
      }
   }

   /** Two soft lights that wander behind the menu. */
   private void ambient(class_332 context, float alpha) {
      if (Colors.drift.getValue() && !still()) {
         this.wander += this.delta * Colors.speed.getValue();
      }

      float strength = Colors.intensity.getValueFloat() / 100.0F * alpha * (this.style.dark() ? 0.62F : 0.5F);
      float size = Math.max(this.width, this.height) * 0.62F * Colors.radius.getValueFloat();

      for (int i = 0; i < 3; i++) {
         double t = this.wander * (0.31 + 0.07 * i) + i * 2.1;
         float x = this.width * (float)(0.5 + 0.36 * Math.cos(t) * (i == 1 ? -1.0 : 1.0));
         float y = this.height * (float)(0.52 + 0.34 * Math.sin(t * 1.27 + i));
         float s = size * (1.0F - 0.16F * i);
         GLOW.draw(context, x - s / 2.0F, y - s / 2.0F, s, s, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, fade(Colors.light(i % 2), strength * (i == 2 ? 0.6F : 1.0F)).getRGB());
      }
   }

   /** The game's own blur of everything behind the menu. */
   private void blur(class_332 context, float tick) {
      try {
         Draw.blur(context, tick);
      } catch (RuntimeException e) {
         // Another screen has blurred this frame already.
      }
   }

   private int columns() {
      return this.opened != null ? 2 : 3;
   }

   private float indexRight() {
      return this.columns() * (WIDE + GAP) - GAP;
   }

   private Hit hitUnder(List<Module> modules) {
      if (this.inside && !this.news && !this.paged() && this.mx >= 0.0 && this.mx < this.indexRight() && this.my >= INDEX_TOP && this.my < INDEX_BOTTOM) {
         int columns = this.columns();
         int column = Math.min(columns - 1, (int)(this.mx / (WIDE + GAP)));
         double down = this.my - INDEX_TOP + this.scroll;
         int at = (int)Math.floor(down / ROW) * columns + column;
         if (at >= 0 && at < modules.size() && down % ROW < CARD && this.mx < column * (WIDE + GAP) + WIDE) {
            this.hovered = modules.get(at);
            return new Hit(0.0F, 0.0F, 0.0F, 0.0F, Kind.MODULE, this.hovered, at);
         }
      }

      return null;
   }

   /** The eye follows the mouse, and narrows its pupil at whatever can be clicked. */
   private void watch(boolean interested, float in) {
      this.eye.focus(this.dragging != null ? 0.72 : interested ? 0.86 : 1.06);
      this.eye.update(this.delta, (this.mx - between(MIDDLE, EYE_X, in)) / 620.0, (this.my - between(RING_Y, EYE_Y, in)) / 380.0);
   }

   private static float between(float a, float b, float t) {
      return a + (b - a) * t;
   }

   /** Where a point of the ring is: at an angle around the eye, or that far along the row of sections. */
   private static float ringX(double angle, float along, float in) {
      return between(MIDDLE + (float)Math.sin(angle) * RING_WIDE, along, in);
   }

   private static float ringY(double angle, float in) {
      return between(RING_Y + (float)(Math.cos(angle) * RING_TALL - Math.sin(angle) * RING_WIDE * TILT), ROW_Y, in);
   }

   /** Half of the ring's line. It is bright in front and fades towards the back. */
   private void orbit(class_332 context, boolean front, float alpha, float in) {
      int steps = 48;
      float x = 0.0F;
      float y = 0.0F;

      for (int i = 0; i <= steps; i++) {
         double angle = (front ? -0.5 : 0.5) * Math.PI + Math.PI * i / steps;
         float side = (float)Math.sin(angle);
         float toX = ringX(angle, MIDDLE + side * (ROW_STEP * (SECTIONS.length - 1) / 2.0F + 40.0F) - (MIDDLE - ROW_X - ROW_STEP * (SECTIONS.length - 1) / 2.0F), in);
         float toY = ringY(angle, in);
         if (i > 0) {
            float near = (float)(Math.cos(angle) + 1.0) / 2.0F;
            float light = between(0.10F + 0.62F * near * near, front ? 0.42F * (1.0F - side * side * side * side) : 0.0F, in);
            float length = (float)Math.hypot(toX - x, toY - y);
            float thick = between(3.0F + 2.2F * near, 3.6F, in);
            float turn = (float)Math.toDegrees(Math.atan2(toY - y, toX - x));
            LINE.draw(context, (x + toX - length) / 2.0F, (y + toY - thick) / 2.0F, length, thick, 0.0F, 0.0F, 1.0F, 1.0F, turn, fade(this.style.accent, light * alpha).getRGB());
         }

         x = toX;
         y = toY;
      }
   }

   private void ring(class_332 context, float alpha, float in, float ring) {
      MenuStyle style = this.style;
      float eyeX = between(MIDDLE, EYE_X, in);
      float eyeY = between(RING_Y, EYE_Y, in);
      float tall = between(372.0F, 122.0F, in);
      if (this.inside) {
         this.hits.add(new Hit(EYE_X - 74.0F, EYE_Y - 44.0F, 148.0F, 88.0F, Kind.HOME, null, 0));
      }

      this.orbit(context, false, alpha, in);
      List<Integer> order = new ArrayList<>();

      for (int i = 0; i < SECTIONS.length; i++) {
         order.add(i);
      }

      order.sort((a, b) -> Double.compare(Math.cos((a - ring) * RING_STEP), Math.cos((b - ring) * RING_STEP)));
      boolean eye = false;

      for (int i : order) {
         // In the row every section lies in front of the line.
         if (!eye && (in > 0.35F || Math.cos((i - ring) * RING_STEP) > -0.05)) {
            this.eye(context, eyeX, eyeY, tall, alpha, in);
            this.orbit(context, true, alpha, in);
            eye = true;
         }

         this.node(context, i, ring, alpha, in);
      }
   }

   void eye(class_332 context, float x, float y, float tall, float alpha, float in) {
      float size = tall * 2.5F;
      GLOW.draw(context, x - size / 2.0F, y - size * 0.32F, size, size * 0.64F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, fade(this.style.themed ? this.style.accent : Color.WHITE, (this.style.themed ? 0.34F : 0.13F) * alpha).getRGB());
      EyeView.draw(context, this.eye, x, y, tall, 1.0F, alpha, this.style.iris());
   }

   private void node(class_332 context, int i, float ring, float alpha, float in) {
      MenuStyle style = this.style;
      double angle = (i - ring) * RING_STEP;
      float near = (float)(Math.cos(angle) + 1.0) / 2.0F;
      boolean searches = !this.search.isEmpty();
      boolean here = i == this.section && !((searches || this.news) && this.inside);
      float on = this.glide(List.of("node", i), here ? 1.0F : 0.0F, this.keyboard && this.inside ? 1000.0F : 18.0F);
      float slot = ROW_X + i * ROW_STEP;
      float x = ringX(angle, slot, in);
      float y = ringY(angle, in);
      float radius = between(17.0F + 21.0F * near * near + 7.0F * on, 22.0F + 3.0F * on, in);
      boolean over = Math.hypot(this.mx - x, this.my - y) < radius + 5.0F || this.inside && Math.abs(this.mx - slot) < ROW_STEP / 2.0F && this.my >= 8.0F && this.my < 98.0F;
      float lit = this.glide(List.of("node over", i), over && !this.turning ? 1.0F : 0.0F, 26.0F);
      radius *= 1.0F + 0.07F * lit;
      float light = alpha * between(0.34F + 0.66F * near, 1.0F, in);
      float glow = radius * 4.4F;
      GLOW.draw(context, x - glow / 2.0F, y - glow / 2.0F, glow, glow, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, fade(style.themed ? style.accent : Color.WHITE, ((style.themed ? 0.62F : 0.34F) * on + 0.10F * lit) * light).getRGB());
      dot(context, fade(style.paper, alpha), x, y, radius * 0.97F);
      ORB.draw(context, x - radius, y - radius, radius * 2.0F, radius * 2.0F, light);
      ORB_ON.draw(context, x - radius, y - radius, radius * 2.0F, radius * 2.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, fade(style.themed ? style.accent : Color.WHITE, on * light).getRGB());
      Color ink = mix(mix(style.ink, style.quiet, 0.35F * (1.0F - lit)), style.over(), on);
      icon(context, i, x, y, radius * 1.06F, fade(ink, light));
      if (in > 0.5F) {
         float shown = (in - 0.5F) * 2.0F * alpha;
         String name = SECTIONS[i].name();
         text(context, style.text, name, x - style.text.width(name, 15.0F) / 2.0F, ROW_Y + 44.0F, 15.0F, fade(mix(style.quiet, style.ink, Math.max(on, lit)), shown));
      }

      if (this.inside) {
         this.hits.add(new Hit(slot - ROW_STEP / 2.0F, 8.0F, ROW_STEP, 90.0F, Kind.SECTION, null, i));
      } else {
         this.hits.add(new Hit(x - radius - 4.0F, y - radius - 4.0F, radius * 2.0F + 8.0F, radius * 2.0F + 8.0F, Kind.SECTION, null, i));
      }
   }

   static void icon(class_332 context, int index, float x, float y, float size, Color color) {
      if (index == 0) {
         // The crystals have the item itself, in its own colours.
         float big = size * 1.12F;
         CRYSTAL.draw(context, x - big / 2.0F, y - big / 2.0F, big, big, color.getAlpha() / 255.0F);
         return;
      }

      ICONS.draw(context, x - size / 2.0F, y - size / 2.0F, size, size, (float)index / ICON_COUNT, 0.0F, (index + 1.0F) / ICON_COUNT, 1.0F, 0.0F, color.getRGB());
   }

   /** Auto Elytra is in two sections, but it is one module: on in one is on in the other. */
   static boolean belongs(Module module, Category category) {
      return module.getCategory() == category || category == Category.SPEAR_MACE && module instanceof AutoElytra;
   }

   int on(Category category) {
      int count = 0;

      for (Module module : FrTlean.INSTANCE.getModuleManager().getModules()) {
         if (module.isEnabled() && belongs(module, category)) {
            count++;
         }
      }

      return count;
   }

   /** The name of the section travels from under the ring to the top of its modules. */
   private void head(class_332 context, float alpha, float in) {
      MenuStyle style = this.style;
      Section section = SECTIONS[this.section];
      boolean searches = !this.search.isEmpty();
      String title = searches ? "Search" : this.news ? "Updates" : this.paged() ? this.opened.getName().toString() : section.name();
      float ring = 1.0F - Math.min(1.0F, in * 2.0F);
      float named = still() ? 1.0F : this.name(title);
      float size = between(68.0F, 34.0F, in);
      float x = between(MIDDLE - style.display.width(title, size) / 2.0F, 2.0F, in);
      text(context, style.display, title, x, between(546.0F, 134.0F, in) + (1.0F - named) * 10.0F * (1.0F - in), size, fade(style.ink, alpha * named));
      if (ring > 0.0F) {
         center(context, style.text, this.news ? "What every version added and changed" : section.about(), 604.0F, 23.0F, fade(style.quiet, alpha * named * ring));
         center(context, style.display, "FlipperEngine", 20.0F, 26.0F, fade(style.ink, alpha * ring));
         center(context, style.text, TURN_HINT, HEIGHT - 18.0F, 17.0F, fade(style.quiet, alpha * ring));
      }

      int on = this.on(section.category());
      if (on > 0 && !searches && !this.news && !this.paged()) {
         String count = on + (on == 1 ? " module on" : " modules on");
         center(context, style.text, count, 634.0F, 17.0F, fade(style.quiet, 0.8F * alpha * named * ring));
         text(context, style.text, on + " on", x + 12.0F + style.display.width(title, size), between(549.0F, 137.0F, in), 18.0F, fade(style.quiet, alpha * Math.max(0.0F, in * 2.0F - 1.0F)));
      }

      float left = WIDTH - SEARCH;
      float top = ROW_Y - 20.0F;
      if (ring > 0.0F) {
         // It faces the search on the other side.
         this.newsButton(context, 0.0F, top, alpha * ring, !this.inside);
      }

      if (!this.paged()) {
         this.communityButton(context, NEWS + 12.0F, top, alpha * ring, !this.inside);
         float free = alpha * Math.max(0.0F, in * 2.0F - 1.0F) * (1.0F - this.anim.getOrDefault("pane", 0.0F));
         this.communityButton(context, WIDTH - COMMUNITY, 114.0F, free, this.inside && this.opened == null);
         this.palette(context, left - 12.0F - PALETTE, top, alpha * ring, !this.inside);
         this.palette(context, WIDTH - COMMUNITY - 12.0F - PALETTE, 114.0F, free, this.inside && this.opened == null);
      }

      this.searchBox(context, left, top, alpha);
   }

   void searchBox(class_332 context, float left, float top, float alpha) {
      MenuStyle style = this.style;
      boolean over = this.mx >= left && this.mx < left + SEARCH && this.my >= top && this.my < top + 40.0F;
      float lit = this.glide("search", this.searching ? 1.0F : over ? 0.6F : 0.0F, 22.0F);
      this.pill(context, SEARCH_ICON, left, top, SEARCH, lit, this.glide("search on", this.searching ? 1.0F : 0.0F, 18.0F), alpha);
      boolean empty = this.search.isEmpty() && !this.searching;
      String line = fit(style.text, empty ? SEARCH_HINT : this.search, 18.0F, SEARCH - 84.0F);
      text(context, style.text, line, left + 45.0F, top + 20.0F, 18.0F, fade(empty ? mix(style.quiet, style.ink, lit * 0.6F) : style.ink, alpha));
      if (this.searching && System.currentTimeMillis() / 500L % 2L == 0L) {
         rect(context, fade(style.accent, alpha), left + 47.0F + style.text.width(line, 18.0F), top + 11.0F, 1.5F, 18.0F, 0.0F);
      }

      float clear = this.glide("search clear", this.search.isEmpty() ? 0.0F : 1.0F, 22.0F);
      if (clear > 0.0F) {
         float x = left + SEARCH - 20.0F;
         boolean near = Math.hypot(this.mx - x, this.my - top - 20.0F) < 13.0;
         float shine = this.glide("search clear over", near ? 1.0F : 0.0F, 22.0F);
         dot(context, fade(style.ink, 0.14F * shine * clear * alpha), x, top + 20.0F, 13.0F);
         icon(context, CLEAR_ICON, x, top + 20.0F, 17.0F, fade(mix(style.quiet, style.ink, shine), clear * alpha));
         if (!this.search.isEmpty()) {
            this.hits.add(new Hit(x - 14.0F, top, 34.0F, 40.0F, Kind.RUN, (Runnable)() -> {
               this.search = "";
               this.searching = true;
            }, 0));
         }
      }

      this.hits.add(new Hit(left, top, SEARCH, 40.0F, Kind.SEARCH, null, 0));
   }

   /** The body of the buttons on top: a dark pill with a disc of the ring at its left, which turns to chrome under the mouse. */
   private void pill(class_332 context, int icon, float x, float y, float w, float lit, float on, float alpha) {
      MenuStyle style = this.style;
      float cx = x + 20.0F;
      float cy = y + 20.0F;
      float chrome = Math.max(lit, on);
      this.plate(context, x, y, w, lit, chrome, alpha);
      float glow = 74.0F;
      GLOW.draw(context, cx - glow / 2.0F, cy - glow / 2.0F, glow, glow, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, fade(style.accent, 0.22F * chrome * alpha).getRGB());
      float radius = 15.0F + chrome;
      dot(context, fade(style.paper, alpha), cx, cy, radius * 0.97F);
      ORB.draw(context, cx - radius, cy - radius, radius * 2.0F, radius * 2.0F, alpha);
      ORB_ON.draw(context, cx - radius, cy - radius, radius * 2.0F, radius * 2.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, fade(style.accent, chrome * alpha).getRGB());
      icon(context, icon, cx, cy, 18.0F, fade(mix(style.ink, style.over(), chrome), alpha));
   }

   private void button(class_332 context, String key, int icon, String word, float x, float y, float w, float alpha, boolean live, boolean on) {
      boolean near = live && this.mx >= x && this.mx < x + w && this.my >= y && this.my < y + 40.0F;
      float lit = this.glide(key, near ? 1.0F : 0.0F, 22.0F);
      float chosen = this.glide(key + " on", on ? 1.0F : 0.0F, 18.0F);
      this.pill(context, icon, x, y, w, lit, chosen, alpha);
      text(context, this.style.text, word, x + 45.0F, y + 20.0F, 18.0F, fade(mix(this.style.quiet, this.style.ink, 0.5F + 0.5F * Math.max(lit, chosen)), alpha));
   }

   void newsButton(class_332 context, float x, float y, float alpha, boolean live) {
      if (alpha <= 0.01F) {
         return;
      }

      this.button(context, "news", NEWS_ICON, "Updates", x, y, NEWS, alpha, live, this.news);
      if (live) {
         this.hits.add(new Hit(x, y, NEWS, 40.0F, Kind.NEWS, null, 0));
      }
   }

   /** The way to the configs of the others. The owner sees on it how many wait for an answer. */
   void communityButton(class_332 context, float x, float y, float alpha, boolean live) {
      if (alpha <= 0.01F) {
         return;
      }

      MenuStyle style = this.style;
      this.button(context, live ? "community" : "community off", COMMUNITY_ICON, "Community", x, y, COMMUNITY, alpha, live, this.paged());
      Community community = FrTlean.INSTANCE.getModuleManager().getModule(Community.class);
      int waiting = community.isOwner() ? community.waiting().size() : 0;
      if (waiting > 0) {
         String count = waiting > 9 ? "9+" : Integer.toString(waiting);
         dot(context, fade(style.paper, alpha), x + COMMUNITY - 7.0F, y + 5.0F, 11.0F);
         dot(context, fade(style.accent, alpha), x + COMMUNITY - 7.0F, y + 5.0F, 9.0F);
         text(context, style.names, count, x + COMMUNITY - 7.0F - style.names.width(count, 13.0F) / 2.0F, y + 5.0F, 13.0F, fade(style.over(), alpha));
      }

      if (live) {
         this.hits.add(new Hit(x, y, COMMUNITY, 40.0F, Kind.RUN, (Runnable)this::openCommunity, 0));
      }
   }

   /** Four drops of colour that open the page of the colours. They lie on top of each other and move apart under the mouse. */
   void palette(class_332 context, float x, float y, float alpha, boolean live) {
      if (alpha <= 0.01F) {
         return;
      }

      MenuStyle style = this.style;
      boolean over = live && this.mx >= x && this.mx < x + PALETTE && this.my >= y && this.my < y + 40.0F;
      float lit = this.glide(live ? "palette" : "palette off", over ? 1.0F : 0.0F, 20.0F);
      this.plate(context, x, y, PALETTE, lit, lit, alpha);

      for (int i = 3; i >= 0; i--) {
         float at = x + 23.0F + i * (12.0F + 5.0F * lit);
         float bob = still() ? 0.0F : lit * 2.2F * (float)Math.sin(System.nanoTime() / 1.6E8 + i * 1.1);
         dot(context, fade(style.paper, alpha), at, y + 20.0F + bob, 10.5F);
         dot(context, fade(mix(style.ink, style.paper, 0.55F), alpha), at, y + 20.0F + bob, 9.2F);
         dot(context, fade(new Color(Colors.colors.get(i)), alpha), at, y + 20.0F + bob, 8.0F);
      }

      String word = "Colors";
      text(context, style.text, word, x + PALETTE - 16.0F - style.text.width(word, 18.0F), y + 20.0F, 18.0F, fade(mix(style.quiet, style.ink, 0.5F + 0.5F * lit), alpha));
      if (live) {
         this.hits.add(new Hit(x, y, PALETTE, 40.0F, Kind.RUN, (Runnable)this::openColors, 0));
      }
   }

   private void plate(class_332 context, float x, float y, float w, float lit, float rim, float alpha) {
      rect(context, fade(this.style.ink, (0.14F + 0.34F * rim) * alpha), x - 1.0F, y - 1.0F, w + 2.0F, 42.0F, 21.0F);
      rect(context, fade(mix(this.style.paper, this.style.ink, 0.05F + 0.07F * lit), 0.90F * alpha), x, y, w, 40.0F, 20.0F);
   }

   /** How far a new title has come in, from 0 to 1. */
   private float name(String title) {
      if (!title.equals(this.titled)) {
         this.titled = title;
         this.titledAt = System.currentTimeMillis();
      }

      return since(this.titledAt, 240.0);
   }

   private static void center(class_332 context, UiFont font, String line, float y, float size, Color color) {
      text(context, font, line, MIDDLE - font.width(line, size) / 2.0F, y, size, color);
   }

   private void index(class_332 context, List<Module> modules, float alpha, float slide) {
      float top = INDEX_TOP;
      float bottom = INDEX_BOTTOM;
      float right = this.indexRight();
      MenuStyle style = this.style;
      if (modules.isEmpty()) {
         String line = !this.search.isEmpty() ? "No module is called that" : "Middle click a module to keep it here";
         text(context, style.text, line, 2.0F, top + 26.0F, 21.0F, fade(style.quiet, alpha));
      }

      int columns = this.columns();
      float all = (modules.size() + columns - 1) / columns * ROW - GAP;
      double limit = Math.max(0.0, all - (bottom - top));
      this.scrollTarget = Math.max(0.0, Math.min(limit, this.scrollTarget));
      this.scissor(-4.0F, top - 4.0F, right + 8.0F, bottom - top + 4.0F);

      for (int i = 0; i < modules.size(); i++) {
         Module module = modules.get(i);
         // A card that has to make room for the settings moves there instead of jumping.
         float x = this.glide(List.of(module, "x"), i % columns * (WIDE + GAP), 20.0F);
         float down = this.glide(List.of(module, "y"), i / columns * ROW, 20.0F);
         float y = top + down - (float)this.scroll;
         if (y + CARD > top && y < bottom) {
            // The first cards arrive one row after the other.
            float late = Math.min(1.0F, Math.max(0.0F, 1.0F - slide / 26.0F * (1.0F + down / ROW * 0.35F)));
            float turned = 1.0F - since(this.switchedAt + (long)(i % columns * 28 + i / columns * 22), 300.0);
            if (Warp.on) {
               // What leans is not cut off straight, so it fades at the edges instead.
               late *= Math.max(0.0F, Math.min(1.0F, Math.min((y + CARD - top) / CARD, (bottom - y) / CARD) * 1.25F));
            }

            this.card(context, module, x + turned * 54.0F * this.cameFrom, y + slide * (1.0F + down / ROW * 0.5F), WIDE, alpha * late * (1.0F - turned));
         }

         float from = Math.max(top, top + i / columns * ROW - (float)this.scroll);
         float to = Math.min(bottom, top + i / columns * ROW - (float)this.scroll + CARD);
         if (to > from && this.inside) {
            this.hits.add(new Hit(i % columns * (WIDE + GAP), from, WIDE, to - from, Kind.MODULE, module, i));
         }
      }

      Draw.clearScissor();
      if (limit > 0.0) {
         float bar = (bottom - top) * (bottom - top) / all;
         rect(context, fade(style.quiet, 0.6F * alpha), this.opened != null ? right + 3.0F : right + 10.0F, top + (float)(this.scroll / limit) * (bottom - top - bar), 3.0F, bar, 1.5F);
      }

      String help = this.opened != null ? "Right click: settings      Ctrl + wheel on a bar: one step" : "Left click: on or off      Right click: settings      Esc: back";
      text(context, style.text, help, 2.0F, HEIGHT - 18.0F, 16.0F, fade(style.quiet, alpha));
   }

   /** The updates, newest first: the version on the left, what it brought beside it. */
   private void news(class_332 context, float alpha, float slide) {
      float top = INDEX_TOP;
      float bottom = INDEX_BOTTOM;
      this.scissor(-4.0F, top - 4.0F, WIDTH + 8.0F, bottom - top + 4.0F);
      float y = top + 12.0F + slide - (float)this.scroll;

      for (Updates update : Updates.ALL) {
         if (y > top - 30.0F && y < bottom) {
            text(context, this.style.display, update.version(), 2.0F, y + 10.0F, 28.0F, fade(this.style.ink, alpha));
         }

         if (update.isSaying()) {
            if (y > top - 200.0F && y < bottom) {
               SAYING.draw(context, NEWS_X, y - 6.0F, 700.0F, 200.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, fade(this.style.ink, alpha).getRGB());
            }

            y += 240.0F;
            continue;
         }

         y = this.entries(context, "Added", update.added(), y, alpha);
         y = this.entries(context, "Changed", update.changed(), y + 14.0F, alpha) + 34.0F;
      }

      Draw.clearScissor();
      float all = y - 34.0F - slide + (float)this.scroll - top;
      double limit = Math.max(0.0, all - (bottom - top));
      this.scrollTarget = Math.max(0.0, Math.min(limit, this.scrollTarget));
      if (limit > 0.0) {
         float bar = (bottom - top) * (bottom - top) / all;
         rect(context, fade(this.style.quiet, 0.6F * alpha), WIDTH + 10.0F, top + (float)(this.scroll / limit) * (bottom - top - bar), 3.0F, bar, 1.5F);
      }

      text(context, this.style.text, "Scroll: older versions      Esc: back", 2.0F, HEIGHT - 18.0F, 16.0F, fade(this.style.quiet, alpha));
   }

   private float entries(class_332 context, String heading, List<String> entries, float y, float alpha) {
      if (entries.isEmpty()) {
         return y;
      }

      if (y > INDEX_TOP - 30.0F && y < INDEX_BOTTOM) {
         text(context, this.style.names, heading, NEWS_X, y + 10.0F, 22.0F, fade(this.style.ink, alpha));
      }

      y += 36.0F;

      for (String entry : entries) {
         boolean first = true;

         for (String line : wrap(this.style.text, entry, 20.0F, WIDTH - NEWS_X - 40.0F)) {
            if (y > INDEX_TOP - 30.0F && y < INDEX_BOTTOM) {
               if (first) {
                  dot(context, fade(this.style.quiet, alpha), NEWS_X + 5.0F, y + 11.0F, 3.0F);
               }

               text(context, this.style.text, line, NEWS_X + 22.0F, y + 10.0F, 20.0F, fade(mix(this.style.quiet, this.style.ink, 0.6F), alpha));
            }

            first = false;
            y += 27.0F;
         }

         y += 4.0F;
      }

      return y;
   }

   private void card(class_332 context, Module module, float x, float y, float w, float alpha) {
      MenuStyle style = this.style;
      boolean over = module == this.hovered;
      boolean open = module == this.opened || this.keyboard && module == this.selected;
      float on = this.glide(module, module.isEnabled() ? 1.0F : 0.0F, 20.0F);
      float near = this.glide(List.of(module, "near"), over ? 1.0F : 0.0F, 30.0F);
      float marked = this.glide(List.of(module, "open"), open ? 1.0F : 0.0F, 24.0F);
      // It rises under the mouse, sinks when it is pressed, and jumps when it goes on.
      float pressed = 1.0F - since(this.pressedAt.getOrDefault(module, 0L), 340.0);
      y += pressed * 4.0F * (float)Math.cos(pressed * 5.0F) - near * 2.0F;
      if (style.themed && Colors.cardGlow.getValue() && on > 0.0F) {
         float breath = still() ? 1.0F : 0.86F + 0.14F * (float)Math.sin(System.nanoTime() / 7.0E8 + x);
         GLOW.draw(context, x - w * 0.16F, y - CARD * 0.75F, w * 1.32F, CARD * 2.5F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, fade(style.accent, 0.46F * on * breath * alpha).getRGB());
      }

      float rim = Math.max(marked, (0.13F + 0.24F * near) * (1.0F - on));
      rect(context, fade(style.accent, rim * alpha), x - 1.0F - marked, y - 1.0F - marked, w + 2.0F + marked * 2.0F, CARD + 2.0F + marked * 2.0F, 15.0F + marked);
      rect(context, fade(mix(style.paper, style.accent, 0.075F + 0.06F * near), alpha * (style.dark() ? 0.94F : 1.0F)), x, y, w, CARD, 14.0F);
      if (on > 0.0F) {
         if (style.themed) {
            CARD_ON.blend(context, x, y, w, CARD, fade(mix(style.accent, style.quiet, 0.10F * near), on * alpha).getRGB(), fade(mix(Colors.other(), style.quiet, 0.10F * near), on * alpha).getRGB());
         } else {
            CARD_ON.draw(context, x, y, w, CARD, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, fade(mix(Color.WHITE, style.quiet, 0.16F * near), on * alpha).getRGB());
         }
      }

      Color ink = mix(style.ink, style.over(), on);
      Color quiet = mix(style.quiet, mix(style.accent, style.over(), 0.76F), on);
      float end = x + w - 16.0F;
      this.eyeSwitch(context, end - 38.0F, y + CARD / 2.0F, 38.0F, on, on > 0.5F ? style.over() : style.quiet, alpha);
      end -= 50.0F;
      int key = module.getKey();
      if (key != -1 && key != 0) {
         String name = String.valueOf(KeyUtils.getKey(key));
         float wide = style.text.width(name, 16.0F);
         rect(context, fade(ink, 0.13F * alpha), end - wide - 16.0F, y + CARD / 2.0F - 13.0F, wide + 16.0F, 26.0F, 8.0F);
         text(context, style.text, name, end - wide - 8.0F, y + CARD / 2.0F, 16.0F, fade(ink, alpha));
         end -= wide + 28.0F;
      }

      text(context, style.names, fit(style.names, module.getName(), 22.0F, end - x - 18.0F), x + 18.0F, y + 27.0F, 22.0F, fade(ink, alpha));
      if (module.getDescription() != null && ClickGUI.showDescription.getValue()) {
         text(context, style.text, fit(style.text, module.getDescription(), 16.0F, end - x - 18.0F), x + 18.0F, y + 51.0F, 16.0F, fade(quiet, alpha));
      }
   }

   // Settings

   /** Where the choices of a mode stand under its name: x, y and width of each, and the height of all of them. */
   private float[][] chips(ModeSetting<?> setting) {
      Enum<?>[] all = setting.getMode().getDeclaringClass().getEnumConstants();
      float[][] places = new float[all.length + 1][];
      float x = 0.0F;
      float y = 0.0F;

      for (int i = 0; i < all.length; i++) {
         float w = this.style.text.width(all[i].name().replace('_', ' '), 19.0F) + 26.0F;
         if (x + w > PANE_WIDTH && x > 0.0F) {
            x = 0.0F;
            y += 38.0F;
         }

         places[i] = new float[]{x, y, w};
         x += w + 6.0F;
      }

      places[all.length] = new float[]{y + 32.0F};
      return places;
   }

   float tall(Setting<?> setting) {
      if (setting == AnimationPreview.pose) {
         return 40.0F + 34.0F * ((AnimationPreview.Pose.values().length + 1) / 2);
      } else if (setting instanceof ModeSetting<?> mode) {
         float[][] chips = mode.getMode() instanceof Light.Tint ? null : this.chips(mode);
         return chips == null ? 80.0F : 46.0F + chips[chips.length - 1][0];
      } else if (setting instanceof NumberSetting || setting instanceof MinMaxSetting) {
         return 60.0F;
      } else {
         return setting instanceof ColorSetting color && !Colors.owns(color) ? 48.0F + SQUARE + 88.0F : setting instanceof StringSetting ? 72.0F : setting instanceof ActionSetting ? 58.0F : 42.0F;
      }
   }

   private void settings(class_332 context, Module module, float pane, float alpha) {
      float slide = (1.0F - pane) * 30.0F;
      Draw.pose(context).method_22903();
      Draw.pose(context).method_46416(slide, 0.0F, 0.0F);
      rect(context, fade(this.style.accent, 0.16F * alpha), PANE - 19.0F, PANE_TOP - 1.0F, PANE_WIDTH + 40.0F, HEIGHT - PANE_TOP + 2.0F, 19.0F);
      rect(context, fade(mix(this.style.paper, this.style.ink, 0.045F), 0.95F * alpha), PANE - 18.0F, PANE_TOP, PANE_WIDTH + 38.0F, HEIGHT - PANE_TOP, 18.0F);
      text(context, this.style.display, fit(this.style.display, module.getName(), 25.0F, PANE_WIDTH - 66.0F), PANE, PANE_TOP + 34.0F, 25.0F, fade(this.style.ink, alpha));
      boolean overClose = this.mx >= PANE + PANE_WIDTH - 58.0F && this.mx < PANE + PANE_WIDTH + 8.0F && this.my >= PANE_TOP + 14.0F && this.my < PANE_TOP + 52.0F;
      String close = "Close";
      float closeWidth = this.style.text.width(close, 20.0F);
      text(context, this.style.text, close, PANE + PANE_WIDTH - closeWidth, PANE_TOP + 35.0F, 20.0F, fade(overClose ? this.style.ink : this.style.quiet, alpha));
      this.hits.add(new Hit(PANE + PANE_WIDTH - 58.0F, PANE_TOP + 14.0F, 66.0F, 38.0F, Kind.CLOSE, null, 0));
      float from = PANE_TOP + 62.0F;
      if (module.getDescription() != null) {
         for (String line : wrap(this.style.text, module.getDescription().toString(), 18.0F, PANE_WIDTH)) {
            text(context, this.style.text, line, PANE, from + 10.0F, 18.0F, fade(this.style.quiet, alpha));
            from += 22.0F;
         }
      }

      if (Stage.fits(module)) {
         from += 6.0F;
         this.stage(context, module, from, alpha);
         from += STAGE + 4.0F;
      }

      from += 14.0F;
      float bottom = HEIGHT - 16.0F;
      float all = 0.0F;

      for (Setting<?> setting : module.getSettings()) {
         all += setting.isShown() ? tall(setting) : 0.0F;
      }

      double limit = Math.max(0.0, all - (bottom - from));
      this.paneScrollTarget = Math.max(0.0, Math.min(limit, this.paneScrollTarget));
      this.scissor(PANE - 12.0F, from, PANE_WIDTH + 26.0F, bottom - from);
      float y = from - (float)this.paneScroll;

      for (Setting<?> setting : module.getSettings()) {
         if (!setting.isShown()) {
            continue;
         }

         float h = tall(setting);
         if (y + h > from && y < bottom) {
            this.setting(context, module, setting, y, h, from, bottom, alpha);
         }

         y += h;
      }

      Draw.clearScissor();
      if (limit > 0.0) {
         float bar = (bottom - from) * (bottom - from) / all;
         rect(context, fade(this.style.quiet, 0.6F * alpha), PANE + PANE_WIDTH + 12.0F, from + (float)(this.paneScroll / limit) * (bottom - from - bar), 3.0F, bar, 1.5F);
      }

      Hit hit = this.hitAt(Kind.SETTING);
      if (hit != null && ((Setting<?>)((Object[])hit.target())[1]).getDescription() != null && ClickGUI.showDescription.getValue()) {
         this.tip(context, ((Setting<?>)((Object[])hit.target())[1]).getDescription().toString(), hit, PANE - 30.0F, PANE - 30.0F, alpha);
      }

      Draw.pose(context).method_22909();
   }

   /** The player with this effect on, in the dark whatever the menu looks like, because the effects are light. */
   void stage(class_332 context, Module module, float y, float alpha) {
      float x = this.px - 4.0F;
      float w = PANE_WIDTH + 8.0F;
      rect(context, fade(this.style.quiet, 0.35F * alpha), x - 1.5F, y - 1.5F, w + 3.0F, STAGE + 3.0F, 13.5F);
      rect(context, fade(new Color(0x0B0B0D), alpha), x, y, w, STAGE, 12.0F);
      this.scissor(x, y, w, STAGE);
      this.stage.draw(context, module, x, y, w, STAGE, this.k, still() ? 0.0 : this.delta, this.turningStage, alpha);
      Draw.clearScissor();
      this.hits.add(new Hit(x, y, w, STAGE, Kind.STAGE, null, 0));
   }

   /** A setting's explanation, beside it. */
   private void tip(class_332 context, String text, Hit hit, float before, float behind, float alpha) {
      List<String> lines = wrap(this.style.text, text, 18.0F, 300.0F);
      float w = 0.0F;

      for (String line : lines) {
         w = Math.max(w, this.style.text.width(line, 18.0F));
      }

      float h = lines.size() * 22.0F + 18.0F;
      float x = before - w - 28.0F;
      if (behind > before && x < 8.0F - this.left) {
         x = behind;
      }

      float y = Math.max(PANE_TOP, Math.min(HEIGHT - h - 12.0F, hit.y() + hit.h() / 2.0F - h / 2.0F));
      this.tipAt = new float[]{x, y, w + 28.0F, h, alpha};
      this.tipLines = lines;
   }

   void setting(class_332 context, Module module, Setting<?> setting, float y, float h, float from, float bottom, float alpha) {
      UiFont font = this.style.text;
      Color ink = fade(this.style.ink, alpha);
      Color quiet = fade(this.style.quiet, alpha);
      Color accent = fade(this.style.accent, alpha);
      float right = this.px + PANE_WIDTH;
      float middle = y + h / 2.0F;
      float clipTop = Math.max(y, from);
      float clipBottom = Math.min(y + h, bottom);
      Object[] target = {module, setting};
      boolean whole = true;
      if (setting == AnimationPreview.pose) {
         this.poses(context, y, from, bottom, alpha);
         whole = false;
      } else if (setting instanceof BooleanSetting value) {
         float on = this.glide(setting, value.getValue() ? 1.0F : 0.0F, 18.0F);
         text(context, font, fit(font, setting.getName(), 22.0F, PANE_WIDTH - 60.0F), this.px, middle, 22.0F, ink);
         this.eyeSwitch(context, right - 34.0F, middle, 34.0F, on, on > 0.5F ? this.style.accent : this.style.quiet, alpha);
      } else if (setting instanceof NumberSetting value) {
         String now = format(value.getValue(), value.getIncrement());
         this.slider(context, setting, now, y, value.getMin(), value.getMax(), Double.NaN, value.getValue(), clipTop, clipBottom, alpha);
      } else if (setting instanceof MinMaxSetting value) {
         String now = format(value.getMinValue(), value.getIncrement()) + " to " + format(value.getMaxValue(), value.getIncrement());
         this.slider(context, setting, now, y, value.getMin(), value.getMax(), value.getMinValue(), value.getMaxValue(), clipTop, clipBottom, alpha);
      } else if (setting instanceof ModeSetting<?> value) {
         this.modes(context, value, y, from, bottom, alpha);
         whole = false;
      } else if (setting instanceof KeybindSetting value) {
         boolean waits = value == this.listening;
         String now = waits ? "Press a key" : value.getKey() != -1 && value.getKey() != 0 ? String.valueOf(KeyUtils.getKey(value.getKey())) : "None";
         float w = font.width(now, 22.0F);
         text(context, font, fit(font, setting.getName(), 22.0F, PANE_WIDTH - w - 30.0F), this.px, middle, 22.0F, ink);
         text(context, font, now, right - w, middle, 22.0F, waits ? accent : ink);
         rect(context, waits ? accent : fade(this.style.quiet, 0.55F * alpha), right - w, middle + 12.0F, w, waits ? 2.0F : 1.0F, 0.0F);
      } else if (setting instanceof StringSetting value) {
         boolean writes = value == this.editing;
         String now = value.getValue() == null ? "" : value.getValue();
         text(context, font, setting.getName(), this.px, y + 18.0F, 22.0F, ink);
         String fitted = now;

         while (fitted.length() > 1 && font.width(fitted, 21.0F) > PANE_WIDTH - 8.0F) {
            fitted = fitted.substring(1);
         }

         text(context, font, fitted, this.px, y + 45.0F, 21.0F, writes ? ink : quiet);
         rect(context, writes ? accent : fade(this.style.quiet, 0.55F * alpha), this.px, y + 58.0F, PANE_WIDTH, writes ? 2.0F : 1.0F, 0.0F);
         if (writes && System.currentTimeMillis() / 500L % 2L == 0L) {
            rect(context, accent, this.px + font.width(fitted, 21.0F) + 2.0F, y + 36.0F, 1.5F, 18.0F, 0.0F);
         }
      } else if (setting instanceof ActionSetting value) {
         boolean done = System.currentTimeMillis() - value.pressedAt < 1400L;
         boolean over = this.mx >= this.px && this.mx < right && this.my >= clipTop && this.my < clipBottom;
         float press = 1.0F - 0.03F * (1.0F - since(value.pressedAt, 160.0));
         float w = PANE_WIDTH * press;
         float tall = 42.0F * press;
         rect(context, over && !done ? fade(mix(this.style.accent, this.style.quiet, 0.35F), alpha) : accent, this.px + (PANE_WIDTH - w) / 2.0F, middle - tall / 2.0F, w, tall, 12.0F);
         String now = fit(font, done ? "Done" : setting.getName(), 21.0F, w - 24.0F);
         text(context, font, now, this.px + (PANE_WIDTH - font.width(now, 21.0F)) / 2.0F, middle, 21.0F, fade(this.style.over(), alpha));
      } else if (setting instanceof ColorSetting value) {
         if (Colors.owns(value)) {
            text(context, font, setting.getName(), this.px, middle, 22.0F, ink);
            this.colors.swatch(context, value, 0, right - 15.0F, middle, 13.0F, alpha, clipTop, clipBottom);
         } else {
            this.picker(context, value, y, from, bottom, alpha);
         }

         whole = false;
      } else {
         text(context, font, setting.getName(), this.px, middle, 22.0F, ink);
      }

      if (whole) {
         this.hits.add(new Hit(this.px - 8.0F, clipTop, PANE_WIDTH + 16.0F, clipBottom - clipTop, Kind.SETTING, target, 0));
      }
   }

   private void slider(class_332 context, Setting<?> setting, String now, float y, double min, double max, double low, double high, float clipTop, float clipBottom, float alpha) {
      UiFont font = this.style.text;
      float w = font.width(now, 22.0F);
      text(context, font, fit(font, setting.getName(), 22.0F, PANE_WIDTH - w - 24.0F), this.px, y + 20.0F, 22.0F, fade(this.style.ink, alpha));
      text(context, font, now, this.px + PANE_WIDTH - w, y + 20.0F, 22.0F, fade(this.style.ink, alpha));
      double range = Math.max(1.0E-9, max - min);
      boolean two = !Double.isNaN(low);
      float to = this.px + PANE_WIDTH * this.glide(List.of(setting, 1), (float)((high - min) / range), 30.0F);
      float from = two ? this.px + PANE_WIDTH * this.glide(List.of(setting, 0), (float)((low - min) / range), 30.0F) : this.px;
      float line = y + 43.0F;
      Color accent = fade(this.style.accent, alpha);
      rect(context, fade(this.style.quiet, 0.45F * alpha), this.px, line - 0.75F, PANE_WIDTH, 1.5F, 0.0F);
      rect(context, accent, from, line - 2.0F, to - from, 4.0F, 2.0F);
      float radius = 7.0F + 2.0F * this.glide(List.of(setting, "held"), setting == this.dragging ? 1.0F : 0.0F, 30.0F);
      for (int i = two ? 0 : 1; i < 2; i++) {
         float x = i == 0 ? from : to;
         dot(context, accent, x, line, radius);
         dot(context, fade(this.style.paper, alpha), x, line, radius * 0.36F);
      }

      float top = Math.max(clipTop, y + 31.0F);
      if (clipBottom > top) {
         this.hits.add(new Hit(this.px - 8.0F, top, PANE_WIDTH + 16.0F, clipBottom - top, Kind.SLIDER, setting, 0));
      }
   }

   private void modes(class_332 context, ModeSetting<?> setting, float y, float from, float bottom, float alpha) {
      MenuStyle style = this.style;
      Enum<?>[] all = setting.getMode().getDeclaringClass().getEnumConstants();
      text(context, style.text, setting.getName(), this.px, y + 18.0F, 22.0F, fade(style.ink, alpha));
      if (setting.getMode() instanceof Light.Tint) {
         String now = setting.getMode().name();
         text(context, style.text, now, this.px + PANE_WIDTH - style.text.width(now, 20.0F), y + 18.0F, 20.0F, fade(style.quiet, alpha));
         float step = PANE_WIDTH / all.length;

         for (int i = 0; i < all.length; i++) {
            float x = this.px + step * (i + 0.5F);
            float on = this.glide(List.of(setting, all[i]), i == setting.getModeIndex() ? 1.0F : 0.0F, 22.0F);
            dot(context, fade(mix(style.quiet, style.accent, on), alpha), x, y + 52.0F, 13.0F + 3.0F * on);
            dot(context, fade(style.paper, alpha), x, y + 52.0F, 12.0F + 1.8F * on);
            Color ink = new Color(((Light.Tint)all[i]).at(all[i] == Light.Tint.Rainbow ? System.nanoTime() / 3.0E9 : 0.15));
            dot(context, fade(ink, alpha), x, y + 52.0F, 11.0F);
            this.choice(x - step / 2.0F, y + 32.0F, step, 40.0F, from, bottom, setting, i);
         }

         return;
      }

      float[][] places = this.chips(setting);

      for (int i = 0; i < all.length; i++) {
         float x = this.px + places[i][0];
         float top = y + 36.0F + places[i][1];
         float w = places[i][2];
         boolean over = this.mx >= x && this.mx < x + w && this.my >= Math.max(top, from) && this.my < Math.min(top + 32.0F, bottom);
         float on = this.glide(List.of(setting, all[i]), i == setting.getModeIndex() ? 1.0F : 0.0F, 24.0F);
         rect(context, fade(style.ink, (over ? 0.14F : 0.07F) * (1.0F - on) * alpha), x, top, w, 32.0F, 16.0F);
         rect(context, fade(style.accent, on * alpha), x, top, w, 32.0F, 16.0F);
         text(context, style.text, all[i].name().replace('_', ' '), x + 13.0F, top + 16.0F, 19.0F, fade(mix(style.ink, style.over(), on), alpha));
         this.choice(x, top, w, 32.0F, from, bottom, setting, i);
      }
   }

   /** Every colour in every shade: pure to the right and dark at the bottom, the hue under it, and its number to read, type or paste. */
   private void picker(class_332 context, ColorSetting setting, float y, float from, float bottom, float alpha) {
      MenuStyle style = this.style;
      float x = this.px;
      float w = PANE_WIDTH;
      int now = setting.get();
      float[] hsb = this.picked.computeIfAbsent(setting, any -> new float[]{0.0F, 0.0F, 0.0F, -1.0F});
      if (hsb[3] != now) {
         float[] read = Color.RGBtoHSB(now >> 16 & 0xFF, now >> 8 & 0xFF, now & 0xFF, null);
         // Grey has no hue of its own; the last one stays.
         hsb[0] = read[1] > 0.0F && read[2] > 0.0F ? read[0] : hsb[0];
         hsb[1] = read[1];
         hsb[2] = read[2];
         hsb[3] = now;
      }

      text(context, style.text, fit(style.text, setting.getName(), 22.0F, w - 40.0F), x, y + 20.0F, 22.0F, fade(style.ink, alpha));
      dot(context, fade(style.quiet, alpha), x + w - 14.0F, y + 20.0F, 13.0F);
      dot(context, fade(new Color(now), alpha), x + w - 14.0F, y + 20.0F, 11.5F);
      int seen = Math.round(255.0F * alpha) << 24;
      float top = y + 42.0F;
      int across = 8;
      int down = 10;

      for (int i = 0; i < across; i++) {
         for (int j = 0; j < down; j++) {
            float s = (float)i / across;
            float s2 = (float)(i + 1) / across;
            float b = 1.0F - (float)j / down;
            float b2 = 1.0F - (float)(j + 1) / down;
            FLAT.corners(
               context, x + w * s, top + SQUARE * j / down, w / across + 0.4F, SQUARE / down + 0.4F,
               Color.HSBtoRGB(hsb[0], s, b) & 0xFFFFFF | seen, Color.HSBtoRGB(hsb[0], s2, b) & 0xFFFFFF | seen,
               Color.HSBtoRGB(hsb[0], s2, b2) & 0xFFFFFF | seen, Color.HSBtoRGB(hsb[0], s, b2) & 0xFFFFFF | seen
            );
         }
      }

      this.knob(context, x + w * hsb[1], top + SQUARE * (1.0F - hsb[2]), new Color(now), alpha);
      this.pull(x, top, w, SQUARE, from, bottom, () -> {
         hsb[1] = part(this.mx - x, w);
         hsb[2] = 1.0F - part(this.my - top, SQUARE);
         this.paint(setting, hsb);
      });

      float hue = top + SQUARE + 14.0F;

      for (int i = 0; i < 12; i++) {
         FLAT.blend(context, x + w * i / 12.0F, hue, w / 12.0F + 0.4F, 16.0F, Color.HSBtoRGB(i / 12.0F, 1.0F, 1.0F) & 0xFFFFFF | seen, Color.HSBtoRGB((i + 1) / 12.0F, 1.0F, 1.0F) & 0xFFFFFF | seen);
      }

      this.knob(context, x + w * hsb[0], hue + 8.0F, new Color(Color.HSBtoRGB(hsb[0], 1.0F, 1.0F)), alpha);
      this.pull(x, hue, w, 16.0F, from, bottom, () -> {
         hsb[0] = Math.min(0.9999F, part(this.mx - x, w));
         if (hsb[1] < 0.05F || hsb[2] < 0.05F) {
            // From black, white or grey a hue alone would change nothing.
            hsb[1] = Math.max(hsb[1], 0.6F);
            hsb[2] = Math.max(hsb[2], 0.6F);
         }

         this.paint(setting, hsb);
      });

      float line = hue + 28.0F;
      boolean writes = setting == this.coloring;
      String code = "#" + (writes ? this.hex : String.format(Locale.ROOT, "%06X", now));
      rect(context, fade(style.ink, (writes ? 0.16F : 0.08F) * alpha), x, line, w, 34.0F, 11.0F);
      text(context, style.text, code, x + 13.0F, line + 17.0F, 19.0F, fade(style.ink, alpha));
      if (writes && System.currentTimeMillis() / 500L % 2L == 0L) {
         rect(context, fade(style.accent, alpha), x + 15.0F + style.text.width(code, 19.0F), line + 8.0F, 1.5F, 18.0F, 0.0F);
      }

      String hint = writes ? "Six signs or Ctrl V" : "Type a color code";
      text(context, style.text, hint, x + w - 13.0F - style.text.width(hint, 15.0F), line + 17.0F, 15.0F, fade(style.quiet, alpha));
      float start = Math.max(from, line);
      float end = Math.min(bottom, line + 34.0F);
      if (end > start) {
         this.hits.add(new Hit(x, start, w, end - start, Kind.RUN, (Runnable)() -> {
            this.coloring = setting;
            this.hex = "";
         }, 0));
      }
   }

   private void knob(class_332 context, float x, float y, Color color, float alpha) {
      dot(context, fade(new Color(0x101012), 0.8F * alpha), x, y, 11.0F);
      dot(context, fade(Color.WHITE, alpha), x, y, 10.0F);
      dot(context, fade(color, alpha), x, y, 7.5F);
   }

   private void pull(float x, float y, float w, float h, float from, float bottom, Runnable run) {
      float top = Math.max(from, y - 5.0F);
      float end = Math.min(bottom, y + h + 5.0F);
      if (end > top) {
         this.hits.add(new Hit(x - 6.0F, top, w + 12.0F, end - top, Kind.DRAG, run, 0));
      }
   }

   private void paint(ColorSetting setting, float[] hsb) {
      setting.set(Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]));
      hsb[3] = setting.get();
   }

   private static float part(double at, float whole) {
      return Math.max(0.0F, Math.min(1.0F, (float)at / whole));
   }

   /** The keys while the number of a colour is being written. */
   private boolean colorKey(int key, int modifiers) {
      if (this.coloring == null) {
         return false;
      }

      if (key == 86 && (modifiers & 2) != 0) {
         String text = FrTlean.mc.field_1774.method_1460().trim().replace("#", "");
         if (text.matches("[0-9a-fA-F]{6}")) {
            this.coloring.set(Integer.parseInt(text, 16));
            this.coloring = null;
         }
      } else if (key == 259) {
         this.hex = this.hex.isEmpty() ? "" : this.hex.substring(0, this.hex.length() - 1);
      } else if (key == 256 || key == 257 || key == 335) {
         this.coloring = null;
      }

      return true;
   }

   private boolean colorTyped(char letter) {
      if (this.coloring == null) {
         return false;
      }

      if (Character.digit(letter, 16) >= 0) {
         this.hex += Character.toUpperCase(letter);
         if (this.hex.length() == 6) {
            this.coloring.set(Integer.parseInt(this.hex, 16));
            this.coloring = null;
         }
      }

      return true;
   }

   private void poses(class_332 context, float y, float from, float bottom, float alpha) {
      AnimationPreview.Pose[] all = AnimationPreview.Pose.values();
      text(context, this.style.text, "What your player does", this.px, y + 18.0F, 22.0F, fade(this.style.ink, alpha));

      for (int i = 0; i < all.length; i++) {
         float x = this.px + i % 2 * PANE_WIDTH / 2.0F;
         float top = y + 36.0F + i / 2 * 34.0F;
         boolean on = AnimationPreview.active() && AnimationPreview.pose.getMode() == all[i];
         boolean over = this.mx >= x && this.mx < x + PANE_WIDTH / 2.0F && this.my >= top && this.my < top + 34.0F;
         String name = all[i].name().replace('_', ' ');
         this.eyeSwitch(context, x, top + 17.0F, 26.0F, this.glide(all[i], on ? 1.0F : 0.0F, 18.0F), on ? this.style.accent : this.style.quiet, alpha);
         text(context, this.style.text, name, x + 34.0F, top + 17.0F, 19.0F, fade(on || over ? this.style.ink : this.style.quiet, alpha));
         this.choice(x, top, PANE_WIDTH / 2.0F, 34.0F, from, bottom, AnimationPreview.pose, i);
      }
   }

   private void choice(float x, float y, float w, float h, float from, float bottom, ModeSetting<?> setting, int index) {
      float top = Math.max(y, from);
      float end = Math.min(y + h, bottom);
      if (end > top) {
         this.hits.add(new Hit(x, top, w, end - top, Kind.CHOICE, setting, index));
      }
   }

   private static String format(double value, double increment) {
      if (increment >= 1.0) {
         return String.valueOf(Math.round(value));
      }

      int digits = Math.max(1, Math.min(3, (int)Math.ceil(-Math.log10(increment))));
      return String.format(Locale.ROOT, "%." + digits + "f", value);
   }

   // Mouse and keyboard

   /** Hue, purity and brightness of a colour, and the colour they belong to. */
   private final Map<ColorSetting, float[]> picked = new java.util.IdentityHashMap<>();
   /** The colour whose number is being written, and what of it is there. */
   private ColorSetting coloring;
   private String hex = "";

   private Hit hitAt(Kind kind) {
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Hit hit = this.hits.get(i);
         if (hit.kind() == kind && hit.contains(this.mx, this.my)) {
            return hit;
         }
      }

      return null;
   }

   public boolean clicked(double x, double y, int button) {
      this.toDesign(x, y);
      if (this.listening != null) {
         this.bind(button);
         return true;
      }

      this.keyboard = false;
      this.editing = null;
      this.searching = false;
      this.coloring = null;
      this.colors.leave();
      this.community.leave();
      Hit hit;
      if (AnimationPreview.active() && this.hanger.contains(this.mx, this.my)) {
         this.hanger.push(this.mx);
      } else if ((hit = this.hitAt(Kind.RUN)) != null) {
         ((Runnable)hit.target()).run();
      } else if ((hit = this.hitAt(Kind.DRAG)) != null) {
         this.pulling = (Runnable)hit.target();
         this.pulling.run();
      } else if ((hit = this.hitAt(Kind.SECTION)) != null) {
         this.show(hit.index());
         this.enter();
      } else if (this.hitAt(Kind.HOME) != null) {
         this.home();
      } else if (this.hitAt(Kind.NEWS) != null) {
         this.openNews();
      } else if (this.hitAt(Kind.SEARCH) != null) {
         this.seek();
      } else if (this.hitAt(Kind.STAGE) != null) {
         this.turningStage = true;
         this.stagedAt = this.mx;
      } else if (this.hitAt(Kind.CLOSE) != null) {
         this.openSettings(this.opened);
      } else if ((hit = this.hitAt(Kind.MODULE)) != null || this.view() != null && this.view().under(this.modules()) != null) {
         Module module = hit != null ? (Module)hit.target() : this.view().under(this.modules());
         this.selected = module;
         if (button == 0) {
            this.toggle(module);
         } else if (button == 1) {
            this.openSettings(module);
         }
      } else if ((hit = this.hitAt(Kind.CHOICE)) != null && button == 0) {
         ((ModeSetting<?>)hit.target()).setModeIndex(hit.index());
         if (hit.target() == AnimationPreview.pose && this.shown != null && !this.shown.isEnabled()) {
            this.toggle(this.shown);
         }
      } else if ((hit = this.hitAt(Kind.SLIDER)) != null && button == 0) {
         this.dragging = (Setting<?>)hit.target();
         this.heldX = hit.x() + 8.0F;
         if (this.dragging instanceof MinMaxSetting range) {
            double at = this.along();
            double span = Math.max(1.0E-9, range.getMax() - range.getMin());
            double low = (range.getMinValue() - range.getMin()) / span;
            double high = (range.getMaxValue() - range.getMin()) / span;
            this.draggingMax = Math.abs(at - high) < Math.abs(at - low) || at > high;
         }

         this.drag();
      } else if ((hit = this.hitAt(Kind.SETTING)) != null) {
         Object[] target = (Object[])hit.target();
         this.press((Module)target[0], (Setting<?>)target[1], button);
      } else if (!this.inside) {
         this.turning = true;
         this.grabbedAt = this.mx;
         this.grabbedFacing = this.facing;
      }

      return true;
   }

   /** Opens the list for a search; one begun on the ring ends there again. */
   void seek() {
      this.searching = true;
      if (this.news) {
         // From here on the list shows modules again; the way back is the ring.
         this.news = false;
         this.passing = true;
      }

      if (!this.inside) {
         this.inside = true;
         this.passing = true;
         this.scroll = 0.0;
         this.scrollTarget = 0.0;
      }
   }

   void toggle(Module module) {
      if (module instanceof Community) {
         // Nothing to turn on: both buttons open its page.
         if (this.opened != module) {
            this.openSettings(module);
         }

         return;
      }

      this.pressedAt.put(module, System.currentTimeMillis());
      module.toggle();
      if (module.isEnabled()) {
         FrTlean.INSTANCE.getModuleManager().resolveClash(module);
      }

      if (this.view() != null) {
         this.view().toggled(module);
      }
   }

   private void press(Module module, Setting<?> setting, int button) {
      if (button == 0) {
         if (setting instanceof BooleanSetting value) {
            value.toggle();
         } else if (setting instanceof KeybindSetting value) {
            this.listening = value;
            this.listeningOwner = module;
            value.setListening(true);
         } else if (setting instanceof ActionSetting value) {
            value.press();
         } else if (setting instanceof StringSetting value) {
            this.editing = value;
            if (value.getValue() == null) {
               value.setValue("");
            }
         }
      }
   }

   private void bind(int key) {
      this.listening.setKey(key);
      if (this.listening.isModuleKey() && this.listeningOwner != null) {
         this.listeningOwner.setKey(key);
      }

      this.boundAt = System.nanoTime();
      this.stopListening();
   }

   private double along() {
      return Math.max(0.0, Math.min(1.0, (this.mx - this.heldX) / PANE_WIDTH));
   }

   private void drag() {
      double at = this.along();
      if (this.dragging instanceof NumberSetting number) {
         number.setValue(number.getMin() + at * (number.getMax() - number.getMin()));
      } else if (this.dragging instanceof MinMaxSetting range) {
         double value = range.getMin() + at * (range.getMax() - range.getMin());
         if (this.draggingMax) {
            range.setMaxValue(Math.max(value, range.getMinValue()));
         } else {
            range.setMinValue(Math.min(value, range.getMaxValue()));
         }
      }
   }

   /** Ctrl and the wheel over a slider: exactly one step. With two ends it moves the nearer one. */
   private void nudge(Hit slider, double steps) {
      if (slider.target() instanceof NumberSetting number) {
         number.setValue(number.getValue() + steps * number.getIncrement());
      } else if (slider.target() instanceof MinMaxSetting range) {
         double at = range.getMin() + this.along() * (range.getMax() - range.getMin());
         double step = steps * range.getIncrement();
         if (at > (range.getMinValue() + range.getMaxValue()) / 2.0) {
            range.setMaxValue(Math.max(range.getMaxValue() + step, range.getMinValue()));
         } else {
            range.setMinValue(Math.min(range.getMinValue() + step, range.getMaxValue()));
         }
      }
   }

   public boolean dragged(double x, double y, int button, double dx, double dy) {
      this.toDesign(x, y);
      if (this.pulling != null) {
         this.pulling.run();
         return true;
      }

      if (this.turning) {
         this.facing = this.grabbedFacing - (this.mx - this.grabbedAt) / RING_WIDE * 4.0 / Math.PI;
         this.section = Math.floorMod((int)Math.rint(this.facing), SECTIONS.length);
         return true;
      }

      if (this.turningStage) {
         this.stage.turn((this.mx - this.stagedAt) * 0.8);
         this.stagedAt = this.mx;
         return true;
      }

      if (this.dragging == null) {
         return super.dragged(x, y, button, dx, dy);
      }

      this.drag();
      return true;
   }

   public boolean released(double x, double y, int button) {
      if (this.dragging != null) {
         this.toDesign(x, y);
         this.drag();
         this.dragging = null;
      }

      this.turningStage = false;
      this.pulling = null;
      if (this.turning) {
         // A quick throw carries it one section further.
         this.turning = false;
         this.facing += Math.max(-1.0, Math.min(1.0, this.turn.speed * 0.10));
         this.turnBy(0);
      }

      return super.released(x, y, button);
   }

   public boolean method_25401(double x, double y, double across, double down) {
      this.toDesign(x, y);
      Hit slider = this.hitAt(Kind.SLIDER);
      if (KeyUtils.isKeyPressed(341)) {
         if (slider != null) {
            this.heldX = slider.x() + 8.0F;
            this.nudge(slider, Math.signum(down));
         }

         return true;
      }

      if (!this.inside) {
         this.keyboard = false;
         if (!this.turning && down != 0.0) {
            this.turnBy(down < 0.0 ? 1 : -1);
         }

         return true;
      }

      double by = down * ClickGUI.scrollSpeed.getValue() * 2.9;
      if (ClickGUI.guiStyle.isMode(ClickGUI.GuiStyle.Slide_Down) && !this.news && !this.paged()) {
         this.slide.wheel(by);
         return true;
      }

      if (this.view() != null ? this.view().overSettings() : this.opened != null && this.mx >= PANE - 14.0F) {
         this.paneScrollTarget -= by;
      } else {
         this.scrollTarget -= by;
      }

      return true;
   }

   public boolean keyPressed(int key, int scancode, int modifiers) {
      if (this.listening != null) {
         if (key == 256) {
            this.stopListening();
         } else {
            this.bind(key != 259 && key != 261 ? key : -1);
         }

         return true;
      }

      if (this.colorKey(key, modifiers) || this.opened instanceof Colors && !this.news && this.colors.key(key, modifiers) || this.opened instanceof Community && !this.news && this.community.key(key)) {
         return true;
      }

      if (this.editing != null) {
         String now = this.editing.getValue();
         if (key == 259 && now != null && !now.isEmpty()) {
            this.editing.setValue(now.substring(0, now.length() - 1));
         } else if (key == 256 || key == 257 || key == 335) {
            this.editing = null;
         }

         return true;
      }

      if (this.searching) {
         if (key == 259) {
            this.search = this.search.isEmpty() ? "" : this.search.substring(0, this.search.length() - 1);
            this.searching = !this.search.isEmpty();
            if (!this.searching && this.passing) {
               this.home();
            }

            return true;
         } else if (key == 256) {
            this.search = "";
            this.searching = false;
            if (this.passing) {
               this.home();
            }

            return true;
         }
      }

      if (ClickGUI.guiStyle.isMode(ClickGUI.GuiStyle.Slide_Down)) {
         if (key == 256 && this.news) {
            this.news = false;
         } else if (key == 256 && this.opened != null) {
            this.openSettings(this.opened);
         } else {
            return super.keyPressed(key, scancode, modifiers);
         }

         return true;
      }

      if (!this.inside) {
         switch (key) {
            case 258 -> this.turnBy((modifiers & 1) != 0 ? -1 : 1);
            case 262, 263 -> this.turnBy(key == 262 ? 1 : -1);
            case 257, 335, 264 -> {
               this.keyboard = true;
               this.show(this.section);
            }
            default -> {
               return super.keyPressed(key, scancode, modifiers);
            }
         }

         return true;
      }

      View view = this.view();
      if (view != null && view.key(key)) {
         return true;
      }

      switch (key) {
         case 256 -> {
            if (this.paged() || view != null && this.opened != null) {
               this.openSettings(this.opened);
            } else if (view != null && this.search.isEmpty()) {
               return view.back() || super.keyPressed(key, scancode, modifiers);
            } else {
               this.home();
            }
         }
         case 258 -> {
            this.keyboard = true;
            this.show((this.section + ((modifiers & 1) != 0 ? SECTIONS.length - 1 : 1)) % SECTIONS.length);
            this.enter();
         }
         case 264, 265 -> this.step(key == 264 ? 1 : -1);
         case 262, 263 -> {
            if (this.selected != null && this.keyboard) {
               this.openSettings(key == 262 && this.opened != this.selected || key == 263 && this.opened == this.selected ? this.selected : this.opened);
            }
         }
         case 257, 335 -> {
            this.keyboard = true;
            this.searching = false;
            if (this.selected == null) {
               this.step(1);
            }

            if (this.selected != null) {
               this.toggle(this.selected);
            }
         }
         default -> {
            return super.keyPressed(key, scancode, modifiers);
         }
      }

      return true;
   }

   private void step(int by) {
      if (this.news) {
         this.scrollTarget += by * 60.0;
         return;
      }

      List<Module> modules = this.modules();
      if (!modules.isEmpty()) {
         this.keyboard = true;
         int at = this.selected == null ? -1 : modules.indexOf(this.selected);
         at = at < 0 ? 0 : Math.max(0, Math.min(modules.size() - 1, at + by));
         this.selected = modules.get(at);
         if (this.view() != null) {
            this.view().reveal(at);
            return;
         }

         double tall = INDEX_BOTTOM - INDEX_TOP;
         double down = at / this.columns() * ROW;
         this.scrollTarget = Math.max(down + ROW - tall, Math.min(down, this.scrollTarget));
      }
   }

   public boolean typed(char letter, int modifiers) {
      if (letter < ' ' || letter == 127 || System.nanoTime() - this.boundAt < 60_000_000L) {
         return false;
      } else if (this.colorTyped(letter) || this.opened instanceof Colors && !this.news && this.colors.typed(letter) || this.opened instanceof Community && !this.news && this.community.typed(letter)) {
         return true;
      } else if (this.editing != null) {
         this.editing.setValue((this.editing.getValue() == null ? "" : this.editing.getValue()) + letter);
         return true;
      } else if (this.listening == null && (this.searching || Character.isLetterOrDigit(letter))) {
         if (this.search.length() < 32) {
            this.search = this.search + letter;
         }

         this.seek();
         this.selected = null;
         this.scrollTarget = 0.0;
         return true;
      } else {
         return super.typed(letter, modifiers);
      }
   }

   public boolean method_25421() {
      return false;
   }

   protected void method_25426() {
      super.method_25426();
      this.slide.leave();
      this.openedAt = System.currentTimeMillis();
      if (this.shape() != null) {
         this.shape().begin();
      }

      this.pulling = null;
      this.lastFrame = 0L;
      this.eye.place(EyeMotion.Mood.CALM, 0.0);
   }

   public void method_25419() {
      FrTlean.INSTANCE.getModuleManager().getModule(ClickGUI.class).setEnabledStatus(false);
      this.onGuiClose();
   }

   public void onGuiClose() {
      FrTlean.mc.method_1507(FrTlean.INSTANCE.previousScreen);
      this.search = "";
      this.searching = false;
      this.editing = null;
      this.dragging = null;
      this.keyboard = false;
      this.inside = false;
      this.news = false;
      this.passing = false;
      this.turning = false;
      this.opened = null;
      this.shown = null;
      this.selected = null;
      this.depth.at = 0.0;
      this.depth.speed = 0.0;
      this.anim.clear();
      this.springs.clear();
      this.hanger.hide();
      this.stopListening();
   }
}
