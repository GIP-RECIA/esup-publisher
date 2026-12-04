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
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.instanceOf;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

import tools.jackson.databind.json.JsonMapper;
import jakarta.persistence.EntityManager;

import org.esupportail.publisher.Application;
import org.esupportail.publisher.config.Constants;
import org.esupportail.publisher.domain.AbstractItem;
import org.esupportail.publisher.domain.News;
import org.esupportail.publisher.domain.Organization;
import org.esupportail.publisher.domain.QUser;
import org.esupportail.publisher.domain.Redactor;
import org.esupportail.publisher.domain.User;
import org.esupportail.publisher.domain.enums.ItemStatus;
import org.esupportail.publisher.repository.ItemRepository;
import org.esupportail.publisher.repository.ObjTest;
import org.esupportail.publisher.repository.OrganizationRepository;
import org.esupportail.publisher.repository.RedactorRepository;
import org.esupportail.publisher.repository.UserRepository;
import org.esupportail.publisher.security.AuthoritiesConstants;
import org.esupportail.publisher.security.CustomUserDetails;
import org.esupportail.publisher.security.IPermissionService;
import org.esupportail.publisher.service.ContentService;
import org.esupportail.publisher.service.factories.UserDTOFactory;
import org.esupportail.publisher.web.rest.dto.UserDTO;

import com.google.common.collect.Lists;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.Validator;

/**
 * Test class for the NewsResource REST controller.
 *
 * @see org.esupportail.publisher.web.rest.NewsResource
 */
@SpringBootTest(classes = Application.class)
@WebAppConfiguration
public class ItemResourceTest {

    private static final String DEFAULT_TITLE = "SAMPLE_TEXT";
    private static final String UPDATED_TITLE = "UPDATED_TEXT";
    private static final String DEFAULT_SUMMARY = "SAMPLE_TEXT";
    private static final String UPDATED_SUMMARY = "UPDATED_TEXT";
    private static final String DEFAULT_ENCLOSURE = "http://un.domaine.fr/path/file.jpg";
    private static final String UPDATED_ENCLOSURE = "http://deux.domaine.fr/path/media.png";
    private static final LocalDateTime DEFAULT_END_DATE = LocalDateTime.now().plusDays(2).toLocalDate().atTime(23, 59);
    private static final LocalDateTime UPDATED_END_DATE = LocalDateTime.now().plusMonths(1).toLocalDate().atTime(23, 59);
    private static final LocalDateTime DEFAULT_START_DATE = LocalDateTime.now().toLocalDate().atStartOfDay();
    private static final LocalDateTime UPDATED_START_DATE = LocalDateTime.now().minusDays(1).toLocalDate().atStartOfDay();
    // Jackson always serializes LocalDateTime with seconds, unlike LocalDateTime#toString() which omits them when zero.
    private static final DateTimeFormatter JSON_DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private static final ItemStatus DEFAULT_STATUS = ItemStatus.DRAFT;
    private static final ItemStatus UPDATED_STATUS = ItemStatus.PENDING;
    private static final Boolean DEFAULT_RSS_ALLOWED = true;
    private static final Boolean UPDATED_RSS_ALLOWED = false;
    private static final Instant DEFAULT_VALIDATION_DATE = ObjTest.d1;
    private static final Instant UPDATED_VALIDATION_DATE = ObjTest.d1.plus(1, ChronoUnit.DAYS);
    private static final String DEFAULT_BODY = "SAMPLE_TEXT";
    private static final String UPDATED_BODY = "UPDATED_TEXT";

    @Inject
    private ItemRepository<AbstractItem> itemRepository;

    @Autowired
    private JsonMapper objectMapper;
    @Autowired
    private PageableHandlerMethodArgumentResolver pageableArgumentResolver;
    @Autowired
    private Validator validator;
    @Autowired
    private EntityManager em;
    @Inject
    private OrganizationRepository organizationRepository;
    @Inject
    private RedactorRepository redactorRepository;
    @Inject
    private ContentService contentService;
    @Inject
    private UserRepository userRepo;
    @Inject
    private UserDTOFactory userDTOFactory;
    @Inject
    private IPermissionService permissionService;

    private MockMvc restNewsMockMvc;
    private Organization organization;
    private AbstractItem item;
    private Redactor redactor;
    private User user1;private User user2;private User user3;
    private Authentication authentication;


