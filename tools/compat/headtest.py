"""Kills mobs with a Carpet fake player and checks that Alex's Mob Heads drops the right head."""
import json, os, re, shutil, subprocess, sys, threading, time, urllib.request
mc = sys.argv[1]
here = os.path.dirname(os.path.abspath(__file__))
UA = {"User-Agent": "AlexGodly/headtest"}
def get(u, d=None):
    data = urllib.request.urlopen(urllib.request.Request(u, headers=UA), timeout=120).read()
    if d: open(d, "wb").write(data)
    return data
j = lambda u: json.loads(get(u))
MOBS = {"cow": "Cow", "zombie": "Zombie", "nautilus": "Nautilus", "zombie_nautilus": "Zombie Nautilus", "camel_husk": "Camel Husk",
        "parched": "Parched", "sulfur_cube": "Sulfur Cube", "frostbite": "Frostbite"}
s = "srv"; shutil.rmtree(s, ignore_errors=True); os.makedirs(s + "/mods"); os.makedirs(s + "/world/datapacks")
open(s + "/eula.txt", "w").write("eula=true\n")
open(s + "/server.properties", "w").write("online-mode=false\nlevel-type=minecraft\\:flat\ngenerate-structures=false\nview-distance=3\nsimulation-distance=3\nspawn-monsters=false\nspawn-protection=0\n")
l = j("https://meta.fabricmc.net/v2/versions/loader")[0]["version"]; i = j("https://meta.fabricmc.net/v2/versions/installer")[0]["version"]
get(f"https://meta.fabricmc.net/v2/versions/loader/{mc}/{l}/{i}/server/jar", s + "/server.jar")
cv = j(f'https://api.modrinth.com/v2/project/carpet/version?game_versions=%5B%22{mc}%22%5D&loaders=%5B%22fabric%22%5D')
get(cv[0]["files"][0]["url"], s + "/mods/carpet.jar")
for n in os.listdir(here + "/local"):
    if n.endswith(".zip"): shutil.copy(here + "/local/" + n, s + "/world/datapacks/" + n)
p = subprocess.Popen(["java", "-Xmx3G", "-jar", "server.jar", "nogui"], cwd=s, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, bufsize=1)
out = []; threading.Thread(target=lambda: [out.append(x) for x in p.stdout], daemon=True).start()
t = time.time()
while time.time() - t < 600 and not any("Done (" in x for x in out): time.sleep(1)
def cmd(c, wait=0.6): p.stdin.write(c + "\n"); p.stdin.flush(); time.sleep(wait)
cmd("player Tester spawn at 0 -60 0", 4)
cmd("gamemode creative Tester")
cmd("scoreboard players set #all amh_off 0")
cmd("kill @e[type=!player]", 1)
res = {}
for mob, name in MOBS.items():
    cmd("kill @e[type=item]", 1.0)
    for m in MOBS: cmd(f"scoreboard players set #{m} amh_chance 100", 0.05)
    cmd(f"summon minecraft:{mob} 2 -60 0 {{NoAI:1b,Tags:[\"ht\"]}}", 0.8)
    mark = len(out)
    cmd("execute if entity @e[tag=ht] run say HT summoned " + mob, 0.5)
    cmd("damage @e[tag=ht,limit=1] 1000 minecraft:player_attack by Tester", 2.5)
    cmd("execute as @e[type=item] run data get entity @s Item", 2.0)
    seg = "".join(out[mark:])
    if (name + " Head") not in seg and "zombie_head" not in seg:
        cmd("execute as @e[type=item] run data get entity @s Item", 2.5)
        seg = "".join(out[mark:])
    res[mob] = {"summoned": f"HT summoned {mob}" in seg, "head": (name + " Head") in seg or (mob == "zombie" and "zombie_head" in seg),
                "items": re.findall(r'id: "minecraft:([a-z_]+)"', seg)[:8]}
    cmd("kill @e[type=!player]", 0.5)
print("HEADTEST " + mc + " " + json.dumps(res))
cmd("stop", 5)
