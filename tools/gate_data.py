"""Adds startup-switch conditions to the mod's data so a switched-off part leaves no broken data behind.

Run after gen_data.py (and on the 1.21.1 tree after its data is updated). Safe to run again; it only rewrites files
it changes.

  python tools/gate_data.py [resource roots...]   # default: this tree's src/main/resources
  python tools/gate_data.py --dry                 # report only

The switches and the ids each owns come from gadomancyawakened_switches.json in the resource root. Per resource root:
- recipe/, loot_table/, loot_modifiers/, research entries, labyrinth encounters and this mod's datapack registries: one
  top-level "gadomancyawakened:enabled" condition listing every switched id the file names (its own id included), so
  the file loads only while all of them are on. Research parents are ids too, so a page whose parent is off is skipped.
- data_maps/ in any namespace: the same condition on each entry keyed by, or naming, a switched id.
- tags/ in any namespace: switched entries become {"id": ..., "required": false}.
- The Keeper's labyrinth pack (resourcepacks_data/keeper_maze) is never touched: the mod adds that pack only while the
  maze switch is on.
It then warns where a file names ids of several switches and none of them needs all the others, since turning one
off would leave another's part with a missing recipe or page.
"""
import json
import os
import re
import sys

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
NS = "gadomancyawakened"
COND = NS + ":enabled"
ID = re.compile(r"^#?" + NS + r":([a-z0-9_/]+)$")
WHOLE_FILE = ("recipe", "loot_table", "loot_modifiers", os.path.join("thaumaturge", "research_entry"),
              os.path.join("thaumaturge", "labyrinth_encounter"), os.path.join(NS, "aura_effect"),
              os.path.join(NS, "aura_mix"), os.path.join(NS, "node_outcome"))


def load_switches(root):
    with open(os.path.join(root, NS + "_switches.json"), encoding="utf-8") as f:
        table = json.load(f)
    owner, requires = {}, {}
    for section in table["sections"]:
        for sw in section["switches"]:
            requires[sw["name"]] = sw.get("requires", [])
            for i in sw["ids"]:
                owner[i] = sw["name"]
    return owner, requires


def needs(requires, name):
    """Every switch this one needs, itself included."""
    out, todo = set(), [name]
    while todo:
        n = todo.pop()
        if n not in out:
            out.add(n)
            todo.extend(requires.get(n, []))
    return out


def strip(obj):
    """The object without our own condition, so a rerun starts from the data gen_data.py writes."""
    if isinstance(obj, dict):
        out = {}
        for k, v in obj.items():
            if k == "neoforge:conditions" and isinstance(v, list):
                v = [c for c in v if not (isinstance(c, dict) and c.get("type") == COND)]
                if not v:
                    continue
            out[k] = strip(v)
        return out
    if isinstance(obj, list):
        return [strip(v) for v in obj]
    return obj


def named_ids(obj, owner, found):
    if isinstance(obj, dict):
        for v in obj.values():
            named_ids(v, owner, found)
    elif isinstance(obj, list):
        for v in obj:
            named_ids(v, owner, found)
    elif isinstance(obj, str):
        m = ID.match(obj)
        if m and m.group(1) in owner:
            found.add(m.group(1))
    return found


def with_condition(obj, ids):
    conds = [c for c in obj.get("neoforge:conditions", [])]
    conds.append({"type": COND, "ids": sorted(ids)})
    out = {"neoforge:conditions": conds}
    out.update({k: v for k, v in obj.items() if k != "neoforge:conditions"})
    return out


def unwrap_entry(v):
    """A data map entry with only our condition goes back to its plain value."""
    if isinstance(v, dict) and set(v) == {"neoforge:value"}:
        return v["neoforge:value"]
    return v


class Gate:
    def __init__(self, root, dry):
        self.root, self.dry = root, dry
        self.owner, self.requires = load_switches(root)
        self.changed = 0
        self.warnings = []

    def check(self, rel, ids):
        owners = {self.owner[i] for i in ids}
        if owners and not any(owners <= needs(self.requires, a) for a in owners):
            self.warnings.append(f"{rel}: names {', '.join(sorted(owners))}, and none of them needs all the others")

    def save(self, path, before, after):
        if before == after:
            return
        self.changed += 1
        if not self.dry:
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                json.dump(after, f, indent=2, ensure_ascii=False)
                f.write("\n")

    def run(self):
        data = os.path.join(self.root, "data")
        for dirpath, _, files in os.walk(self.root):
            if "keeper_maze" in os.path.relpath(dirpath, self.root).split(os.sep):
                continue
            for name in files:
                if not name.endswith(".json"):
                    continue
                path = os.path.join(dirpath, name)
                rel = os.path.relpath(path, self.root).replace(os.sep, "/")
                parts = rel.split("/")
                if "data" not in parts:
                    continue
                d = parts.index("data")
                if len(parts) < d + 3:
                    continue
                ns, kind = parts[d + 1], "/".join(parts[d + 2:-1])
                with open(path, encoding="utf-8") as f:
                    raw = json.load(f)
                if kind.startswith("tags"):
                    self.tag(path, raw)
                elif kind.startswith("data_maps"):
                    self.data_map(path, rel, raw)
                elif ns == NS:
                    for top in WHOLE_FILE:
                        top = top.replace(os.sep, "/")
                        if kind == top or kind.startswith(top + "/"):
                            own = "/".join(parts[d + 2 + len(top.split("/")):])[:-5]
                            self.whole(path, rel, raw, own)
                            break
        return self

    def whole(self, path, rel, raw, own):
        plain = strip(raw)
        ids = named_ids(plain, self.owner, set())
        if own in self.owner:
            ids.add(own)
        self.check(rel, ids)
        self.save(path, raw, with_condition(plain, ids) if ids else plain)

    def data_map(self, path, rel, raw):
        plain = strip(raw)
        values = plain.get("values", {})
        out = {}
        for key, v in values.items():
            v = unwrap_entry(v)
            ids = named_ids([key, v], self.owner, set())
            if ids:
                self.check(f"{rel} [{key}]", ids)
                v = {"neoforge:conditions": [{"type": COND, "ids": sorted(ids)}], "neoforge:value": v}
            out[key] = v
        if "values" in plain:
            plain["values"] = out
        self.save(path, raw, plain)

    def tag(self, path, raw):
        out = dict(raw)
        vals = []
        for v in raw.get("values", []):
            if isinstance(v, str):
                m = ID.match(v)
                if m and m.group(1) in self.owner:
                    v = {"id": v, "required": False}
            vals.append(v)
        out["values"] = vals
        self.save(path, raw, out)


def main(argv):
    dry = "--dry" in argv
    roots = [a for a in argv if not a.startswith("--")] or [os.path.join(REPO, "src", "main", "resources")]
    bad = 0
    for root in roots:
        g = Gate(os.path.abspath(root), dry).run()
        print(f"{root}: {g.changed} files {'would change' if dry else 'changed'}")
        for w in g.warnings:
            print("  WARN " + w)
        bad += len(g.warnings)
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
