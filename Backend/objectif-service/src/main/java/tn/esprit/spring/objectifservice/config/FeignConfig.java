package tn.esprit.spring.objectifservice.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.http.converter.autoconfigure.ClientHttpMessageConvertersCustomizer;
import org.springframework.cloud.openfeign.support.FeignHttpMessageConverters;
import org.springframework.cloud.openfeign.support.HttpMessageConverterCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Feign prepare ses convertisseurs JSON au premier appel. Si plusieurs requetes arrivent
// en meme temps juste apres le demarrage, certaines echouent (502, reponse illisible).
// On les prepare donc des le demarrage du service.
@Configuration
public class FeignConfig {

    @Bean
    public FeignHttpMessageConverters feignHttpMessageConverters(
            ObjectProvider<ClientHttpMessageConvertersCustomizer> customizers,
            ObjectProvider<HttpMessageConverterCustomizer> cloudCustomizers) {
        FeignHttpMessageConverters converters = new FeignHttpMessageConverters(customizers, cloudCustomizers);
        converters.getConverters(); // force la preparation maintenant
        return converters;
    }
}
