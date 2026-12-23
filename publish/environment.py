"""Mark every version as needed on both client and server (Modrinth asks for this per version)."""
import json
import os
import urllib.error
import urllib.request

TOKEN = os.environ["MODRINTH_TOKEN"]
SLUG = os.environ.get("MODRINTH_PROJECT", "alexs-graves")
H = {"Authorization": TOKEN, "User-Agent": "AlexGodly/alexs-graves-publisher", "Content-Type": "application/json"}


def call(method, url, body=None):
    req = urllib.request.Request(url, data=body and json.dumps(body).encode(), method=method, headers=H)
    with urllib.request.urlopen(req) as r:
        return json.loads(r.read() or b"null")


versions = call("GET", f"https://api.modrinth.com/v2/project/{SLUG}/version")
bad = 0
for v in versions:
    try:
        call("PATCH", f"https://api.modrinth.com/v3/version/{v['id']}", {"environment": "client_and_server"})
        print("ok", v["version_number"])
    except urllib.error.HTTPError as e:
        bad += 1
        print("FAILED", v["version_number"], e.code, e.read().decode()[:200])
print(f"{len(versions) - bad}/{len(versions)} set")
