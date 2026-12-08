package com.churrasqueiro.cardapio;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class CardapioServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CardapioServiceApplication.class, args);
    }
}
