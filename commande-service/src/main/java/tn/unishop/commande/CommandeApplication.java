package tn.unishop.commande;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/** Microservice Commandes : propriétaire des commandes (base commande_db), coordonne la saga de passage de commande. */
@SpringBootApplication
@EnableFeignClients
public class CommandeApplication {
    public static void main(String[] args) { SpringApplication.run(CommandeApplication.class, args); }
}
