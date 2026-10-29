# syntax=docker/dockerfile:1.7

# ============================================================
# Stage 1: Build
# ============================================================
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /build

# 1) Copy POM trước để cache layer tải dependency
COPY pom.xml ./
COPY platform-core/pom.xml platform-core/

# 2) Copy source platform-core và build
#    BỎ dependency:go-offline — nó tải hết test deps + plugin → treo 10+ phút
#    Chỉ cần "package" là đủ, Maven tự tải đúng những gì cần cho compile+runtime
COPY platform-core platform-core

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -f platform-core/pom.xml clean package -DskipTests

# ============================================================
# Stage 2: Runtime
# ============================================================
FROM eclipse-temurin:21-jre

# 1) Tạo user non-root
RUN groupadd --system app && useradd --system --gid app --home-dir /app app
WORKDIR /app

# 2) Copy jar
COPY --from=builder --chown=app:app /build/platform-core/target/platform-core.jar /app/app.jar

# 3) Tạo sẵn thư mục runtime (RocksDB state + WAL) với quyền app:app
#    Không có 2 dòng này → RocksDB sẽ "Permission denied" khi app khởi động
RUN mkdir -p /app/state /app/wal \
 && chown -R app:app /app/state /app/wal

USER app

# HTTP (Spring Boot) + gRPC (Zeebe export ingest)
EXPOSE 8080 9090

# Override path để chắc chắn app ghi vào /app/state & /app/wal,
# bất kể application.yml default có thay đổi sau này.
# Lưu ý: STATE_DIR chưa có trong application.yml — bạn cần thêm:
#   platform.zeebe-export.state.dir: ${STATE_DIR:./state}
# (nếu không thêm, app vẫn dùng default ./state = /app/state, nên vẫn đúng,
#  nhưng explicit qua ENV thì an toàn hơn khi deploy lên K8s/Compose khác)
ENV JAVA_OPTS="" \
    STATE_DIR=/app/state \
    WAL_DIR=/app/wal

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]