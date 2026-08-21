# ─────────────────────────────────────────────
# Stage 1 – Build (Maven + JDK 8)
# ─────────────────────────────────────────────
FROM docker.io/library/maven:3.9-eclipse-temurin-8 AS builder

WORKDIR /build
# Copy POM first so Maven dependency layer is cached independently of source changes
COPY pom.xml .
RUN mvn -q dependency:go-offline

COPY src/ src/
RUN mvn -q clean package -DskipTests

# ─────────────────────────────────────────────
# Stage 2 – Runtime (Tomcat 9 + JRE 8)
# ─────────────────────────────────────────────
FROM docker.io/library/tomcat:9-jre8-temurin

# Remove default webapps
RUN rm -rf /usr/local/tomcat/webapps/*

# Copy built WAR
COPY --from=builder /build/target/legacy-netbanking.war \
     /usr/local/tomcat/webapps/legacy-netbanking.war

# Persistent data dir for SQLite DB
RUN mkdir -p /data
VOLUME /data

# Tell the app where to put the DB
ENV JAVA_OPTS="-Dnetbanking.db.path=/data/netbanking.db"

# Default Tomcat HTTP port
EXPOSE 8080

CMD ["catalina.sh", "run"]
