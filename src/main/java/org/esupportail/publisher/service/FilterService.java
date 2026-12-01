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

import org.esupportail.publisher.domain.Filter;
import org.esupportail.publisher.repository.FilterRepository;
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
public class FilterService extends AbstractUpdateService<Long, Filter> {

	@Inject
	private FilterRepository filterRepository;

	@Override
	protected JpaRepository<Filter, Long> getRepository() {
		return filterRepository;
	}

	@Override
	protected void applyUpdate(final Filter target, final Filter source) {
		target.setPattern(source.getPattern());
		target.setDescription(source.getDescription());
		target.setType(source.getType());
		target.setOrganization(source.getOrganization());
	}

}
