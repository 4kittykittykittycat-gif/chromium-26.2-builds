package org.lwjgl.vulkan;

// Eagler 26.2 Phase 3.3b LWJGL linkage stub (web build only). SIZEOF per the
// Vulkan spec struct layout; referenced from blaze3d systems/RenderPass indirect
// draw helpers (feature-gated off on WebGL2, linkage only).

public class VkDrawIndexedIndirectCommand {

	public static final int SIZEOF = 20;
	public static final int ALIGNOF = 4;
	// Chromium Client: field offsets (Sodium's Vulkan batch references them; never drawn on WebGL2)
	public static final int INDEXCOUNT = 0;
	public static final int INSTANCECOUNT = 4;
	public static final int FIRSTINDEX = 8;
	public static final int VERTEXOFFSET = 12;
	public static final int FIRSTINSTANCE = 16;
}
