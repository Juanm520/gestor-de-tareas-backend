# Imagen del backend para desplegar en Render (o cualquier host con Docker).
# Etapa 1 compila el jar con Gradle; etapa 2 solo lleva el JRE y el jar.

# ---------- Etapa 1: compilacion ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Primero solo los archivos de Gradle: las dependencias quedan en cache
# y no se descargan de nuevo si solo cambia el codigo.
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
# gradlew esta en git sin permiso de ejecucion.
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon > /dev/null

COPY src ./src
# Los tests no corren aqui: contextLoads necesita una base de datos.
# bootJar genera el jar ejecutable (sin el -plain.jar).
RUN ./gradlew bootJar --no-daemon \
    && find build/libs -name '*.jar' ! -name '*-plain.jar' -exec cp {} app.jar \;

# ---------- Etapa 2: ejecucion ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

# Usuario sin privilegios.
RUN groupadd --system spring && useradd --system --gid spring spring
USER spring

COPY --from=build /app/app.jar app.jar

# Render define PORT (por defecto 10000); application.properties lo usa en server.port.
EXPOSE 8080

# Ajusta la memoria de Java al limite del contenedor (el plan gratis de Render tiene 512 MB).
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
