package fr.example;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@TestConfiguration(proxyBeanMethods = false)
public class TestInfraConfiguration {

    @Bean
    public MockMvcTester mockMvcTester(JsonMapper jsonMapper, WebApplicationContext wac) {
        return MockMvcTester.from(wac)
                .withHttpMessageConverters(
                        List.of(new JacksonJsonHttpMessageConverter(jsonMapper))
                );
    }
}
