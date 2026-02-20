package com.example

import grails.gorm.services.Service
import grails.gorm.transactions.Transactional

@Service(Product)
@Transactional('secondary')
interface ProductDataService {

    Product findByName(String name)

    List<Product> findAllByName(String name)

    @grails.gorm.services.Query("from ${Product p} where $p.name = $name")
    Product findOneByQuery(String name)

    @grails.gorm.services.Query("from ${Product p} where $p.price >= $minPrice")
    List<Product> findAllByQuery(BigDecimal minPrice)

    @grails.gorm.services.Query("update ${Product p} set $p.price = $newPrice where $p.name = $name")
    Number updatePriceByName(String name, BigDecimal newPrice)

    Product save(String name, BigDecimal price)
}
