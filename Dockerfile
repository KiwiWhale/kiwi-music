FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY . .
RUN sh gradlew shadowJar --no-daemon

FROM eclipse-temurin:21-jre-alpine
# The player is drawn as a picture, which needs fonts with Korean.
RUN apk add --no-cache fontconfig freetype ttf-dejavu font-noto-cjk
WORKDIR /app
RUN adduser -S kiwi && mkdir data && chown kiwi data
COPY --from=build /app/build/libs/*-all.jar bot.jar
COPY kiwi.properties LICENSE ./
USER kiwi
ENTRYPOINT ["java", "-jar", "bot.jar"]
