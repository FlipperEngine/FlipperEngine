package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.gui.ClickGui.Hit;
import dev.lvstrng.FrTlean.gui.ClickGui.Kind;
import dev.lvstrng.FrTlean.module.modules.client.Community;
import dev.lvstrng.FrTlean.module.modules.client.Community.Shared;
import flipperv2.rt.Draw;
import flipperv2.rt.Link;
import java.awt.Color;
import java.util.List;
import net.minecraft.class_332;

/** The page of Community: the shared configs on the left, and on the right the place to share the own one. */
final class CommunityPage {
   private static final float LEFT = 740.0F;
   private static final float SIDE = 780.0F;
   private static final float ROW = 74.0F;
   private static final float TALL = 64.0F;
   private static final float BUTTON = 96.0F;
   private static final int LONGEST = 24;
   private final ClickGui gui;
   private String title = "";
   private boolean typing;
   /** The owner looks at what waits for his answer. */
   private boolean answering;
   private long tabbedAt;

   CommunityPage(ClickGui gui) {
      this.gui = gui;
   }

   private static Community module() {
      return FrTlean.INSTANCE.getModuleManager().getModule(Community.class);
   }

   void open() {
      this.typing = false;
      module().refresh();
   }

   void leave() {
      this.typing = false;
   }

   boolean typed(char letter) {
      if (!this.typing) {
         return false;
      }

      if (letter < 127 && this.title.length() < LONGEST) {
         this.title += letter;
      }

      return true;
   }

   boolean key(int key) {
      if (!this.typing) {
         return false;
      }

      if (key == 259) {
         this.title = this.title.isEmpty() ? "" : this.title.substring(0, this.title.length() - 1);
      } else if (key == 257 || key == 335) {
         this.send();
      } else if (key == 256) {
         this.typing = false;
      }

      return true;
   }

   private void send() {
      this.typing = false;
      module().send(this.title.trim(), () -> this.title = "");
   }

   void draw(class_332 context, float alpha, float slide) {
      Community community = module();
      if (community.isOwner()) {
         this.tabs(context, community.waiting().size(), alpha);
      } else {
         this.answering = false;
      }

      this.list(context, community, alpha * ClickGui.since(this.tabbedAt, 260.0), slide);
      this.side(context, community, alpha, slide);
      ClickGui.text(context, this.gui.style.text, "Load puts a config on, your keys stay as they are      Esc: back", 2.0F, ClickGui.HEIGHT - 18.0F, 16.0F, ClickGui.fade(this.gui.style.quiet, alpha));
   }

   private void tabs(class_332 context, int waiting, float alpha) {
      MenuStyle style = this.gui.style;
      String[] names = {"Shared", waiting == 0 ? "Waiting" : "Waiting " + waiting};
      float x = 34.0F + style.display.width("Community", 34.0F);
      float wide = 0.0F;
      for (String name : names) {
         wide += style.text.width(name, 19.0F) + 34.0F;
      }

      ClickGui.rect(context, ClickGui.fade(style.ink, 0.07F * alpha), x - 6.0F, 114.0F, wide + 12.0F, 40.0F, 20.0F);
      for (int i = 0; i < names.length; i++) {
         boolean wanted = i == 1;
         float w = style.text.width(names[i], 19.0F) + 34.0F;
         float on = this.gui.glide(List.of("community tab", i), wanted == this.answering ? 1.0F : 0.0F, 16.0F);
         ClickGui.rect(context, ClickGui.fade(style.accent, alpha * on), x, 118.0F, w, 32.0F, 16.0F);
         ClickGui.text(context, style.text, names[i], x + 17.0F, 134.0F, 19.0F, ClickGui.fade(ClickGui.mix(this.over(x, 114.0F, w, 40.0F) ? style.ink : style.quiet, style.over(), on), alpha));
         this.gui.hits.add(new Hit(x, 114.0F, w, 40.0F, Kind.RUN, (Runnable)() -> {
            if (this.answering != wanted) {
               this.answering = wanted;
               this.tabbedAt = System.currentTimeMillis();
               this.gui.scroll = 0.0;
               this.gui.scrollTarget = 0.0;
            }
         }, 0));
         x += w;
      }
   }

   private boolean over(float x, float y, float w, float h) {
      return this.gui.mx >= x && this.gui.mx < x + w && this.gui.my >= y && this.gui.my < y + h;
   }

