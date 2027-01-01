#!/usr/bin/env bash
# Fetches the pinned TinyASR sources (code only, the repository also holds >1 GB of models) and the
# model files bundled in the APK. Both are Apache-2.0, except Silero VAD (MIT).
set -euo pipefail

COMMIT=82df8aaa266baacd80f54f80459028dd24e55b31
MODELS=https://huggingface.co/TelegramMessenger/TinyASR/resolve/688bb321/models

cd "$(dirname "$0")/../.."
SRC=native/tinyasr/src
ASSETS=voiceinput-shared/src/main/assets/tinyasr

if [ "$(git -C "$SRC" rev-parse HEAD 2>/dev/null || true)" != "$COMMIT" ] || [ ! -f "$SRC/Cargo.toml" ]; then
    rm -rf "$SRC"
    git init -q "$SRC"
    git -C "$SRC" remote add origin https://github.com/dkaraush/tinyasr.git
    git -C "$SRC" config remote.origin.promisor true
    git -C "$SRC" config remote.origin.partialclonefilter blob:none
    git -C "$SRC" sparse-checkout set --no-cone /Cargo.toml /LICENSE /README.md /src/ /include/
    git -C "$SRC" fetch -q --depth 1 --filter=blob:none origin "$COMMIT"
    git -C "$SRC" checkout -q FETCH_HEAD
fi
grep -q '^license = "Apache-2.0"' "$SRC/Cargo.toml"

mkdir -p "$ASSETS"
# The names do not end in .gz because the Android build tools unpack and rename such assets.
fetch_model() { # remote name, asset name, sha256
    if ! echo "$3  $ASSETS/$2" | sha256sum -c --quiet 2>/dev/null; then
        curl -fsSL --retry 3 -o "$ASSETS/$2" "$MODELS/$1"
        echo "$3  $ASSETS/$2" | sha256sum -c --quiet
    fi
}
fetch_model en-es-it-pt.tzf.gz asr.bin 7f2dcfcf16abd076769291aff538afa48ae08697c1ec69b90c7b9896f28b2e20
fetch_model silero_vad.onnx.gz vad.bin 4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13
echo "TinyASR $COMMIT ready"
