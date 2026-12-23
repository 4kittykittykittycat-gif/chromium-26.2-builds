"""Opens every workbench and screen, uses many things, summons every mob: python3 tour.py <version> <page folder>"""
import os, re, sys
HERE1 = os.path.dirname(os.path.abspath(__file__)); RULES = os.path.join(HERE1, "..", "rules", "rules.py")
rsrc = open(RULES).read(); rsrc = rsrc[:rsrc.index("def tabc()")].replace("HERE0 = os.path.dirname(os.path.abspath(__file__))", "HERE0 = os.path.dirname(os.path.abspath(RULES))")
exec(compile(rsrc, "rules.py", "exec"), globals())
# a tour of every screen: open, look, touch, close; the game has to be alive after each
def alive(tag): return docmd("/say alive-" + tag, "alive-" + tag, 3)
def openblock(b, touch=None, pre=None):
    base(); [say(x, .6) for x in (pre or [])]; say("/setblock ~ ~ ~2 " + b, .6); pg.mouse.move(640, 360); say("/tp @s ~ ~ ~ 0 30", .9); rclick(1.8)
    if touch: touch()
    shot("t_" + re.sub(r"\W.*", "", b)); o = not locked() or V == "premade"; key("Escape", .9); out(); return o and alive(re.sub(r"\W.*", "", b)), "opened: %s" % o
def ty(t): return lambda: typ(t)
def g1(x, y): return lambda: (click(3 * (125 + x + 8), 3 * (37 + y + 8), .6))
def invput(): click(3 * (125 + 8 + 8), 3 * (37 + 142 + 8), .5); click(3 * (125 + 80), 3 * (37 + 40), .5)
GIVE = ["/give @s diamond_sword 1", "/give @s lapis_lazuli 9", "/xp add @s 30 levels"]
for b, t, p in (("crafting_table", None, None), ("furnace", invput, ["/give @s iron_ore 3"]), ("blast_furnace", None, None), ("smoker", None, None), ("anvil", None, GIVE), ("enchanting_table", invput, GIVE),
                ("brewing_stand", None, None), ("grindstone", None, GIVE), ("stonecutter", invput, ["/give @s stone 4"]), ("loom", invput, ["/give @s white_banner 1", "/give @s red_dye 3"]), ("cartography_table", None, None),
                ("smithing_table", None, None), ("beacon", None, None), ("hopper", None, None), ("dispenser", None, None), ("dropper", None, None), ("crafter", None, None), ("barrel", None, None), ("shulker_box", None, None), ("ender_chest", None, None),
                ("trapped_chest", None, None), ("structure_block", None, None), ("jigsaw", None, None), ("repeating_command_block", None, None), ("test_instance_block", None, None),
                ("lectern[has_book=true]{Book:{id:\"minecraft:written_book\",count:1,components:{\"minecraft:written_book_content\":{title:\"T\",author:\"A\",pages:[\"page one\",\"page two\"]}}}}", None, None)):
    step("open " + re.sub(r"\W.*", "", b), lambda b=b, t=t, p=p: openblock(b, t, p))
def sign():
    base(); say("/give @s oak_sign", .6); key("1", .3); pg.mouse.move(640, 360); say("/tp @s ~ ~ ~ 0 60", .9); rclick(1.5); typ("hello sign"); shot("t_sign"); key("Escape", 1); out(); return alive("sign")
step("write a sign", sign)
def items():
    base(); say("/give @s filled_map", .5); say("/give @s item_frame", .5); say("/give @s bundle", .5); say("/give @s spyglass", .5); say("/give @s firework_rocket", .5); say("/give @s ender_eye", .5); say("/give @s goat_horn", .5); say("/give @s crossbow", .5); say("/give @s arrow 9", .5)
    for i in range(1, 10): key(str(i), .4); pg.mouse.down(button="right"); wait(.9); pg.mouse.up(button="right"); wait(.4)
    shot("t_items"); return alive("items")
step("use map, frame, bundle, spyglass, rocket, eye, horn, crossbow", items)
def horse():
    base(); say("/summon horse ~ ~ ~2 {Tame:1b,NoAI:1b,Tags:[\"h\"]}", .8); say("/ride @s mount @e[tag=h,limit=1]", 1); pg.mouse.move(640, 360); key("e", 1.5); shot("t_horse"); key("Escape", 1); say("/ride @s dismount", .6); out(); return alive("horse")
