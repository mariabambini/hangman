/*
 * Registra o interceptor JWT nas rotas /api/**.
 * Data última atualização: 09/12/2026
 */
package hangman.auth;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuração do Spring MVC: registra o interceptor de autenticação e define
 * em quais rotas ele vale.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final JwtAuthInterceptor jwtAuthInterceptor;

    /**
     * Recebe o interceptor do Spring (injeção pelo construtor).
     */
    public WebConfig(JwtAuthInterceptor jwtAuthInterceptor) {
        this.jwtAuthInterceptor = jwtAuthInterceptor;
    }

    /**
     * Aplica o interceptor a tudo em {@code /api/**}, exceto {@code /api/auth/**}
     * (cadastro e login), que precisam ficar abertas.
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtAuthInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/**");
    }
}
