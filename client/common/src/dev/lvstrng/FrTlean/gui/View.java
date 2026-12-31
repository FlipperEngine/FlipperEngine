package dev.lvstrng.FrTlean.gui;

import dev.lvstrng.FrTlean.module.Module;
import java.util.List;
import net.minecraft.class_332;

/** A shape of the whole menu that always has a section open and needs no ring to come from. */
interface View {
   /** @param pane how far the settings of the shown module are open; opening and turned go from 0 to 1 after the menu and after a section opened */
   void draw(class_332 context, List<Module> modules, Module shown, float pane, float opening, float turned, float alpha);

   /** @return whether the wheel moves the settings here, and not the modules */
   boolean overSettings();

   /** Brings a module the keyboard went to into sight. */
   void reveal(int at);

   /** The module under the mouse where it has no button of its own. */
   default Module under(List<Module> modules) {
      return null;
   }

   /** The menu comes onto the screen. */
   default void begin() {
   }

   /** A section was chosen elsewhere. */
   default void enter() {
   }

   default void toggled(Module module) {
   }

   /** @return whether there was a step to go back inside of it */
   default boolean back() {
      return false;
   }

   /** @return whether it used the key */
   default boolean key(int key) {
      return false;
   }
}
