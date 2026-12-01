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

import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletResponse;
import com.querydsl.core.types.Predicate;
import org.esupportail.publisher.domain.AbstractItem;
import org.esupportail.publisher.domain.User;
import org.esupportail.publisher.domain.enums.ContextType;
import org.esupportail.publisher.domain.enums.DisplayOrderType;
import org.esupportail.publisher.domain.enums.ItemStatus;
import org.esupportail.publisher.domain.enums.PermissionType;
import org.esupportail.publisher.domain.util.ItemList;
import org.esupportail.publisher.repository.ItemRepository;
import org.esupportail.publisher.repository.predicates.ItemPredicates;
import org.esupportail.publisher.security.IPermissionService;
import org.esupportail.publisher.security.SecurityConstants;
import org.esupportail.publisher.service.ContentService;
import org.esupportail.publisher.service.ReadingStatisticsService;
import org.esupportail.publisher.web.rest.dto.ActionDTO;
import org.esupportail.publisher.web.rest.dto.ReadingStatisticsDTO;
import org.esupportail.publisher.web.rest.util.PaginationUtil;
import org.springframework.data.domain.Page;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import org.springframework.data.domain.Sort;
import org.springframework.data.querydsl.QSort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import lombok.extern.slf4j.Slf4j;

/**
 * REST controller for managing Evaluator.
 */
@RestController
@RequestMapping("/api")
@Slf4j
public class ItemResource {

    @Inject
    private ItemRepository<AbstractItem> itemRepository;

    @Inject
    private IPermissionService permissionService;

    @Inject
    private ContentService contentService;

    @Inject
    private ReadingStatisticsService readingStatisticsService;

    @Inject
    private JsonMapper objectMapper;

