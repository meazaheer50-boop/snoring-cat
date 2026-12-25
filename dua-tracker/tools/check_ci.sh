#!/bin/sh
# Waits for both workflows on the pushed commit, then fetches the UI-tour screenshots into <folder>.
# Usage, from the repo: sh dua-tracker/tools/check_ci.sh <empty folder for screenshots>
# Prints "OK (1 test)" when the tour really passed; the workflow itself can say success when it did not.
repo=meazaheer50-boop/snoring-cat
out=${1:?folder for screenshots}
head=$(git rev-parse --short=7 HEAD)
echo "local $head, remote $(git ls-remote origin dua-tracker | cut -c1-7)"
sleep 40
i=0
while [ $i -lt 40 ]; do
  left=$(gh run list -R $repo --branch dua-tracker --limit 2 --json status,headSha --jq "[.[]|select(.status!=\"completed\" or .headSha[0:7]!=\"$head\")]|length")
  [ "$left" = 0 ] && break
  sleep 15; i=$((i + 1))
done
gh run list -R $repo --branch dua-tracker --limit 2 --json name,status,conclusion --jq '.[]|"\(.name) \(.status) \(.conclusion)"'
rm -rf "$out/dua-shots"
git clone -q --depth 1 -b dua-ui-shots https://github.com/$repo.git "$out/dua-shots"
grep -E "OK \(|FAIL" "$out/dua-shots/instrument.txt"
grep "Step .* failed" -A3 "$out/dua-shots/logcat.txt" | cut -c40-240
echo "screenshots: $out/dua-shots/shots/shots"
