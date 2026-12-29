package edu.campus.venue.config;

import edu.campus.venue.interceptor.AccessInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
@EnableScheduling
public class WebConfig implements WebMvcConfigurer {
    private final AccessInterceptor interceptor;

    public WebConfig(AccessInterceptor interceptor) {
        this.interceptor = interceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptor).addPathPatterns("/api/**").excludePathPatterns("/api/health");
    }
}
