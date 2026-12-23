"""Prints Mojang -> MCP class names for one Minecraft version (Forge used MCP class names up to 1.16.5)."""
import io, json, re, sys, urllib.request, zipfile

mc, mcp = sys.argv[1], sys.argv[2]
UA = {"User-Agent": "AlexGodly/classmap"}
get = lambda u: urllib.request.urlopen(urllib.request.Request(u, headers=UA), timeout=120).read()
manifest = json.loads(get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"))
ver = json.loads(get(next(v["url"] for v in manifest["versions"] if v["id"] == mc)))
moj = {}
for kind in ("client_mappings", "server_mappings"):
    for line in get(ver["downloads"][kind]["url"]).decode().splitlines():
        m = re.match(r"^(\S+) -> (\S+):$", line)
        if m:
            moj[m.group(2)] = m.group(1)
z = zipfile.ZipFile(io.BytesIO(get(f"https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_config/{mcp}/mcp_config-{mcp}.zip")))
srg = {}
for line in z.read("config/joined.tsrg").decode().splitlines():
    if line and not line[0].isspace():
        parts = line.split()
        if len(parts) == 2:
            srg[parts[0].replace("/", ".")] = parts[1].replace("/", ".")
n = 0
for obf, named in sorted(moj.items(), key=lambda kv: kv[1]):
    if obf in srg and srg[obf] != named:
        print("MAP", named, srg[obf]); n += 1
print("MAPPED", n)
