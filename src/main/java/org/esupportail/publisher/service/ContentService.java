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
package org.esupportail.publisher.service;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.constraints.NotNull;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.mysema.commons.lang.Pair;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.esupportail.publisher.domain.AbstractClassification;
import org.esupportail.publisher.domain.AbstractFeed;
import org.esupportail.publisher.domain.AbstractItem;
import org.esupportail.publisher.domain.Attachment;
import org.esupportail.publisher.domain.Category;
import org.esupportail.publisher.domain.ContextKey;
import org.esupportail.publisher.domain.Filter;
import org.esupportail.publisher.domain.Flash;
import org.esupportail.publisher.domain.ItemClassificationOrder;
import org.esupportail.publisher.domain.LinkedFileItem;
import org.esupportail.publisher.domain.Publisher;
import org.esupportail.publisher.domain.ReadingIndicator;
import org.esupportail.publisher.domain.Redactor;
import org.esupportail.publisher.domain.SubjectKeyExtended;
import org.esupportail.publisher.domain.Subscriber;
import org.esupportail.publisher.domain.enums.ContextType;
import org.esupportail.publisher.domain.enums.FilterType;
import org.esupportail.publisher.domain.enums.ItemStatus;
import org.esupportail.publisher.domain.enums.PermissionClass;
import org.esupportail.publisher.domain.enums.PermissionType;
import org.esupportail.publisher.domain.enums.SubjectType;
import org.esupportail.publisher.domain.enums.WritingMode;
import org.esupportail.publisher.repository.ClassificationRepository;
import org.esupportail.publisher.repository.FilterRepository;
import org.esupportail.publisher.repository.ItemClassificationOrderRepository;
import org.esupportail.publisher.repository.ItemRepository;
import org.esupportail.publisher.repository.LinkedFileItemRepository;
import org.esupportail.publisher.repository.ReadingIndicatorRepository;
import org.esupportail.publisher.repository.RedactorRepository;
import org.esupportail.publisher.repository.SubscriberRepository;
import org.esupportail.publisher.repository.externals.IExternalGroupDao;
import org.esupportail.publisher.repository.externals.IExternalUserDao;
import org.esupportail.publisher.repository.predicates.FilterPredicates;
import org.esupportail.publisher.repository.predicates.ItemPredicates;
import org.esupportail.publisher.repository.predicates.ReadingIndicatorPredicates;
import org.esupportail.publisher.repository.predicates.SubscriberPredicates;
import org.esupportail.publisher.security.IPermissionService;
import org.esupportail.publisher.security.SecurityUtils;
import org.esupportail.publisher.security.UserContextLoaderService;
import org.esupportail.publisher.service.factories.CompositeKeyExtendedDTOFactory;
import org.esupportail.publisher.service.factories.SubjectDTOToExtendedKeyConverterFactory;
import org.esupportail.publisher.web.rest.dto.ContentDTO;
import org.esupportail.publisher.web.rest.dto.ContextKeyDTO;
import org.esupportail.publisher.web.rest.dto.LinkedFileItemDTO;
import org.esupportail.publisher.web.rest.dto.PermOnClassifWSubjDTO;
import org.esupportail.publisher.web.rest.dto.PermOnCtxDTO;
import org.esupportail.publisher.web.rest.dto.PermissionDTO;
import org.esupportail.publisher.web.rest.dto.SubjectKeyDTO;
import org.esupportail.publisher.web.rest.dto.SubjectKeyExtendedDTO;
import org.esupportail.publisher.web.rest.dto.SubscriberFormDTO;
import org.esupportail.publisher.web.rest.dto.ValueResource;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

@Service
@Transactional
@Slf4j
public class ContentService {
	@Inject
	private ItemRepository<AbstractItem> itemRepository;

	@Inject
	private ItemClassificationOrderRepository itemClassificationOrderRepository;

	@Inject
	private IExternalGroupDao externalGroupDao;
	@Inject
	private IExternalUserDao externalUserDao;

	@Inject
	private LinkedFileItemRepository linkedFileItemRepository;

	/*@Inject
	@Named("subjectKeyDTOFactoryImpl")
	private transient CompositeKeyDTOFactory<SubjectKeyDTO, SubjectKeySubjectKeyExtendedDTO> subjectConverter;*/

	@Inject
	private transient CompositeKeyExtendedDTOFactory<SubjectKeyExtendedDTO, SubjectKeyExtended, String, String, SubjectType> subjectKeyExtendedConverter;

	@Inject
	private transient SubjectDTOToExtendedKeyConverterFactory subjectDTOConverter;

