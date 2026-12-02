package com.shoplite.demo.config;

import com.shoplite.demo.documents.DocumentAccessInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final DocumentAccessInterceptor documentAccessInterceptor;

    public WebMvcConfig(DocumentAccessInterceptor documentAccessInterceptor) {
        this.documentAccessInterceptor = documentAccessInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Every authenticated account endpoint that accepts a "file" parameter is
        // restricted to documents owned by the logged-in user.
        registry.addInterceptor(documentAccessInterceptor).addPathPatterns("/account/**");
    }
}
