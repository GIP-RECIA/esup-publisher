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

import jakarta.inject.Inject;

import org.esupportail.publisher.domain.Redactor;
import org.esupportail.publisher.repository.RedactorRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

/**
 *
 * @author GIP RECIA - Julien Gribonvald
 *
 */
@Service
@Slf4j
public class RedactorService extends AbstractUpdateService<Long, Redactor> {

	@Inject
	private RedactorRepository redactorRepository;

	@Override
	protected JpaRepository<Redactor, Long> getRepository() {
		return redactorRepository;
	}

	@Override
	protected void applyUpdate(final Redactor target, final Redactor source) {
		target.setName(source.getName());
		target.setDisplayName(source.getDisplayName());
		target.setDescription(source.getDescription());
		target.setFormat(source.getFormat());
		target.setWritingMode(source.getWritingMode());
		target.setNbLevelsOfClassification(source.getNbLevelsOfClassification());
		target.setOptionalPublishTime(source.isOptionalPublishTime());
		target.setNbDaysMaxDuration(source.getNbDaysMaxDuration());
	}

}
