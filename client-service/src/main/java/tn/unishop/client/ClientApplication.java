package tn.unishop.client;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Microservice Clients : propriétaire des données clients (base client_db). */
@SpringBootApplication
public class ClientApplication {
    public static void main(String[] args) { SpringApplication.run(ClientApplication.class, args); }
}
