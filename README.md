# code-with-quarkus

This project uses Quarkus, the Supersonic Subatomic Java Framework.

If you want to learn more about Quarkus, please visit its website: <https://quarkus.io/>.

## Build

```shell script
mvn clean package
```

Puis copier le dossier target/quarkus-app + FinancesFamille.bat

ou

```shell script
jpackage --type app-image --name FinancesFamille --input target/quarkus-app --main-jar quarkus-run.jar --icon src/main/resources/la-finance.ico --dest distribution --app-version 1.0.3
```

Puis copier le dossier distribution


## Related Items

- JFX support
- Hibernate ORM with Panache
