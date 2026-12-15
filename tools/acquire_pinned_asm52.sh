#!/usr/bin/env bash
# Acquire one immutable ASM 5.2 dependency for independent Java 8 CI smoke
# fixtures. Never trust a restored cache, incomplete download or mirror
# without the official pinned SHA-256. No mutable "latest" artifacts.
set -euo pipefail
if [[ $# -ne 1 || -z "$1" ]]; then
  echo "usage: bash tools/acquire_pinned_asm52.sh DESTINATION" >&2
  exit 2
fi
destination="$1"
expected="3e5ea0d7da2c5155ef4f470d9092d42de34e3f53db6589c7c07d6721adf4ba3e"
url="https://repo.maven.apache.org/maven2/org/ow2/asm/asm/5.2/asm-5.2.jar"
cache_dir="${HOME}/.cache/slinkywinky/deps"
cached="${cache_dir}/asm-5.2.jar"

verified() {
  [[ -f "$1" && ! -L "$1" ]] &&
    printf '%s  %s\n' "$expected" "$1" | sha256sum --check --status --
}

mkdir -p -- "$(dirname -- "$destination")" "$cache_dir"
if verified "$destination"; then
  printf 'ASM52_DEPENDENCY_VERIFIED source=destination checksum=sha256\n'
  exit 0
fi
if verified "$cached"; then
  install -m 0644 -- "$cached" "$destination"
  verified "$destination" || { echo "ASM52 cache publication mismatch" >&2; exit 1; }
  printf 'ASM52_DEPENDENCY_VERIFIED source=verified_cache checksum=sha256\n'
  exit 0
fi

part="$(mktemp "${destination}.partial.XXXXXXXX")"
trap 'rm -f -- "$part"' EXIT
curl --fail --location --silent --show-error \
  --retry 5 --retry-all-errors --retry-delay 3 --retry-max-time 180 \
  --connect-timeout 20 --max-time 60 \
  "$url" --output "$part"
if ! verified "$part"; then
  echo "ASM52 fetched content failed pinned SHA-256 validation" >&2
  exit 1
fi
install -m 0644 -- "$part" "$destination"
verified "$destination" || { echo "ASM52 publication mismatch" >&2; exit 1; }
cache_tmp="$(mktemp "${cache_dir}/asm-5.2.partial.XXXXXXXX")"
install -m 0644 -- "$part" "$cache_tmp"
mv -f -- "$cache_tmp" "$cached"
printf 'ASM52_DEPENDENCY_VERIFIED source=maven_central checksum=sha256\n'
