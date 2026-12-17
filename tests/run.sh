#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
d=$(mktemp -d); trap 'rm -rf "$d"' EXIT
javac -d "$d" app/src/main/java/uy/electromovilidad/lab/Occupation.java tests/OccupationTest.java
java -ea -cp "$d" OccupationTest
