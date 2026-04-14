package com.example.marketshop.security;

import com.example.marketshop.security.ImageCorsInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableWebMvc
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private ImageCorsInterceptor imageCorsInterceptor;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Chemin absolu pour les images uploadées
        String uploadDir = System.getProperty("user.dir") + "/upload-dir/";

        registry.addResourceHandler("/images/**")
                .addResourceLocations("file:" + uploadDir)
                .setCachePeriod(3600);

        // Pour le contenu statique si nécessaire
        registry.addResourceHandler("/Content/**")
                .addResourceLocations("file:/var/www/uploads/");

        // Pour Swagger ou documentation si utilisée
        registry.addResourceHandler("/swagger-ui/**")
                .addResourceLocations("classpath:/META-INF/resources/webjars/springfox-swagger-ui/");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(imageCorsInterceptor)
                .addPathPatterns("/images/**", "/Content/**");
    }
}