package chromium.fabric;

import com.google.gson.*;
import java.util.*;
import net.fabricmc.loader.api.metadata.CustomValue;

/** CustomValue view over a Gson element (fabric.mod.json "custom" section). */
class JsonCustomValue implements CustomValue {
   final JsonElement e;
   JsonCustomValue(JsonElement e) { this.e = e == null ? JsonNull.INSTANCE : e; }

   static CustomValue wrap(JsonElement e) {
      if (e == null) return null;
      if (e.isJsonObject()) return new Obj(e);
      if (e.isJsonArray()) return new Arr(e);
      return new JsonCustomValue(e);
   }

   @Override public CvType getType() {
      if (e.isJsonObject()) return CvType.OBJECT;
      if (e.isJsonArray()) return CvType.ARRAY;
      if (e.isJsonNull()) return CvType.NULL;
      JsonPrimitive p = e.getAsJsonPrimitive();
      return p.isBoolean() ? CvType.BOOLEAN : p.isNumber() ? CvType.NUMBER : CvType.STRING;
   }
   @Override public CvObject getAsObject() { throw new ClassCastException("not an object"); }
   @Override public CvArray getAsArray() { throw new ClassCastException("not an array"); }
   @Override public String getAsString() { return e.getAsString(); }
   @Override public Number getAsNumber() { return e.getAsNumber(); }
   @Override public boolean getAsBoolean() { return e.getAsBoolean(); }

   static final class Obj extends JsonCustomValue implements CustomValue.CvObject {
      Obj(JsonElement e) { super(e); }
      @Override public CvObject getAsObject() { return this; }
      @Override public int size() { return e.getAsJsonObject().size(); }
      @Override public boolean containsKey(String key) { return e.getAsJsonObject().has(key); }
      @Override public CustomValue get(String key) { return wrap(e.getAsJsonObject().get(key)); }
      @Override public Iterator<Map.Entry<String, CustomValue>> iterator() {
         Map<String, CustomValue> out = new LinkedHashMap<>();
         for (Map.Entry<String, JsonElement> en : e.getAsJsonObject().entrySet()) out.put(en.getKey(), wrap(en.getValue()));
         return out.entrySet().iterator();
      }
   }

   static final class Arr extends JsonCustomValue implements CustomValue.CvArray {
      Arr(JsonElement e) { super(e); }
      @Override public CvArray getAsArray() { return this; }
      @Override public int size() { return e.getAsJsonArray().size(); }
      @Override public CustomValue get(int index) { return wrap(e.getAsJsonArray().get(index)); }
      @Override public Iterator<CustomValue> iterator() {
         List<CustomValue> out = new ArrayList<>();
         for (JsonElement x : e.getAsJsonArray()) out.add(wrap(x));
         return out.iterator();
      }
   }
}
