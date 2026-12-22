package com.bankcore.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.tags.Tag;

import org.springdoc.core.customizers.OpenApiCustomizer;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.core.converter.ModelConverters;
import com.bankcore.dto.error.ApiErrorResponse;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI bankCoreOpenAPI() {

        return new OpenAPI()

                .info(new Info()
                        .title("BankCore Banking API")
                        .version("1.0.0")
                        .description(
                            """
                            Secure Digital Banking and
                            Transaction Management System.

                            Features:
                            - JWT authentication
                            - Role-based authorization
                            - Bank account management
                            - Deposits and withdrawals
                            - Atomic fund transfers
                            - Concurrent transaction protection
                            - Idempotency protection
                            - Transaction history
                            - Administrative audit logs

                            Educational banking simulation.
                            No real money is processed.
                            """
                        ))

                .components(new Components()
                        .addSecuritySchemes(
                                "bearerAuth",
                                new SecurityScheme()
                                        .name("bearerAuth")
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                        ))

                .tags(List.of(
                        new Tag().name("Authentication")
                            .description("Registration, login and profile"),

                        new Tag().name("Bank Accounts")
                            .description("Account management and balances"),

                        new Tag().name("Transactions")
                            .description("Deposits, withdrawals, transfers and history"),

                        new Tag().name("Administration")
                            .description("Administrator-only audit log access"),

                        new Tag().name("System Health")
                            .description("Application health information")
                ));
    }

    @Bean
    public OpenApiCustomizer bankCoreApiCustomizer() {

        return openApi -> {

            if (openApi.getPaths() == null) {
                return;
            }

            ModelConverters.getInstance()
                    .read(ApiErrorResponse.class)
                    .forEach((name, schema) ->
                        openApi.getComponents()
                            .addSchemas(name, schema));

            openApi.getPaths().forEach((path, pathItem) -> {

                String tag;

                if (path.startsWith("/api/auth/")) {
                    tag = "Authentication";

                } else if (path.startsWith("/api/admin/")) {
                    tag = "Administration";

                } else if (path.startsWith("/api/transactions")
                        || path.endsWith("/transactions")) {
                    tag = "Transactions";

                } else if (path.startsWith("/api/accounts")) {
                    tag = "Bank Accounts";

                } else {
                    tag = "System Health";
                }

                pathItem.readOperations().forEach(operation -> {

                    operation.setTags(List.of(tag));

                    boolean publicEndpoint =
                            path.equals("/api/auth/register")
                            || path.equals("/api/auth/login")
                            || path.equals("/api/health");


                    boolean createdOperation =
                            List.of(
                                "register",
                                "createAccount",
                                "deposit",
                                "withdraw",
                                "transfer"
                            ).contains(operation.getOperationId());

                    var responses = operation.getResponses();

                    if (createdOperation
                            && responses.containsKey("200")) {

                        var success = responses.remove("200");

                        success.setDescription("Created");

                        responses.addApiResponse("201", success);
                    }

                    if (!path.equals("/api/health")) {

                        responses.addApiResponse(
                            "400",
                            errorResponse("Invalid request")
                        );

                        responses.addApiResponse(
                            "500",
                            errorResponse("Internal server error")
                        );
                    }

                    if (!publicEndpoint
                            || path.equals("/api/auth/login")) {

                        responses.addApiResponse(
                            "401",
                            errorResponse("Authentication required or invalid credentials")
                        );
                    }

                    if (!publicEndpoint) {

                        responses.addApiResponse(
                            "403",
                            errorResponse("Access denied")
                        );
                    }

                    if (path.startsWith("/api/accounts")
                            || path.startsWith("/api/transactions")) {

                        responses.addApiResponse(
                            "404",
                            errorResponse("Resource not found or inaccessible")
                        );
                    }

                    if (createdOperation) {

                        responses.addApiResponse(
                            "409",
                            errorResponse("Request conflicts with existing data or banking rules")
                        );
                    }

                    if (publicEndpoint) {

                        operation.setSecurity(List.of());

                    } else {

                        operation.setSecurity(List.of(
                                new SecurityRequirement()
                                    .addList("bearerAuth")
                        ));
                    }
                });
            });
        };
    }

    private ApiResponse errorResponse(String description) {

        return new ApiResponse()
                .description(description)
                .content(new Content()
                    .addMediaType(
                        "application/json",
                        new MediaType()
                            .schema(new Schema<>()
                                .$ref("#/components/schemas/ApiErrorResponse"))
                    ));
    }
}
