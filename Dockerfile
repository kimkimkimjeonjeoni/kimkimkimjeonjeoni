# 1단계
FROM eclipse-temurin:17-jdk AS builder

WORKDIR /build

# gradle 관련 파일 먼저 복사 (의존성 캐싱용)
COPY gradlew .
COPY gradle gradle
COPY build.gradle settings.gradle ./

# 라이브러리 미리 받기 (빌드 속도 최적화)
RUN chmod +x gradlew && ./gradlew dependencies

# 소스 복사 후 실행용 jar만 빌드 (checkstyle,spotless,test 제외)
COPY src src
RUN ./gradlew bootJar

# 2단계
FROM eclipse-temurin:17-jre

# 컨테이너 시간을 한국 시간으로 맞춘다. (로그, LocalDateTime.now() 기준)
ENV TZ=Asia/Seoul

WORKDIR /app

# builder 스테이지에서 만들어진 jar만 복사
COPY --from=builder /build/build/libs/*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
