"""Checks Alex Godly's data packs and mod jars on a fresh server.

usage: compat.py vanilla|fabric|neoforge|forge <minecraft version>
"""
import json, os, re, shutil, subprocess, sys, time, urllib.request, zipfile, threading

kind, mc = sys.argv[1], sys.argv[2]
UA = {"User-Agent": "AlexGodly/compat-check"}
here = os.path.dirname(os.path.abspath(__file__))


def get(url, dest=None):
    for attempt in range(4):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=120) as r:
                data = r.read()
            if dest:
                open(dest, "wb").write(data)
            return data
        except Exception as e:
            print("retry", url, e); time.sleep(5)
    raise SystemExit("download failed: " + url)


def jget(url):
    return json.loads(get(url))


rows = [l.strip().split("|") for l in open(os.path.join(here, "files.txt")) if l.strip()]
files = {}
for vid, slug, num, loaders, path in rows:
    name = urllib.request.unquote(path.rsplit("/", 1)[1])
    want = "datapack" if kind.startswith("vanilla") else "4L"
    if loaders == want and slug not in os.environ.get("SKIP", "").split(","):
        files.setdefault(name, (slug, "https://cdn.modrinth.com/data/" + path))

if os.environ.get("LOCAL"):
    files = {}
    for n in os.listdir(os.path.join(here, "local")):
        if (n.endswith(".zip")) == kind.startswith("vanilla"):
            # Mod jars named <mod>+<loader>-<mc>.jar only go to their own loader and version.
            m = re.search(r"\+(fabric|neoforge|forge)-([\d.]+)\.jar$", n)
            if m and (m.group(1) != kind or m.group(2) != mc):
                continue
            files[n] = ("local", None)
os.makedirs("dl", exist_ok=True)
for name, (slug, url) in files.items():
    if url is None:
        shutil.copy(os.path.join(here, "local", name), "dl/" + name)
    elif not os.path.exists("dl/" + name):
        get(url, "dl/" + name)
print(len(files), "files")


def mod_ids(jar):
    ids = set()
    with zipfile.ZipFile(jar) as z:
        for n in z.namelist():
            if n == "fabric.mod.json":
                ids.add(json.loads(z.read(n)).get("id"))
            if n.endswith("mods.toml"):
                ids.update(re.findall(r'modId\s*=\s*"([^"]+)"', z.read(n).decode("utf8", "replace")))
    ids.discard("minecraft"); ids.discard("neoforge"); ids.discard("forge"); ids.discard(None)
    return ids


def server_setup(sdir):
    shutil.rmtree(sdir, ignore_errors=True)
    os.makedirs(sdir + "/mods"); os.makedirs(sdir + "/world/datapacks")
    open(sdir + "/eula.txt", "w").write("eula=true\n")
    open(sdir + "/server.properties", "w").write("online-mode=false\nlevel-type=minecraft\\:flat\ngenerate-structures=false\nview-distance=3\nsimulation-distance=3\nspawn-monsters=false\n")
    if kind.startswith("vanilla"):
        man = jget("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json")
        vurl = next(v["url"] for v in man["versions"] if v["id"] == mc)
        get(jget(vurl)["downloads"]["server"]["url"], sdir + "/server.jar")
        return ["java", "-Xmx3G", "-jar", "server.jar", "nogui"]
    if kind == "fabric":
        l = jget("https://meta.fabricmc.net/v2/versions/loader")[0]["version"]
        i = jget("https://meta.fabricmc.net/v2/versions/installer")[0]["version"]
        get(f"https://meta.fabricmc.net/v2/versions/loader/{mc}/{l}/{i}/server/jar", sdir + "/server.jar")
        fa = jget(f'https://api.modrinth.com/v2/project/fabric-api/version?game_versions=%5B%22{mc}%22%5D&loaders=%5B%22fabric%22%5D')
        get(fa[0]["files"][0]["url"], sdir + "/fabric-api.jar")
        return ["java", "-Xmx3G", "-jar", "server.jar", "nogui"]
    if kind == "neoforge":
        vs = jget("https://maven.neoforged.net/api/maven/versions/releases/net/neoforged/neoforge")["versions"]
        base = mc[2:] if mc.startswith("1.") else mc
        pre = base + ("." if base.count(".") >= 1 and (mc.startswith("1.") or mc.count(".") == 2) else ".0.")
        nv = [v for v in vs if v.startswith(pre)][-1]
        get(f"https://maven.neoforged.net/releases/net/neoforged/neoforge/{nv}/neoforge-{nv}-installer.jar", sdir + "/installer.jar")
        subprocess.run(["java", "-jar", "installer.jar", "--installServer"], cwd=sdir, stdout=subprocess.DEVNULL, check=True)
        print("neoforge", nv)
        return ["java", "-Xmx3G", f"@libraries/net/neoforged/neoforge/{nv}/unix_args.txt", "nogui"]
    promos = jget("https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json")["promos"]
    fv = promos.get(mc + "-latest")
    get(f"https://maven.minecraftforge.net/net/minecraftforge/forge/{mc}-{fv}/forge-{mc}-{fv}-installer.jar", sdir + "/installer.jar")
    subprocess.run(["java", "-jar", "installer.jar", "--installServer"], cwd=sdir, stdout=subprocess.DEVNULL, check=True)
    print("forge", fv)
    if not os.path.exists(os.path.join(sdir, f"libraries/net/minecraftforge/forge/{mc}-{fv}/unix_args.txt")):
        # 1.16.5 and older: the installer leaves a runnable forge jar instead
        jars = [f for f in os.listdir(sdir) if f.startswith("forge-") and f.endswith(".jar") and "installer" not in f]
        return ["java", "-Xmx3G", "-jar", jars[0], "nogui"]
    return ["java", "-Xmx3G", f"@libraries/net/minecraftforge/forge/{mc}-{fv}/unix_args.txt", "nogui"]


