#!/bin/sh
MAVEN_VERSION=3.9.9
MAVEN_ROOT="${HOME}/.m2/wrapper/dists"
MAVEN_HOME="${MAVEN_ROOT}/apache-maven-${MAVEN_VERSION}"
if [ ! -x "${MAVEN_HOME}/bin/mvn" ]; then
  mkdir -p "${MAVEN_ROOT}"
  ARCHIVE="${TMPDIR:-/tmp}/apache-maven-${MAVEN_VERSION}-bin.zip"
  curl -fsSL "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/${MAVEN_VERSION}/apache-maven-${MAVEN_VERSION}-bin.zip" -o "${ARCHIVE}"
  unzip -oq "${ARCHIVE}" -d "${MAVEN_ROOT}"
fi
exec "${MAVEN_HOME}/bin/mvn" "$@"
