#!/bin/sh
# Упаковка скина: bubbles/pack.sh папка_скина имя  ->  имя.yskin
# Разработчик: @yfeeeee
set -e
[ -f "$1/skin.json" ] || { echo "в папке $1 нет skin.json"; exit 1; }
out="$(pwd)/${2:-skin}.yskin"
rm -f "$out"
(cd "$1" && zip -qr "$out" skin.json $(ls | grep -v '^skin.json$' | grep -Ei '\.(png|webp|jpe?g)$' || true))
echo "готово: $out"
