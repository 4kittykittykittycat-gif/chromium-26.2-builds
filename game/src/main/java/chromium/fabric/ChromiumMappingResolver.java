package chromium.fabric;

import java.util.Collection;
import java.util.List;
import net.fabricmc.loader.api.MappingResolver;

/**
 * Chromium Client runs Minecraft with its real names (26.x ships unobfuscated), so every Fabric
 * namespace maps to the same names.
 */
public final class ChromiumMappingResolver implements MappingResolver {
   public static final ChromiumMappingResolver INSTANCE = new ChromiumMappingResolver();

   private ChromiumMappingResolver() {
   }

   @Override public Collection<String> getNamespaces() { return List.of("named", "intermediary", "official"); }
   @Override public String getCurrentRuntimeNamespace() { return "named"; }
   @Override public String mapClassName(String namespace, String className) { return className; }
   @Override public String unmapClassName(String targetNamespace, String className) { return className; }
   @Override public String mapFieldName(String namespace, String owner, String name, String descriptor) { return name; }
   @Override public String mapMethodName(String namespace, String owner, String name, String descriptor) { return name; }
}
