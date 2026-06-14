package com.nimbus.reconciliation.config;

import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.ser.InstantSerializer;
import com.nimbus.reconciliation.time.UtcDateTime;
import com.nimbus.reconciliation.time.UtcInstantDeserializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Instant;
import java.util.TimeZone;

@Configuration
public class UtcTimeConfiguration implements WebMvcConfigurer {

    @Bean
    Jackson2ObjectMapperBuilderCustomizer utcJacksonCustomizer() {
        SimpleModule module = new SimpleModule();
        module.addSerializer(Instant.class, InstantSerializer.INSTANCE);
        module.addDeserializer(Instant.class, new UtcInstantDeserializer());
        return builder -> builder
                .timeZone(TimeZone.getTimeZone("UTC"))
                .modules(module);
    }

    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(new StringToInstantConverter());
    }

    private static class StringToInstantConverter implements Converter<String, Instant> {
        @Override
        public Instant convert(String source) {
            return UtcDateTime.parse(source);
        }
    }
}
