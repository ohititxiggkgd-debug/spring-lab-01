#!/bin/bash
source evidence-scripts/common.sh
D=$OUT/lab05; rm -rf $D; mkdir -p $D; W=w/lab05
build $W
JAR=$W/target/spring-lab-01-0.0.1-SNAPSHOT.jar
start $JAR $D/run.log
B=http://localhost:8080
F=$D/rest.txt
cmd $F "curl -i -s $B/api/books"
cmd $F "curl -i -s '$B/api/books?author=Bloch&limit=1'"
cmd $F "curl -i -s $B/api/books/1"
cmd $F "curl -i -s $B/api/books/999"
cmd $F "curl -i -s -X POST $B/api/books -H 'Content-Type: application/json' -d '{\"title\":\"Pro Spring 6\",\"author\":\"Cosmina\",\"year\":2023}'"
cmd $F "curl -i -s -X PUT $B/api/books/1 -H 'Content-Type: application/json' -d '{\"title\":\"Effective Java, 3rd ed.\",\"author\":\"Joshua Bloch\",\"year\":2018}'"
cmd $F "curl -i -s -X PUT $B/api/books/999 -H 'Content-Type: application/json' -d '{\"title\":\"X\",\"author\":\"Y\",\"year\":2001}'"
cmd $F "curl -i -s -X DELETE $B/api/books/2"
cmd $F "curl -i -s -X DELETE $B/api/books/2"
F=$D/variant.txt
cmd $F "curl -i -s -X POST $B/api/books/bulk -H 'Content-Type: application/json' -d '[{\"title\":\"Refactoring\",\"author\":\"Martin Fowler\",\"year\":2018},{\"title\":\"Domain-Driven Design\",\"author\":\"Eric Evans\",\"year\":2003}]'"
F=$D/errors.txt
cmd $F "curl -s -o /dev/null -w '%{http_code}' $B/api/books/abc"
cmd $F "curl -s -o /dev/null -w '%{http_code}' $B/api/nothing"
cmd $F "curl -s -o /dev/null -w '%{http_code}' -X DELETE $B/api/books"
cmd $F "curl -s -o /dev/null -w '%{http_code}' -X POST $B/api/books -H 'Content-Type: text/plain' -d hello"
cmd $F "curl -s -o /dev/null -w '%{http_code}' $B/api/books -H 'Accept: application/xml'"
F=$D/prg.txt
cmd $F "curl -i -s -c /tmp/c5 -X POST $B/books -d 'title=Java Precisely&author=Sestoft&year=2016' | head -6"
cmd $F "curl -s -b /tmp/c5 $B/books | grep -o '<p class=\"flash\">[^<]*</p>'"
cmd $F "curl -s -b /tmp/c5 $B/books | grep -c 'class=\"flash\"'   # F5: the flash message is gone"
cmd $F "curl -s $B/api/books | grep -o 'Java Precisely' | wc -l   # exactly one record created"
cmd $D/static.txt "curl -s -i $B/css/app.css | head -5"
shot $D/books.png $B/books 1100 700
shot $D/books-filter.png "$B/books?author=Bloch" 1100 500
shot $D/index.png $B/ 900 300
jshot $D/api-books.png $B/api/books 280
stop
(cd $W && git log --oneline origin/lab04..origin/lab05) > $D/gitlog.txt