    /**
     * POST  /items -> Create a new item.
     */
    @RequestMapping(value = "/items",
        method = RequestMethod.POST,
        produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(SecurityConstants.IS_ROLE_ADMIN)
    public ResponseEntity<Void> create(@RequestBody AbstractItem item) throws URISyntaxException {
        log.debug("REST request to save AbstractItem : {}", item);
        if (item.getId() != null) {
            return ResponseEntity.badRequest().header("Failure", "A new items cannot already have an ID").build();
        }
        itemRepository.save(item);
        return ResponseEntity.created(new URI("/api/items/" + item.getId())).build();
    }

    /**
     * PUT  /items -> Updates an existing item.
     */
    @RequestMapping(value = "/items",
        method = RequestMethod.PUT,
        produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(SecurityConstants.IS_ROLE_ADMIN + " || " + SecurityConstants.IS_ROLE_USER
        + " && @permissionService.canEditCtx(authentication, #item.contextKey)")
    public ResponseEntity<Void> update(@RequestBody AbstractItem item) throws URISyntaxException {
        log.debug("REST request to update Item : {}", item);

        PermissionType permType = permissionService.getRoleOfUserInContext(SecurityContextHolder.getContext().getAuthentication(), item.getContextKey());
        if (permType == null)
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        if (item.getId() == null && PermissionType.ADMIN.equals(permType)) {
            return create(item);
        } else if (item.getId() == null) {
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }
        if (PermissionType.CONTRIBUTOR.equals(permType)) {
            item.setValidatedBy(null);
            item.setValidatedDate(null);
            item.setStatus(ItemStatus.PENDING);
        }
        Optional<AbstractItem> optionalAbstractItem = itemRepository.findById(item.getId());
        AbstractItem model = optionalAbstractItem.orElse(null);
        if (model == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
        // both already resolved to the real subtype via @JsonTypeInfo - no instanceof dispatch needed
        final User createdBy = model.getCreatedBy();
        final Instant createdDate = model.getCreatedDate();
        AbstractItem merged = objectMapper.updateValue(model, item);
        merged.setCreatedBy(createdBy);
        merged.setCreatedDate(createdDate);
        itemRepository.save(merged);
        return ResponseEntity.ok().build();
    }

    /**
     * PUT  /items/action -> Updates an existing item.
     */
    @RequestMapping(value = "/items/action",
        method = RequestMethod.PUT,
        produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(SecurityConstants.IS_ROLE_ADMIN + " || " + SecurityConstants.IS_ROLE_USER
        + " && @permissionService.canEditCtx(authentication, #action.objectId, '" +  SecurityConstants.CTX_ITEM + "')")
    public ResponseEntity<?> update(@RequestBody ActionDTO action) throws URISyntaxException {
        log.debug("REST request to update Item with action : {}", action);
        Optional<AbstractItem> optionalAbstractItem =  itemRepository.findById(action.getObjectId());
        AbstractItem item = optionalAbstractItem.orElse(null);
        switch(action.getAttribute()) {
            case "enclosure" :
                return contentService.setEnclosureItem(action.getValue(), item);
            case "validate" :
                return contentService.setValidationItem(Boolean.parseBoolean(action.getValue()), item);
            case "attachment" :
                return contentService.removeLinkedFileToItem(item, action.getValue());
            default : return ResponseEntity.badRequest().build();
        }
        //itemRepository.save(item);
        //return ResponseEntity.ok().build();
    }

    /**
     * GET  /items -> get all the items.
     */
    @RequestMapping(value = { "/items", "/items/" },
        method = RequestMethod.GET,
        produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(SecurityConstants.IS_ROLE_USER)
    public ResponseEntity<ItemList> getAll(@RequestParam(value = "page" , required = false) Integer offset,
                                           @RequestParam(value = "per_page", required = false) Integer limit,
                                           @RequestParam(value = "displayOrder", required = false) DisplayOrderType displayOrder,
                                           @RequestParam(value = "owned", required = false) Boolean owned,
                                           @RequestParam(value = "item_status", required = false) Integer itemStatus,
                                           @RequestParam(value = "organization_id", required = false) Long organizationId)
        throws URISyntaxException {
        Sort sort = new QSort(ItemPredicates.orderByItemDefinition(DisplayOrderType.START_DATE));
        if (displayOrder != null) {
            sort = new QSort(ItemPredicates.orderByClassifDefinition(displayOrder));
        }
        Predicate filter = permissionService.filterAuthorizedAllOfContextType(SecurityContextHolder.getContext().getAuthentication(),
            ContextType.ITEM, PermissionType.LOOKOVER, ItemPredicates.OwnedItemsOfStatus(owned, itemStatus, organizationId));
        log.debug("Filter applied to obtain all items : {}", filter.toString());
        Page<AbstractItem> page = itemRepository.findAll(filter, PaginationUtil.generatePageRequest(offset, limit, sort));
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(page, "/api/items", offset, limit);
        return new ResponseEntity<ItemList>(new ItemList(page.getContent()), headers, HttpStatus.OK);
    }

    @RequestMapping(value = "/items/reading-statistics",
        method = RequestMethod.GET,
        produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(SecurityConstants.IS_ROLE_ADMIN + " || " + SecurityConstants.IS_ROLE_USER)
    public ResponseEntity<Map<Long, ReadingStatisticsDTO>> getReadingStatistics(
        @RequestParam(value = "item_ids") List<Long> itemIds) {
        if (itemIds.isEmpty()) {
            return ResponseEntity.ok(java.util.Collections.emptyMap());
        }
        Predicate filter = permissionService.filterAuthorizedAllOfContextType(SecurityContextHolder.getContext().getAuthentication(),
            ContextType.ITEM, PermissionType.LOOKOVER, ItemPredicates.itemsOfIds(itemIds));
        List<Long> authorizedItemIds = StreamSupport.stream(itemRepository.findAll(filter).spliterator(), false)
            .filter(item -> permissionService.canEditCtx(SecurityContextHolder.getContext().getAuthentication(), item.getContextKey()))
            .map(AbstractItem::getId).collect(Collectors.toList());
        return ResponseEntity.ok(readingStatisticsService.getStatistics(authorizedItemIds));
    }

    /**
     * GET  /items/:id -> get the "id" item.
     */
    @RequestMapping(value = "/items/{id}",
        method = RequestMethod.GET,
        produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(SecurityConstants.IS_ROLE_ADMIN + " || " + SecurityConstants.IS_ROLE_USER
        + " && hasPermission(#id,  '" + SecurityConstants.CTX_ITEM + "', '" + SecurityConstants.PERM_CONTRIBUTOR + "')")
    public ResponseEntity<AbstractItem> get(@PathVariable Long id, HttpServletResponse response) {
        log.debug("REST request to get Item : {}", id);
        Optional<AbstractItem> optionalAbstractItem =  itemRepository.findById(id);
        AbstractItem item = optionalAbstractItem.orElse(null);
        if (item == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(item, HttpStatus.OK);
    }

    /**
     * DELETE  /items/:id -> delete the "id" item.
     */
    @RequestMapping(value = "/items/{id}",
        method = RequestMethod.DELETE,
        produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize(SecurityConstants.IS_ROLE_ADMIN + " || " + SecurityConstants.IS_ROLE_USER
        + " && @permissionService.canDeleteCtx(authentication, #id, '" +  SecurityConstants.CTX_ITEM + "')")
    //+ " && (hasPermission(#item, '" + SecurityConstants.PERM_EDITOR + "') || #item.createdBy.login.equals(principal.username))")
    //+ " && hasPermission(#id,  '" + SecurityConstants.CTX_ITEM + "', '" + SecurityConstants.PERM_EDITOR + "')")
    public void delete(@PathVariable Long id) {
        log.debug("REST request to delete Item : {}", id);
        log.warn("Direct REST request to delete Item: {}. Prefer DELETE /api/contents/{}.", id, id);
        contentService.deleteContent(id);
    }
}
