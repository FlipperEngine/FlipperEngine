package flipperv2.rt;

import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_11910;
import net.minecraft.class_2561;
import net.minecraft.class_437;

/** A screen whose input methods look the same on every Minecraft version. This copy is for 1.21.11. */
public abstract class BaseScreen extends class_437 {
   protected BaseScreen(class_2561 title) {
      super(title);
   }

   private static class_11909 event(double x, double y, int button) {
      return new class_11909(x, y, new class_11910(button, 0));
   }

   public boolean clicked(double x, double y, int button) {
      return super.method_25402(event(x, y, button), false);
   }

   public boolean released(double x, double y, int button) {
      return super.method_25406(event(x, y, button));
   }

   public boolean dragged(double x, double y, int button, double dx, double dy) {
      return super.method_25403(event(x, y, button), dx, dy);
   }

   public boolean keyPressed(int key, int scancode, int modifiers) {
      return super.method_25404(new class_11908(key, scancode, modifiers));
   }

   public boolean typed(char character, int modifiers) {
      return super.method_25400(new class_11905(character, modifiers));
   }

   @Override
   public final boolean method_25402(class_11909 click, boolean doubled) {
      return this.clicked(click.comp_4798(), click.comp_4799(), click.method_74245());
   }

   @Override
   public final boolean method_25406(class_11909 click) {
      return this.released(click.comp_4798(), click.comp_4799(), click.method_74245());
   }

   @Override
   public final boolean method_25403(class_11909 click, double dx, double dy) {
      return this.dragged(click.comp_4798(), click.comp_4799(), click.method_74245(), dx, dy);
   }

   @Override
   public final boolean method_25404(class_11908 input) {
      return this.keyPressed(input.comp_4795(), input.comp_4796(), input.comp_4797());
   }

   @Override
   public final boolean method_25400(class_11905 input) {
      return Character.isBmpCodePoint(input.comp_4793()) && this.typed((char)input.comp_4793(), input.comp_4794());
   }
}
