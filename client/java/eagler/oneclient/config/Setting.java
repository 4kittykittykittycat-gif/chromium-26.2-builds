package eagler.oneclient.config;

import java.util.function.Consumer;

/**
 * One configurable option of a module. The concrete kinds mirror the OneConfig annotations
 * OneClient's mods use (@Switch, @Slider, @Color, @Dropdown, @Keybind, @Text).
 */
public abstract class Setting {
   public final String id;
   public final String name;
   public final String description;
   private String moduleId = "";
   private Consumer<Setting> onChange;
   /** Not shown on the settings page (positions, favourites, internal flags). */
   public boolean hidden;
   /** Heading this option is listed under on the settings page ("" = none). */
   public String group = "";

   protected Setting(final String id, final String name, final String description) {
      this.id = id;
      this.name = name;
      this.description = description == null ? "" : description;
   }

   public void bind(final String moduleId) {
      this.moduleId = moduleId;
   }

   public String key() {
      return this.moduleId + "." + this.id;
   }

   public Setting onChange(final Consumer<Setting> listener) {
      this.onChange = listener;
      return this;
   }

   @SuppressWarnings("unchecked")
   public <T extends Setting> T hide() {
      this.hidden = true;
      return (T)this;
   }

   @SuppressWarnings("unchecked")
   public <T extends Setting> T in(final String group) {
      this.group = group;
      return (T)this;
   }

   protected void changed() {
      OCConfig.put(this.key(), this.serialize());
      if (this.onChange != null) {
         try {
            this.onChange.accept(this);
         } catch (Throwable t) {
            System.err.println("[OneClient] setting listener failed for " + this.key() + ": " + t);
         }
      }
   }

   public abstract String serialize();

   public abstract void deserialize(String value);

   public abstract void reset();

   public void load() {
      String stored = OCConfig.get(this.key());
      if (stored != null) {
         try {
            this.deserialize(stored);
         } catch (Throwable t) {
            this.resetSilently();
         }
      } else {
         this.resetSilently();
      }
   }

   /** Back to the default without writing it to the store (used when a profile has no value). */
   protected abstract void resetSilently();

   // ---------------------------------------------------------------- kinds

   public static final class Bool extends Setting {
      private boolean def;
      private boolean value;

      public Bool(final String id, final String name, final String description, final boolean def) {
         super(id, name, description);
         this.def = def;
         this.value = def;
      }

      public boolean get() {
         return this.value;
      }

      /** Changes the default (constructor-time only; nothing is stored). */
      public Bool defaultTo(final boolean v) {
         this.def = v;
         this.value = v;
         return this;
      }

      public void set(final boolean v) {
         if (this.value != v) {
            this.value = v;
            this.changed();
         }
      }

      public void toggle() {
         this.set(!this.value);
      }

      @Override
      public String serialize() {
         return this.value ? "true" : "false";
      }

      @Override
      public void deserialize(final String value) {
         this.value = "true".equals(value);
      }

      @Override
      public void reset() {
         this.value = this.def;
         this.changed();
      }

      @Override
      protected void resetSilently() {
         this.value = this.def;
      }
   }

   public static final class Slider extends Setting {
      public final double min;
      public final double max;
      public final double step;
      public final String unit;
      private final double def;
      private double value;

      public Slider(final String id, final String name, final String description, final double min, final double max, final double step, final double def, final String unit) {
         super(id, name, description);
         this.min = min;
         this.max = max;
         this.step = step;
         this.def = def;
         this.value = def;
         this.unit = unit == null ? "" : unit;
      }

      public double get() {
         return this.value;
      }

      public float getF() {
         return (float)this.value;
      }

      public int getI() {
         return (int)Math.round(this.value);
      }

      public void set(double v) {
         if (v < this.min) v = this.min;
         if (v > this.max) v = this.max;
         if (this.step > 0) v = this.min + Math.round((v - this.min) / this.step) * this.step;
         if (Math.abs(v - this.value) > 1.0E-9) {
            this.value = v;
            this.changed();
         }
      }

      /** 0..1 position of the knob. */
      public double fraction() {
         return this.max == this.min ? 0 : (this.value - this.min) / (this.max - this.min);
      }

      public void setFraction(final double f) {
         this.set(this.min + f * (this.max - this.min));
      }

