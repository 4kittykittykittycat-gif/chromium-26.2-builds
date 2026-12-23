package net.lax1dude.eaglercraft.v1_8.internal.teavm;

import java.util.ArrayList;
import java.util.List;

import net.lax1dude.eaglercraft.v1_8.internal.IEaglerFilesystem;
import net.lax1dude.eaglercraft.v1_8.internal.PlatformRuntime;
import net.lax1dude.eaglercraft.v1_8.internal.VFSFilenameIterator;
import net.lax1dude.eaglercraft.v1_8.internal.buffer.ByteBuffer;

/**
 * Eaglercraft Online: the game folder as one tree, but everything under resourcepacks/ lives in the resource pack
 * database and the rest in the worlds database.
 */
public class RoutedFilesystem implements IEaglerFilesystem {

	private static final String PACKS = "resourcepacks";

	private final IEaglerFilesystem game;
	private final IEaglerFilesystem packs;

	public RoutedFilesystem(IEaglerFilesystem game, IEaglerFilesystem packs) {
		this.game = game;
		this.packs = packs;
	}

	private static boolean isPack(String path) {
		int start = path.startsWith("/") ? 1 : 0;
		return path.startsWith(PACKS, start)
				&& (path.length() == start + PACKS.length() || path.charAt(start + PACKS.length()) == '/');
	}

	private IEaglerFilesystem of(String path) {
		return isPack(path) ? packs : game;
	}

	private static boolean isRoot(String path) {
		return path.isEmpty() || "/".equals(path);
	}

	@Override
	public String getFilesystemName() {
		return game.getFilesystemName();
	}

	@Override
	public String getInternalDBName() {
		return game.getInternalDBName();
	}

	@Override
	public boolean isRamdisk() {
		return game.isRamdisk();
	}

	@Override
	public boolean eaglerDelete(String pathName) {
		return of(pathName).eaglerDelete(pathName);
	}

	@Override
	public ByteBuffer eaglerRead(String pathName) {
		return of(pathName).eaglerRead(pathName);
	}

	@Override
	public void eaglerWrite(String pathName, ByteBuffer data) {
		of(pathName).eaglerWrite(pathName, data);
	}

	@Override
	public void eaglerWriteBatch(String[] pathNames, ByteBuffer[] data) {
		for (int side = 0; side < 2; ++side) {
			List<String> paths = new ArrayList<>();
			List<ByteBuffer> buffers = new ArrayList<>();
			for (int i = 0; i < pathNames.length; ++i) {
				if (isPack(pathNames[i]) == (side == 0)) {
					paths.add(pathNames[i]);
					buffers.add(data[i]);
				}
			}
			if (!paths.isEmpty()) {
				(side == 0 ? packs : game).eaglerWriteBatch(paths.toArray(new String[0]), buffers.toArray(new ByteBuffer[0]));
			}
		}
	}

	@Override
	public void eaglerDeleteBatch(String[] pathNames) {
		for (int side = 0; side < 2; ++side) {
			List<String> paths = new ArrayList<>();
			for (String path : pathNames) {
				if (isPack(path) == (side == 0)) {
					paths.add(path);
				}
			}
			if (!paths.isEmpty()) {
				(side == 0 ? packs : game).eaglerDeleteBatch(paths.toArray(new String[0]));
			}
		}
	}

	@Override
	public void eaglerDeleteRecursive(String pathName) {
		of(pathName).eaglerDeleteRecursive(pathName);
	}

	@Override
	public boolean eaglerExists(String pathName) {
		return of(pathName).eaglerExists(pathName);
	}

	@Override
	public boolean eaglerMove(String pathNameOld, String pathNameNew) {
		if (isPack(pathNameOld) == isPack(pathNameNew)) {
			return of(pathNameOld).eaglerMove(pathNameOld, pathNameNew);
		}
		return eaglerCopy(pathNameOld, pathNameNew) >= 0 && eaglerDelete(pathNameOld);
	}

	@Override
	public int eaglerCopy(String pathNameOld, String pathNameNew) {
		if (isPack(pathNameOld) == isPack(pathNameNew)) {
			return of(pathNameOld).eaglerCopy(pathNameOld, pathNameNew);
		}
		ByteBuffer data = eaglerExists(pathNameOld) ? eaglerRead(pathNameOld) : null;
		if (data == null) {
			return -1;
		}
		try {
			int size = data.remaining();
			eaglerWrite(pathNameNew, data);
			return size;
		} finally {
			PlatformRuntime.freeByteBuffer(data);
		}
	}

	@Override
	public int eaglerSize(String pathName) {
		return of(pathName).eaglerSize(pathName);
	}

	@Override
	public void eaglerIterate(String pathName, VFSFilenameIterator itr, boolean recursive) {
		of(pathName).eaglerIterate(pathName, itr, recursive);
		if (isRoot(pathName)) {
			packs.eaglerIterate(pathName, itr, recursive);
		}
	}

	@Override
	public void eaglerIterateChildren(String pathName, VFSFilenameIterator itr) {
		of(pathName).eaglerIterateChildren(pathName, itr);
		if (isRoot(pathName)) {
			packs.eaglerIterateChildren(pathName, itr);
		}
	}

	@Override
	public long eaglerGetRevision(String pathName) {
		return of(pathName).eaglerGetRevision(pathName);
	}

	@Override
	public void closeHandle() {
		game.closeHandle();
		packs.closeHandle();
	}

}
