package dev.lvstrng.FrTlean.module;

import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.EventManager;
import dev.lvstrng.FrTlean.module.setting.KeybindSetting;
import dev.lvstrng.FrTlean.module.setting.Setting;
import dev.lvstrng.FrTlean.utils.ClientKeyGuard;
import dev.lvstrng.FrTlean.utils.CtrlHold;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.class_310;

public abstract class Module implements Serializable {
   private final List<Setting<?>> settings = new ArrayList<>();
   public final EventManager eventManager;
   protected class_310 mc;
   private CharSequence name;
   private CharSequence description;
   private boolean enabled;
   private int key;
   private Category category;

   public Module(CharSequence name, CharSequence description, int key, Category category) {
      this.eventManager = FrTlean.INSTANCE.eventManager;
      this.mc = class_310.method_1551();
      this.name = name;
      this.description = description;
      this.enabled = false;
      this.key = key;
      this.category = category;
   }

   public void toggle() {
      if (ClientKeyGuard.isDisabled()) {
         this.enabled = false;
      } else {
         this.enabled = !this.enabled;
         if (this.enabled) {
            this.onEnable();
         } else {
            this.onDisable();
         }
      }
   }

   public CharSequence getName() {
      return this.name;
   }

   public boolean isEnabled() {
      if (ClientKeyGuard.isDisabled()) {
         this.enabled = false;
         return false;
      } else {
         return this.enabled;
      }
   }

   public CharSequence getDescription() {
      return this.description;
   }

   public int getKey() {
      return this.key;
   }

   public Category getCategory() {
      return this.category;
   }

   public void setCategory(Category category) {
      this.category = category;
   }

   public void setName(CharSequence name) {
      this.name = name;
   }

   public void setDescription(CharSequence description) {
      this.description = description;
   }

   public void setKey(int key) {
      this.key = key;
   }

   public List<Setting<?>> getSettings() {
      return this.settings;
   }

   public void onEnable() {
   }

   public void onDisable() {
   }

   /** The Stop Key went down: drop what is half done. No events come until it is up again. */
   public void onHold() {
   }

   /** Every setting back to how it came, the key that turns it on too. Whether it is on stays. */
   public final void resetConfig() {
      for (Setting<?> setting : this.settings) {
         // The Stop Key belongs to all combat modules at once.
         if (setting != CtrlHold.KEY) {
            setting.reset();
            if (setting instanceof KeybindSetting bind && bind.isModuleKey()) {
               this.key = bind.getKey();
            }
         }
      }
   }

   public void addSetting(Setting<?> setting) {
      this.settings.add(setting);
   }

   public void addSettings(Setting<?>... settings) {
      this.settings.addAll(Arrays.asList(settings));
   }

   public void setEnabled(boolean enabled) {
      if (ClientKeyGuard.isDisabled()) {
         this.enabled = false;
      } else {
         this.enabled = enabled;
         if (enabled) {
            this.onEnable();
         } else {
            this.onDisable();
         }
      }
   }

   public void setEnabledStatus(boolean enabled) {
      if (ClientKeyGuard.isDisabled()) {
         this.enabled = false;
      } else {
         this.enabled = enabled;
      }
   }
}
