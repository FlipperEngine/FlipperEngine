package flipperv2.rt;

import net.minecraft.class_2561;
import net.minecraft.class_437;

/** A screen whose input methods look the same on every Minecraft version. This copy is for 1.21.1. */
public abstract class BaseScreen extends class_437 {
   protected BaseScreen(class_2561 title) {
      super(title);
   }

   public boolean clicked(double x, double y, int button) {
      return super.method_25402(x, y, button);
   }

   public boolean released(double x, double y, int button) {
      return super.method_25406(x, y, button);
   }

   public boolean dragged(double x, double y, int button, double dx, double dy) {
      return super.method_25403(x, y, button, dx, dy);
   }

   public boolean keyPressed(int key, int scancode, int modifiers) {
      return super.method_25404(key, scancode, modifiers);
   }

   public boolean typed(char character, int modifiers) {
      return super.method_25400(character, modifiers);
   }

   @Override
   public final boolean method_25402(double x, double y, int button) {
      return this.clicked(x, y, button);
   }

   @Override
   public final boolean method_25406(double x, double y, int button) {
      return this.released(x, y, button);
   }

   @Override
   public final boolean method_25403(double x, double y, int button, double dx, double dy) {
      return this.dragged(x, y, button, dx, dy);
   }

   @Override
   public final boolean method_25404(int key, int scancode, int modifiers) {
      return this.keyPressed(key, scancode, modifiers);
   }

   @Override
   public final boolean method_25400(char character, int modifiers) {
      return this.typed(character, modifiers);
   }
}