    @PostConstruct
    public void setup() {
        JacksonJsonHttpMessageConverter jacksonMessageConverter = new JacksonJsonHttpMessageConverter(objectMapper);
        //closeable = MockitoAnnotations.openMocks(this);
        ItemResource itemResource = new ItemResource();
        OrganizationResource organizationResource = new OrganizationResource();
        contentService = mock(ContentService.class);
        RedactorResource redactorResource = new RedactorResource();
        ReflectionTestUtils.setField(itemResource, "itemRepository", itemRepository);
        ReflectionTestUtils.setField(itemResource, "permissionService", permissionService);
        ReflectionTestUtils.setField(itemResource, "objectMapper", objectMapper);
        ReflectionTestUtils.setField(organizationResource, "organizationRepository", organizationRepository);
        ReflectionTestUtils.setField(itemResource, "contentService", contentService);
        ReflectionTestUtils.setField(redactorResource, "redactorRepository", redactorRepository);
        this.restNewsMockMvc = MockMvcBuilders.standaloneSetup(itemResource, organizationResource)
            .setCustomArgumentResolvers(pageableArgumentResolver)
            //.setControllerAdvice(exceptionTranslator)
            .setConversionService(TestUtil.createFormattingConversionService())
            .setMessageConverters(jacksonMessageConverter)
            .setValidator(validator)
            .build();

        Optional<User> optionalUser = userRepo.findOne(QUser.user.login.like("system"));
        User userPart = optionalUser.orElse(null);
        UserDTO userDTOPart = userDTOFactory.from(userPart);
        CustomUserDetails userDetails = new CustomUserDetails(userDTOPart, userPart, Lists.newArrayList(new SimpleGrantedAuthority(AuthoritiesConstants.ADMIN)));
        authentication = new TestingAuthenticationToken(userDetails, "password", Lists.newArrayList(userDetails.getAuthorities()));
    }

