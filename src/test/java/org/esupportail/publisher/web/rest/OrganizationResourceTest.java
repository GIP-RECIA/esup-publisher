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
package org.esupportail.publisher.web.rest;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

import org.esupportail.publisher.Application;
import org.esupportail.publisher.domain.Organization;
import org.esupportail.publisher.domain.QUser;
import org.esupportail.publisher.domain.User;
import org.esupportail.publisher.domain.enums.PermissionType;
import org.esupportail.publisher.domain.enums.SchoolHolidayZone;
import org.esupportail.publisher.repository.ObjTest;
import org.esupportail.publisher.repository.OrganizationRepository;
import org.esupportail.publisher.repository.UserRepository;
import org.esupportail.publisher.security.AuthoritiesConstants;
import org.esupportail.publisher.security.CustomUserDetails;
import org.esupportail.publisher.security.IPermissionService;
import org.esupportail.publisher.service.OrganizationService;
import org.esupportail.publisher.service.bean.UserContextTree;
import org.esupportail.publisher.service.factories.UserDTOFactory;
import org.esupportail.publisher.web.rest.dto.UserDTO;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import lombok.extern.slf4j.Slf4j;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;

/**
 * Test class for the OrganizationResource REST controller.
 *
 * @see OrganizationResource
 */
@SpringBootTest(classes = Application.class)
@WebAppConfiguration
@Slf4j
public class OrganizationResourceTest {

    private static final String DEFAULT_NAME = "SAMPLE_TEXT";
    private static final String UPDATED_NAME = "UPDATED_TEXT";
    private static final String DEFAULT_DISPLAY_NAME = "SAMPLE_TEXT";
    private static final String UPDATED_DISPLAY_NAME = "UPDATED_TEXT";
    private static final String DEFAULT_DESCRIPTION = "SAMPLE_TEXT";
    private static final String UPDATED_DESCRIPTION = "UPDATED_TEXT";
    private static final Integer DEFAULT_DISPLAY_ORDER = 0;
    private static final Integer UPDATED_DISPLAY_ORDER = 2;
    private static final Boolean DEFAULT_ALLOW_NOTIFICATIONS = false;
    private static final Boolean UPDATED_ALLOW_NOTIFICATIONS = true;
    private static final Set<String> DEFAULT_IDS = Sets.newHashSet("0450822x");
    private static final Set<String> UPDATED_IDS = Sets.newHashSet("0450822x", "0377777Y");

    @Inject
    private OrganizationRepository organizationRepository;
    @Inject
    private IPermissionService permissionService;
    @Inject
    private UserRepository userRepo;
    @Inject
    private UserDTOFactory userDTOFactory;

    private MockMvc restOrganizationMockMvc;

    private OrganizationResource organizationResource;

    private Organization organization;

