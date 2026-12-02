package co.edu.uts.aerocontrol.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.mvc.WebContentInterceptor;

import co.edu.uts.aerocontrol.security.AuthInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final String[] PUBLICAS = {"/", "/login", "/registro", "/recuperar", "/restablecer", "/error", "/css/**", "/js/**", "/img/**", "/favicon.ico"};

    private final AuthInterceptor authInterceptor;

    public WebConfig(AuthInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // evita ver páginas privadas con el botón "atrás" tras salir
        WebContentInterceptor sinCache = new WebContentInterceptor();
        sinCache.setCacheControl(CacheControl.noStore());
        registry.addInterceptor(sinCache)
                .addPathPatterns("/**")
                .excludePathPatterns(PUBLICAS);

        registry.addWebRequestInterceptor(authInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(PUBLICAS);
    }
}
