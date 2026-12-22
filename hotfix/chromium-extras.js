/* chromium-extras-v1 */
			// Chromium Client extras (added by hotfix\chromium-extras.ps1):
			// 1. Built-in resource packs: on first start, the packs in chromium-packs.js are put in
			//    the game's resourcepacks folder, so they show under "Available" in every instance.
			//    Runs once (and again only when the pack bundle changes); packs you delete stay deleted.
			// 4. Settings save fix: trims the old end left behind when a mod config is saved shorter,
			//    and repairs configs saved wrong before (otherwise mods go back to their defaults).
			// 5. Native Ping: uses the Native Ping app on this PC (download version) instead of a Wisp VPS.
			// 3. Voice chat: window.chromiumVoice, the browser engine for Simple Voice Chat (at the end).
			// 6. Auto resolution in Performance Mode (see chromium-autores-v1 below).
			// 2. SRV records: servers like play.divinesmp.org point to their real address with a DNS
			//    "SRV" record that browsers can't read. Before a Java server connection goes through
			//    the Wisp relay, the record is looked up over DNS-over-HTTPS and the real host/port used.
			(function () {
				var DB = "_net_lax1dude_eaglercraft_v1_8_internal_PlatformFilesystem_1_8_8_worlds";
				var KEY = "chromium.packs.installed";
				function log(m) { try { console.log("[Chromium] " + m); } catch (e) { } }
				function installPacks(P, done) {
					var bin;
					try {
						var s = atob(P.data);
						bin = new Uint8Array(s.length);
						for (var i = 0; i < s.length; i++) bin[i] = s.charCodeAt(i);
					} catch (e) { log("pack bundle unreadable: " + e); done(false); return; }
					var req;
					try { req = indexedDB.open(DB, 1); } catch (e) { done(false); return; }
					req.onupgradeneeded = function () {
						var db = req.result;
						if (!db.objectStoreNames.contains("filesystem")) db.createObjectStore("filesystem", { keyPath: ["path"] });
					};
					req.onerror = req.onblocked = function () { log("could not open the game storage for packs"); done(false); };
					req.onsuccess = function () {
						var db = req.result, tx, st;
						try { tx = db.transaction("filesystem", "readwrite"); st = tx.objectStore("filesystem"); }
						catch (e) { db.close(); done(false); return; }
						var added = [];
						tx.oncomplete = function () { db.close(); if (added.length) log("added resource packs: " + added.join(", ")); done(true); };
						tx.onerror = tx.onabort = function () { try { db.close(); } catch (e) { } log("writing packs failed"); done(false); };
						st.put({ path: "resourcepacks/.eaglerfsdir", data: new ArrayBuffer(0) });
						P.packs.forEach(function (name) {
							var dir = "resourcepacks/" + name + "/";
							var check = st.get([dir + ".eaglerfsdir"]);
							check.onsuccess = function () {
								if (check.result) return; // already there (or the player has it)
								added.push(name);
								for (var k = 0; k < P.index.length; k++) {
									var e = P.index[k];
									if (e[0].lastIndexOf(dir, 0) !== 0) continue;
									st.put({ path: e[0], data: bin.slice(e[1], e[1] + e[2]).buffer });
								}
							};
						});
					};
				}
				var ready;
				try {
					var have = null;
					try { have = localStorage.getItem(KEY); } catch (e) { }
					if (have && have === "packs-2026-10-19a") ready = Promise.resolve();
				} catch (e) { }
				if (!ready) ready = new Promise(function (resolve) {
					var finished = false;
					function done(ok) {
						if (finished) return;
						finished = true;
						var v = window.__chromiumPackData && window.__chromiumPackData.version;
						if (ok && v) { try { localStorage.setItem(KEY, v); } catch (e) { } }
						window.__chromiumPackData = null;
						resolve();
					}
					setTimeout(function () { done(false); }, 45000); // never hold the game back for long
					var s = document.createElement("script");
					s.src = "chromium-packs.js";
					s.onerror = function () { log("chromium-packs.js not found next to the client; no built-in packs"); done(false); };
					s.onload = function () {
						var P = window.__chromiumPackData;
						if (!P || !P.index) { done(false); return; }
						var have = null;
						try { have = localStorage.getItem(KEY); } catch (e) { }
						if (have === P.version) { done(false); return; }
						installPacks(P, done);
					};
					(document.head || document.documentElement).appendChild(s);
				});
				window.__chromiumPacksReady = ready;
			})();
			/* chromium-settings-fix-v1 */
			(function () {
				// Settings save fix (Oct 23): the game's file layer does not cut a file short when it is
				// saved again with less text, so the end of the old file stays behind. Mod configs (Sodium,
				// Chromium Visuals, AppleSkin, ...) then fail to load on the next start and go back to
				// defaults. This trims the leftover
				// bytes when a file is saved, and repairs files that were already saved wrong.
				var DB = "_net_lax1dude_eaglercraft_v1_8_internal_PlatformFilesystem_1_8_8_worlds";
				function log(m) { try { console.log("[Chromium] " + m); } catch (e) { } }
				function isJsonPath(p) {
					if (p.lastIndexOf("resourcepacks/", 0) === 0 || p.lastIndexOf("saves/", 0) === 0) return false;
					return /\.(json|json5|jsonc)$/i.test(p);
				}
				function isWs(c) { return c === 32 || c === 9 || c === 10 || c === 13 || c === 0xA0 || c === 0xFEFF; }
				// End of the first complete JSON object/array (strings, escapes and comments understood), or -1.
				function jsonEnd(b) {
					var n = b.length, i = 0, depth = 0, started = false;
					if (n >= 3 && b[0] === 0xEF && b[1] === 0xBB && b[2] === 0xBF) i = 3;
					for (; i < n; i++) {
						var c = b[i];
						if (c === 34 || c === 39) { // " or ' (json5)
							if (!started) return -1;
							var q = c;
							for (i++; i < n; i++) {
								if (b[i] === 92) { i++; continue; }
								if (b[i] === q) break;
							}
							if (i >= n) return -1;
							continue;
						}
						if (c === 47 && i + 1 < n && b[i + 1] === 47) { while (i < n && b[i] !== 10) i++; continue; }
						if (c === 47 && i + 1 < n && b[i + 1] === 42) {
							i += 2;
							while (i + 1 < n && !(b[i] === 42 && b[i + 1] === 47)) i++;
							i++;
							continue;
						}
						if (c === 123 || c === 91) { depth++; started = true; continue; }
						if (c === 125 || c === 93) {
							if (!started) return -1;
							depth--;
							if (depth === 0) return i + 1;
							if (depth < 0) return -1;
							continue;
						}
						if (!started && !isWs(c)) return -1;
					}
					return -1;
				}
				function fixJson(b) {
					var end = jsonEnd(b);
					if (end < 0 || end >= b.length) return null;
					for (var i = end; i < b.length; i++) if (!isWs(b[i])) return b.slice(0, end);
					return null;
				}
				function fixFor(path, b) {
					if (!b || !b.length) return null;
					if (isJsonPath(path)) return fixJson(b);
					return null;
				}
				function bytesOf(d) {
					if (d instanceof ArrayBuffer) return new Uint8Array(d);
					if (ArrayBuffer.isView(d)) return new Uint8Array(d.buffer, d.byteOffset, d.byteLength);
					return null;
				}
				// 1. trim when the game saves a file
				try {
					var P = IDBObjectStore.prototype, nativePut = P.put;
					if (!P.__chromiumSettingsFix) {
						P.__chromiumSettingsFix = true;
						P.put = function (value, k) {
							try {
								if (value && typeof value.path === "string" && this.name === "filesystem" && this.transaction && this.transaction.db && this.transaction.db.name === DB) {
									var fixed = fixFor(value.path, bytesOf(value.data));
									if (fixed) {
										var copy = {};
										for (var f in value) if (Object.prototype.hasOwnProperty.call(value, f)) copy[f] = value[f];
										copy.data = fixed.buffer.byteLength === fixed.length ? fixed.buffer : fixed.slice().buffer;
										value = copy;
										log("settings saved cleanly: " + value.path);
									}
								}
							} catch (e) { }
							return arguments.length > 1 ? nativePut.call(this, value, k) : nativePut.call(this, value);
						};
					}
				} catch (e) { }
				// 2. repair files saved wrong before this fix, before the game opens its storage
				var repair = new Promise(function (resolve) {
					var finished = false;
					function done() { if (!finished) { finished = true; resolve(); } }
					setTimeout(done, 8000);
					var req;
					try { req = indexedDB.open(DB, 1); } catch (e) { done(); return; }
					req.onupgradeneeded = function () {
						var db = req.result;
						if (!db.objectStoreNames.contains("filesystem")) db.createObjectStore("filesystem", { keyPath: ["path"] });
					};
					req.onerror = req.onblocked = function () { done(); };
					req.onsuccess = function () {
						var db = req.result, tx, st;
						try { tx = db.transaction("filesystem", "readwrite"); st = tx.objectStore("filesystem"); }
						catch (e) { db.close(); done(); return; }
						var fixedNames = [];
						tx.oncomplete = function () { db.close(); if (fixedNames.length) log("repaired settings: " + fixedNames.join(", ")); done(); };
						tx.onerror = tx.onabort = function () { try { db.close(); } catch (e) { } done(); };
						var cur = st.openKeyCursor ? st.openKeyCursor() : st.openCursor();
						cur.onsuccess = function () {
							var c = cur.result;
							if (!c) return;
							var k = c.key, p = (k && k.length) ? k[0] : k;
							if (typeof p !== "string") { c.continue(); return; }
							if (p.lastIndexOf("resourcepacks/", 0) === 0) { c.continue(["resourcepacks/\uffff"]); return; }
							if (p.lastIndexOf("saves/", 0) === 0) { c.continue(["saves/\uffff"]); return; }
							if (isJsonPath(p)) {
								var g = st.get([p]);
								g.onsuccess = function () {
									var r = g.result;
									if (!r) return;
									var fixed = fixFor(p, bytesOf(r.data));
									if (!fixed) return;
									r.data = fixed.slice().buffer;
									nativePut.call(st, r);
									fixedNames.push(p);
								};
							}
							c.continue();
						};
						cur.onerror = function () { };
					};
				});
				var before = window.__chromiumPacksReady;
				window.__chromiumPacksReady = Promise.all([before ? before.catch(function () { }) : null, repair]);
			})();
			/* chromium-settings-fix-end */
			(function () {
				if (window.__chromiumSrvPatched || typeof WebSocket !== "function") return;
				window.__chromiumSrvPatched = true;
				var NativeWS = WebSocket, nativeSend = NativeWS.prototype.send, cache = {};
				function log(m) { try { console.log("[Chromium] " + m); } catch (e) { } }
				function isIP(h) { return /^\d{1,3}(\.\d{1,3}){3}$/.test(h) || h.indexOf(":") >= 0; }
				function timeout(p, ms) {
					return new Promise(function (res, rej) {
						var t = setTimeout(function () { rej(new Error("timeout")); }, ms);
						p.then(function (v) { clearTimeout(t); res(v); }, function (e) { clearTimeout(t); rej(e); });
					});
				}
				function parse(j) {
					var a = ((j && j.Answer) || []).filter(function (r) { return r && r.type === 33 && typeof r.data === "string"; }).map(function (r) {
						var p = r.data.trim().split(/\s+/);
						return { pr: +p[0], w: +p[1], port: +p[2], host: String(p[3] || "").replace(/\.$/, "") };
					}).filter(function (r) { return r.host && r.port > 0 && r.port < 65536; });
					a.sort(function (x, y) { return (x.pr - y.pr) || (y.w - x.w); });
					return a[0] || null;
				}
				function query(url, headers) {
					return fetch(url, { headers: headers || {}, credentials: "omit", cache: "no-store" }).then(function (r) {
						if (!r.ok) throw new Error("HTTP " + r.status);
						return r.json();
					}).then(parse);
				}
				function lookup(host) {
					var c = cache[host];
					if (c && c.exp > Date.now()) return c.p;
					var name = encodeURIComponent("_minecraft._tcp." + host);
					var p = timeout(query("https://dns.google/resolve?name=" + name + "&type=SRV").catch(function () {
						return query("https://cloudflare-dns.com/dns-query?name=" + name + "&type=SRV", { accept: "application/dns-json" });
					}), 4000).catch(function () { return null; });
					cache[host] = { p: p, exp: Date.now() + 600000 };
					return p;
				}
				// Regions: players per day for each Wisp region (once per browser per region per day, Los Angeles time)
				var REGIONS = window.CHROMIUM_REGIONS = window.CHROMIUM_REGIONS || [
					{ id: "nae", name: "New York (NAE)", url: "wss://140-82-13-220.sslip.io/", country: "us" },
					{ id: "naw", name: "Los Angeles (NAW)", url: "wss://149-28-90-55.sslip.io/", country: "us" }
				];
				function regionDay() {
					try { return new Intl.DateTimeFormat("en-CA", { timeZone: "America/Los_Angeles", year: "numeric", month: "2-digit", day: "2-digit" }).format(new Date()).replace(/-/g, ""); }
					catch (e) { var d = new Date(); return "" + d.getUTCFullYear() + ("0" + (d.getUTCMonth() + 1)).slice(-2) + ("0" + d.getUTCDate()).slice(-2); }
				}
				function countRegion(url) {
					try {
						var u = String(url || "").toLowerCase().replace(/\/+$/, ""), r = null;
						for (var i = 0; i < REGIONS.length; i++) if (String(REGIONS[i].url).toLowerCase().replace(/\/+$/, "") === u) r = REGIONS[i];
						if (!r) return;
						var day = regionDay(), k = "chromium.region." + r.id + ".day";
						if (localStorage.getItem(k) === day) return;
						localStorage.setItem(k, day);
						fetch("https://abacus.jasoncameron.dev/hit/chromium-client-maz35/wisp-" + r.id + "-d" + day, { credentials: "omit", cache: "no-store" })
							.then(function (res) { if (!res.ok) localStorage.removeItem(k); }, function () { localStorage.removeItem(k); });
						var c = window.__chromiumRegionCounts; if (c) c.t = 0; // refresh the Regions screen numbers
					} catch (e) { }
				}
				function bytesOf(d) {
					if (d instanceof ArrayBuffer) return new Uint8Array(d);
					if (ArrayBuffer.isView(d)) return new Uint8Array(d.buffer, d.byteOffset, d.byteLength);
					return null;
				}
				function PatchedWebSocket(url, protocols) {
					var ws = protocols === undefined ? new NativeWS(url) : new NativeWS(url, protocols);
					var st = { wisp: 0, queue: null };
					ws.__chromiumWisp = st;
					// A Wisp v1 relay greets with CONTINUE on stream 0 (9 bytes) before anything else.
					ws.addEventListener("message", function (e) {
						if (st.wisp !== 0) return;
						var b = e.data instanceof ArrayBuffer ? new Uint8Array(e.data) : null;
						st.wisp = (b && b.length === 9 && b[0] === 3 && b[1] === 0 && b[2] === 0 && b[3] === 0 && b[4] === 0) ? 1 : 2;
					});
					return ws;
				}
				PatchedWebSocket.prototype = NativeWS.prototype;
				Object.setPrototypeOf(PatchedWebSocket, NativeWS);
				window.WebSocket = PatchedWebSocket;
				NativeWS.prototype.send = function (data) {
					var st = this.__chromiumWisp;
					if (!st || st.wisp !== 1) return nativeSend.call(this, data);
					if (st.queue) { st.queue.push(data); return; }
					var b = bytesOf(data);
					// CONNECT: type 1, stream id (4), stream type 1 = TCP, port (u16 LE), host
					if (!b || b.length < 10 || b[0] !== 1 || b[5] !== 1) return nativeSend.call(this, data);
					var port = b[6] | (b[7] << 8), host;
					try { host = new TextDecoder().decode(b.subarray(8)).trim().toLowerCase(); } catch (e) { return nativeSend.call(this, data); }
					// voice chat: the voice server sits on the host the game connects to, through the same relay
					window.__chromiumLastGameHost = host; window.__chromiumLastWispUrl = this.url;
					countRegion(this.url);
					if (port !== 25565 || isIP(host) || host.indexOf(".") < 0) return nativeSend.call(this, data);
					var self = this, head = b.slice(0, 6);
					st.queue = [];
					lookup(host).then(function (r) {
						var out = data;
						if (r && !(r.host.toLowerCase() === host && r.port === port)) {
							var hb = new TextEncoder().encode(r.host), nb = new Uint8Array(8 + hb.length);
							nb.set(head, 0); nb[6] = r.port & 255; nb[7] = (r.port >> 8) & 255; nb.set(hb, 8);
							out = nb.buffer;
							window.__chromiumLastGameHost = r.host;
							log(host + " -> " + r.host + ":" + r.port + " (SRV record)");
						}
						var q = st.queue; st.queue = null;
						if (self.readyState !== 1) return;
						try { nativeSend.call(self, out); for (var i = 0; i < q.length; i++) nativeSend.call(self, q[i]); } catch (e) { }
					});
				};
			})();
			/* chromium-native-ping-v1 */
			(function () {
				// Native Ping (Oct 23): when "Chromium Client Native Ping.exe" runs on this PC (download
				// version), Java servers connect through it on 127.0.0.1 instead of a Wisp VPS, so the PC
				// talks straight to the server = the same ping as Java. Without the app nothing changes.
				// On the website it is only used after opting in (localStorage chromium.nativeping = "1").
				var LOCAL = "ws://127.0.0.1:41725/";
				var Prev = window.WebSocket;
				if (typeof Prev !== "function" || window.__chromiumNativePing) return;
				var NP = window.__chromiumNativePing = { on: false, url: LOCAL, checking: null, last: 0 };
				function log(m) { try { console.log("[Chromium] " + m); } catch (e) { } }
				function allowedHere() {
					if (location.protocol === "file:") return true;
					try { return localStorage.getItem("chromium.nativeping") === "1"; } catch (e) { return false; }
				}
				function norm(u) { return String(u || "").toLowerCase().replace(/\/+$/, ""); }
				function isRelay(u) {
					var n = norm(u);
					if (!/^wss?:\/\//.test(n) || n === norm(LOCAL)) return false;
					if (n === norm("wss://140-82-13-220.sslip.io/")) return true;
					try { var l = localStorage.getItem("chromium.wisp.url"); if (l && norm(l) === n) return true; } catch (e) { }
					var R = window.CHROMIUM_REGIONS || [];
					for (var i = 0; i < R.length; i++) if (R[i] && norm(R[i].url) === n) return true;
					return false;
				}
				// "Relay" mode: wss://<relay>/minecraft?target=host%3Aport (raw Minecraft bytes) -> same path on the app
				function proxyTarget(u) {
					var m = /^wss?:\/\/([^\/?#]+)(\/minecraft\/?\?[^#]*target=[^#]*)/i.exec(String(u || ""));
					if (!m || /^127\.0\.0\.1(:|$)|^localhost(:|$)/i.test(m[1])) return null;
					return LOCAL.replace(/\/$/, "") + m[2];
				}
				function mapUrl(u) { return isRelay(u) ? LOCAL : proxyTarget(u); }
				function probe() {
					if (NP.checking) return NP.checking;
					NP.last = Date.now();
					NP.checking = new Promise(function (resolve) {
						var ws, done = false;
						function finish(ok) {
							if (done) return; done = true;
							try { ws.close(); } catch (e) { }
							if (ok && !NP.on && !NP.said) { NP.said = true; log("Native Ping is ON: servers connect straight from this PC"); }
							if (!ok && NP.said && !NP.on) log("Native Ping app not running, using the normal relay");
							NP.on = ok; NP.checking = null; resolve(ok);
						}
						try { ws = new Prev(LOCAL); } catch (e) { NP.checking = null; resolve(false); return; }
						ws.binaryType = "arraybuffer";
						ws.onmessage = function (e) {
							var b = e.data instanceof ArrayBuffer ? new Uint8Array(e.data) : null;
							finish(!!(b && b.length === 9 && b[0] === 3 && b[1] === 0 && b[2] === 0 && b[3] === 0 && b[4] === 0));
						};
						ws.onerror = ws.onclose = function () { finish(false); };
						setTimeout(function () { finish(false); }, 6000); // a missing app fails at once; this is only a safety net
					});
					return NP.checking;
				}
				function LocalWS(url, protocols) {
					var mapped = mapUrl(url), use = NP.on && !!mapped, ws;
					if (!use && !NP.on && mapped && allowedHere() && Date.now() - NP.last > 4000) probe(); // app started later: next connection uses it
					var target = use ? mapped : url;
					ws = protocols === undefined ? new Prev(target) : new Prev(target, protocols);
					if (use) {
						var opened = false;
						ws.addEventListener("open", function () { opened = true; });
						ws.addEventListener("close", function () { if (!opened) { NP.on = false; probe(); } }); // re-check: back on at once if the app is still there
					}
					return ws;
				}
				LocalWS.prototype = Prev.prototype;
				Object.setPrototypeOf(LocalWS, Prev);
				window.WebSocket = LocalWS;
				if (!allowedHere()) return;
				var ready = probe();
				var before = window.__chromiumPacksReady;
				window.__chromiumPacksReady = Promise.all([before ? before.catch(function () { }) : null, ready]);
				// small "Native Ping ON" badge once the game is up
				ready.then(function (ok) {
					if (!ok) return;
					var tries = 0, t = setInterval(function () {
						if (!window.__eaglerGameReady && ++tries < 240) return;
						clearInterval(t);
						try {
							var d = document.createElement("div");
							d.textContent = "\u26A1 Native Ping ON";
							d.style.cssText = "position:fixed;top:14px;right:14px;z-index:2147483646;padding:8px 14px;border-radius:999px;font:600 14px system-ui,sans-serif;color:#eafff2;background:linear-gradient(135deg,rgba(34,197,94,.55),rgba(16,185,129,.35));border:1px solid rgba(134,239,172,.6);backdrop-filter:blur(10px);-webkit-backdrop-filter:blur(10px);box-shadow:0 6px 24px rgba(16,185,129,.35);pointer-events:none;transition:opacity .6s,transform .6s;opacity:0;transform:translateY(-8px)";
							document.body.appendChild(d);
							requestAnimationFrame(function () { d.style.opacity = "1"; d.style.transform = "none"; });
							setTimeout(function () { d.style.opacity = "0"; d.style.transform = "translateY(-8px)"; setTimeout(function () { try { d.remove(); } catch (e) { } }, 700); }, 5000);
						} catch (e) { }
					}, 500);
				});
			})();
			/* chromium-native-ping-end */
			(function () {
				// People Per Day: counts this person once per 24 hours on the shared counter the
				// launcher shows (same flags as the launcher, so opening both counts once).
				try {
					var API = "https://abacus.jasoncameron.dev/hit/chromium-client-maz35/", DAY = 86400000, now = Date.now();
					function pad(n) { return (n < 10 ? "0" : "") + n; }
					var d = new Date(now), day = "d" + d.getUTCFullYear() + pad(d.getUTCMonth() + 1) + pad(d.getUTCDate()), hour = day.replace("d", "h") + pad(d.getUTCHours());
					var last = +localStorage.getItem("chromium.ppd.last") || 0;
					if (now - last >= DAY) fetch(API + hour, { credentials: "omit", cache: "no-store" }).then(function (r) { if (r.ok) localStorage.setItem("chromium.ppd.last", String(now)); }).catch(function () { });
					if (localStorage.getItem("chromium.ppd.day") !== day) fetch(API + day, { credentials: "omit", cache: "no-store" }).then(function (r) { if (r.ok) localStorage.setItem("chromium.ppd.day", day); }).catch(function () { });
				} catch (e) { }
			})();
			/* chromium-voice-v1 */
			/* Chromium Client voice chat engine for Simple Voice Chat servers.
			   The Java side (Simple Voice Chat's menus, keys and server handshake) calls window.chromiumVoice:
			     start(cfgJson)  - after the server sent its voice secret
			     tick(stateJson) - every client tick: settings, keys, camera and nearby players; returns status JSON
			     cam(...)        - every frame: camera position and orientation for 3D sound
			     stop()          - leave the server / turn voice chat off
			   Everything heavy runs here, off the game thread: microphone capture in an AudioWorklet,
			   Opus through the browser's own WebCodecs encoder/decoder, AES-GCM through WebCrypto,
			   UDP to the voice server through the Wisp relay, and 3D playback through Web Audio. */
			(function () {
				"use strict";
				if (window.chromiumVoice) return;

				var LOG = function () { try { console.log.apply(console, ["[ChromiumVoice]"].concat([].slice.call(arguments))); } catch (e) { } };
				var FRAME = 960, RATE = 48000, MAX_PAYLOAD = 1275;
				var T_MIC = 1, T_PLAYER = 2, T_GROUP = 3, T_LOCATION = 4, T_AUTH = 5, T_AUTH_ACK = 6, T_PING = 7, T_KEEPALIVE = 8, T_CHECK = 9, T_CHECK_ACK = 10;

				/* ------------------------------------------------------------ bytes */
				function Writer() { this.b = new Uint8Array(256); this.n = 0; }
				Writer.prototype.need = function (k) { if (this.n + k > this.b.length) { var nb = new Uint8Array(Math.max(this.b.length * 2, this.n + k)); nb.set(this.b.subarray(0, this.n)); this.b = nb; } };
				Writer.prototype.u8 = function (v) { this.need(1); this.b[this.n++] = v & 255; return this; };
				Writer.prototype.bytes = function (a) { this.need(a.length); this.b.set(a, this.n); this.n += a.length; return this; };
				Writer.prototype.varint = function (v) { v = v >>> 0; while (v >= 0x80) { this.u8((v & 0x7f) | 0x80); v >>>= 7; } return this.u8(v); };
				Writer.prototype.byteArray = function (a) { return this.varint(a.length).bytes(a); };
				Writer.prototype.long = function (v) { /* v: Number (safe integer) */ var hi = Math.floor(v / 4294967296), lo = v >>> 0; this.need(8); var d = new DataView(this.b.buffer, this.b.byteOffset); d.setInt32(this.n, hi); d.setUint32(this.n + 4, lo); this.n += 8; return this; };
				Writer.prototype.bool = function (v) { return this.u8(v ? 1 : 0); };
				Writer.prototype.done = function () { return this.b.slice(0, this.n); };

				function Reader(a) { this.a = a; this.p = 0; this.d = new DataView(a.buffer, a.byteOffset, a.byteLength); }
				Reader.prototype.u8 = function () { if (this.p >= this.a.length) throw new Error("eof"); return this.a[this.p++]; };
				Reader.prototype.i8 = function () { var v = this.u8(); return v > 127 ? v - 256 : v; };
				Reader.prototype.varint = function () { var v = 0, s = 0, b; do { b = this.u8(); v |= (b & 0x7f) << s; s += 7; if (s > 35) throw new Error("varint"); } while (b & 0x80); return v >>> 0; };
				Reader.prototype.take = function (k) { if (this.p + k > this.a.length) throw new Error("eof"); var r = this.a.subarray(this.p, this.p + k); this.p += k; return r; };
				Reader.prototype.byteArray = function (max) { var k = this.varint(); if (k > max) throw new Error("too big"); return this.take(k).slice(); };
				Reader.prototype.long = function () { var hi = this.d.getInt32(this.p), lo = this.d.getUint32(this.p + 4); this.p += 8; return hi * 4294967296 + lo; };
				Reader.prototype.float = function () { var v = this.d.getFloat32(this.p); this.p += 4; return v; };
				Reader.prototype.double = function () { var v = this.d.getFloat64(this.p); this.p += 8; return v; };
				Reader.prototype.uuid = function () { return hex(this.take(16)); };
				Reader.prototype.utf = function (max) { var k = this.varint(); if (k > max * 3) throw new Error("utf"); return new TextDecoder().decode(this.take(k)); };

				function clean(v) { return v == null ? "" : String(v).replace(/[\t\n\r]/g, " "); }
				function hex(a) { var s = ""; for (var i = 0; i < a.length; i++) s += (a[i] < 16 ? "0" : "") + a[i].toString(16); return s; }
				function unhex(s) { s = String(s).replace(/-/g, ""); var a = new Uint8Array(s.length / 2); for (var i = 0; i < a.length; i++) a[i] = parseInt(s.substr(i * 2, 2), 16); return a; }
				function b64(s) { var bin = atob(s), a = new Uint8Array(bin.length); for (var i = 0; i < bin.length; i++) a[i] = bin.charCodeAt(i); return a; }

				/* SVC levels: highest sample in dB, clamped to [-127, 0] */
				function levelDb(pcm) {
					var hi = 0;
					for (var i = 0; i < pcm.length; i++) { var v = pcm[i] < 0 ? -pcm[i] : pcm[i]; if (v > hi) hi = v; }
					if (hi === 0) return -127;
					var db = 20 * Math.log10(Math.min(hi, 32767) / 32768);
					return db > 0 ? 0 : (db < -127 ? -127 : db);
				}

				/* ------------------------------------------------------------ state */
				var S = {
					cfg: null, key: null, ws: null, open: false, authed: false, connected: false, failed: null,
					lastKeepAlive: -1, authTimer: 0, seq: 0, stopSent: true, hasSent: false,
					set: { type: "PTT", ptt: false, whisperKey: false, muted: false, disabled: false, threshold: -50, gain: 0, agc: true, denoise: true,
						voiceDelay: 25, pttDelay: 5, volume: 1, outBuf: 5, packetThreshold: 3, audioType: "NORMAL", locked: false, testing: false, other: 1 },
					players: {}, volumes: {}, catVolumes: {}, cam: [0, 0, 0, 0, 0, -1, 0, 1, 0], camId: "",
					micState: { activating: false, whispering: false, delay: 0, wdelay: 0, maxVol: [], idx: 0 },
					level: -127, micErr: null, permission: "", talks: [], ownTalking: false, ownWhisper: false
				};

				/* ------------------------------------------------------------ audio context */
				var ctx = null, master = null, unlockBound = false;
				function audio() {
					if (!ctx) {
						var AC = window.AudioContext || window.webkitAudioContext;
						try { ctx = new AC({ sampleRate: RATE, latencyHint: "interactive" }); } catch (e) { ctx = new AC(); }
						master = ctx.createGain(); master.connect(ctx.destination);
					}
					if (ctx.state !== "running") {
						ctx.resume().catch(function () { });
						if (!unlockBound) {
							unlockBound = true;
							var unlock = function () { if (ctx && ctx.state !== "running") ctx.resume().catch(function () { }); };
							["keydown", "mousedown", "pointerdown", "touchstart"].forEach(function (t) { window.addEventListener(t, unlock, true); });
						}
					}
					return ctx;
				}

				/* ------------------------------------------------------------ crypto (AES-GCM, 12 byte IV, 128 bit tag) */
				function encrypt(plain) {
					var iv = crypto.getRandomValues(new Uint8Array(12));
					return crypto.subtle.encrypt({ name: "AES-GCM", iv: iv, tagLength: 128 }, S.key, plain).then(function (ct) {
						var out = new Uint8Array(12 + ct.byteLength); out.set(iv, 0); out.set(new Uint8Array(ct), 12); return out;
					});
				}
				function decrypt(payload) {
					return crypto.subtle.decrypt({ name: "AES-GCM", iv: payload.subarray(0, 12), tagLength: 128 }, S.key, payload.subarray(12)).then(function (p) { return new Uint8Array(p); });
				}

				/* ------------------------------------------------------------ Wisp UDP */
				var STREAM = 1;
				function wispUrl() {
					try { if (window.__chromiumLastWispUrl) return String(window.__chromiumLastWispUrl); } catch (e) { }
					try { var w = globalThis.wispcraft; if (w && w.wispUrl) return String(w.wispUrl); } catch (e) { }
					try { var l = localStorage.getItem("chromium.wisp.url"); if (l) return l; } catch (e) { }
					return "wss://140-82-13-220.sslip.io/";
				}
				function wispPacket(type, stream, payload) {
					var b = new Uint8Array(5 + payload.length); b[0] = type; new DataView(b.buffer).setUint32(1, stream, true); b.set(payload, 5); return b;
				}
				function connectWisp() {
					var host = S.cfg.host, port = S.cfg.port;
					var ws;
					try { ws = new WebSocket(S.cfg.wisp || wispUrl()); } catch (e) { fail("relay: " + e); return; }
					ws.binaryType = "arraybuffer";
					S.ws = ws;
					ws.onmessage = function (ev) {
						if (S.ws !== ws) return;
						var d = new Uint8Array(ev.data); if (d.length < 5) return;
						var type = d[0], sid = new DataView(d.buffer, d.byteOffset).getUint32(1, true);
						if (type === 3 && sid === 0 && !S.open) {
							var h = new TextEncoder().encode(host), c = new Uint8Array(3 + h.length);
							c[0] = 2; c[1] = port & 255; c[2] = (port >> 8) & 255; c.set(h, 3);
							ws.send(wispPacket(1, STREAM, c));
							S.open = true;
							LOG("voice stream open to", host + ":" + port);
							sendAuth();
						} else if (type === 2 && sid === STREAM) {
							onDatagram(d.subarray(5));
						} else if (type === 4 && sid === STREAM) {
							var r = d[5];
							if (r === 0x48 || r === 0x44 || r === 0x41) fail(r === 0x48 ? "Your voice relay doesn't allow voice chat yet" : "Voice server unreachable (" + r + ")");
							else retry(ws, "voice stream closed (" + r + ")");
						}
					};
					ws.onclose = function () { if (S.ws === ws) retry(ws, "relay disconnected"); };
					ws.onerror = function () { };
				}
				/* the voice server or relay dropped us: try again a few times before giving up */
				function retry(ws, why) {
					if (S.ws !== ws || !S.cfg) return;
					S.ws = null; S.open = false; S.authed = false; S.connected = false;
					try { ws.close(); } catch (e) { }
					S.retries = (S.retries || 0) + 1;
					if (S.retries > 8) { fail("Lost the voice chat connection (" + why + ")"); return; }
					LOG(why + ", reconnecting (" + S.retries + ")");
					var cfg = S.cfg;
					setTimeout(function () { if (S.cfg === cfg && !S.ws && !S.failed) connectWisp(); }, Math.min(8000, 1000 * S.retries));
				}
				function sendRaw(bytes) {
					if (S.ws && S.open && S.ws.readyState === 1) { S.ws.send(wispPacket(2, STREAM, bytes)); return true; }
					return false;
				}
				/* client frame: 0xFF, player UUID, VarInt length + encrypted payload */
				function sendPacket(type, bodyWriter) {
					if (!S.key || !S.open) return Promise.resolve(false);
					var w = new Writer().u8(type); if (bodyWriter) bodyWriter(w);
					return encrypt(w.done()).then(function (enc) {
						var f = new Writer().u8(0xFF).bytes(S.uuid).byteArray(enc);
						return sendRaw(f.done());
					}).catch(function (e) { LOG("send failed", e); return false; });
				}
				function sendAuth() {
					if (!S.cfg) return;
					if (!S.authed) sendPacket(T_AUTH, function (w) { w.bytes(S.uuid).bytes(S.secret); });
					else if (!S.connected) sendPacket(T_CHECK);
				}
				function onDatagram(data) {
					var r = new Reader(data);
					try { if (r.u8() !== 0xFF) return; } catch (e) { return; }
					var payload; try { payload = r.byteArray(2048); } catch (e) { return; }
					decrypt(payload).then(function (plain) { handle(new Reader(plain)); }, function () { /* wrong key or damaged */ });
				}
				function handle(r) {
					var type;
					try { type = r.u8(); } catch (e) { return; }
					if (type === T_AUTH_ACK) {
						if (!S.authed) { S.authed = true; LOG("server accepted the login"); sendAuth(); }
					} else if (type === T_CHECK_ACK) {
						if (S.authed && !S.connected) { S.connected = true; S.retries = 0; S.lastKeepAlive = Date.now(); LOG("voice chat connected"); }
					} else if (type === T_KEEPALIVE) {
						S.lastKeepAlive = Date.now(); sendPacket(T_KEEPALIVE);
					} else if (type === T_PING) {
						var id = r.take(16).slice(), ts = r.long();
						sendPacket(T_PING, function (w) { w.bytes(id).long(ts); });
					} else if (type === T_PLAYER || type === T_GROUP || type === T_LOCATION) {
						var p = { type: type };
						try {
							p.channel = r.uuid(); p.sender = r.uuid();
							if (type === T_LOCATION) p.loc = [r.double(), r.double(), r.double()];
							p.data = r.byteArray(MAX_PAYLOAD); p.seq = r.long();
							if (type !== T_GROUP) p.distance = r.float();
							var flags = r.i8();
							p.whisper = type === T_PLAYER && (flags & 1) !== 0;
							p.category = (flags & 2) ? r.utf(16) : null;
						} catch (e) { return; }
						receive(p);
					}
				}

				/* ------------------------------------------------------------ microphone */
				var mic = { stream: null, node: null, source: null, starting: false, encoder: null, encoderApp: "", sink: null };
				var WORKLET = "class F extends AudioWorkletProcessor{constructor(){super();this.b=new Float32Array(960);this.n=0;}" +
					"process(i){var c=i[0]&&i[0][0];if(c){for(var k=0;k<c.length;k++){this.b[this.n++]=c[k];if(this.n===960){this.port.postMessage(this.b);this.b=new Float32Array(960);this.n=0;}}}return true;}}" +
					"registerProcessor('chromium-voice-mic',F);";
				function startMic() {
					if (mic.stream || mic.starting) return;
					if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) { S.micErr = "This browser has no microphone access"; return; }
					mic.starting = true;
					var a = audio();
					navigator.mediaDevices.getUserMedia({ audio: { channelCount: 1, echoCancellation: true, noiseSuppression: !!S.set.denoise, autoGainControl: !!S.set.agc } })
						.then(function (stream) {
							mic.stream = stream; S.permission = "granted"; mic.agc = !!S.set.agc; mic.dn = !!S.set.denoise;
							if (!S.cfg && !S.set.testing) { stopMic(); return; }
							var url = URL.createObjectURL(new Blob([WORKLET], { type: "text/javascript" }));
							return a.audioWorklet.addModule(url).then(function () {
								mic.source = a.createMediaStreamSource(stream);
								mic.node = new AudioWorkletNode(a, "chromium-voice-mic", { numberOfInputs: 1, numberOfOutputs: 0, channelCount: 1, channelCountMode: "explicit" });
								mic.node.port.onmessage = function (e) { onMicFrame(e.data); };
								mic.source.connect(mic.node);
								mic.starting = false; S.micErr = null;
								LOG("microphone on");
							});
						})
						.catch(function (e) {
							mic.starting = false;
							S.permission = (e && e.name === "NotAllowedError") ? "denied" : "error";
							S.micErr = S.permission === "denied" ? "Microphone blocked. Allow it in the browser's address bar." : "No microphone found";
							LOG("microphone failed", e && e.name);
						});
				}
				function stopMic() {
					try { if (mic.source) mic.source.disconnect(); } catch (e) { }
					try { if (mic.node) { mic.node.port.onmessage = null; mic.node.disconnect(); } } catch (e) { }
					if (mic.stream) mic.stream.getTracks().forEach(function (t) { t.stop(); });
					mic.stream = mic.node = mic.source = null; mic.starting = false;
					closeEncoder();
				}
				/* VolumeManager.adjustVolume: gain in dB, limited so the loudest of the last 50 frames never clips */
				function adjustVolume(pcm, gainDb) {
					var maxMul = gainDb <= -40 ? 0 : Math.pow(10, gainDb / 20), hi = 0;
					for (var i = 0; i < pcm.length; i++) { var v = pcm[i] <= -32768 ? 32767 : Math.abs(pcm[i]); if (v > hi) hi = v; }
					var m = S.micState; m.maxVol[m.idx] = hi === 0 ? maxMul : Math.min(maxMul, 32766 / hi); m.idx = (m.idx + 1) % 50;
					var min = -1; for (var k = 0; k < m.maxVol.length; k++) { var x = m.maxVol[k]; if (x >= 0 && (min < 0 || x < min)) min = x; }
					var mul = Math.min(min, maxMul);
					for (var j = 0; j < pcm.length; j++) pcm[j] = Math.trunc(pcm[j] * mul);
				}
				function onMicFrame(f) {
					var set = S.set, m = S.micState;
					var pcm = new Int16Array(FRAME);
					for (var i = 0; i < FRAME; i++) { var s = f[i] * 32768; pcm[i] = s > 32767 ? 32767 : (s < -32768 ? -32768 : Math.trunc(s)); }
					if (!set.agc) adjustVolume(pcm, set.gain);
					S.level = levelDb(pcm);
					var testing = set.testing;
					/* MicrophoneProcessor.process (PTT or voice activation, plus whisper key) */
					var a;
					if (set.type === "VOICE") a = (set.muted && !testing) ? false : S.level > set.threshold;
					else a = set.ptt || testing;
					if (set.type === "VOICE" && set.muted && !testing) { m.activating = false; m.whispering = false; m.delay = 0; m.wdelay = 0; }
					if (a) { m.delay = set.type === "VOICE" ? set.voiceDelay : set.pttDelay; m.activating = true; }
					else if (m.delay > 0) { m.delay--; m.activating = true; } else m.activating = false;
					if (a) { m.whispering = set.whisperKey; m.wdelay = 0; }
					else {
						if (set.whisperKey) { m.wdelay = set.pttDelay; m.whispering = !set.muted; }
						else if (m.wdelay > 0) { m.wdelay--; m.whispering = !set.muted; } else m.whispering = false;
					}
					var transmit = m.activating || m.whispering;
					S.ownTalking = !set.locked && transmit; S.ownWhisper = m.whispering;
					if (testing && (set.raw || transmit)) playLocal(pcm);
					if (set.locked || set.disabled || !transmit || !S.connected) { flushIfNeeded(); return; }
					encodeAndSend(pcm, m.whispering);
				}
				function codecApp(c) { return c === "AUDIO" ? "audio" : (c === "RESTRICTED_LOWDELAY" ? "lowdelay" : "voip"); }
				function ensureEncoder() {
					var app = codecApp(S.cfg && S.cfg.codec);
					if (mic.encoder && mic.encoder.state === "configured" && mic.encoderApp === app) return mic.encoder;
					closeEncoder();
					if (typeof AudioEncoder === "undefined") { S.micErr = "This browser can't encode voice (needs WebCodecs)"; return null; }
					var enc = new AudioEncoder({
						output: function (chunk) {
							var data = new Uint8Array(chunk.byteLength); chunk.copyTo(data);
							if (data.length > MAX_PAYLOAD || data.length === 0) return;
							var seq = S.seq++, wh = !!enc.__wq.shift();
							sendPacket(T_MIC, function (w) { w.byteArray(data).long(seq).bool(wh); });
							S.stopSent = false;
						},
						error: function (e) { LOG("encoder error", e); closeEncoder(); }
					});
					try {
						enc.configure({ codec: "opus", sampleRate: RATE, numberOfChannels: 1, bitrate: 32000,
							opus: { frameDuration: 20000, application: app, useinbandfec: true, packetlossperc: 5, format: "opus" } });
					} catch (e) {
						try { enc.configure({ codec: "opus", sampleRate: RATE, numberOfChannels: 1, bitrate: 32000 }); } catch (e2) { S.micErr = "Opus encoder unavailable"; return null; }
					}
					enc.__wq = [];
					mic.encoder = enc; mic.encoderApp = app; mic.ts = 0;
					return enc;
				}
				function closeEncoder() { if (mic.encoder) { try { mic.encoder.close(); } catch (e) { } mic.encoder = null; } }
				function encodeAndSend(pcm, whispering) {
					var enc = ensureEncoder(); if (!enc) return;
					enc.__wq.push(whispering);
					var f32 = new Float32Array(FRAME); for (var i = 0; i < FRAME; i++) f32[i] = pcm[i] / 32768;
					var ad = new AudioData({ format: "f32", sampleRate: RATE, numberOfFrames: FRAME, numberOfChannels: 1, timestamp: mic.ts, data: f32 });
					mic.ts += 20000;
					try { enc.encode(ad); } catch (e) { LOG("encode failed", e); }
					ad.close();
					S.hasSent = true;
				}
				function flushIfNeeded() {
					if (!S.hasSent) return;
					S.hasSent = false;
					var send = function () { if (!S.stopSent) { S.stopSent = true; var seq = S.seq++; sendPacket(T_MIC, function (w) { w.byteArray(new Uint8Array(0)).long(seq).bool(false); }); } };
					var e = mic.encoder; mic.encoder = null;
					if (e && e.state === "configured") e.flush().then(function () { try { e.close(); } catch (x) { } send(); }, function () { send(); });
					else send();
				}
				/* mic test: hear yourself */
				var localCh = null;
				function playLocal(pcm) {
					if (!localCh) localCh = { next: 0, gain: null };
					var a = audio(); if (!localCh.gain) { localCh.gain = a.createGain(); localCh.gain.connect(master); }
					localCh.gain.gain.value = S.set.volume;
					var buf = a.createBuffer(1, FRAME, RATE), ch = buf.getChannelData(0);
					for (var i = 0; i < FRAME; i++) ch[i] = pcm[i] / 32768;
					schedule(localCh, buf, localCh.gain);
				}

				/* ------------------------------------------------------------ playback */
				var channels = {};
				function now() { return Date.now(); }
				function channelFor(id) {
					var ch = channels[id];
					if (ch) return ch;
					var a = audio();
					ch = channels[id] = { id: id, lastSeq: -1, lastSeqIn: -1, buffered: [], flushing: false, lastPacket: now(), next: 0, decoder: null,
						gain: a.createGain(), panner: a.createPanner(), pos: null, info: [] };
					ch.panner.panningModel = "equalpower"; ch.panner.distanceModel = "linear"; ch.panner.rolloffFactor = 1;
					ch.gain.connect(ch.panner); ch.panner.connect(master);
					return ch;
				}
				function closeChannel(ch) {
					try { if (ch.decoder) ch.decoder.close(); } catch (e) { }
					try { ch.gain.disconnect(); ch.panner.disconnect(); } catch (e) { }
					delete channels[ch.id];
				}
				function makeDecoder(ch) {
					if (typeof AudioDecoder === "undefined") return null;
					var dec = new AudioDecoder({
						output: function (ad) {
							var info = ch.info.shift();
							var a = audio(), n = ad.numberOfFrames, buf = a.createBuffer(1, n, RATE);
							var f = new Float32Array(n);
							try { ad.copyTo(f, { planeIndex: 0, format: "f32-planar" }); } catch (e) { try { ad.copyTo(f, { planeIndex: 0 }); } catch (e2) { } }
							ad.close();
							buf.copyToChannel(f, 0);
							if (info) { play(ch, buf, f, info); if (V._onPlay) V._onPlay(info, f); }
						},
						error: function (e) { LOG("decoder error", e); ch.decoder = null; }
					});
					try { dec.configure({ codec: "opus", sampleRate: RATE, numberOfChannels: 1 }); } catch (e) { return null; }
					return dec;
				}
				/* AudioPacketBuffer: hold back slightly out-of-order packets */
				function receive(p) {
					if (!S.connected || S.set.disabled) return;
					var ch = channelFor(p.channel);
					ch.lastPacket = now();
					var th = S.set.packetThreshold;
					if (th <= 0) { process(ch, p); return; }
					var out = [];
					if (p.seq !== ch.lastSeqIn + 1 && ch.lastSeqIn >= 0) {
						if (p.data.length === 0) ch.flushing = true;
						ch.buffered.push(p); ch.buffered.sort(function (x, y) { return x.seq - y.seq; });
					} else { ch.lastSeqIn = p.seq; out.push(p); }
					/* release in order */
					for (;;) {
						if (ch.flushing) { if (!ch.buffered.length) { ch.flushing = false; break; } }
						else if (ch.buffered.length <= th) {
							if (!ch.buffered.length || ch.buffered[0].seq !== ch.lastSeqIn + 1) break;
						}
						var q = ch.buffered.shift(); ch.lastSeqIn = q.seq; out.push(q);
					}
					for (var i = 0; i < out.length; i++) process(ch, out[i]);
				}
				function process(ch, p) {
					if (!(ch.lastSeq < 0 || p.seq > ch.lastSeq)) return;
					if (p.data.length === 0) {
						ch.lastSeq = -1; ch.lastSeqIn = -1; ch.buffered = []; ch.next = 0;
						try { if (ch.decoder) ch.decoder.close(); } catch (e) { } ch.decoder = null; ch.info = [];
						return;
					}
					var gap = ch.lastSeq >= 0 ? p.seq - (ch.lastSeq + 1) : 0;
					ch.lastSeq = p.seq;
					if (gap > S.set.outBuf) { ch.next = 0; }
					else if (gap > 0 && ch.next) { ch.next += gap * FRAME / RATE; }
					if (!ch.decoder) ch.decoder = makeDecoder(ch);
					if (!ch.decoder) return;
					ch.info.push(p);
					try { ch.decoder.decode(new EncodedAudioChunk({ type: "key", timestamp: p.seq * 20000, data: p.data })); } catch (e) { ch.info.pop(); }
				}
				function schedule(ch, buf, dest) {
					var a = audio(), t = a.currentTime, frame = FRAME / RATE, pre = Math.max(1, S.set.outBuf) * frame;
					if (!ch.next || ch.next < t + 0.005) ch.next = t + pre;           /* (re)start with a small buffer */
					else if (ch.next > t + pre + 8 * frame) ch.next = t + pre;         /* too far behind: catch up */
					var src = a.createBufferSource(); src.buffer = buf; src.connect(dest); src.start(ch.next);
					ch.next += buf.duration;
				}
				function dist(a, b) { var x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2]; return Math.sqrt(x * x + y * y + z * z); }
				function channelVolume(p) {
					var v = S.volumes[p.channel];
					if (v == null) v = p.category != null ? (S.catVolumes[p.category] != null ? S.catVolumes[p.category] : 1) : S.set.other;
					return S.set.volume * v;
				}
				function play(ch, buf, f, p) {
					if (S.set.disabled) return;
					var vol = channelVolume(p), cam = S.cam, pos = null, maxD = 48, talker = p.channel;
					var lvl = -127; { var hi = 0; for (var i = 0; i < f.length; i++) { var v = f[i] < 0 ? -f[i] : f[i]; if (v > hi) hi = v; } lvl = hi <= 0 ? -127 : Math.max(-127, Math.min(0, 20 * Math.log10(hi))); }
					if (p.type === T_PLAYER) {
						var pl = S.players[p.sender];
						if (!pl) return;                                   /* sender not near us: not heard (like SVC) */
						talker = p.sender;
						if (p.sender === S.camId) { pos = null; }
						else {
							vol *= pl[3];                                      /* death fade */
							pos = [pl[0], pl[1], pl[2]];
							if (dist(pos, cam) > p.distance + 1) return;
							maxD = p.distance;
						}
					} else if (p.type === T_LOCATION) {
						pos = p.loc; if (dist(pos, cam) > p.distance + 1) return; maxD = p.distance;
					}
					ch.gain.gain.value = vol;
					var pan = ch.panner;
					if (pos && S.set.audioType !== "OFF") {
						pan.refDistance = maxD / 2; pan.maxDistance = maxD;
						setParam(pan.positionX, pos[0]); setParam(pan.positionY, pos[1]); setParam(pan.positionZ, pos[2]);
					} else {
						/* static: keep the source on the listener */
						pan.refDistance = 1e6; pan.maxDistance = 1e7;
						setParam(pan.positionX, cam[0]); setParam(pan.positionY, cam[1]); setParam(pan.positionZ, cam[2]);
						if (pos) { var d = dist(pos, cam), ref = maxD / 2; ch.gain.gain.value = vol * (d <= ref ? 1 : Math.max(0, 1 - (d - ref) / (maxD - ref))); }
					}
					schedule(ch, buf, ch.gain);
					S.talks.push([talker, p.category || "", p.whisper ? 1 : 0, lvl]);
				}
				function setParam(param, v) { if (param) { try { param.setTargetAtTime(v, audio().currentTime, 0.03); } catch (e) { param.value = v; } } }
				function updateListener() {
					if (!ctx) return;
					var L = ctx.listener, c = S.cam, t = ctx.currentTime;
					if (L.positionX) {
						L.positionX.setTargetAtTime(c[0], t, 0.02); L.positionY.setTargetAtTime(c[1], t, 0.02); L.positionZ.setTargetAtTime(c[2], t, 0.02);
						L.forwardX.setTargetAtTime(c[3], t, 0.02); L.forwardY.setTargetAtTime(c[4], t, 0.02); L.forwardZ.setTargetAtTime(c[5], t, 0.02);
						L.upX.setTargetAtTime(c[6], t, 0.02); L.upY.setTargetAtTime(c[7], t, 0.02); L.upZ.setTargetAtTime(c[8], t, 0.02);
					} else { L.setPosition(c[0], c[1], c[2]); L.setOrientation(c[3], c[4], c[5], c[6], c[7], c[8]); }
				}

				/* ------------------------------------------------------------ lifecycle */
				function fail(msg) { if (!S.failed) { S.failed = msg; LOG(msg); } }
				function resetConnection() {
					if (S.ws) { var ws = S.ws; S.ws = null; try { ws.close(); } catch (e) { } }
					S.open = S.authed = S.connected = false; S.failed = null; S.lastKeepAlive = -1; S.retries = 0;
					clearInterval(S.authTimer); S.authTimer = 0;
					for (var id in channels) closeChannel(channels[id]);
				}
				/* the server address the player typed ("play.example.com:25565") without the port */
				function hintHost(h) {
					h = String(h || "").trim().replace(/^[a-z]+:\/\//i, "").replace(/\/.*$/, "");
					if (!h) return "";
					if (h.charAt(0) === "[") { var e = h.indexOf("]"); return e > 0 ? h.substring(1, e) : h; }
					var parts = h.split(":"); return parts.length === 2 ? parts[0] : h;
				}
				var V = window.chromiumVoice = {
					version: 1,
					start: function (json) {
						var c = JSON.parse(json);
						resetConnection();
						if (!window.crypto || !crypto.subtle) { S.failed = "Voice chat needs a secure (https) page"; return false; }
						if (V.isOff()) { S.failed = "Voice chat is turned off in the launcher"; return false; }
						var host = String(c.host || "");
						if (!host || host === "chromium-voice-host" || host === "127.0.0.1" || host === "localhost") host = window.__chromiumLastGameHost || hintHost(c.hint) || host;
						c.host = host;
						S.cfg = c; S.uuid = unhex(c.uuid); S.secret = b64(c.secret); S.seq = 0; S.stopSent = true; S.hasSent = false;
						audio();
						crypto.subtle.importKey("raw", S.secret, { name: "AES-GCM" }, false, ["encrypt", "decrypt"]).then(function (k) {
							if (S.cfg !== c) return;
							S.key = k; connectWisp();
							S.authTimer = setInterval(function () { if (S.cfg === c && (!S.authed || !S.connected)) sendAuth(); }, 1000);
						}, function (e) { fail("crypto: " + e); });
						LOG("starting voice chat to", host + ":" + c.port, "codec", c.codec);
						return true;
					},
					stop: function () { flushIfNeeded(); resetConnection(); S.cfg = null; S.key = null; stopMic(); },
					/* settings + world state from Java every tick; returns status */
					tick: function (json) {
						var t; try { t = JSON.parse(json); } catch (e) { return "{}"; }
						var set = S.set;
						for (var k in t.s) set[k] = t.s[k];
						S.players = t.p || {}; S.volumes = t.v || {}; S.catVolumes = t.c || {}; S.camId = t.me || "";
						if (master) master.gain.value = set.disabled ? 0 : 1;
						if (mic.stream && (mic.agc !== !!set.agc || mic.dn !== !!set.denoise)) stopMic();
						var wantMic = (S.cfg || set.testing) && !set.disabled && !V.isOff();
						if (wantMic) startMic(); else if (mic.stream && !set.testing && (!S.cfg || set.disabled)) stopMic();
						if (S.connected && S.cfg && S.lastKeepAlive >= 0 && Date.now() - S.lastKeepAlive > S.cfg.keepAlive * 10) fail("Voice chat timed out");
						for (var id in channels) if (now() - channels[id].lastPacket > 30000) closeChannel(channels[id]);
						var talks = S.talks; S.talks = [];
						return JSON.stringify({ a: S.authed, c: S.connected, f: S.failed, m: S.micErr, t: S.ownTalking, w: S.ownWhisper, l: S.level, k: talks, p: S.permission, r: !!(ctx && ctx.state === "running") });
					},
					/* same as tick, as plain text for the game: "a c t w level" / failure / mic error / talk rows */
					tickLine: function (json) {
						var r; try { r = JSON.parse(V.tick(json)); } catch (e) { return ""; }
						if (!r || r.a === undefined) return "";
						var out = (r.a ? "1" : "0") + " " + (r.c ? "1" : "0") + " " + (r.t ? "1" : "0") + " " + (r.w ? "1" : "0") + " " + (Math.round(r.l * 100) / 100);
						out += "\n" + clean(r.f) + "\n" + clean(r.m);
						for (var i = 0; i < r.k.length; i++) { var k = r.k[i]; out += "\n" + k[0] + "\t" + clean(k[1]) + "\t" + k[2] + "\t" + (Math.round(k[3] * 100) / 100); }
						return out;
					},
					/* speaker test: 16 bit little endian mono PCM at 48 kHz, base64 */
					playPcm: function (b64s, volume) {
						var bytes = b64(b64s), n = bytes.length >> 1; if (!n) return;
						var a = audio(), buf = a.createBuffer(1, n, RATE), ch = buf.getChannelData(0), dv = new DataView(bytes.buffer);
						for (var i = 0; i < n; i++) ch[i] = dv.getInt16(i * 2, true) / 32768;
						var g = a.createGain(); g.gain.value = Math.max(0, +volume || 1); g.connect(a.destination);
						var src = a.createBufferSource(); src.buffer = buf; src.connect(g); src.onended = function () { try { g.disconnect(); } catch (e) { } };
						src.start(a.currentTime + 0.05);
					},
					/* the launcher's "Voice chat" switch */
					isOff: function () { try { return localStorage.getItem("chromium.voice.off") === "1"; } catch (e) { return false; } },
					cam: function (x, y, z, fx, fy, fz, ux, uy, uz) { var c = S.cam; c[0] = x; c[1] = y; c[2] = z; c[3] = fx; c[4] = fy; c[5] = fz; c[6] = ux; c[7] = uy; c[8] = uz; updateListener(); },
					supported: function () { return typeof AudioEncoder !== "undefined" && typeof AudioDecoder !== "undefined" && !!(window.crypto && crypto.subtle) && !!(navigator.mediaDevices && navigator.mediaDevices.getUserMedia); },
					/* for the test harness */
					_state: S
				};
			})();
			/* chromium-voice-end */
			/* chromium-skins-v1: Java skin downloads go through chromiumclient.com, which adds the headers a browser needs */
			(function () {
				var site = /(^|\.)chromiumclient\.com$/.test(location.hostname) ? location.origin : "https://chromiumclient.com";
				try { var dev = localStorage.getItem("chromium.api.dev"); if (dev && /^http:\/\/localhost:\d+\/api$/.test(dev)) site = dev.slice(0, -4); } catch (e) { }
				function fix(u) {
					if (typeof u !== "string") return u;
					var m = /^https?:\/\/(?:minotar\.net|mc-heads\.net)\/skin\/([A-Za-z0-9_]{3,16})(?:[\/?.].*)?$/.exec(u);
					if (m) return site + "/api/mcskin.png?name=" + encodeURIComponent(m[1]);
					m = /^https?:\/\/textures\.minecraft\.net\/texture\/([0-9a-f]{20,80})$/.exec(u);
					if (m) return site + "/api/mctex/" + m[1];
					return u;
				}
				window.__chromiumSkinUrl = fix;
				var of = window.fetch;
				if (of) window.fetch = function (input, init) {
					if (typeof input === "string") input = fix(input);
					else if (input && typeof input.url === "string" && fix(input.url) !== input.url) input = new Request(fix(input.url), input);
					return of.call(this, input, init);
				};
				var oo = XMLHttpRequest.prototype.open;
				XMLHttpRequest.prototype.open = function (m, u) {
					var a = Array.prototype.slice.call(arguments);
					a[1] = fix(typeof u === "string" ? u : String(u));
					return oo.apply(this, a);
				};
			})();
			/* chromium-skins-end */
			/* chromium-autores-v1 */
			// 6. Auto resolution (Performance Mode only): if the game can't hold 55 FPS, it renders at a
			//    lower resolution, down to half; when there's room again it goes back up, to 85% at most.
			//    Works through window.chromiumPerf, which the game reads every frame. Nothing is saved.
			(function () {
				var tries = 0;
				function start() {
					var api = window.chromiumPerf;
					if (!api) { if (++tries < 100) setTimeout(start, 200); return; }
					var MIN = 0.5, MAX = 0.85, LOW = 55, HIGH = 75, frames = 0, last = performance.now(), calm = 0, began = performance.now();
					function frame() { frames++; requestAnimationFrame(frame); }
					requestAnimationFrame(frame);
					setInterval(function () {
						var now = performance.now(), fps = frames * 1000 / Math.max(1, now - last);
						frames = 0; last = now;
						if (!api.on || document.hidden || now - began < 25000) return; // loading is slow everywhere: wait for the game
						if (fps < LOW && api.scale > MIN) { api.scale = Math.max(MIN, Math.round((api.scale - 0.05) * 100) / 100); calm = 0; }
						else if (fps > HIGH && api.scale < MAX) { if (++calm >= 3) { api.scale = Math.min(MAX, Math.round((api.scale + 0.05) * 100) / 100); calm = 0; } }
						else calm = 0;
					}, 2000);
				}
				start();
			})();
			/* chromium-autores-end */
			/* chromium-extras-end */