step("a horse's inventory", horse)
def creative():
    base(); pg.mouse.move(640, 360); key("e", 2)
    for x in (355, 435, 515, 595, 675, 755, 0): 
        if x and V != "premade": click(x * 1.28 if False else x + 0, 105, .6)
    shot("t_creative"); key("Escape", 1); out(); return alive("creative")
step("creative inventory, tab by tab", creative)
def search(): base(); pg.mouse.move(640, 360); key("e", 1.5); click(888, 105, 1) if V != "premade" else None; typ("diam"); wait(1); shot("t_search"); key("Escape", 1); out(); return alive("search")
step("creative search", search)
def stats():
    esc(2)
    if locked(): free(); wait(2)
    y = {"premade": 305, "26.4": 305, "lunar": 323, "oneclient": 323, "dawn": 385}[V]; click(640 if V == "dawn" else 797, y, 3); shot("t_stats"); click(640, 60, 1); key("Tab", .4); key("Tab", .4); shot("t_stats2"); key("Escape", 1.5); key("Escape", 1); out(); return alive("stats")
step("statistics", stats)
def keys():
    base()
    for k in ("F1", "F1", "F3", "F3", "F5", "F5", "F5", "q", "f", "x", "c", "z", "p", "h", "F2"): key(k, .5)
    for i in range(3): key("Escape", .7); lockin()
    for c2 in "bhgpnad": pg.keyboard.down("F3"); wait(.2); key(c2, .6); pg.keyboard.up("F3"); wait(.3)
    shot("t_f3"); pg.keyboard.down("F3"); key("b", .3); key("g", .3); pg.keyboard.up("F3"); out(); return alive("keys")
step("loose keys and F3 combinations", keys)
def spect(): base(); say("/gamemode spectator", 1); key("1", .8); shot("t_spect"); key("2", .8); key("1", .5); say("/gamemode creative", 1); return alive("spectator")
step("spectator menu", spect)
MOBS = "allay armadillo axolotl bat bee blaze bogged breeze camel cat cave_spider chicken cod cow creaking creeper dolphin donkey drowned elder_guardian enderman endermite evoker fox frog ghast glow_squid goat guardian hoglin horse husk illusioner iron_golem llama magma_cube mooshrooms mule ocelot panda parrot phantom pig piglin piglin_brute pillager polar_bear pufferfish rabbit ravager salmon sheep shulker silverfish skeleton skeleton_horse slime sniffer snow_golem spider squid stray strider tadpole trader_llama tropical_fish turtle vex villager vindicator wandering_trader warden witch wither wither_skeleton wolf zoglin zombie zombie_horse zombie_villager zombified_piglin happy_ghast copper_golem armor_stand end_crystal ender_dragon item_frame painting minecart chest_minecart tnt_minecart hopper_minecart furnace_minecart oak_boat lightning_bolt trident arrow egg snowball experience_orb text_display block_display".split()
def mobs2():
    base(); lost = []
    for i, m in enumerate(MOBS):
        nbt = "{NoAI:1b,Silent:1b}" if m not in ("lightning_bolt", "ender_dragon") else ""
        say("/summon %s ~ ~ ~5 %s" % (m, nbt), .7)
        if i % 12 == 11:
            shot("t_mobs%d" % (i // 12))
            if not alive("mobs%d" % i): lost.append(m); break
            say("/kill @e[type=!player]", .8); say("/fill -8 199 -8 8 199 8 stone", .4); say("/clear @s", .3)
    return not lost, lost
step("every mob and thing once", mobs2)
print("page errors:", errs(), [l for l in logs if l.startswith("PAGEERR")][:5], flush=True); print("CRASHES", [l[:200] for l in logs if "Out of memory" in l or "Unreported" in l][:3])
print("ERRORS", "\n".join(sorted({l[l.find("]:"):][:220] for l in LOGF if "/ERROR]" in l and "EPK" not in l}))[:3000]); sys.stdout.flush(); os._exit(0)
# U9, again with the platform checked
