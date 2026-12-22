package com.mojang.renderpearl.backend.vulkan;

import com.mojang.renderpearl.api.device.BackendCreationException;
import com.mojang.renderpearl.api.device.GpuBackend;
import com.mojang.renderpearl.api.device.GpuDebugOptions;
import com.mojang.renderpearl.api.device.GpuDevice;

/**
 * Eagler 26.4 same-FQN shadow of the desktop Vulkan backend. platform-teavm precedes :game on the
 * TeaVM classpath, so this cuts the desktop backend (and its LWJGL natives) out of the browser
 * build. The web boot never selects it (EaglerHosted.webGpuBackendFactory short-circuits).
 */
public class VulkanBackend implements GpuBackend {
	@Override
	public String getName() {
		return "Vulkan";
	}

	@Override
	public void loadLibrary() throws BackendCreationException {
		throw new BackendCreationException("Vulkan backend is not supported in the browser", BackendCreationException.Reason.VULKAN_LOADER_MISSING);
	}

	@Override
	public void unloadLibrary() {
	}

	@Override
	public long createWindow(final String title, final int width, final int height, final long flags) {
		return 0L;
	}

	@Override
	public GpuDevice createDevice(final String applicationName, final int applicationVersion, final GpuDebugOptions debugOptions)
			throws BackendCreationException {
		throw new BackendCreationException("Vulkan backend is not supported in the browser", BackendCreationException.Reason.VULKAN_LOADER_MISSING);
	}
}
