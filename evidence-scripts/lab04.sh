#!/bin/bash
source evidence-scripts/common.sh
D=$OUT/lab04; rm -rf $D; mkdir -p $D; W=w/lab04
build $W
JAR=$W/target/spring-lab-01-0.0.1-SNAPSHOT.jar
L=$D/run.log
start $JAR $L
asp() { grep -E "\[(AUDIT|LOG|TIME|RATE)\]" | short; }
F=$D/items.txt;    mark $L; cmd $F "curl -s 'http://localhost:8080/api/lab4/items?limit=5'"; since $L | asp >> $F
F=$D/item-get.txt; mark $L; cmd $F "curl -s 'http://localhost:8080/api/lab4/item/7'"; since $L | asp >> $F
F=$D/delete0.txt;  mark $L; cmd $F "curl -s -i -X DELETE 'http://localhost:8080/api/lab4/item/0' | head -1"; since $L | asp >> $F
F=$D/delete5.txt;  mark $L; cmd $F "curl -s -X DELETE 'http://localhost:8080/api/lab4/item/5'"; since $L | asp >> $F
F=$D/remove-twice.txt; mark $L; cmd $F "curl -s 'http://localhost:8080/api/lab4/remove-twice/5'"; since $L | asp >> $F
F=$D/remove-twice-fixed.txt; mark $L; cmd $F "curl -s 'http://localhost:8080/api/lab4/remove-twice-fixed/5'"; since $L | asp >> $F
cmd $D/proxy.txt "curl -s 'http://localhost:8080/api/lab4/proxy'"
jshot $D/proxy.png http://localhost:8080/api/lab4/proxy
# variant 7: six calls within a minute (one was already made above)
F=$D/ratelimit.txt; mark $L
for i in 1 2 3 4 5; do echo "GET /api/lab4/item/$i -> $(curl -s -o /dev/null -w '%{http_code}' http://localhost:8080/api/lab4/item/$i)" >> $F; done
cmd $F "curl -s 'http://localhost:8080/api/lab4/rate-limit'"
since $L | grep "\[RATE\]" | short >> $F
stop
(cd $W && git log --oneline origin/lab03..origin/lab04) > $D/gitlog.txt