   private void list(class_332 context, Community community, float alpha, float slide) {
      MenuStyle style = this.gui.style;
      float top = ClickGui.INDEX_TOP + 4.0F;
      float bottom = ClickGui.INDEX_BOTTOM;
      List<Shared> all = this.answering ? community.waiting() : community.items();
      if (all.isEmpty()) {
         String line = !Link.isSignedIn() ? "Inject with FlipperEngine to see the shared configs"
            : !community.isKnown() ? community.isBusy() ? "One moment..." : community.said()
            : this.answering ? "Nobody is waiting for your answer" : "Nothing shared yet. Be the first: name yours on the right";
         ClickGui.text(context, style.text, line, 2.0F, top + 22.0F, 21.0F, ClickGui.fade(style.quiet, alpha));
         return;
      }

      float tall = all.size() * ROW - (ROW - TALL);
      double limit = Math.max(0.0, tall - (bottom - top));
      this.gui.scrollTarget = Math.max(0.0, Math.min(limit, this.gui.scrollTarget));
      this.gui.scissor(-6.0F, top - 4.0F, LEFT + 12.0F, bottom - top + 4.0F);
      float y = top - (float)this.gui.scroll;

      for (Shared one : List.copyOf(all)) {
         if (y + TALL > top && y < bottom) {
            this.row(context, community, one, y, slide, top, bottom, alpha);
         }

         y += ROW;
      }

      Draw.clearScissor();
      if (limit > 0.0) {
         float bar = (bottom - top) * (bottom - top) / tall;
         ClickGui.rect(context, ClickGui.fade(style.quiet, 0.6F * alpha), LEFT + 7.0F, top + (float)(this.gui.scroll / limit) * (bottom - top - bar), 3.0F, bar, 1.5F);
      }
   }

   private void row(class_332 context, Community community, Shared one, float y, float slide, float top, float bottom, float alpha) {
      MenuStyle style = this.gui.style;
      boolean over = this.over(0.0F, Math.max(y, top), LEFT, Math.min(y + TALL, bottom) - Math.max(y, top));
      float near = this.gui.glide(List.of(one, "near"), over ? 1.0F : 0.0F, 24.0F);
      float worn = this.gui.glide(List.of(one, "worn"), one.id().equals(community.worn()) ? 1.0F : 0.0F, 18.0F);
      float at = y + slide;
      ClickGui.rect(context, ClickGui.fade(ClickGui.mix(style.ink, style.accent, worn), (0.12F + 0.22F * near + 0.66F * worn) * alpha), -1.0F - worn, at - 1.0F - worn, LEFT + 2.0F + worn * 2.0F, TALL + 2.0F + worn * 2.0F, 16.0F);
      ClickGui.rect(context, ClickGui.fade(ClickGui.mix(style.paper, style.ink, 0.045F + 0.03F * near), 0.95F * alpha), 0.0F, at, LEFT, TALL, 15.0F);
      float buttons = community.isOwner() ? this.answering ? 3.0F : 2.0F : 1.0F;
      float room = LEFT - 40.0F - buttons * (BUTTON + 8.0F);
      ClickGui.text(context, style.names, ClickGui.fit(style.names, one.title(), 23.0F, room), 20.0F, at + 23.0F, 23.0F, ClickGui.fade(style.ink, alpha));
      String line = "by " + one.by() + (one.user().isEmpty() ? "" : ", account " + one.user()) + "      " + one.on() + (one.on() == 1 ? " module on" : " modules on");
      ClickGui.text(context, style.text, ClickGui.fit(style.text, line, 17.0F, room), 20.0F, at + 46.0F, 17.0F, ClickGui.fade(style.quiet, alpha));
      float x = LEFT - 14.0F - BUTTON;
      if (this.answering) {
         this.button(context, List.of(one, "no"), "Refuse", x, at + 14.0F, BUTTON, false, top, bottom, alpha, () -> community.judge(one, false));
         x -= BUTTON + 8.0F;
         this.button(context, List.of(one, "yes"), "Approve", x, at + 14.0F, BUTTON, true, top, bottom, alpha, () -> community.judge(one, true));
         x -= BUTTON + 8.0F;
         this.button(context, List.of(one, "try"), "Try it", x, at + 14.0F, BUTTON, false, top, bottom, alpha, () -> community.load(one));
      } else {
         this.button(context, List.of(one, "load"), worn > 0.5F ? "Loaded" : "Load", x, at + 14.0F, BUTTON, true, top, bottom, alpha, () -> community.load(one));
         if (community.isOwner()) {
            this.button(context, List.of(one, "down"), "Remove", x - BUTTON - 8.0F, at + 14.0F, BUTTON, false, top, bottom, alpha, () -> community.judge(one, false));
         }
      }
   }

