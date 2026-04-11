# LR7 JPA/Hibernate

This project contains a JPA/Hibernate version of laboratory work 7.

## What was added

- Maven dependencies for Hibernate, Jakarta Persistence, H2 and JUnit 5
- `persistence.xml` with `hibernate.hbm2ddl.auto=update` and `hibernate.show_sql=true`
- JPA entities: `Edition`, `Book`, `Magazine`, `Publisher`
- `JOINED` inheritance for `Edition -> Book/Magazine`
- `@ManyToOne` / `@OneToMany` relation between `Edition` and `Publisher`
- CRUD repositories based on `EntityManager`
- Console demo with CRUD operations, JPQL queries and cascade examples
- Integration tests for schema generation, persistence, relations and cascade delete

## Run

```bash
./mvnw test
./mvnw exec:java
```

## JDBC vs JPA

Compared with the JDBC version, the JPA implementation removes most manual SQL, transaction boilerplate and row mapping code.
The repository layer became shorter and more declarative, while CRUD, inheritance mapping and object relations are handled by Hibernate.