def run(sdir, cmd, commands):
    p = subprocess.Popen(cmd, cwd=sdir, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, bufsize=1)
    out = []
    t = threading.Thread(target=lambda: [out.append(l) for l in p.stdout], daemon=True); t.start()
    start = time.time()
    while time.time() - start < 600 and not any("Done (" in l for l in out) and p.poll() is None:
        time.sleep(1)
    started = any("Done (" in l for l in out)
    if started:
        time.sleep(3)
        for c in commands:
            p.stdin.write(c + "\n"); p.stdin.flush(); time.sleep(1.5)
        time.sleep(4)
        p.stdin.write("stop\n"); p.stdin.flush()
    try:
        p.wait(90)
    except Exception:
        p.kill()
    t.join(5)
    return started, "".join(out)


BAD = re.compile(r"(ERROR|Exception|Couldn't (load|parse)|Failed to (load|parse)|Unknown (function|item|block)|Missing|Invalid)", re.I)

def details(log):
    out = []
    for l in log.splitlines():
        t = l.split("] ", 1)[-1] if "] " in l else l
        if t.startswith(">>>") or t.startswith(">>>>") or "Couldn't parse" in t or "Failed to load" in t or "Unknown" in t:
            if t not in out:
                out.append(t)
    return out[:40]


results = {"kind": kind, "mc": mc, "groups": []}
if kind == "vanilla1":
    sdir = "srv"
    cmd = server_setup(sdir)
    for n in sorted(files):
        shutil.rmtree(sdir + "/world", ignore_errors=True)
        os.makedirs(sdir + "/world/datapacks")
        shutil.copy("dl/" + n, sdir + "/world/datapacks/" + n)
        started, log = run(sdir, cmd, ["datapack list enabled"])
        ok = started and ("file/" + n) in log
        g = {"pack": n, "slug": files[n][0], "started": started, "enabled": ok, "details": [] if ok else details(log)}
        print("PACK", json.dumps(g), flush=True)
        results["groups"].append(g)
elif kind == "vanilla":
    sdir = "srv"
    cmd = server_setup(sdir)
    for n in files:
        shutil.copy("dl/" + n, sdir + "/world/datapacks/" + n)
    started, log = run(sdir, cmd, ["datapack list enabled", "datapack list available", "function alexs_graves:view", "reload"])
    enabled = re.findall(r"\[file/([^\]]+)\]", "".join(l for l in log.splitlines() if "enabled" in l))
    avail = "".join(l for l in log.splitlines() if "available" in l)
    missing = [n for n in files if n not in enabled]
    bad = sorted(set(l for l in log.splitlines() if BAD.search(l) and "Ambiguity" not in l))
    results["groups"].append({"started": started, "packs": len(files), "enabled": len(enabled), "not_enabled": missing, "available_line": avail[-600:], "problems": bad[:80]})
else:
    groups = []
    for n in sorted(files):
        ids = mod_ids("dl/" + n)
        for g in groups:
            if not (g["ids"] & ids):
                g["ids"] |= ids; g["jars"].append(n); break
        else:
            groups.append({"ids": set(ids), "jars": [n]})
    sdir = "srv"
    cmd = server_setup(sdir)
    keep = {f for f in os.listdir(sdir)}
    for gi, g in enumerate(groups):
        shutil.rmtree(sdir + "/mods"); os.makedirs(sdir + "/mods")
        shutil.rmtree(sdir + "/world", ignore_errors=True)
        if kind == "fabric":
            shutil.copy(sdir + "/fabric-api.jar", sdir + "/mods/fabric-api.jar")
        for n in g["jars"]:
            shutil.copy("dl/" + n, sdir + "/mods/" + n)
        started, log = run(sdir, cmd, ["datapack list enabled"])
        en = " ".join(l for l in log.splitlines() if "enabled" in l)
        bad = sorted(set(l for l in log.splitlines() if BAD.search(l) and not re.search(r"Ambiguity|realms|telemetry|narrator|Failed to (load|query) (realms|properties)", l, re.I)))
        results["groups"].append({"group": gi, "started": started, "jars": g["jars"], "mods": sorted(g["ids"]), "enabled_line": en[-1500:], "problems": bad[:60], "details": details(log)})
        open(f"log_{gi}.txt", "w").write(log)
print("COMPAT " + json.dumps(results)[:20000])
open("result.json", "w").write(json.dumps(results, indent=1))
