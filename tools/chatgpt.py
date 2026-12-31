"""Druhý názor od ChatGPT přes Codex CLI (účet uživatele). Pošle zadání ze souboru, vrátí odpověď do souboru.
python -X utf8 tools/chatgpt.py <zadání.txt> <odpověď.txt> [--obr a.jpg b.jpg …] [--kresli <složka>]
Vidí jen zadání a přiložené obrázky: běží v prázdné složce a jen pro čtení. --kresli = smí zapisovat, ale jen do té složky (generování obrázků).
Nic tajného do zadání nedávat, text odchází do OpenAI."""
import os, shutil, subprocess, sys, tempfile
a = sys.argv[1:]; obr, slozka = [], None
if '--kresli' in a: i = a.index('--kresli'); slozka = os.path.abspath(a[i + 1]); del a[i:i + 2]
if '--obr' in a: i = a.index('--obr'); obr = [os.path.abspath(x) for x in a[i + 1:]]; a = a[:i]
kde = slozka or tempfile.mkdtemp(prefix='chatgpt_'); os.makedirs(kde, exist_ok=True); out = os.path.abspath(a[1])
c = [shutil.which('codex.cmd') or 'codex', 'exec', '-m', 'gpt-6.3-astra', '-c', 'model_reasoning_effort=medium', '--sandbox', 'workspace-write' if slozka else 'read-only', '--skip-git-repo-check', '--ephemeral', '-C', kde, '-o', out]
for x in obr: c += ['-i', x]
r = subprocess.run(c + ['-'], input=open(a[0], encoding='utf-8').read(), text=True, encoding='utf-8', errors='replace', capture_output=True, timeout=1500)
print('konec', r.returncode, (r.stderr or '')[-300:].strip() if r.returncode else os.path.getsize(out) if os.path.exists(out) else 'bez odpovědi')
sys.exit(r.returncode)