      public String display() {
         String number;
         if (this.step >= 1.0) {
            number = Integer.toString((int)Math.round(this.value));
         } else {
            double r = Math.round(this.value * 100.0) / 100.0;
            number = Double.toString(r);
            if (number.endsWith(".0")) number = number.substring(0, number.length() - 2);
         }
         return number + this.unit;
      }

      @Override
      public String serialize() {
         return Double.toString(this.value);
      }

      @Override
      public void deserialize(final String value) {
         double v = Double.parseDouble(value);
         if (v < this.min) v = this.min;
         if (v > this.max) v = this.max;
         this.value = v;
      }

      @Override
      public void reset() {
         this.value = this.def;
         this.changed();
      }

      @Override
      protected void resetSilently() {
         this.value = this.def;
      }
   }

   public static final class Color extends Setting {
      private final int def;
      private int argb;

      public Color(final String id, final String name, final String description, final int defArgb) {
         super(id, name, description);
         this.def = defArgb;
         this.argb = defArgb;
      }

      public int get() {
         return this.argb;
      }

      public void set(final int argb) {
         if (this.argb != argb) {
            this.argb = argb;
            this.changed();
         }
      }

      public int channel(final int shift) {
         return this.argb >>> shift & 0xFF;
      }

      public void setChannel(final int shift, int v) {
         if (v < 0) v = 0;
         if (v > 255) v = 255;
         this.set(this.argb & ~(0xFF << shift) | v << shift);
      }

      @Override
      public String serialize() {
         return Integer.toHexString(this.argb);
      }

      @Override
      public void deserialize(final String value) {
         this.argb = (int)Long.parseLong(value, 16);
      }

      @Override
      public void reset() {
         this.argb = this.def;
         this.changed();
      }

      @Override
      protected void resetSilently() {
         this.argb = this.def;
      }
   }

   public static final class Choice extends Setting {
      public final String[] options;
      private final int def;
      private int index;

      public Choice(final String id, final String name, final String description, final int def, final String... options) {
         super(id, name, description);
         this.options = options;
         this.def = def;
         this.index = def;
      }

      public int get() {
         return this.index;
      }

      public String label() {
         return this.options[this.index];
      }

      public void set(int i) {
         int n = this.options.length;
         i = ((i % n) + n) % n;
         if (i != this.index) {
            this.index = i;
            this.changed();
         }
      }

      public void cycle(final int dir) {
         this.set(this.index + dir);
      }

      @Override
      public String serialize() {
         return Integer.toString(this.index);
      }

      @Override
      public void deserialize(final String value) {
         int i = Integer.parseInt(value);
         if (i >= 0 && i < this.options.length) this.index = i;
      }

      @Override
      public void reset() {
         this.index = this.def;
         this.changed();
      }

      @Override
      protected void resetSilently() {
         this.index = this.def;
      }
   }

   /** A keyboard key (GLFW key code), or -1 for unbound. */
   public static final class Key extends Setting {
      private final int def;
      private int code;
      /** Live state, driven by OneClientHooks.onKey. */
      public boolean down;

      public Key(final String id, final String name, final String description, final int def) {
         super(id, name, description);
         this.def = def;
         this.code = def;
      }

      public int get() {
         return this.code;
      }

      public void set(final int code) {
         if (this.code != code) {
            this.code = code;
            this.down = false;
            this.changed();
         }
      }

      @Override
      public String serialize() {
         return Integer.toString(this.code);
      }

      @Override
      public void deserialize(final String value) {
         this.code = Integer.parseInt(value);
      }

      @Override
      public void reset() {
         this.code = this.def;
         this.changed();
      }

      @Override
      protected void resetSilently() {
         this.code = this.def;
      }
   }

   public static final class Text extends Setting {
      private final String def;
      private String value;
      public final int maxLength;

      public Text(final String id, final String name, final String description, final String def, final int maxLength) {
         super(id, name, description);
         this.def = def;
         this.value = def;
         this.maxLength = maxLength;
      }

      public String get() {
         return this.value;
      }

      public void set(String v) {
         if (v == null) v = "";
         if (v.length() > this.maxLength) v = v.substring(0, this.maxLength);
         if (!v.equals(this.value)) {
            this.value = v;
            this.changed();
         }
      }

      @Override
      public String serialize() {
         return this.value;
      }

      @Override
      public void deserialize(final String value) {
         this.value = value;
      }

      @Override
      public void reset() {
         this.value = this.def;
         this.changed();
      }

      @Override
      protected void resetSilently() {
         this.value = this.def;
      }
   }
}
