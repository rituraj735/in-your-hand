"""Generate the bundled app vectors using the same model as the Android client.

Run with Python 3.11 and mediapipe==1.2.3 after downloading the model asset.
"""
import json
from pathlib import Path

import mediapipe as mp

root = Path(__file__).resolve().parents[1]
assets = root / "app/src/main/assets"
descriptions = json.loads((root / "tools/app_descriptions.json").read_text())
options = mp.tasks.text.TextEmbedderOptions(
    base_options=mp.tasks.BaseOptions(model_asset_path=str(assets / "universal_sentence_encoder.tflite")),
    l2_normalize=True,
)
with mp.tasks.text.TextEmbedder.create_from_options(options) as embedder:
    vectors = {
        package: embedder.embed(description).embeddings[0].embedding.tolist()
        for package, description in descriptions.items()
    }
(assets / "app_embeddings.json").write_text(json.dumps(vectors, separators=(",", ":")) + "\n")
