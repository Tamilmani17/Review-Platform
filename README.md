# Review Platform

Java 8 / Spring Boot 2.6 multi-module review platform.

## Modules

- `T-SQL Analyser`: reusable database-script analysis module.
- `review-gateway`: single review portal WAR, named `review-portal`, on port `8080` when run locally.

## Run locally

```text
mvn -pl review-gateway spring-boot:run
```

Open `http://localhost:8080`. The T-SQL analyser is built into the portal and loads under the T-SQL review tab.

To create a JBoss-deployable WAR:

```text
mvn -pl review-gateway -am package
```

Deploy `review-gateway/target/review-portal-1.0.0.war` to the JBoss deployment directory.
