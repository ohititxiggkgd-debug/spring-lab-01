#!/bin/bash
source evidence-scripts/common.sh
D=$OUT/lab12; rm -rf $D; mkdir -p $D; W=w/lab12
# before the extra test: the yellow line
(cd $W && git checkout -q 7055b3c && chmod +x mvnw && ./mvnw -B -ntp clean verify > $D/verify-before.log 2>&1)
P=$W/target/site/jacoco/kz.iitu.springlab.catalog
cp $P/CatalogueService.java.html /tmp/before.html 2>/dev/null
shot $D/jacoco-before.png "file://$ROOT/$P/CatalogueService.java.html#L43" 1200 900
shot $D/jacoco-package-before.png "file://$ROOT/$P/index.html" 1200 420
(cd $W && git checkout -q origin/lab12 && ./mvnw -B -ntp clean verify > $D/verify-after.log 2>&1)
shot $D/jacoco-after.png "file://$ROOT/$P/CatalogueService.java.html#L43" 1200 900
shot $D/jacoco-package-after.png "file://$ROOT/$P/index.html" 1200 420
shot $D/jacoco-index.png "file://$ROOT/$W/target/site/jacoco/index.html" 1200 520
grep -E "Tests run:|BUILD" $D/verify-after.log | sed 's/^\[INFO\] //' | tail -25 > $D/tests.txt
grep -E "Testcontainers version|Creating container for image: postgres|Container postgres:17-alpine (is starting|started)" $D/verify-after.log | head -4 > $D/testcontainers.txt
(cd $W && git log --oneline origin/lab10..origin/lab12) > $D/gitlog.txt
