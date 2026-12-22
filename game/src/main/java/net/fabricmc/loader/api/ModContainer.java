package net.fabricmc.loader.api;
import java.nio.file.Path;
import java.util.*;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.ModOrigin;
public interface ModContainer {
   ModMetadata getMetadata();
   List<Path> getRootPaths();
   default Optional<Path> findPath(String file) { return Optional.empty(); }
   ModOrigin getOrigin();
   Optional<ModContainer> getContainingMod();
   Collection<ModContainer> getContainedMods();
   @Deprecated default Path getRootPath() { List<Path> p = getRootPaths(); return p.isEmpty() ? null : p.get(0); }
   @Deprecated default Path getPath(String file) { return findPath(file).orElse(null); }
}
