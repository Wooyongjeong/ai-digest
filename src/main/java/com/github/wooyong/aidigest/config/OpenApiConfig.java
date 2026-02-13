package com.github.wooyong.aidigest.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI(Swagger) 문서 기본 메타데이터와 인증 스키마를 정의한다.
 *
 * <p>본 프로젝트는 세션 기반 인증을 사용하므로 Swagger에서 `JSESSIONID` 쿠키를
 * 인증 정보로 인식하도록 cookie 기반 SecurityScheme을 추가한다.</p>
 */
@Configuration
public class OpenApiConfig {

    /**
     * Swagger UI 및 `/v3/api-docs`에서 사용될 OpenAPI 문서를 구성한다.
     */
    @Bean
    public OpenAPI aiDigestOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("AI Digest API")
                        .description("주식 구독 기반 아침 뉴스레터 서비스 API")
                        .version("v1")
                        .contact(new Contact()
                                .name("ai-digest")
                                .email("dev@example.com")))
                .components(new Components()
                        .addSecuritySchemes("sessionAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.COOKIE)
                                        .name("JSESSIONID")
                                        .description("로그인 후 발급된 세션 쿠키")))
                .addSecurityItem(new SecurityRequirement().addList("sessionAuth"));
    }
}
