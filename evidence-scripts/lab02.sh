#!/bin/bash
source evidence-scripts/common.sh
D=$OUT/lab02; mkdir -p $D; W=w/lab02
build $W
JAR=$W/target/spring-lab-01-0.0.1-SNAPSHOT.jar
start $JAR $D/run.log
F=$D/endpoints.txt
cmd $F "curl -s 'http://localhost:8080/api/lab2/notify?text=IITU'"
cmd $F "curl -s 'http://localhost:8080/api/lab2/lifecycle'"
F=$D/scopes.txt
cmd $F "curl -s 'http://localhost:8080/api/lab2/scopes'"
cmd $F "curl -s 'http://localhost:8080/api/lab2/scopes'"
F=$D/variant.txt
cmd $F "curl -s 'http://localhost:8080/api/lab2/custom?text=Hello%20IITU'"
cmd $F "curl -s 'http://localhost:8080/api/lab2/custom?text=%3Cscript%3Ealert(1)%3C/script%3E'"
cmd $F "curl -s 'http://localhost:8080/api/lab2/custom?text=a%20%3C%20b%20%26%26%20b%20%3E%20c'"
shot $D/notify.png 'http://localhost:8080/api/lab2/notify?text=IITU' 1100 260
shot $D/custom.png 'http://localhost:8080/api/lab2/custom?text=%3Cb%3EIITU%3C/b%3E' 1000 220
stop    # graceful stop (SIGTERM) → @PreDestroy
grep -E "LIFECYCLE >>|Started SpringLabApplication|HtmlNotifier initialised" $D/run.log | short > $D/lifecycle-log.txt
grep -E "ContainerReport" $D/run.log | short > $D/container-report.txt
# the @Primary experiment: remove @Primary from EmailNotifier, rebuild, start
sed -i '/^@Primary/d' $W/src/main/java/kz/iitu/springlab/notify/EmailNotifier.java
build $W
start $JAR $D/no-primary.log
stop
sed -n '/APPLICATION FAILED TO START/,/^Action:/p' $D/no-primary.log > $D/no-primary-error.txt
sed -n '/^Action:/,+3p' $D/no-primary.log >> $D/no-primary-error.txt
(cd $W && git checkout -- . )
(cd $W && git log --oneline origin/lab01..origin/lab02) > $D/gitlog.txt
