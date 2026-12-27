package dev.lvstrng.FrTlean.module.setting;

public abstract class Setting<T extends Setting<T>> {
   private CharSequence name;
   public CharSequence description;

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

   /** Back to the value it had when the client started. */
   public void reset() {
   }

   public T setDescription(CharSequence desc) {
      this.description = desc;
      return (T)this;
   }
}