	@Inject
	private ClassificationRepository<AbstractClassification> classificationRepository;

	@Inject
	private SubscriberRepository subscriberRepository;

	@Inject
	private IPermissionService permissionService;

	@Inject
	public UserContextLoaderService userSessionTreeLoader;

	@Inject
	private FilterRepository filterRepository;

	@Inject
	private FileService fileService;

	@Inject
	private RedactorRepository redactorRepository;

    @Inject
    private RightToDisconnectService rightToDisconnectService;

    @Inject
    private ReadingIndicatorRepository readingIndincatorRepository;

    public ResponseEntity<?> saveContent(final ContentDTO content) throws URISyntaxException {
        Redactor redactor = loadRedactor(content.getItem().getRedactor().getId());
        if (redactor == null) {
            log.error("The redactor id wasn't passed !");
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        }
        content.getItem().setRedactor(redactor);
        final boolean isUpdate = content.getItem().getId() != null;
        forceDraftIfEndDateInvalid(content.getItem());

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Set<ItemClassificationOrder> oldLinkedClassifications = isUpdate
            ? Sets.newHashSet(itemClassificationOrderRepository.findAll(ItemPredicates.itemsClassOfItem(content.getItem().getId())))
            : null;

        if (content.getClassifications() == null || content.getClassifications().isEmpty()) {
            return saveWithoutClassifications(content, isUpdate, authentication, oldLinkedClassifications);
        }

        ClassificationResolution resolution = resolveAuthorizedClassifications(authentication, content.getClassifications());
        if (resolution == null) {
            log.warn("Access forbidden from {} !", authentication.getPrincipal());
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }

        Set<Subscriber> oldSubscribers = isUpdate
            ? Sets.newHashSet(subscriberRepository.findAll(SubscriberPredicates.onCtx(content.getItem().getContextKey())))
            : null;
        normalizePublicationStart(content.getItem(), resolution.authorizedClassifications());

        if (content.getTargets() == null || content.getTargets().isEmpty()) {
            return saveWithoutTargets(content, isUpdate, authentication, oldLinkedClassifications, resolution, oldSubscribers);
        }

        Set<SubscriberFormDTO> authorizedSubscribers = resolveAuthorizedSubscribers(content, resolution);
        if (authorizedSubscribers == null) {
            return new ResponseEntity<>(HttpStatus.FORBIDDEN);
        }

        return saveWithTargets(content, isUpdate, authentication, oldLinkedClassifications, resolution, authorizedSubscribers, oldSubscribers);
    }

	public ResponseEntity<?> setValidationItem(final boolean validation, @NotNull final AbstractItem item) {
		PermissionType permType = permissionService.getRoleOfUserInContext(SecurityContextHolder.getContext()
				.getAuthentication(), item.getContextKey());
		if (permType == null)
			return new ResponseEntity<>(HttpStatus.FORBIDDEN);
		if (PermissionType.CONTRIBUTOR.getMask() < permType.getMask()) {
                if (validation) {
                    normalizePublicationStart(item, getClassifications(item));
                    item.setValidatedBy(SecurityUtils.getCurrentUser());
				if (item.getStartDate().isAfter(LocalDateTime.now())) {
					item.setStatus(ItemStatus.SCHEDULED);
				} else {
					item.setStatus(ItemStatus.PUBLISHED);
				}
            } else {
				item.setValidatedBy(null);
				item.setValidatedDate(null);
				item.setStatus(ItemStatus.PENDING);
            }
            if (item.getEndDate() != null && item.getEndDate().isBefore(LocalDateTime.now())) {
                item.setStatus(ItemStatus.DRAFT);
            }
            itemRepository.save(item);
			return ResponseEntity.ok(new ValueResource(item.getStatus()));
		}
		return new ResponseEntity<>(HttpStatus.FORBIDDEN);
	}

    private Redactor loadRedactor(Long redactorId){
        Optional<Redactor> optionalRedactor = redactorRepository.findById(redactorId);
        return optionalRedactor.orElse(null);
    }

    private void forceDraftIfEndDateInvalid(AbstractItem item){
        // status DRAFT if endDate is mandatory and is null or if endDate is before now
        if ((!item.getRedactor().isOptionalPublishTime() && item.getEndDate() == null)
            || (item.getEndDate() != null && item.getEndDate().isBefore(LocalDateTime.now()))) {
            item.setStatus(ItemStatus.DRAFT);
        }
    }

    private void clearValidation(AbstractItem item) {
        item.setValidatedBy(null);
        item.setValidatedDate(null);
    }

