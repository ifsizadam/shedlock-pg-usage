# ---- Build stage ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Maven wrapper ile bağımlılıkları önce indir (layer cache)
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw dependency:go-offline -B

# Kaynakları kopyala ve paketle
COPY src/ src/
RUN ./mvnw clean package -DskipTests -B

# ---- Run stage ----
FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
