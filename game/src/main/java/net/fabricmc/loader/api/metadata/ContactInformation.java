package net.fabricmc.loader.api.metadata;
import java.util.*;
public interface ContactInformation {
   ContactInformation EMPTY = new ContactInformation() {
      public Optional<String> get(String key) { return Optional.empty(); }
      public Map<String, String> asMap() { return Collections.emptyMap(); }
   };
   Optional<String> get(String key);
   Map<String, String> asMap();
}