    @PostConstruct
    public void setup() {
        //closeable = MockitoAnnotations.openMocks(this);
        organizationResource = new OrganizationResource();
        UserContextTree userContextTree = new UserContextTree();
        OrganizationService organizationService = new OrganizationService();
        ReflectionTestUtils.setField(organizationResource,
            "organizationRepository", organizationRepository);
        ReflectionTestUtils.setField(organizationResource, "userSessionTree",
            userContextTree);
        ReflectionTestUtils.setField(organizationResource,
            "organizationService", organizationService);
        ReflectionTestUtils.setField(organizationService,
            "organizationRepository", organizationRepository);
        ReflectionTestUtils.setField(organizationResource,
            "permissionService", permissionService);
        this.restOrganizationMockMvc = MockMvcBuilders.standaloneSetup(
            organizationResource).build();

        Optional<User> optionalUser = userRepo.findOne(QUser.user.login.like("system"));
        User userPart = optionalUser.orElse(null);
        UserDTO userDTOPart = userDTOFactory.from(userPart);
        CustomUserDetails userDetails = new CustomUserDetails(userDTOPart, userPart, Lists.newArrayList(new SimpleGrantedAuthority(AuthoritiesConstants.ADMIN)));
        Authentication authentication = new TestingAuthenticationToken(userDetails, "password", Lists.newArrayList(userDetails.getAuthorities()));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @BeforeEach
    public void initTest() {
        organization = new Organization();
        organization.setName(DEFAULT_NAME);
        organization.setDisplayName(DEFAULT_DISPLAY_NAME);
        organization.setDescription(DEFAULT_DESCRIPTION);
        organization.setAllowNotifications(DEFAULT_ALLOW_NOTIFICATIONS);
        organization.setIdentifiers(DEFAULT_IDS);
    }

    @Test
    @Transactional
    public void createOrganization() throws Exception {
        // Validate the database is empty
        assertThat(organizationRepository.findAll(), hasSize(0));

        // Create the Organization
        restOrganizationMockMvc
            .perform(
                post("/api/organizations")
                    .contentType(TestUtil.APPLICATION_JSON_UTF8)
                    .content(
                        TestUtil.convertObjectToJsonBytes(organization)))
            .andDo(print()).andExpect(status().isCreated());

        // Validate the Organization in the database
        List<Organization> organizations = organizationRepository.findAll();
        assertThat(organizations, hasSize(1));
        Organization testOrganization = organizations.iterator().next();
        assertThat(testOrganization.getName(), equalTo(DEFAULT_NAME));
        assertThat(testOrganization.getDisplayName(), equalTo(DEFAULT_DISPLAY_NAME));
        assertThat(testOrganization.getDescription(), equalTo(DEFAULT_DESCRIPTION));
        assertThat(testOrganization.getDisplayOrder(), equalTo(DEFAULT_DISPLAY_ORDER));
        assertThat(testOrganization.isAllowNotifications(), equalTo(DEFAULT_ALLOW_NOTIFICATIONS));
        assertThat(testOrganization.getIdentifiers(), equalTo(DEFAULT_IDS));
    }

    @Test
    @Transactional
    public void getAllOrganizations() throws Exception {
        // Initialize the database
        organizationRepository.saveAndFlush(organization);

        // Get all the organizations
        restOrganizationMockMvc
            .perform(get("/api/organizations"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.[0].id").value(organization.getId().intValue()))
            .andExpect(jsonPath("$.[0].name").value(DEFAULT_NAME))
            .andExpect(jsonPath("$.[0].displayName").value(DEFAULT_DISPLAY_NAME))
            .andExpect(jsonPath("$.[0].description").value(DEFAULT_DESCRIPTION))
            .andExpect(jsonPath("$.[0].displayOrder").value(DEFAULT_DISPLAY_ORDER))
            .andExpect(jsonPath("$.[0].allowNotifications").value(DEFAULT_ALLOW_NOTIFICATIONS))
            .andExpect(jsonPath("$.[0].identifiers", Matchers.hasItems(DEFAULT_IDS.toArray())))
            .andExpect(jsonPath("$.[0].identifiers", Matchers.hasSize(DEFAULT_IDS.size())));
    }

    @Test
    @Transactional
    public void getOrganization() throws Exception {
        // Initialize the database
        organizationRepository.saveAndFlush(organization);

        // Get the organization
        restOrganizationMockMvc
            .perform(get("/api/organizations/{id}",organization.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(organization.getId().intValue()))
            .andExpect(jsonPath("$.name").value(DEFAULT_NAME))
            .andExpect(jsonPath("$.displayName").value(DEFAULT_DISPLAY_NAME))
            .andExpect(jsonPath("$.description").value(DEFAULT_DESCRIPTION))
            .andExpect(jsonPath("$.displayOrder").value(DEFAULT_DISPLAY_ORDER))
            .andExpect(jsonPath("$.allowNotifications").value(DEFAULT_ALLOW_NOTIFICATIONS))
            .andExpect(jsonPath("$.identifiers", Matchers.hasItems(DEFAULT_IDS.toArray())))
            .andExpect(jsonPath("$.identifiers", Matchers.hasSize(DEFAULT_IDS.size())));
    }

    @Test
    @Transactional
    public void moveUpOrganization() throws Exception {
        // Initialize the database
        // Initialize the database
        organization = organizationRepository.saveAndFlush(organization);
        Organization o1 = ObjTest.newOrganization("1");
        o1.setDisplayOrder(1);
        o1 = organizationRepository.saveAndFlush(o1);
        Organization o2 = ObjTest.newOrganization("2");
        o2.setDisplayOrder(2);
        o2 = organizationRepository.saveAndFlush(o2);
        Organization o3 = ObjTest.newOrganization("3");
        o3.setDisplayOrder(3);
        o3 = organizationRepository.saveAndFlush(o3);

        // Create the Organization
		/*
		 * restOrganizationMockMvc .perform(
		 * post("/api/organizations/{id}",
		 * organization.getId()).contentType(
		 * TestUtil.APPLICATION_JSON_UTF8).content(
		 * TestUtil.convertObjectToJsonBytes(new MoveDTO(
		 * UPDATED_DISPLAY_ORDER)))) .andDo(print()).andExpect(status().isOk());
		 */
        // Create the Organization
        restOrganizationMockMvc
            .perform(
                put("/api/organizations/{id}",
                    organization.getId()).contentType(
                    TestUtil.APPLICATION_JSON_UTF8).param("pos",
                    Integer.toString(UPDATED_DISPLAY_ORDER)))
            .andDo(print()).andExpect(status().isOk());

        // Validate the orders in the database
        for (Organization org : organizationRepository.findAll()) {
            log.debug(org.toString());
        }
        assertThat(organizationRepository.getReferenceById(organization.getId()).getDisplayOrder(), equalTo(UPDATED_DISPLAY_ORDER));
        assertThat(organizationRepository.getReferenceById(o1.getId()).getDisplayOrder(), equalTo(0));
        assertThat(organizationRepository.getReferenceById(o2.getId()).getDisplayOrder(), equalTo(1));
        assertThat(organizationRepository.getReferenceById(o3.getId()).getDisplayOrder(), equalTo(3));
    }

    @Test
    @Transactional
    public void getNonExistingOrganization() throws Exception {
        // Get the organization
        restOrganizationMockMvc
            .perform(get("/api/organizations/{id}", 1L)).andExpect(
            status().isNotFound());
    }

    @Test
    @Transactional
    public void updateOrganization() throws Exception {
        // Initialize the database
        organizationRepository.saveAndFlush(organization);

        // Update the organization
        organization.setName(UPDATED_NAME);
        organization.setDisplayName(UPDATED_DISPLAY_NAME);
        organization.setDescription(UPDATED_DESCRIPTION);
        organization.setDisplayOrder(UPDATED_DISPLAY_ORDER);
        organization.setAllowNotifications(UPDATED_ALLOW_NOTIFICATIONS);
        organization.setIdentifiers(UPDATED_IDS);
        restOrganizationMockMvc.perform(
            put("/api/organizations").with(new RequestPostProcessor() {
                @Override
                public MockHttpServletRequest postProcessRequest(MockHttpServletRequest request) {
                    request.setRemoteUser("admin");
                    return request;
                }
            }).contentType(
                TestUtil.APPLICATION_JSON_UTF8).content(
                TestUtil.convertObjectToJsonBytes(organization)))
            .andExpect(status().isOk());

        // Validate the Organization in the database
        List<Organization> organizations = organizationRepository.findAll();
        assertThat(organizations, hasSize(1));
        Organization testOrganization = organizations.iterator().next();
        assertThat(testOrganization.getName(), equalTo(UPDATED_NAME));
        assertThat(testOrganization.getDisplayName(), equalTo(UPDATED_DISPLAY_NAME));
        assertThat(testOrganization.getDescription(), equalTo(UPDATED_DESCRIPTION));
        assertThat(testOrganization.getDisplayOrder(), equalTo(UPDATED_DISPLAY_ORDER));
        assertThat(testOrganization.isAllowNotifications(), equalTo(UPDATED_ALLOW_NOTIFICATIONS));
        assertThat(testOrganization.getIdentifiers(), equalTo(UPDATED_IDS));
    }

    @Test
    @Transactional
    public void updateOrganizationWithoutAuditFieldsInBodyKeepsThem() throws Exception {
        // Initialize the database
        organization = organizationRepository.saveAndFlush(organization);
        org.esupportail.publisher.domain.SubjectKey createdById = organization.getCreatedBy().getId();

        // A real REST client never sends createdBy/createdDate/lastModifiedBy/lastModifiedDate - only the
        // business fields are in the body. This reproduces the ConstraintViolationException found via curl
        // (OrganizationResource#update used to save the raw request body instead of the merged entity,
        // so createdBy came back null and violated its @NotNull constraint).
        String partialBody = "{"
            + "\"id\": " + organization.getId() + ","
            + "\"name\": \"" + UPDATED_NAME + "\","
            + "\"displayName\": \"" + UPDATED_DISPLAY_NAME + "\","
            + "\"description\": \"" + UPDATED_DESCRIPTION + "\","
            + "\"allowNotifications\": " + UPDATED_ALLOW_NOTIFICATIONS + ","
            + "\"identifiers\": [\"0450822x\", \"0377777Y\"]"
            + "}";

        restOrganizationMockMvc.perform(
            put("/api/organizations").with(new RequestPostProcessor() {
                @Override
                public MockHttpServletRequest postProcessRequest(MockHttpServletRequest request) {
                    request.setRemoteUser("admin");
                    return request;
                }
            }).contentType(
                TestUtil.APPLICATION_JSON_UTF8).content(partialBody))
            .andDo(print()).andExpect(status().isOk());

        // Validate the Organization in the database: business fields applied, audit fields preserved
        Organization testOrganization = organizationRepository.findById(organization.getId()).orElseThrow();
        assertThat(testOrganization.getName(), equalTo(UPDATED_NAME));
        assertThat(testOrganization.getDisplayName(), equalTo(UPDATED_DISPLAY_NAME));
        assertThat(testOrganization.getDescription(), equalTo(UPDATED_DESCRIPTION));
        assertThat(testOrganization.isAllowNotifications(), equalTo(UPDATED_ALLOW_NOTIFICATIONS));
        assertThat(testOrganization.getIdentifiers(), equalTo(UPDATED_IDS));
        assertThat(testOrganization.getCreatedBy().getId(), equalTo(createdById));
    }

    @Test
    @Transactional
    public void updateAsUserWithoutManagerPermissionIsForbidden() throws Exception {
        // standaloneSetup() doesn't apply method-security AOP, so this exercises the manual permission check, not @PreAuthorize.
        organization = organizationRepository.saveAndFlush(organization);

        OrganizationResource resource = new OrganizationResource();
        OrganizationService organizationService = new OrganizationService();
        ReflectionTestUtils.setField(resource, "organizationRepository", organizationRepository);
        ReflectionTestUtils.setField(resource, "userSessionTree", new UserContextTree());
        ReflectionTestUtils.setField(resource, "organizationService", organizationService);
        ReflectionTestUtils.setField(organizationService, "organizationRepository", organizationRepository);

        IPermissionService noPermission = mock(IPermissionService.class);
        when(noPermission.getRoleOfUserInContext(any(), any())).thenReturn(null);
        ReflectionTestUtils.setField(resource, "permissionService", noPermission);

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(resource).build();

        // Raw JSON, not a mutated managed entity - else Hibernate's dirty-checking flushes it regardless of the controller.
        String body = "{\"id\": " + organization.getId() + ", \"name\": \"" + UPDATED_NAME + "\"}";
        mockMvc.perform(
            put("/api/organizations")
                .contentType(TestUtil.APPLICATION_JSON_UTF8)
                .content(body))
            .andExpect(status().isForbidden());

        // Nothing should have been persisted.
        assertThat(organizationRepository.findById(organization.getId()).orElseThrow().getName(), equalTo(DEFAULT_NAME));
    }

    @Test
    @Transactional
    public void managerUpdateOrganizationPreservesAdminOnlyFields() throws Exception {
        organization.setSchoolHolidayZone(SchoolHolidayZone.PARIS);
        organizationRepository.saveAndFlush(organization);

        Organization update = new Organization();
        update.setId(organization.getId());
        update.setName(UPDATED_NAME);
        update.setDisplayName(UPDATED_DISPLAY_NAME);
        update.setDescription(UPDATED_DESCRIPTION);
        update.setDisplayOrder(UPDATED_DISPLAY_ORDER);
        update.setAllowNotifications(UPDATED_ALLOW_NOTIFICATIONS);
        update.setIdentifiers(UPDATED_IDS);
        update.setSchoolHolidayZone(SchoolHolidayZone.LYON);
        useRoleForOrganizationUpdate(PermissionType.MANAGER, AuthoritiesConstants.USER);

        restOrganizationMockMvc.perform(put("/api/organizations").contentType(
            TestUtil.APPLICATION_JSON_UTF8).content(
            TestUtil.convertObjectToJsonBytes(update)))
            .andExpect(status().isOk());

        Organization saved = organizationRepository.findById(organization.getId()).orElseThrow();
        assertThat(saved.getName(), equalTo(DEFAULT_NAME));
        assertThat(saved.getDisplayName(), equalTo(UPDATED_DISPLAY_NAME));
        assertThat(saved.getDescription(), equalTo(DEFAULT_DESCRIPTION));
        assertThat(saved.getDisplayOrder(), equalTo(DEFAULT_DISPLAY_ORDER));
        assertThat(saved.isAllowNotifications(), equalTo(UPDATED_ALLOW_NOTIFICATIONS));
        assertThat(saved.getIdentifiers(), equalTo(DEFAULT_IDS));
        assertThat(saved.getSchoolHolidayZone(), equalTo(SchoolHolidayZone.PARIS));
    }

    @Test
    @Transactional
    public void adminUpdateOrganizationCanChangeAdminOnlyFields() throws Exception {
        organization.setSchoolHolidayZone(SchoolHolidayZone.PARIS);
        organizationRepository.saveAndFlush(organization);

        Organization update = new Organization();
        update.setId(organization.getId());
        update.setName(UPDATED_NAME);
        update.setDisplayName(UPDATED_DISPLAY_NAME);
        update.setDescription(UPDATED_DESCRIPTION);
        update.setDisplayOrder(UPDATED_DISPLAY_ORDER);
        update.setAllowNotifications(UPDATED_ALLOW_NOTIFICATIONS);
        update.setIdentifiers(UPDATED_IDS);
        update.setSchoolHolidayZone(SchoolHolidayZone.LYON);
        useRoleForOrganizationUpdate(PermissionType.ADMIN, AuthoritiesConstants.ADMIN);

        restOrganizationMockMvc.perform(put("/api/organizations").contentType(
            TestUtil.APPLICATION_JSON_UTF8).content(
            TestUtil.convertObjectToJsonBytes(update)))
            .andExpect(status().isOk());

        Organization saved = organizationRepository.findById(organization.getId()).orElseThrow();
        assertThat(saved.getName(), equalTo(UPDATED_NAME));
        assertThat(saved.getSchoolHolidayZone(), equalTo(SchoolHolidayZone.LYON));
    }

    private void useRoleForOrganizationUpdate(PermissionType permissionType, String authority) {
        IPermissionService mockedPermissionService = mock(IPermissionService.class);
        when(mockedPermissionService.getRoleOfUserInContext(any(Authentication.class), any()))
            .thenReturn(permissionType);
        ReflectionTestUtils.setField(organizationResource, "permissionService", mockedPermissionService);
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(
            "user", "password", authority));
    }

    @Test
    @Transactional
    public void deleteOrganization() throws Exception {
        // Initialize the database
        organizationRepository.saveAndFlush(organization);

        // Get the organization
        restOrganizationMockMvc.perform(
            delete("/api/organizations/{id}", organization.getId())
                .accept(TestUtil.APPLICATION_JSON_UTF8)).andExpect(
            status().isOk());

        // Validate the database is empty
        List<Organization> organizations = organizationRepository.findAll();
        assertThat(organizations, hasSize(0));
    }
}
