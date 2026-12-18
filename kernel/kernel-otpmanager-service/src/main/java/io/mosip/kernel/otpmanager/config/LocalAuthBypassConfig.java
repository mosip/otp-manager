/*
 * Copyright (c) 2018-2026 MOSIP.
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package io.mosip.kernel.otpmanager.config;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import io.mosip.kernel.otpmanager.dto.AuthorizedRolesDto;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Local-profile stand-in for an authmanager token.
 * <p>
 * {@code mosip.global.end-points} lets the request through without a token.
 * {@code @PreAuthorize} still requires the OTP roles, so this filter grants
 * the roles from {@link AuthorizedRolesDto}. It is not loaded for any other
 * profile.
 * </p>
 *
 * @since 1.4.1
 */
@Configuration
@Profile("local")
public class LocalAuthBypassConfig {

	/**
	 * Runs just after the security filter so the role grant is visible to
	 * controller method security.
	 *
	 * @param authorizedRoles roles allowed to generate and validate an OTP
	 * @return the local bypass filter
	 */
	@Bean
	public FilterRegistrationBean<LocalRoleFilter> localAuthBypassFilter(AuthorizedRolesDto authorizedRoles) {
		FilterRegistrationBean<LocalRoleFilter> registration = new FilterRegistrationBean<>();
		registration.setFilter(new LocalRoleFilter(authorities(authorizedRoles)));
		// Just after Spring Security's filter (default order -100) and before the controller.
		registration.setOrder(-99);
		return registration;
	}

	/**
	 * Builds {@code ROLE_*} authorities for generate and validate.
	 *
	 * @param authorizedRoles configured role lists, possibly empty
	 * @return authorities in property order, without duplicates
	 */
	private static List<GrantedAuthority> authorities(AuthorizedRolesDto authorizedRoles) {
		Map<String, GrantedAuthority> roles = new LinkedHashMap<>();
		addRoles(authorizedRoles.getPostotpgenerate(), roles);
		addRoles(authorizedRoles.getGetotpvalidate(), roles);
		return new ArrayList<>(roles.values());
	}

	/**
	 * Adds each role with the {@code ROLE_} prefix expected by {@code hasAnyRole}.
	 *
	 * @param roleNames configured role names
	 * @param roles     accumulator keyed by authority name
	 */
	private static void addRoles(List<String> roleNames, Map<String, GrantedAuthority> roles) {
		if (roleNames == null) {
			return;
		}
		for (String roleName : roleNames) {
			if (roleName == null || roleName.isBlank()) {
				continue;
			}
			String authority = roleName.trim();
			if (!authority.startsWith("ROLE_")) {
				authority = "ROLE_" + authority;
			}
			roles.putIfAbsent(authority, new SimpleGrantedAuthority(authority));
		}
	}

	/**
	 * Sets a local authentication when the request has no real token.
	 */
	static final class LocalRoleFilter extends org.springframework.web.filter.OncePerRequestFilter {

		/**
		 * Roles granted to every local request.
		 */
		private final List<GrantedAuthority> authorities;

		/**
		 * @param authorities roles granted when no token is present
		 */
		private LocalRoleFilter(List<GrantedAuthority> authorities) {
			this.authorities = authorities;
		}

		/**
		 * Leaves an existing non-anonymous authentication in place.
		 *
		 * @param request  the inbound request
		 * @param response the outbound response
		 * @param chain    the remaining filters
		 */
		@Override
		protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
				throws ServletException, IOException {
			Authentication current = SecurityContextHolder.getContext().getAuthentication();
			if (current == null || !current.isAuthenticated() || current instanceof AnonymousAuthenticationToken) {
				UsernamePasswordAuthenticationToken local = new UsernamePasswordAuthenticationToken("local", "N/A",
						authorities);
				SecurityContextHolder.getContext().setAuthentication(local);
			}
			chain.doFilter(request, response);
		}
	}
}
