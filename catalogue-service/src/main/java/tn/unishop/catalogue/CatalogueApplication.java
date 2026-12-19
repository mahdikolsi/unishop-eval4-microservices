package tn.unishop.catalogue;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Microservice Catalogue : propriétaire des produits et du stock (base catalogue_db). */
@SpringBootApplication
public class CatalogueApplication {
    public static void main(String[] args) { SpringApplication.run(CatalogueApplication.class, args); }
}
