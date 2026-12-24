"""Starts a Fabric server with the newest Fabric API, Carpet and one Alex's Graves jar, spawns a fake player and kills it."""
import json, os, shutil, subprocess, sys, threading, time, urllib.request
mc, jar = sys.argv[1], os.path.abspath(sys.argv[2])
UA = {"User-Agent": "AlexGodly/playertest"}
def get(u, d=None):
    data = urllib.request.urlopen(urllib.request.Request(u, headers=UA), timeout=120).read()
    if d: open(d, "wb").write(data)
    return data
j = lambda u: json.loads(get(u))
def mr(slug):
    v = j(f'https://api.modrinth.com/v2/project/{slug}/version?game_versions=%5B%22{mc}%22%5D&loaders=%5B%22fabric%22%5D')
    return v[0]
s = "srv"; shutil.rmtree(s, ignore_errors=True); os.makedirs(s + "/mods")
open(s + "/eula.txt", "w").write("eula=true\n")
open(s + "/server.properties", "w").write("online-mode=false\nlevel-type=" + ("flat" if mc.startswith(("1.16", "1.17", "1.18")) else "minecraft\\:flat") + "\ngenerate-structures=false\nview-distance=3\nsimulation-distance=3\nspawn-protection=0\n")
l = j("https://meta.fabricmc.net/v2/versions/loader")[0]["version"]; i = j("https://meta.fabricmc.net/v2/versions/installer")[0]["version"]
get(f"https://meta.fabricmc.net/v2/versions/loader/{mc}/{l}/{i}/server/jar", s + "/server.jar")
fa = mr("fabric-api"); get(fa["files"][0]["url"], s + "/mods/fabric-api.jar")
get(mr("carpet")["files"][0]["url"], s + "/mods/carpet.jar")
shutil.copy(jar, s + "/mods/graves.jar")
os.makedirs(s + "/config", exist_ok=True)
def conf(**kw):
    c = {"configVersion": 3, "protectionMinutes": 30}
    c.update(kw)
    json.dump(c, open(s + "/config/alexs_graves.json", "w"))
conf(deathMarker=2)
p = subprocess.Popen(["java", "-Xmx3G", "-jar", "server.jar", "nogui"], cwd=s, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, bufsize=1)
out = []; threading.Thread(target=lambda: [out.append(x) for x in p.stdout], daemon=True).start()
t = time.time()
while time.time() - t < 600 and p.poll() is None and not any("Done (" in x for x in out): time.sleep(1)
started = any("Done (" in x for x in out)
def cmd(c, wait=0.6):
    if p.poll() is None: p.stdin.write(c + "\n"); p.stdin.flush()
    time.sleep(wait)
if started:
    Y = "4" if mc.startswith(("1.16", "1.17")) else "-60"
    cmd("forceload add -16 -16 31 16", 2)
    cmd("player Tester spawn at 0 " + Y + " 0", 6)
    cmd("gamemode survival Tester", 1)
    cmd("give Tester minecraft:diamond 5", 1)
    cmd("effect give Tester minecraft:instant_damage 1 20", 5)
    cmd("say PT alive", 2)
    # grave + corpse: the grave where the player died, the corpse on a side next to it
    cmd(f"execute if block 0 {Y} 0 alexs_graves:grave run say PT grave_ok", 1)
    for x, z in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        cmd(f"execute if block {x} {Y} {z} alexs_graves:corpse_grave[buried=false] run say PT corpse_ok", 0.5)
    # corpse only, buried
    conf(deathMarker=1, buryCorpseOnly=True)
    cmd("graves reload", 2)
    cmd("player Tester2 spawn at 10 " + Y + " 0", 6)
    cmd("gamemode survival Tester2", 1)
    cmd("give Tester2 minecraft:diamond 5", 1)
    cmd("effect give Tester2 minecraft:instant_damage 1 20", 5)
    cmd(f"execute if block 10 {Y} 0 alexs_graves:corpse_grave[buried=true] run say PT buried_ok", 1)
    cmd("graves all", 2)
    for y in range(int(Y) - 2, int(Y) + 3):
        cmd(f"execute if block 0 {y} 0 alexs_graves:grave run say PT grave_at {y}", 0.3)
        cmd(f"execute if block 10 {y} 0 alexs_graves:corpse_grave run say PT corpse_at {y}", 0.3)
    cmd("stop", 8)
log = "".join(out)
for x in out:
    if any(k in x for k in ("Tester", "PT ", "#", "Unknown", "Incorrect", "Expected", "<--", "graves", "Graves")): print("LOG " + x.strip()[:220])
bad = [x.strip()[:300] for x in out if ("Mixin" in x and ("ERROR" in x or "failed" in x or "conflict" in x)) or "has crashed" in x or "Exception" in x or x.lstrip().startswith("- ") or "requires" in x or "Replace mod" in x][:30]
print("PLAYERTEST " + json.dumps({"mc": mc, "jar": os.path.basename(jar), "fabric_api": fa["version_number"], "started": started,
      "player_joined": "Tester joined the game" in log, "alive_after_death": "PT alive" in log,
      "grave": "PT grave_ok" in log, "corpse_next_to_grave": "PT corpse_ok" in log, "buried_corpse": "PT buried_ok" in log, "problems": bad}))
