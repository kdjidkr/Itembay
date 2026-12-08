package com.itembay.shop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ItembayServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ItembayServerApplication.class, args);
    }
}
