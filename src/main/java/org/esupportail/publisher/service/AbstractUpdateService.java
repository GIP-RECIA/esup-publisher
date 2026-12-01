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

import java.io.Serializable;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shared skeleton for the PUT /xxx update() methods: load, merge, save.
 *
 * @param <ID> entity id type
 * @param <E> entity type
 */
public abstract class AbstractUpdateService<ID extends Serializable, E> {

	protected abstract JpaRepository<E, ID> getRepository();

	// Must not touch id or audit fields.
	protected abstract void applyUpdate(E target, E source);

	@Transactional
	public Optional<E> update(final ID id, final E source) {
		return getRepository().findById(id).map(target -> {
			applyUpdate(target, source);
			// explicit merge, not just dirty-checking: cascade=ALL associations need it to avoid a "detached entity passed to persist" error
			return getRepository().save(target);
		});
	}

}
