package recipefinder.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class HttpClientConfig {

    @Bean
    public RestTemplate restTemplate() {
        // A plain RestTemplate keeps the first integration slice simple and easy to test.
        return new RestTemplate();
    }
}
