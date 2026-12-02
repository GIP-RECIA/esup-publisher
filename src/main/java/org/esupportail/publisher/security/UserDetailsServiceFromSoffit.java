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

import jakarta.transaction.Transactional;

import lombok.extern.slf4j.Slf4j;
import org.esupportail.publisher.config.CacheConfiguration;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.AuthenticationUserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

/**
 * Authenticate a user from the database.
 */
@Slf4j
public class UserDetailsServiceFromSoffit extends UserDetailServiceCommonRetrieval implements
		AuthenticationUserDetailsService<UsernamePasswordAuthenticationToken> {

	@Override
	@Transactional
	public CustomUserDetails loadUserDetails(UsernamePasswordAuthenticationToken token) throws UsernameNotFoundException {
		String login = token.getPrincipal().toString();
		log.debug("Authenticating {}", login);

		return this.loadUserByUsername(login);
	}

	@Cacheable(cacheNames = CacheConfiguration.SOFFIT_USER_DETAILS_CACHE, key = "#userName")
	public CustomUserDetails loadUserByUsernameCached(String userName) throws UsernameNotFoundException {
		return this.loadUserByUsername(userName);
	}

}
