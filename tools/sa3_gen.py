"""Zvukové vrstvy ze Stable Audio 3 (ComfyUI na LAN) bez MCP rozšíření.

  python tools/sa3_gen.py <dávka.json> [název …]

Dávka: {"out": "design/zvuky_dalsi/<složka>", "count": 3,
        "items": [{"name": "krvaceni", "prompt": "...", "dur": 1.5}, …]}
→ <out>/<name>_v1.wav … _vN.wav (44,1 kHz stereo 16 bit). Stejný graf jako workflow
Audio_Stable3 v ComfyUI bez přepisu promptu přes Qwen: stable_audio_3_medium,
t5gemma, 8 kroků, cfg 1, lcm/simple. Spouštět z kořene repa.
"""
import io, json, os, random, sys, time, urllib.parse, urllib.request
import numpy as np, soundfile as sf

HOST = os.environ.get('COMFY_HOST', 'http://192.168.125.140:8188')


def post(path, data):
    req = urllib.request.Request(HOST + path, json.dumps(data).encode(), {'Content-Type': 'application/json'})
    return json.load(urllib.request.urlopen(req, timeout=60))


def graph(prompt, dur, seed, prefix):
    return {
        '1': {'class_type': 'CheckpointLoaderSimple', 'inputs': {'ckpt_name': 'stable_audio_3_medium.safetensors'}},
        '2': {'class_type': 'CLIPLoader', 'inputs': {'clip_name': 't5gemma_b_b_ul2.safetensors', 'type': 'stable_audio', 'device': 'default'}},
        '3': {'class_type': 'CLIPTextEncode', 'inputs': {'text': prompt, 'clip': ['2', 0]}},
        '4': {'class_type': 'CLIPTextEncode', 'inputs': {'text': '', 'clip': ['2', 0]}},
        '5': {'class_type': 'EmptyLatentAudio', 'inputs': {'seconds': dur, 'batch_size': 1}},
        '6': {'class_type': 'KSampler', 'inputs': {'model': ['1', 0], 'positive': ['3', 0], 'negative': ['4', 0], 'latent_image': ['5', 0],
                                                    'seed': seed, 'steps': 8, 'cfg': 1.0, 'sampler_name': 'lcm', 'scheduler': 'simple', 'denoise': 1.0}},
        '7': {'class_type': 'VAEDecodeAudio', 'inputs': {'samples': ['6', 0], 'vae': ['1', 2]}},
        '8': {'class_type': 'SaveAudio', 'inputs': {'audio': ['7', 0], 'filename_prefix': prefix}},
    }


def run(g, timeout=600):
    pid = post('/prompt', {'prompt': g})['prompt_id']
    t0 = time.time()
    while time.time() - t0 < timeout:
        h = json.load(urllib.request.urlopen(f'{HOST}/history/{pid}', timeout=30))
        if pid in h:
            st = h[pid].get('status', {})
            if st.get('status_str') == 'error':
                raise RuntimeError(json.dumps(st)[:800])
            for out in h[pid]['outputs'].values():
                for a in out.get('audio', []):
                    q = urllib.parse.urlencode({'filename': a['filename'], 'subfolder': a.get('subfolder', ''), 'type': a.get('type', 'output')})
                    return urllib.request.urlopen(f'{HOST}/view?{q}', timeout=60).read()
        time.sleep(1.5)
    raise TimeoutError(pid)


def main():
    batch = json.load(open(sys.argv[1], encoding='utf-8'))
    only = set(sys.argv[2:])
    out = batch['out']; os.makedirs(out, exist_ok=True)
    for it in batch['items']:
        if only and it['name'] not in only:
            continue
        for v in range(1, it.get('count', batch.get('count', 3)) + 1):
            data = run(graph(it['prompt'], it.get('dur', 2.0), random.randrange(2 ** 48), 'karty_sa3/' + it['name']))
            a, sr = sf.read(io.BytesIO(data), dtype='float32')
            if a.ndim == 1:
                a = np.stack([a, a], 1)
            if sr != 44100:
                n = int(len(a) * 44100 / sr); x = np.linspace(0, len(a) - 1, n)
                a = np.stack([np.interp(x, np.arange(len(a)), a[:, c]) for c in range(2)], 1); sr = 44100
            p = os.path.join(out, f"{it['name']}_v{v}.wav")
            sf.write(p, np.clip(a, -1, 1), sr, subtype='PCM_16')
            print(p, round(len(a) / sr, 2), 's', flush=True)


if __name__ == '__main__':
    main()
