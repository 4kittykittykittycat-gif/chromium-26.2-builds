"""Our Wisp regions only: no outside relays by default. Works on the 26.2 and 26.4 trees."""
import re,sys,os
R=sys.argv[1]; MC=R+"/game/src/main/java/net/minecraft/"; EA=R+"/game/src/main/java/net/lax1dude/eaglercraft/v1_8/"; PT=R+"/platform-teavm/src/main/java/net/lax1dude/eaglercraft/v1_8/"
bad=[]
def ed(p,*prs):
    s=open(p,encoding="utf-8",newline="").read(); cr="\r\n" in s; s=s.replace("\r\n","\n")
    for a,b,k in prs:
        s,n=(re.subn(a,lambda m:m.expand(b) if "\\1" in b else b,s,flags=re.S))
        if n!=k: bad.append((os.path.basename(p),a[:80],n))
    open(p,"w",encoding="utf-8",newline="").write(s.replace("\n","\r\n") if cr else s)
ed(EA+"sp/relay/RelaySettings.java",
 (r'\t\t// Ship a working WSS relay only for a genuinely new browser profile\..*?\t\t\}else if\(replacedLegacyDefault\) \{\n\t\t\tsave\(\);\n\t\t\}\n',
  '\t\t// No outside relays by default: Java servers go through our Wisp regions, sharing a world goes through Realms.\n\t\tif(migrating || replacedLegacyDefault) {\n\t\t\tsave();\n\t\t}\n',1))
ed(PT+"internal/teavm/TeaVMClientConfigAdapter.java",
 (r'\t\t\tint choice = \(int\)\(Math\.random\(\) \* 3\.0\);[^\n]*\n(?:\t\t\trelays\.add\(new RelayEntry\("wss://[^\n]*\n){3}','\t\t\t// no outside relays by default\n',2))
ed(MC+"client/multiplayer/ServerData.java",
 (r'(   public ServerData\(final String name, final String ip, final ServerData\.Type type\) \{\n      this\.name = name;\n      this\.ip = ip;\n      this\.type = type;\n)',
  '\\1      this.connectionMode = ServerData.ConnectionMode.browserDefault(ip, this.connectionMode);\n',1),
 (r'(      private static ServerData\.ConnectionMode fromSerializedName\()',
  '''      /** In the browser: wss:// addresses are Eaglercraft servers, everything else goes through the Wisp region. */
      private static ServerData.ConnectionMode browserDefault(final String address, final ServerData.ConnectionMode otherwise) {
         if (!net.lax1dude.eaglercraft.v1_8.minecraft.EaglerHosted.isActive()) return otherwise;
         if (AddressResolver.looksLikeEaglerXAddress(address)) return EAGLERX;
         return AddressResolver.isLegacyLANJoinURI(address) || net.lax1dude.eaglercraft.v1_8.sp.relay.RelaySettings.wispcraft() == null ? otherwise : WISP;
      }

\\1''',1),
 (r'return fromSerializedName\(name == null \|\| name\.isEmpty\(\) \? "relay" : name\);',
  '''ServerData.ConnectionMode mode = fromSerializedName(name == null || name.isEmpty() ? "relay" : name);
         // saved as Relay, but there is no relay: through the Wisp region
         return mode == RELAY && net.lax1dude.eaglercraft.v1_8.sp.relay.RelaySettings.isEmpty() ? browserDefault(address, mode) : mode;''',1))
ed(MC+"client/multiplayer/ServerStatusPinger.java",
 (r'(AddressResolver\.resolveURI\(data\.ip\), rawAddress\.getHost\(\) \+ ":" \+ rawAddress\.getPort\(\))\n','\\1, data.connectionMode()\n',1))
for f,c in (("DirectJoinServerScreen","relay == null && lanRelay == null"),("ManageServerScreen","relay == null")):
    ed(MC+"client/gui/screens/"+f+".java",(r'this\.relayButton = this\.addRenderableWidget\(','this.relayButton = '+c+' ? null : this.addRenderableWidget(',1))
# "Join LAN World" only worked through an outside relay: it opens Realms now
ed(EA+"sp/gui/EaglerCreateWorldSelectionScreen.java",
 (r'JOIN_LAN = Component\.translatableWithFallback\("singleplayer\.create\.joinLan", "Join LAN World"\);','JOIN_LAN = Component.literal("Join a Realm");',1),
 (r'\tprivate void openLANJoin\(\) \{\n.*?\n\t\}\n','\tprivate void openLANJoin() {\n\t\tthis.minecraft.gui.setScreen(new eaglercraftonline.RealmsScreen(this));\n\t}\n',1))
ed(MC+"client/gui/screens/worldselection/SelectWorldScreen.java",
 (r'Component\.translatableWithFallback\("singleplayer\.create\.joinLan", "Join LAN World"\)','Component.literal("Join a Realm")',1),
 (r'   private void openLANJoin\(\) \{\n.*?\n   \}\n','   private void openLANJoin() {\n      this.minecraft.gui.setScreen(new eaglercraftonline.RealmsScreen(this));\n   }\n',1),
 (r'      if \(net\.lax1dude\.eaglercraft\.v1_8\.minecraft\.EaglerHosted\.isActive\(\)\) \{\n         Component eoJoin = [^\n]*\n[^\n]*\n[^\n]*\n      \}\n','',1))
if bad: sys.exit("relay fix: these places did not fit: %s" % bad)
print("no outside relays, Java servers use our Wisp regions")
