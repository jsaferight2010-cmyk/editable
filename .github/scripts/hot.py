# Summarise a JFR execution-sample dump: where each busy thread spends its time.
import sys, re, collections
text = open(sys.argv[1], encoding="utf-8", errors="replace").read()
events = text.split("jdk.ExecutionSample {")
per = collections.defaultdict(collections.Counter)
mine = collections.defaultdict(collections.Counter)
for ev in events[1:]:
    t = re.search(r'sampledThread = "([^"]+)"', ev)
    thread = t.group(1) if t else "?"
    if thread not in ("Server thread", "Render thread"): continue
    frames = re.findall(r'^\s+([\w$.<>]+\([^)]*\))\s+line:', ev, re.M)
    if not frames: continue
    per[thread][" < ".join(f.split("(")[0].split(".")[-2] + "." + f.split("(")[0].split(".")[-1] for f in frames[:6])] += 1
    for f in frames[:40]:
        name = f.split("(")[0]
        if "dev.editable" in name or "minecraft" in name:
            mine[thread][".".join(name.split(".")[-2:])] += 1
for thread in per:
    total = sum(per[thread].values())
    print(f"===== {thread}: {total} samples. Top stacks (innermost first):")
    for s, n in per[thread].most_common(25): print(f"{n:6d} {100*n/total:5.1f}%  {s}")
    print(f"----- {thread}: methods on the stack most often")
    for s, n in mine[thread].most_common(40): print(f"{n:6d} {100*n/total:5.1f}%  {s}")