   private void button(class_332 context, Object key, String word, float x, float y, float w, boolean main, float top, float bottom, float alpha, Runnable run) {
      MenuStyle style = this.gui.style;
      float from = Math.max(y, top);
      float to = Math.min(y + 36.0F, bottom);
      float lit = this.gui.glide(key, to > from && this.over(x, from, w, to - from) ? 1.0F : 0.0F, 24.0F);
      Color ink;
      if (main) {
         ClickGui.rect(context, ClickGui.fade(ClickGui.mix(style.accent, style.ink, 0.18F * lit), alpha), x, y, w, 36.0F, 18.0F);
         ink = style.over();
      } else {
         ClickGui.rect(context, ClickGui.fade(style.ink, (0.08F + 0.10F * lit) * alpha), x, y, w, 36.0F, 18.0F);
         ink = ClickGui.mix(style.quiet, style.ink, 0.5F + 0.5F * lit);
      }

      ClickGui.text(context, style.text, word, x + (w - style.text.width(word, 18.0F)) / 2.0F, y + 18.0F, 18.0F, ClickGui.fade(ink, alpha));
      if (to > from) {
         this.gui.hits.add(new Hit(x, from, w, to - from, Kind.RUN, run, 0));
      }
   }

   private void side(class_332 context, Community community, float alpha, float slide) {
      MenuStyle style = this.gui.style;
      float top = ClickGui.INDEX_TOP + 4.0F + slide;
      float w = ClickGui.WIDTH - SIDE;
      float inner = w - 44.0F;
      float x = SIDE + 22.0F;
      List<Shared> mine = community.isOwner() ? List.of() : community.waiting();
      float tall = 262.0F + (mine.isEmpty() ? 0.0F : 44.0F + mine.size() * 26.0F);
      ClickGui.rect(context, ClickGui.fade(style.ink, 0.13F * alpha), SIDE - 1.0F, top - 1.0F, w + 2.0F, tall + 2.0F, 17.0F);
      ClickGui.rect(context, ClickGui.fade(ClickGui.mix(style.paper, style.ink, 0.045F), 0.95F * alpha), SIDE, top, w, tall, 16.0F);
      ClickGui.text(context, style.names, "Share yours", x, top + 30.0F, 24.0F, ClickGui.fade(style.ink, alpha));
      float y = top + 58.0F;
      for (String line : ClickGui.wrap(style.text, community.isOwner() ? "Your settings as they are now, up for everybody at once." : "Your settings as they are now. The owner looks at them first, then everybody can load them.", 17.0F, inner)) {
         ClickGui.text(context, style.text, line, x, y, 17.0F, ClickGui.fade(style.quiet, alpha));
         y += 22.0F;
      }

      y = top + 116.0F;
      float lit = this.gui.glide("community name", this.typing ? 1.0F : this.over(x, y, inner, 42.0F) ? 0.5F : 0.0F, 22.0F);
      ClickGui.rect(context, ClickGui.fade(ClickGui.mix(style.ink, style.accent, lit), (0.18F + 0.6F * lit) * alpha), x - 1.0F, y - 1.0F, inner + 2.0F, 44.0F, 13.0F);
      ClickGui.rect(context, ClickGui.fade(style.paper, alpha), x, y, inner, 42.0F, 12.0F);
      boolean empty = this.title.isEmpty();
      ClickGui.text(context, style.text, empty && !this.typing ? "Name of your config" : this.title, x + 14.0F, y + 21.0F, 19.0F, ClickGui.fade(empty ? style.quiet : style.ink, alpha));
      if (this.typing && System.currentTimeMillis() / 500L % 2L == 0L) {
         ClickGui.rect(context, ClickGui.fade(style.accent, alpha), x + 16.0F + style.text.width(this.title, 19.0F), y + 12.0F, 1.5F, 18.0F, 0.0F);
      }

      this.gui.hits.add(new Hit(x, y, inner, 42.0F, Kind.RUN, (Runnable)() -> this.typing = true, 0));
      this.button(context, "community send", community.isOwner() ? "Put it up" : "Send to the owner", x, y + 54.0F, inner, true, 0.0F, ClickGui.HEIGHT, alpha, this::send);
      y += 116.0F;
      String said = community.isBusy() ? "One moment..." : community.said();
      ClickGui.text(context, style.text, ClickGui.fit(style.text, said, 17.0F, inner), x, y, 17.0F, ClickGui.fade(community.isBad() && !community.isBusy() ? new Color(0xE06060) : style.ink, alpha));
      if (!mine.isEmpty()) {
         y += 42.0F;
         ClickGui.text(context, style.names, "Waiting for the owner", x, y, 19.0F, ClickGui.fade(style.ink, alpha));
         for (Shared one : mine) {
            y += 26.0F;
            ClickGui.text(context, style.text, ClickGui.fit(style.text, one.title(), 17.0F, inner), x, y, 17.0F, ClickGui.fade(style.quiet, alpha));
         }
      }
   }
}
