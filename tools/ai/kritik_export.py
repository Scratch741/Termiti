import sys, json, base64, numpy as np
z = np.load(sys.argv[1]); json.dump({k: base64.b64encode(np.ascontiguousarray(z[k], np.float32).tobytes()).decode() for k in z}, open(sys.argv[2], 'w'))