    private AbstractItem mergeIfUpdate(AbstractItem item, boolean isUpdate) {
        if (!isUpdate) {
            return item;
        }
        AbstractItem model = itemRepository.findById(item.getId()).orElse(null);
        if (model == null) {
            return null;
        }
        BeanUtils.copyProperties(item, model, "id", "createdBy", "createdDate", "lastModifiedBy", "lastModifiedDate");
        return model;
    }

    private ResponseEntity<?> buildSaveResponse(AbstractItem item, boolean isUpdate, Authentication authentication) throws URISyntaxException {
        if (isUpdate) {
            return ResponseEntity.ok(new ValueResource(item.getStatus()));
        }
        userSessionTreeLoader.doExpireForReload();
        userSessionTreeLoader.loadUserTree(authentication);
        return ResponseEntity.created(new URI("/api/contents/" + item.getId())).body(
            new ValueResource(item.getStatus()));
    }

    private void updateLinkedClassifications(AbstractItem item, Set<ItemClassificationOrder> oldLinkedClassifications,
        Set<AbstractClassification> authorizedClassifications) {
        if (oldLinkedClassifications != null && !oldLinkedClassifications.isEmpty()) {
            Set<ItemClassificationOrder> oldToRemoves = new HashSet<>();
            for (ItemClassificationOrder ico : oldLinkedClassifications) {
                if (authorizedClassifications.contains(ico.getId().getAbstractClassification())) {
                    authorizedClassifications.remove(ico.getId().getAbstractClassification());
                } else {
                    oldToRemoves.add(ico);
                }
            }
            log.debug("remove old/unautorized classif classifications {}", oldToRemoves);
            itemClassificationOrderRepository.deleteAll(oldToRemoves);
        }
        Set<ItemClassificationOrder> classifs = new HashSet<>();
        for (AbstractClassification classif : authorizedClassifications) {
            ItemClassificationOrder ico = new ItemClassificationOrder(item, classif,
                itemClassificationOrderRepository.getNextDisplayOrderInClassification(classif.getId()));
            classifs.add(ico);
        }
        log.debug("saving associated classifications {}", classifs);
        itemClassificationOrderRepository.saveAll(classifs);
    }

    private ResponseEntity<?> saveWithoutClassifications(
        ContentDTO content,
        boolean isUpdate,
        Authentication authentication,
        Set<ItemClassificationOrder> oldLinkedClassifications) throws URISyntaxException {
        if (oldLinkedClassifications != null && !oldLinkedClassifications.isEmpty())
            itemClassificationOrderRepository.deleteAll(oldLinkedClassifications);
        // we can save the item as DRAFT if there is at least a validated item
        if (ItemStatus.DRAFT.equals(content.getItem().getStatus())) {
            AbstractItem item = content.getItem();
            clearValidation(item);
            item = mergeIfUpdate(item, isUpdate);
            if (item == null) {
                return new ResponseEntity<>(HttpStatus.NOT_FOUND);
            }
            item = itemRepository.save(item);
            updateLinkedFilesToItem(item, content.getLinkedFiles());
            return buildSaveResponse(item, isUpdate, authentication);
        }
        return ResponseEntity.badRequest()
            .header("Failure", "When a content isn't complete it must be saved as a Draft").build();
    }

    private record ClassificationResolution(
        PermissionClass contextPermClass,
        Set<AbstractClassification> authorizedClassifications,
        Pair<PermissionType, PermissionDTO> upperClassifPerm,
        Pair<PermissionType, PermissionDTO> lowerClassifPerm
    ) {}

