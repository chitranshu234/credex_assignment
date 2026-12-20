package com.meterline.tokentrim;

import com.meterline.tokentrim.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class TokenTrimApplication {

    public static void main(String[] args) {
        SpringApplication.run(TokenTrimApplication.class, args);
    }
}
