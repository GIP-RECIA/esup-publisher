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

import org.esupportail.publisher.domain.News;
import org.esupportail.publisher.repository.NewsRepository;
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
public class NewsService extends AbstractUpdateService<Long, News> {

	@Inject
	private NewsRepository newsRepository;

	@Override
	protected JpaRepository<News, Long> getRepository() {
		return newsRepository;
	}

	@Override
	protected void applyUpdate(final News target, final News source) {
		target.setTitle(source.getTitle());
		target.setEnclosure(source.getEnclosure());
		target.setStartDate(source.getStartDate());
		target.setEndDate(source.getEndDate());
		target.setValidatedBy(source.getValidatedBy());
		target.setValidatedDate(source.getValidatedDate());
		target.setStatus(source.getStatus());
		target.setSummary(source.getSummary());
		target.setRssAllowed(source.isRssAllowed());
		target.setHighlight(source.isHighlight());
		target.setOrganization(source.getOrganization());
		target.setRedactor(source.getRedactor());
		target.setBody(source.getBody());
	}

}
