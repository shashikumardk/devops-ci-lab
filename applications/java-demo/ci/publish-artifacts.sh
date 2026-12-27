#!/usr/bin/env bash
# Run from applications/java-demo after the Quality Gate passes.
# Deploy existing binaries together; never rebuild or echo credentials.
set -euo pipefail
set +x
: "${NEXUS_USERNAME:?Jenkins Nexus username missing}"
: "${NEXUS_PASSWORD:?Jenkins Nexus password missing}"
shopt -s nullglob
jars=(target/java-demo-*.jar)
if [[ ${#jars[@]} -ne 1 ]]; then
  echo "Expected exactly one application JAR in target." >&2
  exit 1
fi
jar="${jars[0]}"
war="${jar%.jar}-web.war"
test -s "$jar"
test -s "$war"
test -s target/site/jacoco/jacoco.xml
case "$jar" in
  *-SNAPSHOT.jar) repo=maven-snapshots ;;
  *) repo=maven-releases ;;
esac
# Both artifacts and the original POM use the same Maven coordinates.
# A single deploy-file invocation keeps the snapshot timestamp aligned.
mvn -B -ntp -s ci/maven-settings.xml \
  org.apache.maven.plugins:maven-deploy-plugin:3.1.4:deploy-file \
  "-DrepositoryId=nexus-publisher" \
  "-Durl=http://nexus:8081/repository/$repo/" \
  "-DpomFile=pom.xml" \
  "-Dfile=$jar" \
  "-Dpackaging=jar" \
  "-Dfiles=$war" \
  "-Dclassifiers=web" \
  "-Dtypes=war"
