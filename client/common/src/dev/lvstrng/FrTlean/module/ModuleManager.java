package dev.lvstrng.FrTlean.module;

import dev.lvstrng.FrTlean.module.modules.client.AnimationPreview;
import dev.lvstrng.FrTlean.module.modules.client.DiscordPresence;
import dev.lvstrng.FrTlean.module.modules.client.EyeScreen;
import dev.lvstrng.FrTlean.module.modules.client.FpsBoost;
import dev.lvstrng.FrTlean.FrTlean;
import dev.lvstrng.FrTlean.event.events.ButtonListener;
import dev.lvstrng.FrTlean.event.events.PacketSendListener;
import dev.lvstrng.FrTlean.module.modules.client.ClickGUI;
import dev.lvstrng.FrTlean.module.modules.client.ConfigShare;
import dev.lvstrng.FrTlean.module.modules.client.Friends;
import dev.lvstrng.FrTlean.module.modules.client.MenuPreview;
import dev.lvstrng.FrTlean.module.modules.client.SelfDestruct;
import dev.lvstrng.FrTlean.module.modules.client.SlideDown;
import dev.lvstrng.FrTlean.module.modules.client.Theme;
import dev.lvstrng.FrTlean.module.modules.combat.AimAssist;
import dev.lvstrng.FrTlean.module.modules.combat.AnchorMacro;
import dev.lvstrng.FrTlean.module.modules.combat.AutoCrystal;
import dev.lvstrng.FrTlean.module.modules.combat.AutoHitCrystal;
import dev.lvstrng.FrTlean.module.modules.combat.AutoInventoryTotem;
import dev.lvstrng.FrTlean.module.modules.combat.DoubleAnchor;
import dev.lvstrng.FrTlean.module.modules.combat.SafeAnchor;
import dev.lvstrng.FrTlean.module.modules.combat.ShieldDisabler;
import dev.lvstrng.FrTlean.module.modules.combat.TriggerBot;
import dev.lvstrng.FrTlean.module.modules.cosmetics.Cosmetic;
import dev.lvstrng.FrTlean.module.modules.cosmetics.KillEffect;
import dev.lvstrng.FrTlean.module.modules.misc.AutoXP;
import dev.lvstrng.FrTlean.module.modules.misc.KeyPearl;
import dev.lvstrng.FrTlean.module.modules.misc.Lost;
import dev.lvstrng.FrTlean.module.modules.misc.PanicKey;
import dev.lvstrng.FrTlean.module.modules.misc.Prevent;
import dev.lvstrng.FrTlean.module.modules.misc.Sprint;
import dev.lvstrng.FrTlean.module.modules.render.PlayerESP;
import dev.lvstrng.FrTlean.module.modules.spear.LungeSwap;
import dev.lvstrng.FrTlean.module.modules.spear.PearlCatch;
import dev.lvstrng.FrTlean.module.modules.spear.SpearAim;
import dev.lvstrng.FrTlean.module.modules.spear.StunSlam;
import dev.lvstrng.FrTlean.module.modules.sword.AutoElytra;
import dev.lvstrng.FrTlean.module.modules.sword.AxeKey;
import dev.lvstrng.FrTlean.module.modules.sword.BucketKey;
import dev.lvstrng.FrTlean.module.modules.sword.SwordAimAssist;
import dev.lvstrng.FrTlean.module.modules.sword.WebAssist;
import dev.lvstrng.FrTlean.module.modules.sword.SwordAutoJumpReset;
import dev.lvstrng.FrTlean.module.modules.sword.SwordAutoWTap;
import dev.lvstrng.FrTlean.module.modules.sword.SwordBot;
import dev.lvstrng.FrTlean.module.modules.sword.SwordTriggerBot;
import dev.lvstrng.FrTlean.module.modules.vfx.Cape;
import dev.lvstrng.FrTlean.module.modules.vfx.Effect;
import dev.lvstrng.FrTlean.module.modules.vfx.Fullbright;
import dev.lvstrng.FrTlean.module.modules.vfx.Keystrokes;
import dev.lvstrng.FrTlean.module.modules.render.SwingAnimation;
import dev.lvstrng.FrTlean.module.modules.vfx.Light;
import dev.lvstrng.FrTlean.module.modules.vfx.Skies;
import dev.lvstrng.FrTlean.module.modules.vfx.SoundHud;
import dev.lvstrng.FrTlean.module.setting.ActionSetting;
import dev.lvstrng.FrTlean.module.setting.ButtonSetting;
import dev.lvstrng.FrTlean.module.setting.KeybindSetting;
import dev.lvstrng.FrTlean.utils.ClientKeyGuard;
import dev.lvstrng.FrTlean.utils.CommandManager;
import dev.lvstrng.FrTlean.utils.CtrlHold;
import dev.lvstrng.FrTlean.utils.EncryptedString;
import dev.lvstrng.FrTlean.utils.Fight;
import dev.lvstrng.FrTlean.utils.Press;
import dev.lvstrng.FrTlean.utils.SlotGuard;
import flipperv2.rt.Mc;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ModuleManager implements ButtonListener {
   private final List<Module> modules = new ArrayList<>();
   private final List<Module> slots = new ArrayList<>();
   /** What each class was found as. Modules ask for each other many times in one frame. */
   private final Map<Class<?>, Module> found = new ConcurrentHashMap<>();

   public ModuleManager() {
      this.addModules();
      FrTlean.INSTANCE.getEventManager().add(PacketSendListener.class, new CommandManager());
      this.addKeybinds();
   }

   public void addModules() {
      this.add(new AimAssist());
      this.add(new AnchorMacro());
      this.add(new AutoCrystal());
      this.add(new AutoHitCrystal());
      this.add(new AutoInventoryTotem());
      this.add(new TriggerBot());
      this.gap(1);
      this.add(new SafeAnchor());
      this.add(new ShieldDisabler());
      this.add(new Prevent());
      this.add(new AutoXP());
      this.add(new Lost());
      this.add(new KeyPearl());
      this.add(new PlayerESP());
      this.add(new ClickGUI());
      this.add(new Friends());
      this.add(new SelfDestruct());
      this.add(new ConfigShare());
      this.add(new SwordAimAssist());
      this.add(new SwordTriggerBot());
      this.add(new SwordAutoWTap());
      this.add(new SwordAutoJumpReset());
      this.gap(7);
      this.add(new KillEffect(KillEffect.Kind.WASHING_MACHINE, "Washing Machine", "A washing machine pops up, sucks him in, washes him and vanishes"));
      this.add(new KillEffect(KillEffect.Kind.LIMB_BURST, "Limb Burst", "His head, arms and legs pop off and bounce around, cartoon style"));
      this.add(new KillEffect(KillEffect.Kind.LIGHTNING, "Lightning Strike", "A storm cloud strikes him three times; he burns black and crumbles to ash"));
      this.add(
         new KillEffect(KillEffect.Kind.ROCKET, "Rocket Launch", "A rocket rises under him, rumbles, launches him into the sky and bursts into fireworks")
      );
      this.add(new KillEffect(KillEffect.Kind.BLACK_HOLE, "Black Hole", "A black hole opens above him and pulls him in, stretching, then closes with a flash"));
      this.add(new KillEffect(KillEffect.Kind.ICE_SHATTER, "Ice Shatter", "He freezes inside a block of ice that cracks and shatters into shards"));
      this.add(new KillEffect(KillEffect.Kind.BALLOONS, "Balloon Escape", "Balloons carry him up into the sky, then pop one by one into confetti"));
      this.add(new KillEffect(KillEffect.Kind.GRAVE, "Grave Rise", "A tombstone rises, he sinks into his grave and his little ghost floats away"));
      this.add(new KillEffect(KillEffect.Kind.ANVIL, "Anvil Drop", "A giant anvil falls and squashes him flat, cartoon style, dizzy stars included"));
      this.gap(2);
      // PlayerShare was here.
      this.gap(1);
      this.add(new SwordBot());
      this.add(new PanicKey());
      this.add(new EyeScreen());
      this.add(new FpsBoost());
      this.add(new DiscordPresence());
      this.add(new MenuPreview());
      this.add(new AnimationPreview());

      for (Effect.Kind kind : Effect.Kind.values()) {
         this.add(new Effect(kind));
      }

      this.add(new Keystrokes());

      for (Light.Kind kind : Light.Kind.values()) {
         if (kind.ordinal() < Light.Kind.WINGS.ordinal()) {
            this.add(new Light(kind));
         }
      }

      this.add(new Fullbright());
      this.add(new Cape());
      this.add(new Cosmetic("Doll", "You are a porcelain doll in a pale frilled dress, with her own walk, long hair and a hand for what you hold"));
      this.add(new SoundHud());
      this.add(new DoubleAnchor());
      this.add(new Theme());
      this.add(new BucketKey(BucketKey.Kind.WATER));
      this.add(new BucketKey(BucketKey.Kind.LAVA));
      this.add(new WebAssist());
      this.add(new AutoElytra());
      this.add(new AxeKey());
      this.add(new StunSlam());
      this.add(new PearlCatch());
      if (Mc.hasSpears()) {
         this.add(new LungeSwap());
      }

      for (Light.Kind kind : Light.Kind.values()) {
         if (kind.ordinal() >= Light.Kind.WINGS.ordinal() && kind.ordinal() < Light.Kind.BUBBLES.ordinal()) {
            if (Skies.has(kind)) {
               // They are parts of Sky now.
               this.gap(1);
            } else {
               this.add(new Light(kind));
            }
         }
      }

      this.add(new SwingAnimation());
      this.add(new Sprint());
      this.add(new Light(Light.Kind.BUBBLES));
      this.add(new Light(Light.Kind.TOTEM));
      this.add(new Skies());
      this.add(new SpearAim());
      this.add(new SlideDown());
   }

   public List<Module> getModules() {
      return this.modules;
   }

   public void addKeybinds() {
      FrTlean.INSTANCE.getEventManager().add(ButtonListener.class, this);

      for (Module var2 : this.modules) {
         // Theme has a page with a button of its own, and Config Share has nothing to set.
         boolean config = !(var2 instanceof Theme || var2 instanceof ConfigShare) && var2.getSettings().stream().anyMatch(setting -> !(setting instanceof ButtonSetting));
         if (CtrlHold.covers(var2)) {
            var2.addSetting(CtrlHold.KEY);
         }

         var2.addSetting(new KeybindSetting(EncryptedString.of("Keybind"), var2.getKey(), true).setDescription(EncryptedString.of("The key that turns this on and off")));
         if (config) {
            var2.addSetting(new ActionSetting(EncryptedString.of("Reset Config"), var2::resetConfig).setDescription(EncryptedString.of("Every setting of this module back to how it came, also its key")));
         }
      }
   }

   public <T extends Module> T getModule(Class<T> var1) {
      Module known = this.found.get(var1);
      if (known == null) {
         for (Module module : this.modules) {
            if (var1.isInstance(module)) {
               this.found.put(var1, module);
               known = module;
               break;
            }
         }
      }

      return (T)known;
   }

   public void add(Module var1) {
      this.modules.add(var1);
      this.slots.add(var1);
   }

   private void gap(int var1) {
      for (int var2 = 0; var2 < var1; var2++) {
         this.slots.add(null);
      }
   }

   public int slotOf(Module var1) {
      return this.slots.indexOf(var1);
   }

   @Override
   public void onButtonPress(ButtonListener.ButtonEvent var1) {
      if (!Press.synthetic && !ClientKeyGuard.isDisabled()) {
         if (var1.action == 1) {
            SlotGuard.onPress(var1.button);
            Fight.onPress(var1.button);
         }

         if (!SelfDestruct.destruct && var1.action == 1 && var1.button >= 0) {
            boolean var2 = FrTlean.mc != null && FrTlean.mc.field_1755 != null;
            this.modules
               .forEach(
                  var3 -> {
                     boolean var4 = PanicKey.hidden && var3 instanceof ClickGUI;
                     if (!(var3 instanceof SelfDestruct)
                        && !var4
                        && !(CtrlHold.held() && var3 instanceof KeyPearl)
                        && var3.getKey() == var1.button
                        && (!var2 || var3 instanceof ClickGUI || var3 instanceof PanicKey)) {
                        var3.toggle();
                        if (var3.isEnabled()) {
                           this.resolveClash(var3);
                        }
                     }
                  }
               );
         }
      }
   }

   public void resolveClash(Module var1) {
   }
}
