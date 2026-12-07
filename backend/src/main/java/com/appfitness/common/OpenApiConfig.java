package com.appfitness.common;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Descripción del contrato /api/v1 (ADR-T06). Todos los errores usan detalles de problema (RFC 9457) con un código
 * estable; se documentan como respuesta por defecto de cada operación.
 */
@Configuration
class OpenApiConfig {
    @Bean
    OpenAPI appFitnessOpenApi() {
        Schema<?> problem = new ObjectSchema()
                .addProperty("type", new StringSchema())
                .addProperty("title", new StringSchema())
                .addProperty("status", new IntegerSchema())
                .addProperty("code", new StringSchema().description("Código estable, por ejemplo invalid_credentials o not_found"))
                .addProperty("correlationId", new StringSchema())
                .addProperty("retryAfterSeconds", new IntegerSchema())
                .addProperty("errors", new io.swagger.v3.oas.models.media.ArraySchema().items(new ObjectSchema()
                        .addProperty("field", new StringSchema()).addProperty("code", new StringSchema())));
        return new OpenAPI()
                .info(new Info().title("App Fitness API").version("v1").description("Incremento 1: identidad, invitaciones y vinculaciones."))
                .components(new Components().addSchemas("Problem", problem));
    }

    @Bean
    OpenApiCustomizer problemResponses() {
        return api -> api.getPaths().values().forEach(item -> item.readOperations().forEach(op ->
                op.getResponses().addApiResponse("default", new ApiResponse()
                        .description("Error en formato de detalles de problema (RFC 9457)")
                        .content(new Content().addMediaType("application/problem+json",
                                new MediaType().schema(new Schema<>().$ref("#/components/schemas/Problem")))))));
    }
}
