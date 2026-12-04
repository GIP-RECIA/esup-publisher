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

import java.util.Optional;

import jakarta.inject.Inject;

import org.esupportail.publisher.domain.Publisher;
import org.esupportail.publisher.repository.PublisherRepository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 *
 * @author GIP RECIA - Julien Gribonvald
 *
 */
@Service
@Slf4j
@Transactional
public class PublisherService {

	@Inject
	private PublisherRepository publisherRepository;

	public void doMove(final Publisher publisher, final int newPos) {
		final int curPos = publisherRepository.getDisplayOrderOf(publisher.getId());
		log.debug(
				"Changing displayOrder of Organization id {} from position {} to position {} ",
            publisher.getId(), curPos, newPos);
		if (newPos > curPos) {
            publisherRepository.setLowerDisplayOrderOfRange(publisher.getContext().getOrganization().getId(), curPos, newPos);
		} else if (newPos < curPos) {
            publisherRepository.setUpperDisplayOrderOfRange(publisher.getContext().getOrganization().getId(),newPos, curPos);
		} else
			return;
		Optional<Publisher> optionalPublisher = publisherRepository.findById(publisher.getId());
		Publisher mpublisher = optionalPublisher.orElseThrow();
        mpublisher.setDisplayOrder(newPos);
        publisherRepository.save(mpublisher);

	}

	// a manager role can only update permissionType, defaultDisplayOrder and used; other fields stay admin-only.
	public void updateAsManager(final Publisher source, final Publisher target) {
		target.setPermissionType(source.getPermissionType());
		target.setDefaultDisplayOrder(source.getDefaultDisplayOrder());
		target.setUsed(source.isUsed());
		publisherRepository.save(target);
	}

	public void updateAsAdmin(final Publisher source, Publisher target) {
		doMove(source, source.getDisplayOrder());
		// doMove's clearAutomatically queries detach `target` - reload it before saving.
		target = publisherRepository.findById(source.getId()).orElseThrow();
		target.setContext(source.getContext());
		target.setDisplayName(source.getDisplayName());
		target.setUsed(source.isUsed());
		target.setPermissionType(source.getPermissionType());
		target.setDefaultDisplayOrder(source.getDefaultDisplayOrder());
		target.setDefaultItemsDisplayOrder(source.getDefaultItemsDisplayOrder());
		target.setHasSubPermsManagement(source.isHasSubPermsManagement());
		target.setDoHighlight(source.isDoHighlight());
		target.setRightToDisconnectEnabled(source.isRightToDisconnectEnabled());
		publisherRepository.save(target);
	}

}