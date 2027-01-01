"""Compares TinyASR modes on public FLEURS clips and synthetic mixed-language sentences. Run in CI."""
import json, pathlib, re, subprocess, sys, tarfile, unicodedata, urllib.request
out = pathlib.Path("probe-audio"); out.mkdir(exist_ok=True)
ASSETS = "voiceinput-shared/src/main/assets/tinyasr"
for a in ("asr", "vad"):
    pathlib.Path(f"{a}.model").write_bytes(subprocess.check_output(["gzip", "-dc", f"{ASSETS}/{a}.bin"]))

def norm(t):
    t = unicodedata.normalize("NFC", t.lower())
    return re.sub(r"[^\w' ]+", " ", t).split()
def dist(a, b):
    d = list(range(len(b) + 1))
    for i, x in enumerate(a, 1):
        p, d[0] = d[0], i
        for j, y in enumerate(b, 1):
            p, d[j] = d[j], min(d[j] + 1, d[j-1] + 1, p + (x != y))
    return d[-1]
def pcm(src, dst):
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", str(src), "-ac", "1", "-ar", "16000", "-f", "f32le", str(dst)], check=True)

sets = {}
for name, cfg in (("fleurs-es", "es_419"), ("fleurs-en", "en_us")):
    items = []
    try:
        base = f"https://huggingface.co/datasets/google/fleurs/resolve/main/data/{cfg}"
        tsv = urllib.request.urlopen(f"{base}/test.tsv", timeout=60).read().decode()
        refs = {c[1]: c[3] for c in (line.split("\t") for line in tsv.splitlines())}
        # Streamed, so only the start of the archive is downloaded
        with urllib.request.urlopen(f"{base}/audio/test.tar.gz", timeout=60) as res, tarfile.open(fileobj=res, mode="r|gz") as tar:
            for member in tar:
                clip = pathlib.Path(member.name).name
                if not member.isfile() or clip not in refs: continue
                wav, f = out / f"{name}{len(items)}.wav", out / f"{name}{len(items)}.f32"
                wav.write_bytes(tar.extractfile(member).read()); pcm(wav, f)
                items.append((f, refs[clip]))
                if len(items) == 40: break
    except Exception as e:
        print("::warning::", name, e)
    sets[name] = items

ES, EN = "es_ES-davefx-medium", "en_US-lessac-medium"
subprocess.run([sys.executable, "-m", "piper.download_voices", ES, EN], check=True)
def say(voice, text, dst, speed=1.0):
    subprocess.run([sys.executable, "-m", "piper", "-m", voice, "--length-scale", str(speed), "-f", str(dst), "--", text], check=True, capture_output=True)
MIX = [
    [(ES, "Mañana tengo un"), (EN, "meeting"), (ES, "con el equipo a las diez")],
    [(ES, "Mándame el"), (EN, "feedback"), (ES, "antes de comer, por favor")],
    [(ES, "He subido el código a la"), (EN, "feature branch"), (ES, "y falta hacer el"), (EN, "pull request")],
    [(ES, "El"), (EN, "deadline"), (ES, "es el viernes, así que no te preocupes")],
    [(ES, "Te llamo luego,"), (EN, "I am still working on the report")],
    [(ES, "Vamos a hacer un"), (EN, "backup"), (ES, "del servidor esta noche")],
]
items = []
for k, parts in enumerate(MIX):
    lst = out / f"mix{k}.txt"; names = []
    for j, (v, t) in enumerate(parts):
        raw, cut = out / f"mix{k}_{j}.wav", out / f"mix{k}_{j}c.wav"
        say(v, t, raw)
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", str(raw), "-af", "silenceremove=1:0:-45dB,areverse,silenceremove=1:0:-45dB,areverse,apad=pad_dur=0.06", "-ar", "16000", "-ac", "1", str(cut)], check=True)
        names.append(f"file '{cut.name}'")
    lst.write_text("\n".join(names))
    joined, f = out / f"mix{k}.wav", out / f"mix{k}.f32"
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "concat", "-i", str(lst), str(joined)], check=True); pcm(joined, f)
    items.append((f, " ".join(t for _, t in parts)))
sets["mixed"] = items

LONG = ("Hola, te escribo para contarte cómo ha ido la reunión de esta mañana. Al final hemos decidido cambiar el proveedor, "
        "porque el actual no cumple los plazos y además ha subido los precios un quince por ciento. Marta se encarga de pedir "
        "tres presupuestos antes del jueves, y yo prepararé un resumen con las ventajas y los inconvenientes de cada uno. "
        "Si te parece bien, lo revisamos juntos el lunes por la tarde y tomamos una decisión definitiva.")
say(ES, LONG, out / "long.wav", 0.7); pcm(out / "long.wav", out / "long.f32")
sets["long-fast"] = [(out / "long.f32", LONG)]

def words(mode, events):
    if mode == "file":
        return [w["text"] for ev in events for w in ev]
    res = []
    for e in (e for ev in events for e in ev):
        if e["type"] == "commit": res += [w["text"] for w in e["words"]]
        if e["type"] == "replace": res = [w["text"] for w in e["words"]]
    return res
print("| set | lang | mode | beam | WER % | x realtime | empty |\n|---|---|---|---|---|---|---|")
samples = []
for name, items in sets.items():
    if not items: continue
    for lang in (["es"] if name in ("fleurs-es", "long-fast") else ["en", "es"]):
        for mode in ("session", "file"):
            for beam in (1, 4):
                r = subprocess.run(["./probe", "asr.model", "vad.model", mode, lang, str(beam), "2", *[str(f) for f, _ in items]], check=True, capture_output=True, text=True)
                err = tot = empty = 0; au = se = 0.0
                for (f, ref), line in zip(items, r.stdout.splitlines()):
                    o = json.loads(line); hyp = " ".join(words(mode, o["events"]))
                    err += dist(norm(ref), norm(hyp)); tot += len(norm(ref)); empty += not hyp; au += o["audio"]; se += o["seconds"]
                    if name in ("mixed", "long-fast"): samples.append(f"{lang} {mode} b{beam}: {hyp}")
                print(f"| {name} ({len(items)}) | {lang} | {mode} | {beam} | {100*err/tot:.1f} | {au/se:.1f} | {empty} |", flush=True)
print("\n".join(samples))
