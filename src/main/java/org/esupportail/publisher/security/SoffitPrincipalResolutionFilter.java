/**
 * Copyright (C) 2014 Esup Portail http://www.esup-portail.org
 * @Author (C) 2012 Julien Gribonvald <julien.gribonvald@recia.fr>
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *                 http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.esupportail.publisher.security;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import fr.recia.notifications.soffit_java_client.SoffitPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * SoffitJwtAuthenticationFilter only validates the JWT; it sets an Authentication
 * backed by a bare SoffitPrincipal with no granted authorities (confirmed by
 * decompiling soffit-java-client 0.0.3 - SoffitJwtValidator#authenticate() always
 * builds the token with an empty authority list). Running right after it, this
 * filter resolves the real CustomUserDetails/authorities for that principal's
 * username, the same way the CAS login path does, so @PreAuthorize role checks
 * work for Soffit-authenticated callers too.
 */
@Slf4j
@RequiredArgsConstructor
public class SoffitPrincipalResolutionFilter extends OncePerRequestFilter {

    private final UserDetailsServiceFromSoffit userDetailsServiceFromSoffit;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.getPrincipal() instanceof SoffitPrincipal soffitPrincipal) {
            try {
                CustomUserDetails userDetails = userDetailsServiceFromSoffit.loadUserByUsernameCached(soffitPrincipal.getUsername());
                UsernamePasswordAuthenticationToken resolved = new UsernamePasswordAuthenticationToken(
                    userDetails, authentication.getCredentials(), userDetails.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(resolved);
                log.debug("Resolved Soffit principal {} to {}", soffitPrincipal.getUsername(), userDetails);
            } catch (UsernameNotFoundException ex) {
                log.warn("Soffit principal {} could not be resolved to a known user: {}", soffitPrincipal.getUsername(), ex.getMessage());
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}
