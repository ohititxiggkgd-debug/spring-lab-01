#!/bin/bash
source evidence-scripts/common.sh
D=$OUT/lab03; rm -rf $D; mkdir -p $D; W=w/lab03
build $W
JAR=$W/target/spring-lab-01-0.0.1-SNAPSHOT.jar
cfg() { curl -s "http://localhost:$1/api/lab3/config" | python3 -m json.tool; }
start $JAR $D/none.log;  cfg 8080 > $D/config-none.json; jshot $D/config-none.png http://localhost:8080/api/lab3/config 230; stop
start $JAR $D/dev.log --spring.profiles.active=dev;  cfg 8081 > $D/config-dev.json; jshot $D/config-dev.png http://localhost:8081/api/lab3/config 230; stop
start $JAR $D/prod.log --spring.profiles.active=prod; cfg 8080 > $D/config-prod.json; jshot $D/config-prod.png http://localhost:8080/api/lab3/config 230; stop
# validation experiment
start $JAR $D/invalid.log --app.mail.retry-count=99; stop
sed -n '/APPLICATION FAILED TO START/,/^Action:/p' $D/invalid.log > $D/validation-error.txt
# precedence table
rc() { curl -s "http://localhost:$1/api/lab3/config" | python3 -c "import json,sys; print(json.load(sys.stdin)['mailRetryCount'])"; }
P=$D/precedence.txt
start $JAR $D/p1.log; echo "application.yml only: $(rc 8080)" >> $P; stop
APP_MAIL_RETRYCOUNT=7 start $JAR $D/p2.log; echo "yml + APP_MAIL_RETRYCOUNT=7: $(rc 8080)" >> $P; stop
export APP_MAIL_RETRYCOUNT=7
java -Dapp.mail.retry-count=5 -jar $JAR > $D/p3.log 2>&1 & APP_PID=$!
for i in $(seq 1 60); do grep -q "Started " $D/p3.log && break; sleep 1; done
echo "yml + env 7 + -Dapp.mail.retry-count=5: $(rc 8080)" >> $P; stop
start $JAR $D/p4.log --app.mail.retry-count=9; echo "yml + env 7 + --app.mail.retry-count=9: $(rc 8080)" >> $P
curl -s http://localhost:8080/actuator/env/app.mail.retry-count | python3 -m json.tool > $D/actuator-env.json
jshot $D/actuator-env.png http://localhost:8080/actuator/env/app.mail.retry-count 330
stop
start $JAR $D/p5.log --spring.profiles.active=dev --app.mail.retry-count=9; echo "dev profile + env 7 + --app.mail.retry-count=9: $(rc 8081)" >> $P; stop
unset APP_MAIL_RETRYCOUNT
# --debug condition report
start $JAR $D/debug.log --debug; stop
{ echo "== Positive match example"; grep -A2 -m1 "DispatcherServletAutoConfiguration matched" $D/debug.log;
  echo; echo "== Negative match examples"; sed -n '/^Negative matches:/,/^Exclusions:/p' $D/debug.log | sed -n '3,14p'; } > $D/conditions.txt
(cd $W && git log --oneline origin/lab02..origin/lab03) > $D/gitlog.txt
