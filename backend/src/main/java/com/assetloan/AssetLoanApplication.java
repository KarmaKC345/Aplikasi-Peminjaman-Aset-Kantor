package com.assetloan;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AssetLoanApplication {

    public static void main(String[] args) {
        SpringApplication.run(AssetLoanApplication.class, args);
    }
}
