/*
 * Copyright (c) 2018-2026 MOSIP.
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package io.mosip.kernel.otpmanager.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

/**
 * Springdoc OpenAPI document for the OTP Manager service.
 * <p>
 * Builds the {@link OpenAPI} bean from {@link OpenApiProperties} and registers
 * an Authorization apiKey so Swagger UI shows the Authorize button. Paste
 * {@code Bearer <token>} or the raw token the auth adapter expects.
 * </p>
 *
 * @author Sagar Mahapatra
 * @author Ritesh Sinha
 * @since 1.0.0
 */
@Configuration
public class SwaggerConfig {

	/**
	 * Scheme name shown by Swagger UI as Authorize. Header name is
	 * {@code Authorization}.
	 */
	public static final String AUTHORIZATION_SCHEME = "Authorization";

	/**
	 * Title, version, license, and server list bound from {@code openapi.*}.
	 */
	private final OpenApiProperties openApiProperties;

	/**
	 * Creates the Swagger configuration from bootstrap OpenAPI properties.
	 *
	 * @param openApiProperties title, description, license, and server URLs
	 */
	@Autowired
	public SwaggerConfig(OpenApiProperties openApiProperties) {
		this.openApiProperties = openApiProperties;
	}

	/**
	 * OpenAPI model with info, servers, and the Authorize apiKey applied to
	 * every operation.
	 *
	 * @return the document served at {@code /v3/api-docs}
	 */
	@Bean
	public OpenAPI openApi() {
		OpenAPI api = new OpenAPI()
				.components(new Components().addSecuritySchemes(AUTHORIZATION_SCHEME, authorizationApiKey()))
				.addSecurityItem(new SecurityRequirement().addList(AUTHORIZATION_SCHEME))
				.info(new Info().title(openApiProperties.getInfo().getTitle())
						.version(openApiProperties.getInfo().getVersion())
						.description(openApiProperties.getInfo().getDescription())
						.license(new License().name(openApiProperties.getInfo().getLicense().getName())
								.url(openApiProperties.getInfo().getLicense().getUrl())));

		openApiProperties.getService().getServers().forEach(
				server -> api.addServersItem(new Server().description(server.getDescription()).url(server.getUrl())));
		return api;
	}

	/**
	 * Header apiKey named {@code Authorization}. Swagger UI shows Authorize with
	 * Name, In, and Value.
	 *
	 * @return the security scheme
	 */
	private static SecurityScheme authorizationApiKey() {
		return new SecurityScheme().type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.HEADER)
				.name(AUTHORIZATION_SCHEME);
	}
}
