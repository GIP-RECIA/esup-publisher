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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.esupportail.publisher.domain.enums.StringEvaluationMode;
import org.esupportail.publisher.service.bean.AuthoritiesDefinition;
import org.esupportail.publisher.service.evaluators.UserAttributesEvaluation;
import org.esupportail.publisher.service.evaluators.UserMultivaluedAttributesEvaluation;
import org.esupportail.publisher.web.rest.dto.UserDTO;

import com.google.common.collect.Lists;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

class AuthorityServiceImplTest {

    private static final String ADMIN_UID = "F0000000";
    private static final String USERS_GROUP_PATTERN =
        "((esco)|(cfa)|(clg[0-9]{2})|(agri)|(coll)|(ef2s)):admin:Publication_contenus:.*";

    private AuthorityServiceImpl authorityService;

    @BeforeEach
    void setUp() {
        authorityService = new AuthorityServiceImpl();

        AuthoritiesDefinition rolesDefs = new AuthoritiesDefinition();
        rolesDefs.setAdmins(new UserAttributesEvaluation("uid", ADMIN_UID, StringEvaluationMode.EQUALS));
        rolesDefs.setUsers(new UserMultivaluedAttributesEvaluation("isMemberOf", USERS_GROUP_PATTERN, StringEvaluationMode.MATCH));
        authorityService.rolesDefs = rolesDefs;

        // Same hierarchy as MethodSecurityConfig.roleHierarchy() in production.
        ReflectionTestUtils.setField(authorityService, "roleHierarchy", RoleHierarchyImpl.fromHierarchy(
            AuthoritiesConstants.ADMIN + " > " + AuthoritiesConstants.USER + "\n"
                + AuthoritiesConstants.USER + " > " + AuthoritiesConstants.AUTHENTICATED + "\n"
                + AuthoritiesConstants.AUTHENTICATED + " > " + AuthoritiesConstants.ANONYMOUS));
    }

    @Test
    void userMatchingAdminsUserNameGetsAdminRole() {
        UserDTO user = userWithGroups(ADMIN_UID, List.of("coll:admin:central"));

        Collection<? extends GrantedAuthority> authorities = authorityService.getUserAuthorities(user);

        assertTrue(authorities.contains(new SimpleGrantedAuthority(AuthoritiesConstants.ADMIN)));
    }

    @Test
    void userMatchingUsersGroupPatternGetsUserRoleNotAdmin() {
        UserDTO user = userWithGroups("F0000001", List.of("coll:admin:Publication_contenus:0410000A"));

        Collection<? extends GrantedAuthority> authorities = authorityService.getUserAuthorities(user);

        assertTrue(authorities.contains(new SimpleGrantedAuthority(AuthoritiesConstants.USER)));
        assertFalse(authorities.contains(new SimpleGrantedAuthority(AuthoritiesConstants.ADMIN)));
    }

    @Test
    void userMatchingNeitherConfigOnlyGetsAuthenticatedNotUser() {
        UserDTO user = userWithGroups("F0000001", List.of("coll:admin:central", "lyc974:admin:central"));

        Collection<? extends GrantedAuthority> authorities = authorityService.getUserAuthorities(user);

        assertFalse(authorities.contains(new SimpleGrantedAuthority(AuthoritiesConstants.USER)));
        assertFalse(authorities.contains(new SimpleGrantedAuthority(AuthoritiesConstants.ADMIN)));
        assertTrue(authorities.contains(new SimpleGrantedAuthority(AuthoritiesConstants.AUTHENTICATED)));
    }

    private UserDTO userWithGroups(String uid, List<String> groups) {
        Map<String, List<String>> attributes = new HashMap<>();
        attributes.put("uid", Lists.newArrayList(uid));
        attributes.put("isMemberOf", groups);
        return new UserDTO(uid, "dn", true, false, uid + "@recia.fr", attributes);
    }
}
