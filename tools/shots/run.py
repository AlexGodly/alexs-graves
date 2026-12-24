"""Visual test: a dedicated server with Carpet fake players dying, and a real client looking at the graves, corpses and settings."""
import json, os, shutil, subprocess, sys, threading, time, urllib.request

MC = sys.argv[1]
ROOT = os.path.abspath(os.path.dirname(__file__) + "/../..")
UA = {"User-Agent": "AlexGodly/graves-test"}
def get(u, d=None):
    data = urllib.request.urlopen(urllib.request.Request(u, headers=UA), timeout=120).read()
    if d: open(d, "wb").write(data)
    return data
j = lambda u: json.loads(get(u))
def mr(slug):
    return j(f'https://api.modrinth.com/v2/project/{slug}/version?game_versions=%5B%22{MC}%22%5D&loaders=%5B%22fabric%22%5D')[0]

s = os.path.join(ROOT, "srv"); shutil.rmtree(s, ignore_errors=True); os.makedirs(s + "/mods"); os.makedirs(s + "/config")
open(s + "/eula.txt", "w").write("eula=true\n")
open(s + "/server.properties", "w").write("online-mode=false\nlevel-type=minecraft\\:flat\ngenerate-structures=false\nview-distance=4\nsimulation-distance=4\nspawn-protection=0\nspawn-monsters=false\nspawn-animals=false\n")
def conf(**kw):
    c = {"configVersion": 3, "randomStyle": False, "defaultStyle": "headstone"}
    c.update(kw)
    open(s + "/config/alexs_graves.json", "w").write(json.dumps(c))
conf(deathMarker=2, corpseSize=1)
l = j("https://meta.fabricmc.net/v2/versions/loader")[0]["version"]; i = j("https://meta.fabricmc.net/v2/versions/installer")[0]["version"]
get(f"https://meta.fabricmc.net/v2/versions/loader/{MC}/{l}/{i}/server/jar", s + "/server.jar")
get(mr("fabric-api")["files"][0]["url"], s + "/mods/fabric-api.jar")
get(mr("carpet")["files"][0]["url"], s + "/mods/carpet.jar")
jar = [f for f in os.listdir(f"{ROOT}/fabric-{MC}/build/libs") if f.endswith(".jar") and "sources" not in f][0]
shutil.copy(f"{ROOT}/fabric-{MC}/build/libs/{jar}", s + "/mods/graves.jar")

srv = subprocess.Popen(["java", "-Xmx2G", "-jar", "server.jar", "nogui"], cwd=s, stdin=subprocess.PIPE,
                       stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, bufsize=1)
out = []
threading.Thread(target=lambda: [out.append(x) or sys.stdout.write("[srv] " + x) for x in srv.stdout], daemon=True).start()
def wait_for(text, secs):
    t = time.time()
    while time.time() - t < secs:
        if any(text in x for x in out): return True
        time.sleep(1)
    return False
def cmd(c, pause=0.5):
    srv.stdin.write(c + "\n"); srv.stdin.flush(); time.sleep(pause)
if not wait_for("Done (", 400): sys.exit("server did not start")
for c in ["gamerule doDaylightCycle false", "time set 6000", "weather clear 100000", "gamerule doMobSpawning false",
          "gamerule sendCommandFeedback false", "gamerule showDeathMessages false"]:
    cmd(c)

run = f"{ROOT}/fabric-{MC}/run"; os.makedirs(run, exist_ok=True)
open(run + "/options.txt", "w").write("pauseOnLostFocus:false\nonboardAccessibility:false\nrenderDistance:4\nguiScale:2\nfov:0.0\nskipMultiplayerWarning:true\njoinedFirstServer:true\ntutorialStep:none\n")
env = dict(os.environ, LIBGL_ALWAYS_SOFTWARE="1")
cli = subprocess.Popen(["xvfb-run", "-a", "-s", "-screen 0 1280x720x24", "./gradlew", "runClient", "-PwithShots", "--no-daemon",
                        "--args=--quickPlayMultiplayer 127.0.0.1:25565 --username Watcher"],
                       cwd=f"{ROOT}/fabric-{MC}", env=env, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, bufsize=1)
threading.Thread(target=lambda: [sys.stdout.write("[cli] " + x) for x in cli.stdout], daemon=True).start()
if not wait_for("Watcher joined the game", 900): sys.exit("client did not join")
time.sleep(10)
cmd("gamemode spectator Watcher")
def shot(name):
    cmd("tellraw Watcher {\"text\":\"[SHOT] " + name + "\"}", 3)
def die(name, x, z, facing):
    cmd(f"player {name} spawn at {x} -60 {z} facing {facing} 0", 4)
    cmd(f"gamemode survival {name}", 1)
    cmd(f"give {name} minecraft:diamond_sword", 0.5)
    cmd(f"give {name} minecraft:iron_chestplate", 0.5)
    cmd(f"effect give {name} minecraft:instant_damage 1 20", 4)
# 1. grave + corpse next to it
die("steve", 0, 0, 0)
cmd("tp Watcher 3.5 -58.3 3.5 135 25", 4)
shot("grave_and_corpse")
cmd("tp Watcher 0.5 -56.5 0.5 0 89", 3)
shot("grave_and_corpse_top")
# 2. grave + buried corpse
conf(deathMarker=2, buryCorpseWithGrave=True, corpseSize=1); cmd("graves reload", 1)
die("digger", 10, 0, 0)
cmd("tp Watcher 13.5 -58.3 3.5 135 25", 4)
shot("grave_and_buried_corpse")
# 3. corpse only
conf(deathMarker=1, corpseSize=1); cmd("graves reload", 1)
die("lonely", 20, 0, 90)
cmd("tp Watcher 23.5 -58.3 3.5 135 30", 4)
shot("corpse_only")
# 4. corpse only, buried
conf(deathMarker=1, buryCorpseOnly=True, corpseSize=1); cmd("graves reload", 1)
die("buried", 30, 0, 90)
cmd("tp Watcher 33.5 -58.3 3.5 135 30", 4)
shot("corpse_only_buried")
# 5. Steve and Alex corpses in every pose, the old pink and black bug lives here
poses = ["lying", "face_down", "sitting", "hanging", "hanged", "chained", "slumped", "standing"]
for n, p in enumerate(poses):
    cmd(f"setblock {n * 3} -60 20 alexs_graves:skin_corpse_{p}[facing=north]", 0.3)
    cmd(f"setblock {n * 3} -60 24 alexs_graves:alex_corpse_{p}[facing=north]", 0.3)
cmd("tp Watcher 10.5 -57.5 30 180 12", 4)
shot("skin_corpses_all_poses")
cmd("tp Watcher 21.5 -58.8 27.5 180 8", 4)
shot("standing_corpses")
# 6. settings screens
cmd("tp Watcher 0 -50 -30 0 0", 2)
for n, name in enumerate(["settings_graves", "settings_corpses", "settings_coffins"]):
    cmd("tellraw Watcher {\"text\":\"[SETTINGS] " + str(n) + "\"}", 3)
    shot(name)
cmd("tellraw Watcher {\"text\":\"[CLOSE]\"}", 2)
cli.terminate(); cmd("stop", 5); srv.wait(60)
shots = f"{run}/screenshots"
print("SHOTS", sorted(os.listdir(shots)) if os.path.isdir(shots) else "none")
