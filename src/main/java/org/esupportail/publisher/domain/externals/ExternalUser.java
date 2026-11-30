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
/**
 *
 */
package org.esupportail.publisher.domain.externals;

import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * @author GIP RECIA - Julien Gribonvald 11 juil. 2014
 */
@Data
@Cache(usage = CacheConcurrencyStrategy.NONSTRICT_READ_WRITE)
public class ExternalUser implements IExternalUser {

	private String id;

	private String displayName;

	private String email;

	private Map<String, List<String>> attributes = new HashMap<String, List<String>>();

    public ExternalUser() {
    }

    @Override
	public List<String> getAttribute(final String attr) {
		if (attributes.containsKey(attr))
			return attributes.get(attr);
        else if (attributes.containsKey(attr.toLowerCase()))
            return attributes.get(attr.toLowerCase());
		return null;
	}

}
