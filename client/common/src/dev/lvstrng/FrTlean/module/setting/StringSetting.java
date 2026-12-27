package dev.lvstrng.FrTlean.module.setting;

public class StringSetting extends Setting<StringSetting> {
   public String value;
   private final String first;

   public StringSetting(CharSequence name, String defaultValue) {
      super(name);
      this.value = defaultValue;
      this.first = defaultValue;
   }

   @Override
   public void reset() {
      this.value = this.first;
   }

   public void setValue(String value) {
      this.value = value;
   }

   public String getValue() {
      return this.value;
   }
}
