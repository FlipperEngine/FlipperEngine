package dev.lvstrng.FrTlean.module.setting;

import java.util.function.BooleanSupplier;

public abstract class Setting<T extends Setting<T>> {
   private CharSequence name;
   public CharSequence description;
   private BooleanSupplier shown = () -> true;

   public Setting(CharSequence name) {
      this.name = name;
   }

   public void setName(CharSequence name) {
      this.name = name;
   }

   public CharSequence getName() {
      return this.name;
   }

   public CharSequence getDescription() {
      return this.description;
   }

   /** Whether the menu lists it right now. */
   public boolean isShown() {
      return this.shown.getAsBoolean();
   }

   public void shownWhile(BooleanSupplier shown) {
      this.shown = shown;
   }

   /** Back to the value it had when the client started. */
   public void reset() {
   }

   public T setDescription(CharSequence desc) {
      this.description = desc;
      return (T)this;
   }
}
