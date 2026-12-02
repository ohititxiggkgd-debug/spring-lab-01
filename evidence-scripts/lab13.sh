#!/bin/bash
source evidence-scripts/common.sh
D=$OUT/lab13; mkdir -p $D; W=w/lab13; B=http://localhost:8080
build $W
JAR=$W/target/spring-lab-01-0.0.1-SNAPSHOT.jar
L=$D/run.log
start $JAR $L --logging.level.org.hibernate.SQL=debug \
      --app.reviews.cleanup.initial-delay=PT5S --app.reviews.cleanup.fixed-delay=PT2M
REDIS="docker run --rm --network host redis:7-alpine redis-cli"
BOOK=$(PGPASSWORD=springlab psql -h localhost -U springlab -d springlab -t -A -c "select id from book where title='Dune'")
sel() { grep -c "select.*review" ; }
F=$D/cache.txt
cmd $F "$REDIS FLUSHALL"
mark $L; cmd $F "curl -s -u user:user123 $B/api/books/$BOOK/reviews"; echo "SQL selects on review in the log: $(since $L | sel)" >> $F; echo >> $F
mark $L; cmd $F "curl -s -u user:user123 $B/api/books/$BOOK/reviews"; echo "SQL selects on review in the log: $(since $L | sel)   <- second identical read: from Redis" >> $F; echo >> $F
cmd $F "$REDIS KEYS 'reviews*'"
cmd $F "$REDIS TTL reviews::$BOOK"
cmd $F "curl -s -u admin:admin123 $B/actuator/caches"
# a write (needs a session + CSRF token)
token() { grep -o 'name="_csrf" value="[^"]*"' | head -1 | sed 's/.*value="//;s/"//'; }
rm -f /tmp/s; t=$(curl -s -c /tmp/s -b /tmp/s $B/login | token)
curl -s -o /dev/null -c /tmp/s -b /tmp/s -X POST $B/login -d "username=user&password=user123&_csrf=$t"
XT=$(curl -s -b /tmp/s $B/books | token)
F=$D/async.txt
mark $L
cmd $F "curl -s -o /dev/null -w 'HTTP %{http_code} in %{time_total} s\n' -b /tmp/s -H 'X-CSRF-TOKEN: $XT' -H 'Content-Type: application/json' -X POST $B/api/books/$BOOK/reviews -d '{\"rating\":5,\"text\":\"async\"}'"
sleep 2.5; since $L | grep -E "notification|ReviewNotification" | short >> $F; echo >> $F
mark $L
cmd $F "curl -s -o /dev/null -w 'HTTP %{http_code} in %{time_total} s\n' -b /tmp/s -H 'X-CSRF-TOKEN: $XT' -H 'Content-Type: application/json' -X POST '$B/api/books/$BOOK/reviews?selfInvocation=true' -d '{\"rating\":4,\"text\":\"self-invocation\"}'"
since $L | grep -E "notification|ReviewNotification" | short >> $F
F=$D/evict.txt
cmd $F "$REDIS KEYS 'reviews*'   # the POST evicted the entry"
mark $L; cmd $F "curl -s -u user:user123 $B/api/books/$BOOK/reviews | head -c 300"; echo "SQL selects on review in the log: $(since $L | sel)   <- read after the write: SQL again" >> $F
sleep 4
grep -E "stale review cleanup" $L | short > $D/scheduled.txt
cmd $D/slow-closed.txt "curl -s -o /dev/null -w '%{http_code}\n' $B/api/slow   # default profile: not public"
stop
(cd $W && git log --oneline origin/lab12..origin/lab13) > $D/gitlog.txt
