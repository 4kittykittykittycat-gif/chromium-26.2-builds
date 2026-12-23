"""U8: drawing gives its memory back right away, a crash no longer stands still for 30 seconds. Usage: python3 fixes_u8.py <root>..."""
import sys
POOL='''/*
 * Eaglercraft Online: memory for data on its way to the graphics card, used again and again.
 */

package net.lax1dude.eaglercraft.v1_8.internal.webgl2;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayDeque;

/**
 * Every frame needs a few buffers for a moment. New ones each time are only given back when the browser cleans
 * up, and with much text on the screen the small direct memory ran out before that: "Out of memory" while drawing.
 */
final class ShadowPool {

	private static final int LARGEST = 22; // up to 4 MB are kept
	private static final int KEEP = 4; // of each size
	private static final ArrayDeque<?>[] free = new ArrayDeque<?>[LARGEST + 1];

	private ShadowPool() {
	}

	private static int sizeClass(int length) {
		return length <= 256 ? 8 : 32 - Integer.numberOfLeadingZeros(length - 1);
	}

	@SuppressWarnings("unchecked")
	private static ArrayDeque<ByteBuffer> list(int c) {
		ArrayDeque<ByteBuffer> l = (ArrayDeque<ByteBuffer>) free[c];
		if (l == null) {
			l = new ArrayDeque<>();
			free[c] = l;
		}
		return l;
	}

	/** A buffer with the limit at length, in the byte order of the graphics card. Its old content is still in it. */
	static ByteBuffer take(int length) {
		int c = sizeClass(length);
		ByteBuffer b = c > LARGEST ? null : list(c).pollLast();
		if (b == null) {
			b = ByteBuffer.allocateDirect(c > LARGEST ? length : 1 << c);
		}
		b.clear();
		b.limit(length);
		b.order(ByteOrder.LITTLE_ENDIAN);
		if (length <= 1024) {
			for (int i = 0; i < length; ++i) {
				b.put(i, (byte) 0);
			}
		}
		return b;
	}

	static void giveBack(ByteBuffer b) {
		int c = sizeClass(b.capacity());
		if (c <= LARGEST && b.capacity() == 1 << c) {
			ArrayDeque<ByteBuffer> l = list(c);
			if (l.size() < KEEP) {
				l.addLast(b);
			}
		}
	}
}
'''
for R in sys.argv[1:]:
    W=R+"/platform-teavm/src/main/java/net/lax1dude/eaglercraft/v1_8/internal/"
    def ed(f,*prs):
        s=open(f,encoding="utf-8",newline="").read(); cr="\r\n" in s; s=s.replace("\r\n","\n")
        for a,b in prs:
            assert s.count(a)==1,(f,a[:70],s.count(a)); s=s.replace(a,b)
        open(f,"w",encoding="utf-8",newline="").write(s.replace("\n","\r\n") if cr else s)
    open(W+"webgl2/ShadowPool.java","w").write(POOL)
    ed(W+"webgl2/WebGL2Buffer.java",("final ByteBuffer shadow = ByteBuffer.allocateDirect((int) length).order(java.nio.ByteOrder.LITTLE_ENDIAN);","final ByteBuffer shadow = ShadowPool.take((int) length);"),
       ("\t\t\t\t\tWebGL2Buffer.this.mappingRefCount--;\n","\t\t\t\t\tShadowPool.giveBack(shadow);\n\t\t\t\t\tWebGL2Buffer.this.mappingRefCount--;\n"))
    ed(R+"/wasm-toolchain/StandaloneTeaVMLinker.java",("builder.setMaxDirectBuffersSize(32 * 1024 * 1024);","builder.setMaxDirectBuffersSize(128 * 1024 * 1024); // grows only when it has to"))
    ed(R+"/game/src/main/java/net/minecraft/client/Minecraft.java",("""                  net.lax1dude.eaglercraft.v1_8.sp.SingleplayerServerController26.runTick();
                  // This loop runs inside disconnect()""","""                  net.lax1dude.eaglercraft.v1_8.sp.SingleplayerServerController26.runTick();
                  // after a crash nothing is drawn any more, so give the browser its turn here: the world's answer needs it
                  net.lax1dude.eaglercraft.v1_8.EagUtils.sleep(1L);
                  // This loop runs inside disconnect()"""))
    ed(W+"PlatformInput.java",('"navigator.keyboard.lock();"','"var p=navigator.keyboard.lock();if(p&&p.catch)p.catch(function(){});"'))
    print("ok",R)
