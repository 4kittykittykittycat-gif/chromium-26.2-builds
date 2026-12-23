# language + Escape, video settings in a world
docmd('/tp @s 100 150 98 0 0','eleported')
def menu():
    esc(2)
    if locked(): free(); wait(2)
menu(); click(*C["POPT"],3); shot('v1'); click(400,434,4); shot('v2'); key('Escape',4); shot('v3'); click(400,361,4); shot('v4')
pg.mouse.move(640,400)
for i in range(4): pg.mouse.wheel(0,300); wait(.3)
wait(1); shot('v5'); key('Escape',2); key('Escape',2); key('Escape',2); lockin(); logs.append('VID '+str(docmd('/say after-settings','after-settings',4))+' '+str(errs())); shot('v6')
