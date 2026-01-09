package org.example.demo.project.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig {

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {

            // ✅ CORS for API + frontend
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**")
                        .allowedOrigins("http://localhost:5173")
                        .allowedMethods("*")
                        .allowedHeaders("*")
                        .allowedHeaders("Content-Disposition")
                        .allowCredentials(true);
            }

            // ✅ Serve Uploaded Images
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {

                registry
                        .addResourceHandler("/uploads/**")
                        .addResourceLocations("file:src/main/resources/static/uploads/categories");
            }
        };
    }
}
