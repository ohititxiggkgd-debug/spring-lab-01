#!/bin/bash
source evidence-scripts/common.sh
D=$OUT/lab01; mkdir -p $D; W=w/lab01
F=$D/env.txt
cmd $F "java -version 2>&1"
cmd $F "javac -version 2>&1"
cmd $F "git --version"
cmd $F "(cd $W && ./mvnw -v 2>&1 | head -3)"
build $W
JAR=$W/target/spring-lab-01-0.0.1-SNAPSHOT.jar
start $JAR $D/startup.log
grep -E ":: Spring Boot ::|Starting SpringLabApplication|Tomcat initialized|Tomcat started|Started SpringLabApplication" $D/startup.log | short > $D/startup-lines.txt
F=$D/endpoints.txt
cmd $F "curl -i -s 'http://localhost:8080/api/hello'"
cmd $F "curl -i -s 'http://localhost:8080/api/hello?name=IITU'"
cmd $F "curl -i -s 'http://localhost:8080/api/info'"
cmd $F "curl -i -s 'http://localhost:8080/'"
cmd $F "curl -i -s 'http://localhost:8080/api/none'"
F=$D/variant.txt
cmd $F "curl -s 'http://localhost:8080/api/case?text=hello%20world'"
cmd $F "curl -s 'http://localhost:8080/api/case?text=sPrInG%20bOoT'"
cmd $F "curl -s 'http://localhost:8080/api/case?text=iitu'"
cmd $F "curl -i -s 'http://localhost:8080/api/case'"
shot $D/hello.png 'http://localhost:8080/api/hello?name=IITU' 1000 260
shot $D/info.png 'http://localhost:8080/api/info' 1000 260
shot $D/case.png 'http://localhost:8080/api/case?text=sPrInG%20bOoT' 1000 260
shot $D/root404.png 'http://localhost:8080/' 1000 360
stop
start $JAR $D/startup-9090.log --server.port=9090
grep -E "Tomcat (initialized|started)" $D/startup-9090.log | short > $D/port9090.txt
curl -s 'http://localhost:9090/api/hello?name=9090' >> $D/port9090.txt
stop
(cd $W && git log --oneline origin/main..origin/lab01 && git log --oneline -1 origin/main) > $D/gitlog.txt
