# Test: @Query Data Service methods with @Transactional(connection) routing

## Summary

This sample verifies whether Data Service methods using `@Query` string queries correctly route to the datasource specified by class-level `@Transactional('secondary')`.

It specifically exercises the following Data Service implementers:

- `FindOneStringQueryImplementer` - `@Query` returning a single entity
- `FindAllStringQueryImplementer` - `@Query` returning a list
- `UpdateStringQueryImplementer` - `@Query` with an update statement

For comparison, it includes baseline tests for implementers already known to route correctly:

- `FindOneByImplementer` - `findByName()` dynamic finder
- `FindAllByImplementer` - `findAllByName()` dynamic finder

## Why this matters

All three String Query implementers call `findStaticApiForConnectionId(domainClassNode, newMethodNode)`. The `ServiceTransformation` copies `@Transactional` annotations to the generated `$ServiceImplementation`, and `findTransactionalAnnotation` checks the declaring class as a fallback. If this chain works, routing should honor the class-level `@Transactional('secondary')` on the Data Service interface.

## Expected behavior

- All tests should pass when the declaring-class fallback works for `@Query` implementers.
- If the `@Query` tests fail but the baseline tests pass, this confirms a routing bug in the String Query implementers.

## How to run

```bash
./gradlew integrationTest
```

## Project structure

```
grails-app/
  conf/application.yml                     - Two H2 datasources: default + secondary
  domain/com/example/Product.groovy        - Domain mapped to both datasources
  services/com/example/ProductDataService.groovy - @Service + @Transactional('secondary') + @Query
src/
  integration-test/groovy/com/example/
    QueryConnectionRoutingSpec.groovy      - Integration tests for routing
```
