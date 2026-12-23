"""U6 for a 26.2 tree: tonight's 26.4 fixes. Usage: python3 u6_fix.py <root> <26.4 patch> [--game-only]. Every edit must fit, or it stops.
--game-only: the eaglercraftonline files are already the new ones (OneClient: they are copied in by apply_eo.py)."""
import re,sys,os,subprocess,tempfile
R=os.path.abspath(sys.argv[1]); J=R+"/game/src/main/java/"; MC=J+"net/minecraft/"; EA=J+"net/lax1dude/eaglercraft/v1_8/"
patch=open(sys.argv[2],encoding="utf-8",newline="").read()
SKIP=("EaglerCapedSkinWidget26.java","PackSelectionScreen.java","TransferableSelectionList.java","PlaceholderRegistries.java","EditWorldScreen.java","RegistryDataLoader.java","WebSocketPacketBridge.java","LevelLoadingScreen.java","EaglerEPKPackResources.java")
parts=re.split(r"(?m)^(?=diff --git )",patch); keep=[p for p in parts if p.startswith("diff") and not p.split("\n",1)[0].endswith(SKIP) and not ("--game-only" in sys.argv and "eaglercraftonline/" in p.split("\n",1)[0])]
# files with Windows line endings: patch them as Unix files, then back
crlf=[]
for p in keep:
    f=R+"/"+p.split("\n",1)[0].split(" b/")[1]
    if os.path.exists(f):
        b=open(f,"rb").read()
        if b"\r\n" in b: crlf.append(f); open(f,"wb").write(b.replace(b"\r\n",b"\n"))
t=tempfile.NamedTemporaryFile("w",delete=False,encoding="utf-8",newline=""); t.write("".join(keep)); t.close()
r=subprocess.run(["patch","-p1","-F3","-N","-f","--no-backup-if-mismatch","-i",t.name],cwd=R,capture_output=True,text=True)
if os.path.isdir("/tmp/u6"): open("/tmp/u6/last.log","w").write(r.stdout)
if r.returncode: print(r.stdout[-3000:]); sys.exit("the patch doesn't fit")
for f in crlf: b=open(f,"rb").read(); open(f,"wb").write(b.replace(b"\n",b"\r\n"))
bad=[]
def ed(p,*prs):
    s=open(p,encoding="utf-8",newline="").read(); cr="\r\n" in s; s=s.replace("\r\n","\n")
    for a,b in prs:
        if isinstance(a,tuple): # from .. to: replaces everything between, a[1] stays
            i=s.find(a[0]); j=s.find(a[1],i+len(a[0])) if i>=0 else -1
            if j<0: bad.append((os.path.basename(p),a[0][:90])); continue
            s=s[:i]+b+s[j:]; continue
        if s.count(a)!=1: bad.append((os.path.basename(p),a[:90],s.count(a))); continue
        s=s.replace(a,b)
    open(p,"w",encoding="utf-8",newline="").write(s.replace("\n","\r\n") if cr else s)
new=lambda f:"".join(l[1:]+"\n" for p in parts if p.split("\n",1)[0].endswith(f) for l in p.split("\n") if l.startswith("+") and not l.startswith("+++"))
def block(f,a,b):
    n=new(f); i=n.index(a); return n[i:n.index(b,i)]
# ---- resource and data packs
P="PackSelectionScreen.java"
ed(MC+"client/gui/screens/packs/"+P,
 ("      this.layout.setHeaderHeight(4 + 9 + 4 + 9 + 4 + 15 + (browser ? 4 + 9 : 0) + 4);\n","      this.layout.setHeaderHeight(4 + 9 + 4 + 9 + 4 + 15 + 4);\n"),
 ("      header.addChild(new StringWidget(DRAG_AND_DROP, this.font));\n","      StringWidget dropInfo = header.addChild(new StringWidget(DRAG_AND_DROP, this.font)); // also says how an import is going\n"),
 (("      if (browser) {\n         this.browserStatus = header","      this.availablePackList ="),"      if (browser) {\n         this.browserStatus = dropInfo.setMaxWidth(Math.min(420, Math.max(120, this.width - 20)));\n      }\n"),
 ('Component.translatableWithFallback("resourcePack.browser.import", "Import Pack...")',"OPEN_PACK_FOLDER_TITLE"),
 (('            this.setBrowserStatus(Component.translatableWithFallback("resourcePack.browser.choose"','            EagRuntime.displayFileChooser(null, "zip");'),""),
 (('Component.translatableWithFallback("resourcePack.browser.importTooltip"',').build());'),'Component.literal("Choose a pack (.zip) on your computer"))'),
 ("      if (this.waitingForBrowserImport && EagRuntime.fileChooserIsReading()) {",'''      // files dragged into the window, one after the other
      if (EaglerHosted.isBrowserRuntime() && !this.browserImportInProgress && !this.browserDiscoveryPending && !EagRuntime.fileChooserIsReading()
            && "1".equals(eaglercraftonline.EaglercraftOnlineNet.call("__eaglercraftOnlineDrop", "1"))) {
         this.waitingForBrowserImport = true;
         EagRuntime.displayFileChooser(null, "zip");
      }
      if (this.waitingForBrowserImport && EagRuntime.fileChooserIsReading()) {'''),
 (('            this.setBrowserStatus(Component.translatableWithFallback("resourcePack.browser.cancelled"','         }\n'),"            this.clearBrowserStatus();\n"),
 (('         this.setBrowserStatus(Component.translatableWithFallback("resourcePack.browser.ready"','      }\n'),"         this.clearBrowserStatus();\n"),
 ("   private void updateBrowserButtons() {",block(P,"   private void clearBrowserStatus() {","   private void updateBrowserButtons() {")+"   private void updateBrowserButtons() {"),
 ('         SystemToast.onPackCopyFailure(this.minecraft, "Select a valid ZIP pack (maximum 250 MiB)");','         this.refuseBrowserPack(originalName, data != null && data.length > 262144000 ? "too big, 250 MB is the limit" : "this isn\'t a zip file");'),
 ('         SystemToast.onPackCopyFailure(this.minecraft, "A pack import is already running");\n',""),
 ("      String detail = rootCauseMessage(failure);\n",'''      String detail = plainReason(failure);
      if (this.browserOperationVerb.equals("Importing")) {
         this.refuseBrowserPack(this.browserOperationName, detail);
         return;
      }
'''),
 ("   private static String rootCauseMessage(final Throwable failure) {",block(P,"   private static String plainReason(","   private static String rootCauseMessage(")+"   private static String rootCauseMessage(final Throwable failure) {"),
 ("   public void onClose() {\n",'   public void onClose() {\n      eaglercraftonline.EaglercraftOnlineNet.call("__eaglercraftOnlineDrop", "");\n'))
