#!/usr/bin/env bash
# Builds libtinyasr.a for every Android ABI. Needs rustup; the library is static, so no NDK is involved.
# Usage: build.sh [abi...]
set -euo pipefail

cd "$(dirname "$0")/../.."
SRC=native/tinyasr/src
[ -f "$SRC/Cargo.toml" ] || { echo "Run tools/tinyasr/fetch.sh first" >&2; exit 1; }

[ $# -gt 0 ] || set -- arm64-v8a armeabi-v7a x86 x86_64
target_of() {
    case "$1" in
        arm64-v8a) echo aarch64-linux-android ;;
        armeabi-v7a) echo thumbv7neon-linux-androideabi ;; # TinyASR always uses NEON on 32-bit ARM
        x86) echo i686-linux-android ;;
        x86_64) echo x86_64-linux-android ;;
        *) echo "Unknown ABI: $1" >&2; return 1 ;;
    esac
}

args=()
for abi in "$@"; do
    target=$(target_of "$abi")
    rustup target add "$target"
    args+=(--target "$target")
done

# One call for all the targets, so cargo builds them at the same time
cargo build --release --features c-api --lib --manifest-path "$SRC/Cargo.toml" "${args[@]}"

for abi in "$@"; do
    mkdir -p "native/tinyasr/prebuilt/$abi"
    cp "$SRC/target/$(target_of "$abi")/release/libtinyasr.a" "native/tinyasr/prebuilt/$abi/"
done
