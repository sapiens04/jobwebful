FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app

# 1. Chỉ copy file cấu hình thư viện vào trước
COPY pom.xml .

# 2. Tải toàn bộ thư viện về lưu cache (chỉ chạy lại khi bạn thêm/bớt thư viện trong pom.xml)
RUN mvn dependency:go-offline

# 3. Lúc này mới copy code vào
COPY src ./src

# 4. Build code
RUN mvn clean package -DskipTests

# Giai đoạn 2: Chạy file .jar (Giữ nguyên như cũ)
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
