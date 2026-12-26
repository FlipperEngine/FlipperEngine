package flipperengine.injector;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;

/** A button in the look of the program: a light one for the main thing to do, an outline for the rest. */
final class PushButton extends JButton {
   private static final Color INK = new Color(246, 246, 247);
   private static final Color DARK = new Color(12, 12, 14);
   private static final Font STRONG = Window.font("strong", 16.0F);
   private final boolean main;

   PushButton(String text, boolean main, Runnable action) {
      super(text);
      this.main = main;
      this.setFont(STRONG);
      this.setOpaque(false);
      this.setContentAreaFilled(false);
      this.setBorder(BorderFactory.createEmptyBorder());
      this.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
      this.addActionListener(e -> action.run());
   }

   static Graphics2D smooth(Graphics graphics) {
      Graphics2D g = (Graphics2D)graphics.create();
      g.setRenderingHints(Map.of(
         RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON,
         RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON,
         RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON,
         RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE
      ));
      return g;
   }

   @Override
   protected void paintComponent(Graphics graphics) {
      Graphics2D g = smooth(graphics);
      boolean over = this.getModel().isRollover() || this.isFocusOwner();
      double in = this.getModel().isPressed() ? 1.5 : 0.5;
      RoundRectangle2D shape = new RoundRectangle2D.Double(in, in, this.getWidth() - 2.0 * in, this.getHeight() - 2.0 * in, 14.0, 14.0);
      g.setColor(!this.main ? new Color(255, 255, 255, over ? 24 : 8) : over ? Color.WHITE : new Color(226, 226, 229));
      g.fill(shape);
      if (!this.main || this.isFocusOwner()) {
         g.setColor(this.main ? new Color(130, 131, 140) : new Color(255, 255, 255, over ? 150 : 70));
         g.draw(shape);
      }

      g.setFont(this.getFont());
      g.setColor(this.main ? DARK : INK);
      double wide = g.getFontMetrics().getStringBounds(this.getText(), g).getWidth();
      g.drawString(this.getText(), (float)((this.getWidth() - wide) / 2.0), this.getHeight() / 2.0F + 5.5F);
      g.dispose();
   }
}
