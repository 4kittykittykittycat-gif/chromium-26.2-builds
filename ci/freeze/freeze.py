"""Makes fresh worlds and does the first steps of the long test until the world server stops answering, then shows where every worker is: python3 freeze.py <version> <page folder> <minutes>"""
import os, subprocess, sys, time
H0 = os.path.dirname(os.path.abspath(__file__)); PLAY = os.path.join(H0, "..", "play", "play.py"); MIN = float(sys.argv[3])
src = open(PLAY).read(); src = src[:src.index("\nnewworld()\n")].replace('args=["', 'args=["--remote-debugging-port=9333", "').replace("os.path.abspath(__file__)", "os.path.abspath(PLAY)")
exec(compile(src, "play.py", "exec"), globals())
T = time.time(); k = 0
def dead(why):
    print("STOPPED", why, "after world", k, flush=True); shot("stopped"); print("CONSOLE\n" + "\n".join(l[:400] for l in logs[-70:]), flush=True)
    for i in range(2): print(subprocess.run([sys.executable, os.path.join(H0, "wstack.py")], capture_output=True, text=True, timeout=300).stdout[-20000:], flush=True); wait(5)
    print("RESULT FAIL world server stopped", flush=True); sys.stdout.flush(); os._exit(0)
first = True
while time.time() - T < MIN * 60:
    click(*C["SP"], SPW + 6 if first else 8)
    if not first: click(950, 592, 8)
    click(640, 281, 6); click(640, 258, 1); click(640, 258, 1.5); n0 = len(logs); t = time.time(); click(402, 671, 2); until_world(240); lockin(); first = False
    if not docmd("/say in-the-world", "in-the-world", 4): dead("on arrival")
    for x, w in (("/gamemode creative", .6), ("/tp @s 0.5 160 0.5", 6), ("/fill -8 149 -8 8 149 20 stone", 1), ("/execute in minecraft:overworld run tp @s 0.5 150 0.5 0 30", 3), ("/gamemode creative", .6), ("/effect give @s instant_health 1 5 true", .4), ("/clear", .4), ("/give @s diamond_pickaxe", .4), ("/setblock ~ ~ ~2 stone", .5)): say(x, w)
    say("/tp @s ~ ~ ~ 0 30", .7); key("1", .3); pg.mouse.down(); wait(4); pg.mouse.up(); say("/gamemode creative", .4); say("/tp @s %d 150 %d" % (300 + 37 * (k % 9), -300 - 41 * (k % 7)), 7) # somewhere not loaded yet
    e = time.time() + 300; ok = False # making new land can take minutes on a slow machine; a stopped world never answers
    while not ok and time.time() < e: ok = docmd("/say still-alive", "still-alive", 4); wait(3)
    if not ok: dead("while playing")
    k += 1; print("world", k, "fine,", round(time.time() - t), "s", flush=True); lockin(); esc(3)
    if locked(): free(); wait(2)
    click(640, C["SAVE"], 2)
    if V == "oneclient": click(408, 432, 14)
    else: wait(14)
print("RESULT PASS", k, "worlds, none stopped", errs(), flush=True); sys.stdout.flush(); os._exit(0)
# U14
