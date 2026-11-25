package org.example.demo.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// @Configuration 이 없으면 아래 @Bean 이 등록되지 않는다 (이전에는 빠져 있었다)
@Configuration
public class SwaggerConfiguration {
    @Bean
    public OpenAPI openAPI() {
        // Swagger 화면 오른쪽 위 Authorize 버튼에 액세스 토큰을 넣으면 보호된 API 를 호출할 수 있다
        return new OpenAPI()
                .info(new Info().title("유저 API").version("1.0.0"))
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
