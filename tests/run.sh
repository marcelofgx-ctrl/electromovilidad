#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
d=$(mktemp -d); trap 'rm -rf "$d"' EXIT
javac -d "$d" app/src/main/java/uy/electromovilidad/lab/Occupation.java app/src/main/java/uy/electromovilidad/lab/PublicStatus.java tests/OccupationTest.java tests/PublicStatusTest.java app/src/main/java/uy/electromovilidad/lab/FeedQuality.java tests/FeedQualityTest.java
java -ea -cp "$d" OccupationTest

java -ea -cp "$d" PublicStatusTest

java -ea -cp "$d" FeedQualityTest

javac -cp "$d" -d "$d" app/src/main/java/uy/electromovilidad/lab/LiveRules.java tests/LiveRulesTest.java
java -ea -cp "$d" LiveRulesTest
