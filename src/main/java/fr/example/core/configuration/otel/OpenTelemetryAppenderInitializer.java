package fr.example.core.configuration.otel;

import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

@Component
public class OpenTelemetryAppenderInitializer implements InitializingBean {

    @Override
    public void afterPropertiesSet() {
        OpenTelemetryAppender.install(GlobalOpenTelemetry.get());
    }

}
