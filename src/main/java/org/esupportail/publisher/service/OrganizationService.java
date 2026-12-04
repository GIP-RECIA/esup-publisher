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

import org.esupportail.publisher.domain.Organization;
import org.esupportail.publisher.repository.OrganizationRepository;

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
public class OrganizationService {

	@Inject
	private OrganizationRepository organizationRepository;

	public void doMove(final Long id, final int newPos) {
		final int curPos = organizationRepository.getDisplayOrderOf(id);
		log.debug(
				"Changing displayOrder of Organization id {} from position {} to position {} ",
				id, curPos, newPos);
		if (newPos > curPos) {
			organizationRepository.setLowerDisplayOrderOfRange(curPos, newPos);
		} else if (newPos < curPos) {
			organizationRepository.setUpperDisplayOrderOfRange(newPos, curPos);
		} else
			return;
		Optional<Organization> optionalOrganization = organizationRepository.findById(id);
		Organization organization = optionalOrganization.orElseThrow();
		organization.setDisplayOrder(newPos);
		organizationRepository.save(organization);

	}

	// a manager role can only update displayName and whether notifications are allowed
	public void updateAsManager(final Organization source, final Organization target) {
		target.setDisplayName(source.getDisplayName());
		target.setAllowNotifications(source.isAllowNotifications());
		organizationRepository.save(target);
	}

	public void updateAsAdmin(final Organization source, Organization target) {
		doMove(source.getId(), source.getDisplayOrder());
		// doMove's clearAutomatically queries detach `target` - reload it before saving.
		target = organizationRepository.findById(source.getId()).orElseThrow();
		target.setName(source.getName());
		target.setDisplayName(source.getDisplayName());
		target.setDescription(source.getDescription());
		target.setAllowNotifications(source.isAllowNotifications());
		target.setIdentifiers(source.getIdentifiers());
		target.setSchoolHolidayZone(source.getSchoolHolidayZone());
		organizationRepository.save(target);
	}

}