package net.fabricmc.loader.api;
import java.nio.file.Path;
import java.util.*;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
/** Chromium Client stand-in for Fabric Loader: mods are baked into the client at build time. */
public interface FabricLoader {
   static FabricLoader getInstance() { return chromium.fabric.ChromiumFabric.LOADER; }
   <T> List<T> getEntrypoints(String key, Class<T> type);
   <T> List<EntrypointContainer<T>> getEntrypointContainers(String key, Class<T> type);
   ObjectShare getObjectShare();
   Optional<ModContainer> getModContainer(String id);
   Collection<ModContainer> getAllMods();
   boolean isModLoaded(String id);
   boolean isDevelopmentEnvironment();
   EnvType getEnvironmentType();
   Object getGameInstance();
   Path getGameDir();
   Path getConfigDir();
   @Deprecated default java.io.File getGameDirectory() { return getGameDir().toFile(); }
   @Deprecated default java.io.File getConfigDirectory() { return getConfigDir().toFile(); }
   String[] getLaunchArguments(boolean sanitize);
   /** Chromium Client: the game runs with its real (named) class names, so mapping is the identity. */
   default MappingResolver getMappingResolver() { return chromium.fabric.ChromiumMappingResolver.INSTANCE; }
}
