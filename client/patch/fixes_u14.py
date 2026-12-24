"""U14: a world no longer stops for ever while a teleport waits for its destination. Usage: python3 fixes_u14.py <workspace>"""
import sys
for R in sys.argv[1:]:
    def ed(f,*prs):
        s=open(R+"/"+f,encoding="utf-8",newline="").read(); cr="\r\n" in s; s=s.replace("\r\n","\n")
        for a,b in prs:
            assert s.count(a)==1,(R,f,a[:70],s.count(a)); s=s.replace(a,b)
        open(R+"/"+f,"w",encoding="utf-8",newline="").write(s.replace("\n","\r\n") if cr else s)
    ed("game/src/main/java/net/minecraft/server/commands/TeleportCommand.java",
     ("               .whenCompleteAsync((ignored, failure) -> {\n","               // As a task of its own: the move can wait for more chunks. Inside the signal that this chunk is\n               // done it would hold up the signals it waits for, and the world would stand still for ever.\n               .whenComplete((ignored, failure) -> level.getServer().schedule(level.getServer().wrapRunnable(() -> {\n"),
     ("                  }\n               }, level.getServer());\n            return;","                  }\n               })));\n            return;"))
    ed("teavm-compat/src/main/java/net/lax1dude/eaglercraft/v1_8/teavmcompat/java/util/concurrent/TCompletableFuture.java",
     ("""	private static final ArrayDeque<Runnable> completionQueue = new ArrayDeque<>();
	private static boolean drainingCompletions;
""","""	/** What one thread still has to run. Threads that wait or give way must not hold up the others' completions. */
	private static final class Drain {
		final Thread thread = Thread.currentThread();
		final ArrayDeque<Runnable> queue = new ArrayDeque<>();
	}

	/** Threads that are running completions right now: rarely more than two. */
	private static final ArrayList<Drain> drains = new ArrayList<>();

	private static Drain currentDrain() {
		if (!drains.isEmpty()) {
			Thread me = Thread.currentThread();
			for (int i = drains.size() - 1; i >= 0; --i) {
				if (drains.get(i).thread == me) {
					return drains.get(i);
				}
			}
		}
		return null;
	}
"""),
     ("""		while (!done && !completionQueue.isEmpty()) {
			completionQueue.removeFirst().run();
""","""		for (int i = drains.size() - 1; !done && i >= 0; i = Math.min(i, drains.size()) - 1) {
			ArrayDeque<Runnable> waiting = drains.get(i).queue;
			while (!done && !waiting.isEmpty()) {
				waiting.removeFirst().run();
			}
"""),
     ("""		completionQueue.addLast(action);
		if (drainingCompletions) {
			return;
		}

		drainingCompletions = true;
		try {
			while (!completionQueue.isEmpty()) {
				completionQueue.removeFirst().run();
			}
		} catch (Throwable t) {
			completionQueue.clear();
			throw t;
		} finally {
			drainingCompletions = false;
		}
""","""		Drain mine = currentDrain();
		if (mine != null) {
			mine.queue.addLast(action);
			return;
		}

		mine = new Drain();
		drains.add(mine);
		try {
			action.run();
			while (!mine.queue.isEmpty()) {
				mine.queue.removeFirst().run();
			}
		} finally {
			drains.remove(mine);
		}
"""))
    print("ok",R)
