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
package org.esupportail.publisher.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collection;
import java.util.List;

import org.esupportail.publisher.security.AuthoritiesConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

// Covers the role cascade declared in MethodSecurityConfig.roleHierarchy() (ADMIN > USER > AUTHENTICATED > ANONYMOUS).
class MethodSecurityConfigTest {

    private RoleHierarchy roleHierarchy;

    @BeforeEach
    void setUp() {
        // applicationContext/esupPublisherProperties are unused by roleHierarchy() itself.
        roleHierarchy = new MethodSecurityConfig(null, null).roleHierarchy();
    }

    @Test
    void adminReachesEveryLowerRole() {
        Collection<? extends GrantedAuthority> reachable = reachableFrom(AuthoritiesConstants.ADMIN);

        assertContains(reachable, AuthoritiesConstants.ADMIN, AuthoritiesConstants.USER,
            AuthoritiesConstants.AUTHENTICATED, AuthoritiesConstants.ANONYMOUS);
    }

    @Test
    void userReachesAuthenticatedAndAnonymousButNotAdmin() {
        Collection<? extends GrantedAuthority> reachable = reachableFrom(AuthoritiesConstants.USER);

        assertContains(reachable, AuthoritiesConstants.USER, AuthoritiesConstants.AUTHENTICATED, AuthoritiesConstants.ANONYMOUS);
        assertFalse(reachable.contains(new SimpleGrantedAuthority(AuthoritiesConstants.ADMIN)));
    }

    @Test
    void authenticatedReachesOnlyAnonymousAboveItself() {
        Collection<? extends GrantedAuthority> reachable = reachableFrom(AuthoritiesConstants.AUTHENTICATED);

        assertContains(reachable, AuthoritiesConstants.AUTHENTICATED, AuthoritiesConstants.ANONYMOUS);
        assertFalse(reachable.contains(new SimpleGrantedAuthority(AuthoritiesConstants.USER)));
        assertFalse(reachable.contains(new SimpleGrantedAuthority(AuthoritiesConstants.ADMIN)));
    }

    @Test
    void anonymousReachesNothingElse() {
        Collection<? extends GrantedAuthority> reachable = reachableFrom(AuthoritiesConstants.ANONYMOUS);

        assertContains(reachable, AuthoritiesConstants.ANONYMOUS);
        assertFalse(reachable.contains(new SimpleGrantedAuthority(AuthoritiesConstants.AUTHENTICATED)));
        assertFalse(reachable.contains(new SimpleGrantedAuthority(AuthoritiesConstants.USER)));
        assertFalse(reachable.contains(new SimpleGrantedAuthority(AuthoritiesConstants.ADMIN)));
    }

    private Collection<? extends GrantedAuthority> reachableFrom(String authority) {
        return roleHierarchy.getReachableGrantedAuthorities(List.of(new SimpleGrantedAuthority(authority)));
    }

    private void assertContains(Collection<? extends GrantedAuthority> reachable, String... expected) {
        for (String authority : expected) {
            assertTrue(reachable.contains(new SimpleGrantedAuthority(authority)), "expected " + authority + " in " + reachable);
        }
    }
}
