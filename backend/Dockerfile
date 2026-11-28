# ---- 构建阶段：用 Maven 打可执行 jar ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# 可选：通过构建参数指定 Maven 镜像源（国内加速），默认走官方仓库
ARG MAVEN_MIRROR=
RUN if [ -n "$MAVEN_MIRROR" ]; then \
        mkdir -p /root/.m2 && \
        printf '%s\n' \
          '<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0">' \
          '  <mirrors>' \
          '    <mirror>' \
          '      <id>custom-mirror</id>' \
          '      <mirrorOf>*</mirrorOf>' \
          "      <url>$MAVEN_MIRROR</url>" \
          '    </mirror>' \
          '  </mirrors>' \
          '</settings>' > /root/.m2/settings.xml; \
    fi

# 先只拷 pom，利用镜像层缓存预热依赖（失败不阻塞构建）
COPY pom.xml ./
RUN mvn -B -ntp -DskipTests dependency:go-offline || echo "dependency warm-up skipped"

COPY src ./src
RUN mvn -B -ntp -DskipTests package

# ---- 运行阶段：只保留 JRE ----
FROM eclipse-temurin:17-jre-alpine

RUN addgroup -S app && adduser -S -G app -h /app app
WORKDIR /app

COPY --from=build /build/target/*.jar /app/app.jar
RUN chown -R app:app /app
USER app

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