p=MC+"client/gui/screens/packs/"+P; s=open(p,encoding="utf-8",newline="").read(); a="browserFilesystem = Filesystem.getHandleFor(EagRuntime.getConfiguration().getWorldsDB());"
if s.count(a)!=2: bad.append((P,"getWorldsDB",s.count(a)))
open(p,"w",encoding="utf-8",newline="").write(s.replace(a,"browserFilesystem = openPackFilesystem(this.packDir);"))
# this one can match loosely: take it out wherever it landed and put it where it belongs
q=EA+"sp/SingleplayerServerController26.java"; s=open(q,encoding="utf-8",newline="").read(); l="		eaglercraftonline.EaglercraftOnline.worldOpened(worldName);"; s=re.sub(re.escape(l)+"\r?\n","",s); open(q,"w",encoding="utf-8",newline="").write(s)
ed(q,("	private static void sendWorkerLaunch(String worldName) {\n","	private static void sendWorkerLaunch(String worldName) {\n"+l+"\n"))
q=EA+"profile/EaglerProfileScreen26.java"; s=open(q,encoding="utf-8",newline="").read(); a=".setVisible(!eaglercraftonline.EaglercraftOnlineAccounts.skinLocked());"
if s.count(a)!=2: bad.append(("EaglerProfileScreen26","setVisible",s.count(a)))
open(q,"w",encoding="utf-8",newline="").write(s.replace(a,".visible = !eaglercraftonline.EaglercraftOnlineAccounts.skinLocked();"))
q=EA+"profile/EaglerCapedSkinWidget26.java"; s=open(q,encoding="utf-8",newline="").read()
if s.count("* -0.4F, -70.0F")+s.count("* 0.4F, -70.0F")!=1: bad.append(("EaglerCapedSkinWidget26","turn",0)) # the preview looks at the mouse, not away from it
open(q,"w",encoding="utf-8",newline="").write(s.replace("* -0.4F, -70.0F","* 0.4F, -70.0F"))
# ---- experiments: packs inside the game's files
E="EaglerEPKPackResources.java"
ed(EA+"minecraft/"+E,("	private IoSupplier<InputStream> supplierFor(final String key) {",
 re.sub(r"				@Override\n				public net\.minecraft\.server\.packs\.PackMetadataResources openMetadata.*?\n			\}\);\n",'''				@Override
				public net.minecraft.server.packs.PackResources openPrimary(final PackLocationInfo location) {
					return this.open(location);
				}

				@Override
				public net.minecraft.server.packs.PackResources openFull(final PackLocationInfo location,
						final net.minecraft.server.packs.repository.Pack.Metadata metadata) {
					return this.open(location);
				}
			});
''',block(E,"	/**\n	 * Eaglercraft Online: the packs inside","	private IoSupplier<InputStream> supplierFor") if "	private IoSupplier<InputStream> supplierFor" in new(E) else new(E)[new(E).index("	/**\n	 * Eaglercraft Online: the packs inside"):new(E).index("		// Eaglercraft Online: the game's own data first")],flags=re.S)
 .replace("EaglerEPKPackResources(location, null,","EaglerEPKPackResources(location, net.minecraft.server.packs.resources.ResourceMetadata.EMPTY,")+"	private IoSupplier<InputStream> supplierFor(final String key) {"))
# ---- plain connection messages
W="WebSocketPacketBridge.java"
ed(EA+"socket/"+W,
 (("			String base = (directTCP ?","		}\n		try {\n			boolean eaglerFrames"),'			LOGGER.warn("Connection failed: {}", detail);\n			throw new IllegalStateException(plainReason(detail, true));\n'),
 (("			connection.disconnect(directTCP\n","		} else {\n			close();"),'			LOGGER.warn("Connection closed: {}", detail);\n			connection.disconnect(Component.literal(plainReason(detail, false)));\n'),
 ("	private static String socketCloseDetail(IWebSocketClient socket) {",block(W,"	/** Eaglercraft Online: what went wrong","	}\n\n")+"	}\n\n	private static String socketCloseDetail(IWebSocketClient socket) {"))
if bad: print("\n".join(map(str,bad))); sys.exit("%d edits don't fit"%len(bad))
print("ok",R)