    private ClassificationResolution resolveAuthorizedClassifications(Authentication authentication, Set<ContextKey> classifications){
        PermissionClass contextPermClass = PermissionClass.CONTEXT;
        Set<AbstractClassification> authorizedClassifications = new HashSet<>();
        Pair<PermissionType, PermissionDTO> upperClassifPerm = null;
        Pair<PermissionType, PermissionDTO> lowerClassifPerm = null;
        // filter authorized classifs and check constraints
        for (ContextKey classif : classifications) {
            Optional<AbstractClassification> optionalClassif = classificationRepository.findById(classif.getKeyId());
            AbstractClassification classification = optionalClassif.orElse(null);
            log.debug("entering filtering : {}", classification);
            if (classification != null && permissionService.canCreateInCtx(authentication, classif)) {
                log.debug("==> can create = true");
                Pair<PermissionType, PermissionDTO> classifPerms = permissionService.getPermsOfUserInContext(
                    authentication, classif);
                log.debug("==> classifPerms = {}", classifPerms);
                if (upperClassifPerm == null || classifPerms != null
                    && upperClassifPerm.getFirst().getMask() < classifPerms.getFirst().getMask()) {
                    log.debug("==> set upperClassifPerm");
                    upperClassifPerm = classifPerms;
                }
                if (lowerClassifPerm == null || classifPerms != null
                    && lowerClassifPerm.getFirst().getMask() > classifPerms.getFirst().getMask()) {
                    log.debug("==> set lowerClassifPerm");
                    lowerClassifPerm = classifPerms;
                }
                //publishers.add(classification.getPublisher());
                if (classification.getPublisher() != null && classification.getPublisher().getPermissionType() != null) {
                    contextPermClass = classification.getPublisher().getPermissionType();
                }
                if (isValidatedLevelLink(classification)) {
                    log.debug("==> isValidatedLevelLink = true");
                    authorizedClassifications.add(classification);
                }
            }
        }
        if (log.isDebugEnabled()) {
            log.debug("filtered classifs are : {}", authorizedClassifications);
            if (upperClassifPerm != null) {
                log.debug("==> upperClassifPerm = [{}, {}]", upperClassifPerm.getFirst(), upperClassifPerm.getSecond());
            } else {
                log.debug("==> upperClassifPerm is null !");
            }
        }
        if (authorizedClassifications.isEmpty() || upperClassifPerm == null
            || upperClassifPerm.getFirst().getMask() <= PermissionType.LOOKOVER.getMask()) {
            return null;
        }
        return new ClassificationResolution(contextPermClass, authorizedClassifications, upperClassifPerm, lowerClassifPerm);
    }

    private ResponseEntity<?> saveWithoutTargets(
        ContentDTO content,
        boolean isUpdate,
        Authentication authentication,
        Set<ItemClassificationOrder> oldLinkedClassifications,
        ClassificationResolution resolution,
        Set<Subscriber> oldSubscribers
    ) throws URISyntaxException {
        if (isUpdate)
            subscriberRepository.deleteAll(oldSubscribers);
        log.debug("no targets are provided, will save as draft or is a Static redactor !");
        // we can save the item as DRAFT if there is at least a validated item or we can save
        if (ItemStatus.DRAFT.equals(content.getItem().getStatus())
            || WritingMode.STATIC.equals(content.getItem().getRedactor().getWritingMode())) {
            AbstractItem item = content.getItem();
            clearValidation(item);

            // manage static mode without target, published or scheduled state is authorized
            if (WritingMode.STATIC.equals(content.getItem().getRedactor().getWritingMode())
                && (ItemStatus.PUBLISHED.equals(item.getStatus()) || ItemStatus.SCHEDULED.equals(item
                .getStatus()))) {
                // lower rights in all classifications will applied for validation
                if (resolution.lowerClassifPerm().getFirst().getMask() > PermissionType.CONTRIBUTOR.getMask()) {
                    if (item.getStartDate().isAfter(LocalDateTime.now())) {
                        item.setStatus(ItemStatus.SCHEDULED);
                    }
                    item.setValidatedBy(SecurityUtils.getCurrentUser());
                    item.setValidatedDate(Instant.now());
                } else {
                    item.setStatus(ItemStatus.PENDING);
                }
            } else {
                item.setStatus(ItemStatus.DRAFT);
            }

            item = mergeIfUpdate(item, isUpdate);
            if (item == null) {
                return new ResponseEntity<>(HttpStatus.NOT_FOUND);
            }
            item = itemRepository.save(item);
            updateLinkedFilesToItem(item, content.getLinkedFiles());
            updateLinkedClassifications(item, oldLinkedClassifications, resolution.authorizedClassifications());

            return buildSaveResponse(item, isUpdate, authentication);
        }
        return ResponseEntity.badRequest()
            .header("Failure", "When a new content isn't complete it must be saved as a Draft").build();
    }

