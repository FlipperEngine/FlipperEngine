package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.FrTlean;
import flipperv2.rt.Draw;
import java.awt.Color;
import net.minecraft.class_332;

/** A thing on the screen that can be dragged around and pulled larger while the chat is open. Its place is that of its middle, as a share of the window. */
final class HudBox {
   private static final String HELP = "Drag to move, pull the corner to resize";
   private final float startX;
   private final float startY;
   private float x;
   private float y;
   float scale = 1.0F;
   float left;
   float top;
   float width;
   float height;
   private boolean grabbed;
   private boolean resizing;
   private double grabX;
   private double grabY;
   private float grabScale;

   HudBox(float x, float y) {
      this.startX = this.x = x;
      this.startY = this.y = y;
   }

   void reset() {
      this.x = this.startX;
      this.y = this.startY;
      this.scale = 1.0F;
   }

   void place(float width, float height) {
      this.width = width;
      this.height = height;
      this.left = Math.max(0.0F, Math.min(windowWidth() - width, this.x * windowWidth() - width / 2.0F));
      this.top = Math.max(0.0F, Math.min(windowHeight() - height, this.y * windowHeight() - height / 2.0F));
   }

   /** At its first place, for as long as the one that was chosen for it is taken by something else. */
   void placeHome() {
      this.left = Math.max(0.0F, Math.min(windowWidth() - this.width, this.startX * windowWidth() - this.width / 2.0F));
      this.top = Math.max(0.0F, Math.min(windowHeight() - this.height, this.startY * windowHeight() - this.height / 2.0F));
   }

   static float windowWidth() {
      return FrTlean.mc.method_22683().method_4489();
   }

   static float windowHeight() {
      return FrTlean.mc.method_22683().method_4506();
   }

   static double mouseX() {
      return FrTlean.mc.field_1729.method_1603() * windowWidth() / Math.max(1, FrTlean.mc.method_22683().method_4480());
   }

   static double mouseY() {
      return FrTlean.mc.field_1729.method_1604() * windowHeight() / Math.max(1, FrTlean.mc.method_22683().method_4507());
   }

   private static float handle() {
      return windowHeight() * 0.020F;
   }

   private boolean onCorner() {
      return Math.abs(mouseX() - this.left - this.width) < handle() && Math.abs(mouseY() - this.top - this.height) < handle();
   }

   boolean touched() {
      double x = mouseX();
      double y = mouseY();
      return this.onCorner() || x >= this.left - 6.0F && x < this.left + this.width + 6.0F && y >= this.top - 6.0F && y < this.top + this.height + 6.0F;
   }

   boolean isGrabbed() {
      return this.grabbed;
   }

   boolean isResizing() {
      return this.grabbed && this.resizing;
   }

   boolean grab() {
      if (this.touched()) {
         this.resizing = this.onCorner();
         this.grabbed = true;
         this.grabX = mouseX() - this.left;
         this.grabY = mouseY() - this.top;
         this.grabScale = this.scale;
      }

      return this.grabbed;
   }

   void release() {
      this.grabbed = false;
   }

   /** Follows the mouse, and draws the frame. */
   void edit(class_332 context, boolean other) {
      double x = mouseX();
      double y = mouseY();
      if (this.grabbed) {
         if (this.resizing) {
            // The top left corner stays where it is.
            float before = this.scale;
            double was = Math.hypot(this.grabX, this.grabY);
            this.scale = (float)Math.max(0.4, Math.min(3.0, this.grabScale * Math.hypot(Math.max(1.0, x - this.left), Math.max(1.0, y - this.top)) / Math.max(1.0, was)));
            float grown = this.scale / before;
            this.x = (this.left + this.width * grown / 2.0F) / windowWidth();
            this.y = (this.top + this.height * grown / 2.0F) / windowHeight();
         } else {
            this.x = (float)(x - this.grabX + this.width / 2.0F) / windowWidth();
            this.y = (float)(y - this.grabY + this.height / 2.0F) / windowHeight();
         }

         this.x = Math.max(0.0F, Math.min(1.0F, this.x));
         this.y = Math.max(0.0F, Math.min(1.0F, this.y));
      }

      boolean active = this.grabbed || !other && this.touched();
      int tint = active ? 0xFFFFFFFF : 0x90FFFFFF;
      float line = Math.max(1.0F, Math.round(windowHeight() / 720.0F));
      float left = this.left - 6.0F;
      float top = this.top - 6.0F;
      float width = this.width + 12.0F;
      float height = this.height + 12.0F;
      rect(context, left, top, width, line, tint);
      rect(context, left, top + height - line, width, line, tint);
      rect(context, left, top, line, height, tint);
      rect(context, left + width - line, top, line, height, tint);
      float size = handle() * 0.7F;
      rect(context, left + width - size / 2.0F, top + height - size / 2.0F, size, size, 0xFFFFFFFF);
      if (active) {
         float text = Math.max(15.0F, windowHeight() * 0.024F);
         float above = top - text * 0.8F;
         shadowed(context, HELP, Math.max(4.0F, Math.min(left, windowWidth() - UiFont.HOST_BOLD.width(HELP, text) - 4.0F)), above < text * 0.5F ? top + height + text : above, text, 1.0F);
      }
   }

   static void shadowed(class_332 context, String text, float x, float y, float size, float alpha) {
      UiFont.HOST_BOLD.draw(context, text, x + Math.max(1.0F, size * 0.05F), y + Math.max(1.0F, size * 0.05F), size, Math.round(150.0F * alpha) << 24);
      UiFont.HOST_BOLD.draw(context, text, x, y, size, Math.round(255.0F * alpha) << 24 | 0xFFFFFF);
   }

   static void rect(class_332 context, float x, float y, float width, float height, int argb) {
      Draw.fan(Draw.pose(context).method_23760().method_23761(), new float[]{x, y, x, y + height, x + width, y + height, x + width, y}, 4, new Color(argb, true));
   }
}
