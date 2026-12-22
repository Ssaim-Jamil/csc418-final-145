FROM eclipse-temurin:17-jre

WORKDIR /app

COPY target/shopcalc.jar app.jar

ENV REG_NO=SP23-BSE-145-C

EXPOSE 8080

CMD ["java", "-jar", "app.jar"]