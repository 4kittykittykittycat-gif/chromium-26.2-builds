package net.lax1dude.eaglercraft.v1_8.minecraft;

import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.PackResources;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.VanillaPackResources;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.ResourceMetadata;

/**
 * The built-in "vanilla" pack served from the in-RAM EPK
 * asset map instead of classpath paths (TeaVM bundles no classpath resources, so
 * the .mcassetsroot probe in VanillaPackResourcesBuilder finds nothing on web).
 *
 * The map is the PlatformAssets store (assets.epk decompressed at boot): keys are
 * paths relative to game/src/main/resources with NO leading slash, e.g.
 * "assets/minecraft/textures/gui/title/minecraft.png", "pack.png", "version.json".
 * Subclasses VanillaPackResources (empty path lists) so ClientPackSource /
 * BuiltInPackSource keep their exact types; getMetadataSection is inherited (no
 * pack.mcmeta in the tree -> built-in metadata fallback, same as desktop).
 */
public class EaglerEPKPackResources implements PackResources {

	private final Map<String, byte[]> assets;
	private final PackLocationInfo location;
	private final ResourceMetadata builtInMetadata;
	private final Set<String> namespaces;
	private ResourceMetadata resourceMetadata;

	/** Eagler 26.4: VanillaPackResources is now a wrapper around a full pack plus layers. */
	public static VanillaPackResources createVanilla(final PackLocationInfo location, final ResourceMetadata metadata,
			final Set<String> namespaces, final Map<String, byte[]> assets) {
		EaglerEPKPackResources pack = new EaglerEPKPackResources(location, metadata, namespaces, assets);
		return new VanillaPackResources(pack, List.of(pack));
	}

	/**
	 * Retain the pack's built-in namespaces and expose any additional namespaces
	 * present below the selected EPK root (assets/ or data/).
	 */
	public static Set<String> discoverNamespaces(final PackType type, final Set<String> builtInNamespaces,
			final Map<String, byte[]> assets) {
		Set<String> namespaces = new HashSet<>(builtInNamespaces);
		String root = type.getDirectory() + "/";
		for (String key : assets.keySet()) {
			if (key.startsWith(root)) {
				int namespaceEnd = key.indexOf('/', root.length());
				if (namespaceEnd > root.length()) {
					String namespace = key.substring(root.length(), namespaceEnd);
					if (Identifier.tryBuild(namespace, "namespace_probe") != null) {
						namespaces.add(namespace);
					}
				}
			}
		}
		return Set.copyOf(namespaces);
	}

	public EaglerEPKPackResources(final PackLocationInfo location, final ResourceMetadata metadata, final Set<String> namespaces,
			final Map<String, byte[]> assets) {
		this.location = location;
		this.builtInMetadata = metadata;
		this.namespaces = namespaces;
		this.assets = assets;
	}

	/**
	 * Eaglercraft Online: the packs inside the game's own files (the experiments). root is like
	 * "data/minecraft/datapacks/"; each folder below it with a pack.mcmeta is one pack.
	 */
	public static void discoverBundled(final String root, final Map<String, byte[]> assets,
			final java.util.function.BiConsumer<String, net.minecraft.server.packs.repository.Pack.ResourcesSupplier> out) {
		for (String key : assets.keySet()) {
			if (!key.startsWith(root) || !key.endsWith("/pack.mcmeta")) {
				continue;
			}
			final String id = key.substring(root.length(), key.length() - "/pack.mcmeta".length());
			if (id.isEmpty() || id.indexOf('/') >= 0) {
				continue;
			}
			final String prefix = root + id + "/";
			final Map<String, byte[]> files = new java.util.HashMap<>();
			for (Map.Entry<String, byte[]> entry : assets.entrySet()) {
				if (entry.getKey().startsWith(prefix)) {
					files.put(entry.getKey().substring(prefix.length()), entry.getValue());
				}
			}
			out.accept(id, new net.minecraft.server.packs.repository.Pack.ResourcesSupplier() {
				private EaglerEPKPackResources open(final PackLocationInfo location) {
					Set<String> namespaces = new HashSet<>(discoverNamespaces(PackType.SERVER_DATA, Set.of(), files));
					namespaces.addAll(discoverNamespaces(PackType.CLIENT_RESOURCES, Set.of(), files));
					return new EaglerEPKPackResources(location, null, namespaces, files);
				}

				@Override
				public net.minecraft.server.packs.PackMetadataResources openMetadata(final PackLocationInfo location) {
					return this.open(location);
				}

				@Override
				public java.util.stream.Stream<PackResources> openResources(final PackLocationInfo location,
						final net.minecraft.server.packs.repository.Pack.Metadata metadata) {
					return java.util.stream.Stream.of(this.open(location));
				}
			});
		}
	}

	private IoSupplier<InputStream> supplierFor(final String key) {
		final byte[] data = this.assets.get(key);
		if (data == null) {
			return null;
		}
		return () -> new ByteArrayInputStream(data);
	}

	@Override
	public IoSupplier<InputStream> getRootResource(final String... path) {
		return this.supplierFor(String.join("/", path));
	}

	@Override
	public IoSupplier<InputStream> getResource(final PackType type, final Identifier location) {
		return this.supplierFor(type.getDirectory() + "/" + location.getNamespace() + "/" + location.getPath());
	}

	@Override
	public void listResources(final PackType type, final String namespace, final String directory, final PackResources.ResourceOutput output) {
		String nsPrefix = type.getDirectory() + "/" + namespace + "/";
		String prefix = directory.isEmpty() ? nsPrefix : nsPrefix + directory + "/";
		for (Map.Entry<String, byte[]> entry : this.assets.entrySet()) {
			String key = entry.getKey();
			if (key.startsWith(prefix)) {
				String path = key.substring(nsPrefix.length());
				Identifier id = Identifier.tryBuild(namespace, path);
				if (id != null) {
					final byte[] data = entry.getValue();
					output.accept(id, () -> new ByteArrayInputStream(data));
				}
			}
		}
	}

	@Override
	public Set<String> getNamespaces(final PackType type) {
		return this.namespaces;
	}

	@Override
	public PackLocationInfo location() {
		return this.location;
	}

	@Override
	public <T> T getMetadataSection(final MetadataSectionType<T> type) throws java.io.IOException {
		// Eaglercraft Online: the game's own data first. The file still has 26.2's pack number, which made Default red.
		T own = this.builtInMetadata == null ? null : this.builtInMetadata.getSection(type).orElse(null);
		if (own != null) {
			return own;
		}
		if (this.resourceMetadata == null) {
			IoSupplier<InputStream> meta = this.getRootResource("pack.mcmeta");
			if (meta == null) {
				this.resourceMetadata = this.builtInMetadata;
			} else {
				try (InputStream in = meta.get()) {
					this.resourceMetadata = ResourceMetadata.fromJsonStream(in);
				}
			}
		}
		return this.resourceMetadata == null ? null : this.resourceMetadata.getSection(type).orElse(null);
	}

	@Override
	public void close() {
	}
}
