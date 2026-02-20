package com.example

import grails.testing.mixin.integration.Integration
import spock.lang.Specification

@Integration
class QueryConnectionRoutingSpec extends Specification {

    ProductDataService productDataService

    void "baseline - findByName routes to secondary datasource"() {
        given: "a product saved to secondary via the Data Service"
        productDataService.save('baseline-product', 100.0)

        and: "a different product saved to default datasource directly"
        Product.withTransaction {
            new Product(name: 'default-only', price: 999.0).save(flush: true, failOnError: true)
        }

        when: "finding by name via the Data Service (should search secondary)"
        Product found = null
        Product.secondary.withTransaction(readOnly: true) {
            found = productDataService.findByName('baseline-product')
        }

        then: "finds the product on secondary"
        found != null
        found.name == 'baseline-product'

        when: "searching for default-only product via the Data Service"
        Product notFound = null
        Product.secondary.withTransaction(readOnly: true) {
            notFound = productDataService.findByName('default-only')
        }

        then: "does not find it (it's only on default, not secondary)"
        notFound == null
    }

    void "baseline - findAllByName routes to secondary datasource"() {
        given: "products saved to secondary"
        productDataService.save('multi-product', 50.0)
        productDataService.save('multi-product', 75.0)

        when: "finding all by name via the Data Service"
        List<Product> found = []
        Product.secondary.withTransaction(readOnly: true) {
            found = productDataService.findAllByName('multi-product')
        }

        then: "finds both products on secondary"
        found.size() == 2
    }

    void "@Query find-one routes to secondary datasource"() {
        given: "a product on secondary"
        productDataService.save('query-single', 200.0)

        and: "a different product on default only"
        Product.withTransaction {
            new Product(name: 'query-single-default', price: 300.0).save(flush: true, failOnError: true)
        }

        when: "using @Query to find one on secondary"
        Product found = null
        Product.secondary.withTransaction(readOnly: true) {
            found = productDataService.findOneByQuery('query-single')
        }

        then: "finds the product on secondary"
        found != null
        found.name == 'query-single'

        when: "using @Query to find a product that only exists on default"
        Product notFound = null
        Product.secondary.withTransaction(readOnly: true) {
            notFound = productDataService.findOneByQuery('query-single-default')
        }

        then: "does not find it on secondary"
        notFound == null
    }

    void "@Query find-all routes to secondary datasource"() {
        given: "products on secondary with varying prices"
        productDataService.save('expensive-1', 500.0)
        productDataService.save('expensive-2', 600.0)

        and: "a product on default only"
        Product.withTransaction {
            new Product(name: 'expensive-default', price: 700.0).save(flush: true, failOnError: true)
        }

        when: "using @Query to find all with price >= 400 on secondary"
        List<Product> found = []
        Product.secondary.withTransaction(readOnly: true) {
            found = productDataService.findAllByQuery(400.0)
        }

        then: "finds only the secondary products, not the default one"
        found.size() == 2
        found*.name.containsAll(['expensive-1', 'expensive-2'])
        !found*.name.contains('expensive-default')
    }

    void "@Query update routes to secondary datasource"() {
        given: "a product on secondary"
        productDataService.save('update-target', 100.0)

        and: "a same-named product on default"
        Product.withTransaction {
            new Product(name: 'update-target', price: 100.0).save(flush: true, failOnError: true)
        }

        when: "using @Query update on secondary"
        Number updated = null
        Product.secondary.withTransaction {
            updated = productDataService.updatePriceByName('update-target', 999.0)
        }

        then: "one row updated on secondary"
        updated == 1

        when: "checking the price on secondary"
        BigDecimal secondaryPrice = null
        Product.secondary.withTransaction(readOnly: true) {
            secondaryPrice = Product.secondary.findByName('update-target')?.price
        }

        then: "secondary was updated"
        secondaryPrice == 999.0
    }

    void "@Query update verifies price changed on secondary"() {
        given: "a product on secondary"
        productDataService.save('update-check', 100.0)

        when: "using @Query update on secondary"
        Number updated = null
        Product.secondary.withTransaction {
            updated = productDataService.updatePriceByName('update-check', 999.0)
        }

        and: "reading the updated price from secondary"
        BigDecimal secondaryPrice = null
        Product.secondary.withTransaction(readOnly: true) {
            secondaryPrice = Product.secondary.findByName('update-check')?.price
        }

        then: "the update routed to secondary and changed the price"
        updated == 1
        secondaryPrice == 999.0
    }
}