    @BeforeEach
    public void initTest() {
        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(authentication);
        SecurityContextHolder.setContext(securityContext);
        final String name = "NAME";
        organization = organizationRepository.saveAndFlush(ObjTest.newOrganization(name));
        redactor = redactorRepository.saveAndFlush(ObjTest.newRedactor(name));
        user1 = userRepo.findById(ObjTest.subject1).get();
        user2 = userRepo.findById(ObjTest.subject2).get();
        user3 = userRepo.findById(ObjTest.subject3).get();

        News news = new News();
        news.setTitle(DEFAULT_TITLE);
        news.setSummary(DEFAULT_SUMMARY);
        news.setEnclosure(DEFAULT_ENCLOSURE);
        news.setEndDate(DEFAULT_END_DATE);
        news.setStartDate(DEFAULT_START_DATE);
        news.setStatus(DEFAULT_STATUS);
        news.setValidatedDate(DEFAULT_VALIDATION_DATE);
        news.setValidatedBy(user1);
        news.setBody(DEFAULT_BODY);
        news.setRssAllowed(DEFAULT_RSS_ALLOWED);
        news.setOrganization(organization);
        news.setRedactor(redactor);

        item = news;
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @Transactional
    public void createItem() throws Exception {
        // Validate the database is empty
        assertThat(itemRepository.findAll(), hasSize(0));

        // Create the Item
        restNewsMockMvc.perform(
            post("/api/items").contentType(TestUtil.APPLICATION_JSON_UTF8).content(
                TestUtil.convertObjectToJsonBytes(item))).andExpect(status().isCreated());

        // Validate the News in the database
        List<AbstractItem> items = itemRepository.findAll();
        assertThat(items, hasSize(1));
        AbstractItem item = items.iterator().next();
        assertThat(item, instanceOf(News.class));
        News testNews = (News) item;
        assertThat(testNews.getTitle(), equalTo(DEFAULT_TITLE));
        assertThat(testNews.getSummary(), equalTo(DEFAULT_SUMMARY));
        assertThat(testNews.getEnclosure(), equalTo(DEFAULT_ENCLOSURE));
        assertThat(testNews.getEndDate(), equalTo(DEFAULT_END_DATE));
        assertThat(testNews.getStartDate(), equalTo(DEFAULT_START_DATE));
        assertThat(testNews.getStatus(), equalTo(DEFAULT_STATUS));
        assertThat(testNews.getValidatedDate(), equalTo(DEFAULT_VALIDATION_DATE));
        assertThat(testNews.getValidatedBy().getLogin(), equalTo(ObjTest.subject1));
        assertThat(testNews.getBody(), equalTo(DEFAULT_BODY));
        assertThat(testNews.isRssAllowed(), equalTo(DEFAULT_RSS_ALLOWED));
        assertThat(testNews.getRedactor(), equalTo(redactor));
        assertThat(testNews.getOrganization(), equalTo(organization));

    }

    @Test
    @Transactional
    public void createItemWithTimezoneOffset() throws Exception {
        Instant authorDate = OffsetDateTime.parse("2024-06-15T12:00:00+02:00").toInstant();
        item.setValidatedDate(authorDate);
        String itemJson = new String(TestUtil.convertObjectToJsonBytes(item), StandardCharsets.UTF_8)
            .replace(authorDate.toString(), "2024-06-15T12:00:00+02:00");

        restNewsMockMvc.perform(post("/api/items").contentType(TestUtil.APPLICATION_JSON_UTF8).content(itemJson))
            .andExpect(status().isCreated());

        AbstractItem persistedItem = itemRepository.findAll().get(0);
        restNewsMockMvc.perform(get("/api/items/{id}", persistedItem.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.validatedDate").value(authorDate.toString()));
    }

    @Test
    @Transactional
    public void getAllItems() throws Exception {
        // Initialize the database
        itemRepository.saveAndFlush(item);

        // Get all the Items
        restNewsMockMvc
            .perform(get("/api/items")).andDo(print())
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.[*].id").value(hasItem(item.getId().intValue())))
            .andExpect(jsonPath("$.[*].title").value(hasItem(DEFAULT_TITLE)))
            .andExpect(jsonPath("$.[*].summary").value(hasItem(DEFAULT_SUMMARY)))
            .andExpect(jsonPath("$.[*].enclosure").value(hasItem(DEFAULT_ENCLOSURE)))
            .andExpect(jsonPath("$.[*].endDate").value(hasItem(DEFAULT_END_DATE.format(JSON_DATE_TIME_FORMAT))))
            .andExpect(jsonPath("$.[*].startDate").value(hasItem(DEFAULT_START_DATE.format(JSON_DATE_TIME_FORMAT))))
            .andExpect(jsonPath("$.[*].status").value(hasItem(DEFAULT_STATUS.getName())))
            .andExpect(jsonPath("$.[*].validatedBy.subject.keyId").value(hasItem(ObjTest.subject1)))
            .andExpect(jsonPath("$.[*].validatedDate").value(
                hasItem(DEFAULT_VALIDATION_DATE.toString())))
            .andExpect(jsonPath("$.[*].body").value(hasItem(DEFAULT_BODY)))
            .andExpect(jsonPath("$.[*].rssAllowed").value(hasItem(DEFAULT_RSS_ALLOWED)))
            .andExpect(jsonPath("$.[*].organization.id").value(hasItem(organization.getId().intValue())))
            .andExpect(jsonPath("$.[*].redactor.id").value(hasItem(redactor.getId().intValue())));
    }
    @Test
    @Transactional
    public void getAllItemsOfStatusOfUser() throws Exception {
        // Initialize the database
        itemRepository.saveAndFlush(item);

        // Get all the Items of Status
        restNewsMockMvc
            .perform(get("/api/items/").queryParam("item_status", Integer.toString(DEFAULT_STATUS.getId())).queryParam("owned", Boolean.toString(true)))
                .andDo(print())
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$.[*].createdBy.subject.keyId").value(hasItem(Constants.SYSTEM_ACCOUNT)))
            .andExpect(jsonPath("$.[*].id").value(hasItem(item.getId().intValue())))
            .andExpect(jsonPath("$.[*].title").value(hasItem(DEFAULT_TITLE)))
            .andExpect(jsonPath("$.[*].summary").value(hasItem(DEFAULT_SUMMARY)))
            .andExpect(jsonPath("$.[*].enclosure").value(hasItem(DEFAULT_ENCLOSURE)))
            .andExpect(jsonPath("$.[*].endDate").value(hasItem(DEFAULT_END_DATE.format(JSON_DATE_TIME_FORMAT))))
            .andExpect(jsonPath("$.[*].startDate").value(hasItem(DEFAULT_START_DATE.format(JSON_DATE_TIME_FORMAT))))
            .andExpect(jsonPath("$.[*].status").value(hasItem(DEFAULT_STATUS.getName())))
            .andExpect(jsonPath("$.[*].validatedBy.subject.keyId").value(hasItem(ObjTest.subject1)))
            .andExpect(jsonPath("$.[*].validatedDate").value(
                hasItem(DEFAULT_VALIDATION_DATE.toString())))
            .andExpect(jsonPath("$.[*].body").value(hasItem(DEFAULT_BODY)))
            .andExpect(jsonPath("$.[*].rssAllowed").value(DEFAULT_RSS_ALLOWED))
            .andExpect(jsonPath("$.[*].organization.id").value(hasItem(organization.getId().intValue())))
            .andExpect(jsonPath("$.[*].redactor.id").value(hasItem(redactor.getId().intValue())));
    }

    @Test
    @Transactional
    public void getAllItemsOfStatusNotOfUser() throws Exception {
        // Initialize the database
        itemRepository.saveAndFlush(item);

        // Get all the Items of Status
        restNewsMockMvc
                .perform(get("/api/items/").queryParam("item_status", Integer.toString(DEFAULT_STATUS.getId())).queryParam("owned", Boolean.toString(false)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @Transactional
    public void getAllItemsOfStatusOfUserOfOrganization() throws Exception {
        // Initialize the database
        itemRepository.saveAndFlush(item);

        // Get all the Items of Status
        restNewsMockMvc
                .perform(get("/api/items/").queryParam("item_status", Integer.toString(DEFAULT_STATUS.getId())).queryParam("owned", Boolean.toString(true))
                        .queryParam("organization_id", Long.toString(this.organization.getId()))).andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$.[*].createdBy.subject.keyId").value(hasItem(Constants.SYSTEM_ACCOUNT)))
                .andExpect(jsonPath("$.[*].id").value(hasItem(item.getId().intValue())))
                .andExpect(jsonPath("$.[*].title").value(hasItem(DEFAULT_TITLE)))
                .andExpect(jsonPath("$.[*].summary").value(hasItem(DEFAULT_SUMMARY)))
                .andExpect(jsonPath("$.[*].enclosure").value(hasItem(DEFAULT_ENCLOSURE)))
                .andExpect(jsonPath("$.[*].endDate").value(hasItem(DEFAULT_END_DATE.format(JSON_DATE_TIME_FORMAT))))
                .andExpect(jsonPath("$.[*].startDate").value(hasItem(DEFAULT_START_DATE.format(JSON_DATE_TIME_FORMAT))))
                .andExpect(jsonPath("$.[*].status").value(hasItem(DEFAULT_STATUS.getName())))
                .andExpect(jsonPath("$.[*].validatedBy.subject.keyId").value(hasItem(ObjTest.subject1)))
                .andExpect(jsonPath("$.[*].validatedDate").value(
                        hasItem(DEFAULT_VALIDATION_DATE.toString())))
                .andExpect(jsonPath("$.[*].body").value(hasItem(DEFAULT_BODY)))
                .andExpect(jsonPath("$.[*].rssAllowed").value(DEFAULT_RSS_ALLOWED))
                .andExpect(jsonPath("$.[*].organization.id").value(hasItem(organization.getId().intValue())))
                .andExpect(jsonPath("$.[*].redactor.id").value(hasItem(redactor.getId().intValue())));
    }

    @Test
    @Transactional
    public void getAllItemsOfStatusOfUserOfWrongOrganization() throws Exception {
        // Initialize the database
        itemRepository.saveAndFlush(item);

        // Get all the Items of Status
        restNewsMockMvc
                .perform(get("/api/items/").queryParam("item_status", Integer.toString(DEFAULT_STATUS.getId())).queryParam("owned", Boolean.toString(true))
                        .queryParam("organization_id", Long.toString(this.organization.getId() + 1))).andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(0)));
    }


    @Test
    @Transactional
    public void getItems() throws Exception {
        // Initialize the database
        itemRepository.saveAndFlush(item);

        // Get the item
        restNewsMockMvc
            .perform(get("/api/items/{id}", item.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(item.getId().intValue()))
            .andExpect(jsonPath("$.title").value(DEFAULT_TITLE))
            .andExpect(jsonPath("$.summary").value(DEFAULT_SUMMARY))
            .andExpect(jsonPath("$.enclosure").value(DEFAULT_ENCLOSURE))
            .andExpect(jsonPath("$.endDate").value(DEFAULT_END_DATE.format(JSON_DATE_TIME_FORMAT)))
            .andExpect(jsonPath("$.startDate").value(DEFAULT_START_DATE.format(JSON_DATE_TIME_FORMAT)))
            .andExpect(jsonPath("$.status").value(DEFAULT_STATUS.getName()))
            .andExpect(jsonPath("$.validatedBy.subject.keyId").value(ObjTest.subject1))
            .andExpect(jsonPath("$.validatedDate").value(
                    DEFAULT_VALIDATION_DATE.toString()))
            .andExpect(jsonPath("$.body").value(DEFAULT_BODY))
            .andExpect(jsonPath("$.rssAllowed").value(DEFAULT_RSS_ALLOWED))
            .andExpect(jsonPath("$.organization.id").value(organization.getId().intValue()))
            .andExpect(jsonPath("$.redactor.id").value(redactor.getId().intValue()));
    }

    @Test
    @Transactional
    public void getNonExistingItem() throws Exception {
        // Get the news
        restNewsMockMvc.perform(get("/api/items/{id}", 1L)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    public void updateItem() throws Exception {
        // Initialize the database
        itemRepository.saveAndFlush(item);

        int databaseSizeBeforeUpdate = itemRepository.findAll().size();

        AbstractItem updatedItem = itemRepository.findById(item.getId()).get();
        em.detach(updatedItem);
        // Update the news
        updatedItem.setTitle(UPDATED_TITLE);
        updatedItem.setSummary(UPDATED_SUMMARY);
        updatedItem.setEnclosure(UPDATED_ENCLOSURE);
        updatedItem.setEndDate(UPDATED_END_DATE);
        updatedItem.setStartDate(UPDATED_START_DATE);
        updatedItem.setStatus(UPDATED_STATUS);
        updatedItem.setRssAllowed(UPDATED_RSS_ALLOWED);
        updatedItem.setValidatedDate(UPDATED_VALIDATION_DATE);
        updatedItem.setValidatedBy(user2);
        ((News) updatedItem).setBody(UPDATED_BODY);
        restNewsMockMvc.perform(
            put("/api/items").contentType(TestUtil.APPLICATION_JSON_UTF8).content(
                TestUtil.convertObjectToJsonBytes(updatedItem))).andDo(print()).andExpect(status().isOk());

        // Validate the News in the database
        List<AbstractItem> items = itemRepository.findAll();
        assertThat(items, hasSize(databaseSizeBeforeUpdate));
        AbstractItem item = items.get((items.size() - 1));
        assertThat(item, instanceOf(News.class));
        News testNews = (News) item;
        assertThat(testNews.getTitle(), equalTo(UPDATED_TITLE));
        assertThat(testNews.getSummary(), equalTo(UPDATED_SUMMARY));
        assertThat(testNews.getEnclosure(), equalTo(UPDATED_ENCLOSURE));
        assertThat(testNews.getEndDate(), equalTo(UPDATED_END_DATE));
        assertThat(testNews.getStartDate(), equalTo(UPDATED_START_DATE));
        assertThat(testNews.getStatus(), equalTo(UPDATED_STATUS));
        assertThat(testNews.getValidatedDate(), equalTo(UPDATED_VALIDATION_DATE));
        assertThat(testNews.getValidatedBy().getLogin(), equalTo(user2.getLogin()));
        assertThat(testNews.getBody(), equalTo(UPDATED_BODY));
        assertThat(testNews.isRssAllowed(), equalTo(UPDATED_RSS_ALLOWED));
        assertThat(testNews.getRedactor(), equalTo(redactor));
        assertThat(testNews.getOrganization(), equalTo(organization));
    }

    @Test
    @Transactional
    public void deleteItem() throws Exception {
        final long itemId = 42L;
        restNewsMockMvc.perform(delete("/api/items/{id}", itemId).accept(TestUtil.APPLICATION_JSON_UTF8))
            .andExpect(status().isOk());

        verify(contentService).deleteContent(itemId);
    }
}
