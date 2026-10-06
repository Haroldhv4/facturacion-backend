package ec.com.prograwebs.facturacion.security;

import ec.com.prograwebs.facturacion.security.application.BootstrapService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
public class BootstrapConfiguration {
    @Bean
    @ConditionalOnProperty(name="app.bootstrap.enabled",havingValue="true")
    CommandLineRunner bootstrap(BootstrapService service,Environment env) {
        return args -> service.initialize(env.getProperty("app.bootstrap.email"),
            env.getProperty("app.bootstrap.password"),env.getProperty("app.bootstrap.name"));
    }
}
