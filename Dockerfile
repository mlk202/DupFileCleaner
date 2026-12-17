# Sunucuyu (web sitesi + API) internete yayınlamak için Docker imajı.
# Render, Railway gibi servisler bu dosyayı otomatik kullanır.

# 1) Derleme aşaması: Gradle ile çalıştırılabilir jar üret
FROM gradle:8.14.3-jdk21 AS build
WORKDIR /app
COPY . .
RUN gradle :server:bootJar -x test --no-daemon

# 2) Çalıştırma aşaması: sadece Java ve jar (küçük imaj)
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/server/build/libs/dupfilecleaner-server.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-Xmx384m", "-jar", "app.jar"]
