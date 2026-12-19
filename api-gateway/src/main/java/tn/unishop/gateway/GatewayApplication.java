package tn.unishop.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

/**
 * Point d'entrée unique : les clients ne connaissent que la passerelle (port 8888).
 * Le préfixe « lb:// » délègue la résolution et la répartition de charge à l'annuaire Eureka.
 */
@SpringBootApplication
public class GatewayApplication {
    public static void main(String[] args) { SpringApplication.run(GatewayApplication.class, args); }

    @Bean
    RouteLocator routes(RouteLocatorBuilder b) {
        return b.routes()
                .route("catalogue", r -> r.path("/api/produits/**").uri("lb://catalogue-service"))
                .route("clients", r -> r.path("/api/clients/**").uri("lb://client-service"))
                .route("commandes", r -> r.path("/api/commandes/**").uri("lb://commande-service"))
                .build();
    }
}
