package com.assetloan.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Dokumentasi API di /swagger-ui.html. Login lewat POST /api/auth/login, salin token dari respons,
 * lalu tekan "Authorize" dan tempelkan token tersebut.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "API Peminjaman Aset Kantor",
                version = "1.0",
                description = "Login dengan POST /api/auth/login, lalu tekan Authorize dan tempelkan token. "
                        + "Akun demo: admin/admin123 (ADMIN), budi/user123 dan siti/user123 (USER)."),
        security = @SecurityRequirement(name = OpenApiConfig.BEARER))
@SecurityScheme(name = OpenApiConfig.BEARER, type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {

    static final String BEARER = "bearerAuth";
}
