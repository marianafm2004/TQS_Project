# --- Stage 1: Build (Compilar o código) ---
# Usa Maven com Java 17 (compatível com o teu projeto)
FROM maven:3.9-eclipse-temurin-17-alpine AS build
WORKDIR /app

# 1. Copia o pom.xml que está na mesma pasta que este Dockerfile
COPY pom.xml .
# 2. Baixa as dependências (para ficar rápido nas próximas vezes)
RUN mvn dependency:go-offline -B

# 3. Copia a pasta src (código fonte)
COPY src ./src

# 4. Compila e cria o ficheiro .jar na pasta target/
RUN mvn clean package -DskipTests

# --- Stage 2: Run (Imagem final leve) ---
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# 5. Vai buscar o JAR que foi criado no Stage 1
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]