    private Set<SubscriberFormDTO> resolveAuthorizedSubscribers(ContentDTO content, ClassificationResolution resolution){
        // check if targeted subjects are authorized
        // in case of publishing in other way than in a context with rights
        // TODO filtering of authorized ctx and on filter entity group/ldap permission
        // TODO also check if passed argument was in contained last userSearch
        Set<SubscriberFormDTO> authorizedSubscribers = new HashSet<>();
        log.debug("Type of Contexts of publishment {} and userPerms applied {}", resolution.contextPermClass(),
            resolution.lowerClassifPerm().getSecond());
        if (PermissionClass.CONTEXT_WITH_SUBJECTS.equals(resolution.contextPermClass())) {
            // case of defining targets on items (with on level of classification only)
            PermOnCtxDTO permObj = (PermOnCtxDTO) resolution.lowerClassifPerm().getSecond();
            // permObj could be null only when user is ADMIN
            if (permObj == null) {
                authorizedSubscribers.addAll(content.getTargets());
            } else if (resolution.lowerClassifPerm().getSecond() instanceof PermOnClassifWSubjDTO
                && ((PermOnClassifWSubjDTO) permObj).getAuthorizedSubjects() != null
                && !((PermOnClassifWSubjDTO) permObj).getAuthorizedSubjects().isEmpty()) {
                authorizedSubscribers.addAll(filterSubcribers(Sets.newHashSet(content.getTargets()),
                    ((PermOnClassifWSubjDTO) permObj).getAuthorizedSubjects()));
            } else if (ContextType.ORGANIZATION.equals(permObj.getContext().getKeyType())) {
                // case of perms are herited from ORGANIZATIONS
                authorizedSubscribers.addAll(filterSubcribersOnDefault(Sets.newHashSet(content.getTargets()),
                    permObj.getContext()));
            }

            log.debug("Authorized targets are {}", authorizedSubscribers);
            if (authorizedSubscribers.isEmpty()) {
                return null;
            }

        } else if (PermissionClass.CONTEXT.equals(resolution.contextPermClass())) {
            authorizedSubscribers.addAll(content.getTargets());
        } else {
            throw new IllegalStateException(String.format("Permission Type %s is not managed",
                resolution.lowerClassifPerm().getSecond()));
        }

        return authorizedSubscribers;
    }

