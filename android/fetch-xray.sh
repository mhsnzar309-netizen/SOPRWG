#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p app/libs
file=app/libs/libv2ray.aar
curl -fLSs 'https://github.com/2dust/AndroidLibXrayLite/releases/download/v26.12.11/libv2ray.aar' -o "$file.part"
echo "228e169a49c44a7f49474c8eff900201c035f2e1abe16088dfeeaee491544d20  $file.part" | sha256sum -c -
mv "$file.part" "$file"
