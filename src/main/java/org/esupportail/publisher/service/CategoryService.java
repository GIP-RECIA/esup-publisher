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

import org.esupportail.publisher.domain.Category;
import org.esupportail.publisher.repository.CategoryRepository;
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
public class CategoryService extends AbstractUpdateService<Long, Category> {

	@Inject
	private CategoryRepository categoryRepository;

	@Override
	protected JpaRepository<Category, Long> getRepository() {
		return categoryRepository;
	}

	@Override
	protected void applyUpdate(final Category target, final Category source) {
		target.setRssAllowed(source.isRssAllowed());
		target.setName(source.getName());
		target.setIconUrl(source.getIconUrl());
		target.setLang(source.getLang());
		target.setTtl(source.getTtl());
		target.setDisplayOrder(source.getDisplayOrder());
		target.setAccessView(source.getAccessView());
		target.setDescription(source.getDescription());
		target.setDefaultDisplayOrder(source.getDefaultDisplayOrder());
		target.setColor(source.getColor());
		target.setHiddenIfEmpty(source.isHiddenIfEmpty());
		target.setPublisher(source.getPublisher());
	}

}