    private ResponseEntity<?> saveWithTargets(
        ContentDTO content,
        boolean isUpdate,
        Authentication authentication,
        Set<ItemClassificationOrder> oldLinkedClassifications,
        ClassificationResolution resolution,
        Set<SubscriberFormDTO> authorizedSubscribers,
        Set<Subscriber> oldSubscribers) throws URISyntaxException {
        AbstractItem item = content.getItem();
        // check about validation if can be done by the user
        if (ItemStatus.PUBLISHED.equals(item.getStatus()) || ItemStatus.SCHEDULED.equals(item.getStatus())) {
            // lower rights in all classifications will applied for validation
            if (resolution.lowerClassifPerm().getFirst().getMask() > PermissionType.CONTRIBUTOR.getMask()) {
                if (item.getStartDate().isAfter(LocalDateTime.now())) {
                    item.setStatus(ItemStatus.SCHEDULED);
                }
                item.setValidatedBy(SecurityUtils.getCurrentUser());
                item.setValidatedDate(Instant.now());
            } else {
                item.setStatus(ItemStatus.PENDING);
                clearValidation(item);
            }
        } else {
            item.setStatus(ItemStatus.DRAFT);
            clearValidation(item);
        }
        item = mergeIfUpdate(item, isUpdate);
        if (item == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
        log.debug("Will save item {}", item);
        item = itemRepository.save(item);
        updateLinkedFilesToItem(item, content.getLinkedFiles());
        updateLinkedClassifications(item, oldLinkedClassifications, resolution.authorizedClassifications());

        // now we save all subscribers if there is
        if (!authorizedSubscribers.isEmpty()) {
            Set<Subscriber> persistSubscribers = convert(authorizedSubscribers, item.getContextKey());
            if (oldSubscribers != null && !oldSubscribers.isEmpty()) {
                Set<Subscriber> oldSubsToRemoves = new HashSet<>();
                for (Subscriber sub : oldSubscribers) {
                    if (persistSubscribers.contains(sub)) {
                        persistSubscribers.remove(sub);
                    } else {
                        oldSubsToRemoves.add(sub);
                    }
                }
                subscriberRepository.deleteAll(oldSubsToRemoves);
            }
            log.debug("Will save associated targets :{}", authorizedSubscribers);
            subscriberRepository.saveAll(persistSubscribers);
        }

        return buildSaveResponse(item, isUpdate, authentication);
    }


    private void normalizePublicationStart(final AbstractItem item, final Iterable<AbstractClassification> classifications) {
        if (item.getStartDate() != null && hasRightToDisconnectEnabledPublisher(classifications)) {
            normalizeStartDateAndShiftEnd(item);
        }
    }

    // Shifts endDate by the same delta as startDate, preserving duration and the startDate < endDate invariant.
    private void normalizeStartDateAndShiftEnd(final AbstractItem item) {
        LocalDateTime originalStart = item.getStartDate();
        LocalDateTime normalizedStart = rightToDisconnectService.normalize(originalStart, item.getOrganization());
        if (item.getEndDate() != null) {
            item.setEndDate(item.getEndDate().plus(Duration.between(originalStart, normalizedStart)));
        }
        item.setStartDate(normalizedStart);
    }

    private Set<AbstractClassification> getClassifications(final AbstractItem item) {
        Set<AbstractClassification> classifications = new HashSet<>();
        for (ItemClassificationOrder itemClassificationOrder : itemClassificationOrderRepository.findAll(
            ItemPredicates.itemsClassOfItem(item.getId()))) {
            classifications.add(itemClassificationOrder.getId().getAbstractClassification());
        }
        return classifications;
    }

    private boolean hasRightToDisconnectEnabledPublisher(final Iterable<AbstractClassification> classifications) {
        for (AbstractClassification classification : classifications) {
            Publisher publisher = classification.getPublisher();
            if (publisher != null && publisher.isRightToDisconnectEnabled()) {
                return true;
            }
        }
        return false;
    }

    private boolean isValidatedLevelLink(final AbstractClassification classification) {
		int nbLevel = classification.getPublisher().getContext().getRedactor().getNbLevelsOfClassification();
		boolean validCategory = nbLevel == 1 && classification instanceof Category;
		boolean validFeed = nbLevel == 2 && classification instanceof AbstractFeed;
		return validCategory || validFeed;
	}

	public ResponseEntity<?> setEnclosureItem(final String enclosure, @NotNull final AbstractItem item) {
		if (permissionService.canEditCtx(SecurityContextHolder.getContext().getAuthentication(), item.getContextKey())) {
			item.setEnclosure(enclosure);
			if (item instanceof Flash && item.getEnclosure() == null) {
				item.setStatus(ItemStatus.DRAFT);
			}
			itemRepository.save(item);
			return ResponseEntity.ok(new ValueResource(item.getStatus()));
		}
		return new ResponseEntity<>(HttpStatus.FORBIDDEN);
	}

	private Set<Subscriber> convert(@NotNull final Set<SubscriberFormDTO> dtos, @NotNull final ContextKey ctx) {
		Set<Subscriber> models = Sets.newHashSet();
		for (SubscriberFormDTO dto : dtos) {
			if (dto.getSubject() != null) {
				models.add(new Subscriber(subjectDTOConverter.convertToModelKey(dto.getSubject()), ctx, dto
						.getSubscribeType()));
			} else if (dto.getExtendedSubject() != null) {
				models.add(new Subscriber(subjectKeyExtendedConverter.convertToModelKey(dto.getExtendedSubject()), ctx,
						dto.getSubscribeType()));
			}
		}
		return models;
	}

	private Set<SubscriberFormDTO> filterSubcribers(final Set<SubscriberFormDTO> targets,
			final Set<SubjectKeyDTO> authorizedSubjects) {
		Set<SubscriberFormDTO> filteredSubjects = Sets.newHashSet();
		Set<String> authorizedGroups = Sets.newHashSet();
		Set<String> authorizedUsers = Sets.newHashSet();
		for (SubjectKeyDTO subjectKeyDTO : authorizedSubjects) {
			switch (subjectKeyDTO.getKeyType()) {
			case GROUP:
				authorizedGroups.add(subjectKeyDTO.getKeyId());
				break;
			case PERSON:
				authorizedUsers.add(subjectKeyDTO.getKeyId());
				break;
			default:
				throw new IllegalArgumentException("SubjectType '" + subjectKeyDTO.getKeyType() + "' not managed !");
			}
		}
		for (SubscriberFormDTO toTest : targets) {
			if (authorizedSubjects.contains(toTest.getSubject().getModelId())) {
				// subjectkey are equals
				filteredSubjects.add(toTest);
			} else {
				// subjectkey are equals so find with "sub queries"
				switch (toTest.getSubject().getModelId().getKeyType()) {
				case GROUP:
					if (externalGroupDao.isGroupMemberOfAtLeastOneGroup(toTest.getSubject().getModelId().getKeyId(),
							authorizedGroups)) {
						filteredSubjects.add(toTest);
					}
					break;
				case PERSON:
					if (externalGroupDao.isUserMemberOfAtLeastOneGroup(toTest.getSubject().getModelId().getKeyId(),
							authorizedGroups)) {
						filteredSubjects.add(toTest);
					}
					break;
				default:
					throw new IllegalArgumentException("SubjectType '" + toTest.getSubject().getModelId().getKeyType()
							+ "' not managed !");
				}
			}
		}
		log.debug("filterSubcribers returned {}, \n comparing to entry {}", filteredSubjects, targets);

		return filteredSubjects;
	}

	private Set<SubscriberFormDTO> filterSubcribersOnDefault(final Set<SubscriberFormDTO> targets,
			final ContextKeyDTO ctx) {
		Assert.isTrue(ContextType.ORGANIZATION.equals(ctx.getKeyType()), "ContextType should be Organization");
		Set<SubscriberFormDTO> filteredSubjects = Sets.newHashSet();
		Optional<Filter> optionalFilterGroup = filterRepository.findOne(FilterPredicates.ofTypeOfOrganization(ctx.getKeyId(),
				FilterType.GROUP));
		Filter filterGroup = optionalFilterGroup.orElse(null);
		Optional<Filter> optionalFilterUser = filterRepository.findOne(FilterPredicates.ofTypeOfOrganization(ctx.getKeyId(),
				FilterType.LDAP));
		Filter filterUser = optionalFilterUser.orElse(null);
		for (SubscriberFormDTO subscriberFormDTO : targets) {
			switch (subscriberFormDTO.getSubject().getModelId().getKeyType()) {
			case GROUP:
				if (filterGroup != null
						&& externalGroupDao.isGroupMemberOfGroupFilter(filterGroup.getPattern(), subscriberFormDTO
								.getSubject().getModelId().getKeyId())) {
					filteredSubjects.add(subscriberFormDTO);
				}
				break;
			case PERSON:
				if (filterUser != null
						&& externalUserDao.isUserFoundWithFilter(filterUser.getPattern(), subscriberFormDTO
								.getSubject().getModelId().getKeyId())) {
					filteredSubjects.add(subscriberFormDTO);
				}
				break;
			default:
				throw new IllegalArgumentException("SubjectType '"
						+ subscriberFormDTO.getSubject().getModelId().getKeyType() + "' not managed !");
			}
		}

		log.debug("filterSubcribersOnDefault returned {}, \n comparing to entry {}", filteredSubjects, targets);

		return filteredSubjects;
	}

	private void updateLinkedFilesToItem(final AbstractItem item, final Set<LinkedFileItemDTO> filesLinked) {
		Assert.notNull(item.getId(), "Item id is null");
		final Set<LinkedFileItemDTO> requestedFiles = filesLinked == null ? Collections.emptySet() : filesLinked;
		Set<LinkedFileItem> old = Sets.newHashSet(linkedFileItemRepository.findByAbstractItemId(item.getId()));
		Set<LinkedFileItem> oldToRemove = Sets.newHashSet();
		Set<String> filesPath = Sets.newHashSet();
		for (LinkedFileItem oldFile : old) {
			final String fileUri = oldFile.getUri();
			filesPath.add(fileUri);
			boolean found = false;
			for (LinkedFileItemDTO fileLinked : requestedFiles) {
				if (fileLinked.getUri().equals(fileUri)) {
					found = true;
					break;
				}
			}
			if (!found)
				oldToRemove.add(oldFile);
		}
		if (!requestedFiles.isEmpty()) {
			Set<LinkedFileItem> linkedFileItems = Sets.newLinkedHashSet();
			for (LinkedFileItemDTO fileLinked : requestedFiles) {
				if (!filesPath.contains(fileLinked.getUri())) {
					linkedFileItems.add(new LinkedFileItem(fileLinked.getUri(), fileLinked.getFilename(), item,
							fileLinked.isInBody(), fileLinked.getContentType()));
				}
			}
			linkedFileItemRepository.saveAll(linkedFileItems);
		}

		if (!oldToRemove.isEmpty()) {
			linkedFileItemRepository.deleteAll(oldToRemove);
		}

	}

	public ResponseEntity<?> removeLinkedFileToItem(final AbstractItem item, final String fileUri) {
		if (item.getId() != null && fileUri != null && !fileUri.isEmpty()) {
			log.debug("Try to remove Linked File {} on Item {}", fileUri, item);
			Set<LinkedFileItem> linkedFileItems = Sets.newHashSet(linkedFileItemRepository.findByAbstractItemId(item
					.getId()));
			LinkedFileItem foundfile = null;
			for (LinkedFileItem oldFile : linkedFileItems) {
				if (oldFile.getUri().equals(fileUri)) {
					foundfile = oldFile;
					linkedFileItemRepository.delete(foundfile);
					break;
				}
			}

			if (foundfile != null) {
				log.debug("Linked File found");
				linkedFileItems.remove(foundfile);
				if (item instanceof Attachment && linkedFileItems.isEmpty()) {
					log.debug("the item has no more Linked File, so we set the item state to DRAFT");
					item.setStatus(ItemStatus.DRAFT);
					itemRepository.save(item);
				}
				return ResponseEntity.ok(new ValueResource(item.getStatus()));
			} else {
				log.warn("The file {} wasn't found or isn't linked to the item specified {}", fileUri, item);
			}
		}
		return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
	}

	/*private boolean isCompatiblePublishersContext(final Set<Publisher> publishers) {
	    if (publishers == null || publishers.isEmpty()) return false;
	    if (publishers.size() == 1) return true;
	    Publisher presPub = null;
	    PermissionClass permsCompatibility = null;
	    for (Publisher publisher: publishers) {
	        if (presPub == null) {
	            presPub = publisher;
	            permsCompatibility = publisher.getPermissionType();
	        } else {
	            if (!permsCompatibility.equals(publisher.getPermissionType())) return false;
	        }
	    }
	    return true;
	}*/

	public void deleteContent(Long id) {
		Optional<AbstractItem> optionalAbstractItem = itemRepository.findById(id);
        optionalAbstractItem.ifPresent(item -> fileService.deleteInternalResource(item.getEnclosure()));
        final Iterable<Subscriber> subscribersToDel = subscriberRepository.findAll(SubscriberPredicates
				.onCtx(new ContextKey(id, ContextType.ITEM)));
		subscriberRepository.deleteAll(subscribersToDel);
		final Iterable<ItemClassificationOrder> classificationsLinksToDel = itemClassificationOrderRepository
				.findAll(ItemPredicates.itemsClassOfItem(id));
		itemClassificationOrderRepository.deleteAll(classificationsLinksToDel);
		final Iterable<LinkedFileItem> filesToDelete = linkedFileItemRepository.findByAbstractItemId(id);
		linkedFileItemRepository.deleteAll(filesToDelete);
        final Iterable<ReadingIndicator> readingIndicatorsToDelete = this.readingIndincatorRepository.findAll(ReadingIndicatorPredicates.readingIndicationOfItem(id));
        readingIndincatorRepository.deleteAll(readingIndicatorsToDelete);
		for (LinkedFileItem lFile : filesToDelete) {
			fileService.deletePrivateResource(lFile.getUri());
		}
		itemRepository.deleteById(id);
	}

	@Scheduled(cron = "1 0 0 * * ?")
	//@Scheduled(cron = "1 0/2 * * * ?")
    @SchedulerLock(name = "ContentService_archivePublishedContents",
        lockAtLeastFor = "PT1M", lockAtMostFor = "PT5M")
	public void archivePublishedContents() {
		log.warn("################### Launch scheduled task archivePublishedContents to change state of items !");
		Integer nbUpdates = itemRepository.archiveExpiredPublished();
		log.info("scheduled task changed state to ARCHIVED of {} items !", nbUpdates);
	}

	@Scheduled(cron = "0 0 * * * ?")
    @SchedulerLock(name = "ContentService_publishScheduledContents",
        lockAtLeastFor = "PT1M", lockAtMostFor = "PT5M")
	public void publishScheduledContents() {
		log.warn("################### Launch scheduled task publishScheduledContents to change state of items !");
		int nbUpdates = 0;
		for (AbstractItem item : itemRepository.findAll(ItemPredicates.OwnedItemsOfStatus(null, ItemStatus.SCHEDULED.getId(), null))) {
			Set<AbstractClassification> classifications = getClassifications(item);
			if (hasRightToDisconnectEnabledPublisher(classifications)) {
				normalizeStartDateAndShiftEnd(item);
				if (!rightToDisconnectService.isDue(item.getStartDate(), item.getOrganization())) {
					itemRepository.save(item);
					continue;
				}
			} else if (item.getStartDate().isAfter(LocalDateTime.now())) {
				continue;
			}
			item.setStatus(ItemStatus.PUBLISHED);
			itemRepository.save(item);
			nbUpdates++;
		}
		log.info("scheduled task changed state to PUBLISHED of {} items !", nbUpdates);
	}

	/**
	 * Once time per week we purge useless items
	 */
	@Scheduled(cron = "1 20 0 1 * ?")
    @SchedulerLock(name = "ContentService_publishScheduledContents",
        lockAtLeastFor = "PT1M", lockAtMostFor = "PT5M")
	public void removeOldContents() {
		log.warn("################### Launch scheduled task removeOldContents to remove items !");
		List<AbstractItem> items = Lists.newArrayList(itemRepository.findAll(ItemPredicates.ItemsToRemove()));
		for (AbstractItem item : items) {
			deleteContent(item.getId());
		}
	}
}
