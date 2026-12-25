#!/usr/bin/env bash
# Extract only into a new private directory; never run package hooks.
set -eu
cd "$(dirname "$0")/.."
mkdir -p .local
root=.local/chewing
if [ ! -d "$root" ]; then
  tmp=$(mktemp -d .local/chew.XXXXXXXX)
  file=libchewing-0.13.1-1-x86_64.pkg.tar.zst
  curl -fLsS "https://geo.mirror.pkgbuild.com/extra/os/x86_64/$file" -o "$tmp/package" ||
    curl -fLsS "https://archive.archlinux.org/packages/l/libchewing/$file" -o "$tmp/package"
  echo "ff44b8c43d7594b3b007e0e4ba19743d86193c88e5c3f202830550b70721fe4f  $tmp/package" | sha256sum -c -
  mkdir "$tmp/root"
  bsdtar -C "$tmp/root" -xf "$tmp/package" usr/lib/libchewing.so.3.3.1 usr/share/libchewing
  mv -T "$tmp/root" "$root"
fi
(cd "$root/usr" && sha256sum -c ../../../src/main/resources/chewing.sha256)
