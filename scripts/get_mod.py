"""get_mod.py <projektas> <versija> <mc versija> <aplankas> - Modrinth modas su sha512 patikra."""
import hashlib, json, os, sys, urllib.parse, urllib.request

slug, want, mc, dest = sys.argv[1:]
UA = {"User-Agent": "minecraft-server-setup/1.0"}

def get(url):
    return urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60).read()

q = urllib.parse.urlencode({"game_versions": json.dumps([mc]), "loaders": json.dumps(["fabric"])})
versions = json.loads(get(f"https://api.modrinth.com/v2/project/{slug}/version?{q}"))
match = next((v for v in versions if v["version_number"] == want), None)
if not match:
    sys.exit(f"{slug} {want} nerasta Minecraft {mc}. Yra: {[v['version_number'] for v in versions[:5]]}")
f = next((x for x in match["files"] if x["primary"]), match["files"][0])
path = os.path.join(dest, os.path.basename(f["filename"]))
if os.path.exists(path) and hashlib.sha512(open(path, "rb").read()).hexdigest() == f["hashes"]["sha512"]:
    print(slug, want, "jau yra"); sys.exit()
data = get(f["url"])
if hashlib.sha512(data).hexdigest() != f["hashes"]["sha512"]:
    sys.exit(f"{slug}: nesutampa sha512")
open(path, "wb").write(data)
print(slug, want, "įdėta")
