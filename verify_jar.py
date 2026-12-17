import json, sys, tomllib, zipfile

original = zipfile.ZipFile("libs/PersonalHelperFriend-0_0_7.jar")
built = zipfile.ZipFile("build/libs/PersonalHelperFriend-0.0.9-beta.jar")
assert built.testzip() is None, "JAR is corrupt"
names = set(built.namelist())

# every original file is still there, byte-for-byte (metadata is the one intended change)
skip = {"META-INF/neoforge.mods.toml", "META-INF/MANIFEST.MF"}
bad = [n for n in original.namelist()
       if not n.endswith("/") and n not in skip and (n not in names or original.read(n) != built.read(n))]
assert not bad, f"original entries missing or changed: {bad[:10]}"

toml = tomllib.loads(built.read("META-INF/neoforge.mods.toml").decode("utf-8"))
mod = toml["mods"][0]
assert (mod["modId"], mod["version"]) == ("personalhelperfriend", "0.0.9"), mod
deps = {d["modId"]: d["versionRange"] for d in toml["dependencies"]["personalhelperfriend"]}
assert {"minecraft", "neoforge"} <= deps.keys(), deps

configs = [m["config"] for m in toml["mixins"]]
assert sorted(configs) == ["personalhelperfriend.mixins.json", "personalhelperfriend.verity.mixins.json"], configs
for name in configs:
    cfg = json.loads(built.read(name))
    for cls in cfg.get("mixins", []) + cfg.get("client", []):
        path = f"{cfg['package']}.{cls}".replace(".", "/") + ".class"
        assert path in names, f"{name} lists a missing class: {path}"

base = "org/ExtraTortik/personalhelperfriend/verity/"
for cls in ("Verity", "VerityEvents", "VerityAttributes", "OrderParser"):
    assert f"{base}{cls}.class" in names, f"missing {cls}"

print(f"JAR verified: {len(names)} entries, mod version {mod['version']}, dependencies {deps}")
