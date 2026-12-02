#!/bin/bash
source evidence-scripts/common.sh
D=$OUT/lab10; rm -rf $D; mkdir -p $D; W=w/lab10; B=http://localhost:8080
export PGPASSWORD=springlab
PSQL="psql -h localhost -U springlab -d springlab"
# --- task 1.2: only the starter added to the lab 5 project, nothing configured ---
cp -r w/lab05 /tmp/lab05sec
sed -i 's#<artifactId>spring-boot-starter-thymeleaf</artifactId>#<artifactId>spring-boot-starter-thymeleaf</artifactId>\n        </dependency>\n        <dependency>\n            <groupId>org.springframework.boot</groupId>\n            <artifactId>spring-boot-starter-security</artifactId>#' /tmp/lab05sec/pom.xml
build /tmp/lab05sec
start /tmp/lab05sec/target/spring-lab-01-0.0.1-SNAPSHOT.jar $D/defaults.log
F=$D/defaults.txt
cmd $F "curl -s -i -H 'Accept: text/html' $B/books | grep -E '^(HTTP|Location)'   # a browser"
cmd $F "curl -s -i $B/books | grep -E '^(HTTP|WWW-Authenticate)'   # a client without Accept: text/html"
cmd $F "curl -s -i $B/api/books | head -6"
echo "--- log:" >> $F; grep -E -A1 "Using generated security password" $D/defaults.log | short >> $F
shot $D/default-login.png $B/books 900 520
stop
# --- the lab 10 application ---
build $W
JAR=$W/target/spring-lab-01-0.0.1-SNAPSHOT.jar
start $JAR $D/run.log
grep -E "Migrating schema|Successfully applied" $D/run.log | short > $D/flyway.txt
login() { # login <user> <pass> <jar> [extra]
  rm -f $3; t=$(curl -s -c $3 -b $3 $B/login | token)
  curl -s -o /dev/null -w '%{http_code} -> %{redirect_url}' -c $3 -b $3 -X POST $B/login \
       -d "username=$1&password=$2&_csrf=$t$4"
}
code() { curl -s -o /dev/null -w '%{http_code} %{redirect_url}' "$@"; }
F=$D/db.txt
cmd $F "$PSQL -c 'select username, password_hash, length(password_hash) as len, enabled from app_user order by id;'"
cmd $F "$PSQL -c 'select u.username, r.role from user_role r join app_user u on u.id = r.user_id order by 1,2;'"
F=$D/hash-twice.txt
for i in 1 2; do cmd $F "java -cp $JAR -Dloader.main=kz.iitu.springlab.security.PasswordHashGenerator org.springframework.boot.loader.launch.PropertiesLauncher"; done
# access matrix
F=$D/matrix.txt
echo "anonymous: GET / = $(code -H 'Accept: text/html' $B/)" >> $F
echo "anonymous: GET /books = $(code -H 'Accept: text/html' $B/books)" >> $F
rm -f /tmp/anon; at=$(curl -s -c /tmp/anon -b /tmp/anon $B/login | token)
echo "anonymous: POST /books (with a token) = $(code -c /tmp/anon -b /tmp/anon -H 'Accept: text/html' -X POST $B/books -d "title=Anon&year=2020&_csrf=$at")" >> $F
echo "anonymous: GET /admin = $(code -H 'Accept: text/html' $B/admin)" >> $F
echo "anonymous: GET /nowhere = $(code -H 'Accept: text/html' $B/nowhere)" >> $F
echo "login user/user123: $(login user user123 /tmp/u)" >> $F
ut=$(curl -s -b /tmp/u $B/books | token)
echo "user: GET / = $(code -b /tmp/u $B/)" >> $F
echo "user: GET /books = $(code -b /tmp/u $B/books)" >> $F
echo "user: POST /books = $(code -b /tmp/u -X POST $B/books -d "title=Nope&year=2020&_csrf=$ut")" >> $F
echo "user: GET /admin = $(code -b /tmp/u $B/admin)" >> $F
echo "user: GET /nowhere = $(code -b /tmp/u $B/nowhere)" >> $F
echo "login admin/admin123: $(login admin admin123 /tmp/a)" >> $F
atok=$(curl -s -b /tmp/a $B/books | token)
echo "admin: GET / = $(code -b /tmp/a $B/)" >> $F
echo "admin: GET /books = $(code -b /tmp/a $B/books)" >> $F
echo "admin: POST /books = $(code -b /tmp/a -X POST $B/books -d "title=Admin%20book&genre=TECH&year=2024&_csrf=$atok")" >> $F
echo "admin: GET /admin = $(code -b /tmp/a $B/admin)" >> $F
echo "admin: GET /nowhere = $(code -b /tmp/a $B/nowhere)" >> $F
echo "login user/wrong: $(login user wrong /tmp/w)" >> $F
# page source and CSRF
F=$D/csrf.txt
cmd $F "curl -s -b /tmp/a $B/books | grep -o '<input type=\"hidden\" name=\"_csrf\" value=\"[^\"]*\"/>' | head -1"
cmd $F "curl -s -i -b /tmp/a -X POST $B/books -d 'title=Forged&genre=NOVEL&year=2020' | head -1"
cmd $F "curl -s -i -b /tmp/a -X POST $B/books -d \"title=Genuine&genre=NOVEL&year=2020&_csrf=$atok\" | grep -E '^(HTTP|Location)'"
curl -s -b /tmp/a $B/books > $D/books-admin.html
curl -s -b /tmp/u $B/books > $D/books-user.html
curl -s -b /tmp/a $B/admin > $D/admin.html
# enabled = false
F=$D/disabled.txt
cmd $F "$PSQL -c \"update app_user set enabled = false where username = 'user';\""
echo "login user/user123 while disabled: $(login user user123 /tmp/d)" >> $F
cmd $F "$PSQL -c \"update app_user set enabled = true where username = 'user';\""
# variant 7: remember-me
F=$D/remember-me.txt
rm -f /tmp/r; t=$(curl -s -c /tmp/r -b /tmp/r $B/login | token)
cmd $F "curl -s -i -c /tmp/r -b /tmp/r -X POST $B/login -d 'username=user&password=user123&remember-me=on&_csrf=$t' | grep -i -E '^(HTTP|Location|Set-Cookie)'"
cmd $F "$PSQL -c 'select username, series, token, last_used from persistent_logins;'"
RM=$(grep remember-me /tmp/r | awk '{print $7}')
cmd $F "curl -s -o /dev/null -w '%{http_code}\n' -H 'Cookie: remember-me=$RM' $B/books   # no JSESSIONID, only the remember-me cookie"
curl -s $B/login > $D/login.html
shot $D/login.png $B/books 900 560
# pages rendered from the bodies the server returned to each session (curl keeps the session cookie)
curl -s -b /tmp/a $B/admin > /tmp/admin.html;           hshot $D/admin.png /tmp/admin.html 1000 420
curl -s -b /tmp/u $B/books > /tmp/books-user.html;      hshot $D/books-user.png /tmp/books-user.html 1100 560
curl -s -b /tmp/a $B/books > /tmp/books-admin.html;     hshot $D/books-admin.png /tmp/books-admin.html 1100 760
cmd $D/user-admin-403.txt "curl -s -i -b /tmp/u $B/admin | head -1"
stop
(cd $W && git log --oneline origin/lab05..origin/lab10) > $D/gitlog.txt
