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
package org.esupportail.publisher.domain;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.JsonTypeName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NonNull;
import lombok.ToString;
import org.esupportail.publisher.domain.enums.ItemStatus;
import org.esupportail.publisher.domain.util.CstPropertiesLength;
import java.time.Instant;
import java.time.LocalDateTime;

/**
 * @author GIP RECIA - Julien Gribonvald 18 juin 2014
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type", visible = true)
@JsonTypeName("RESOURCE")
@Entity
public class Resource extends AbstractItem implements Serializable {

    /** */
    private static final long serialVersionUID = -3486139050908384163L;
    /** This field corresponds to the database column link. */
    @NotNull
    @NonNull
    @Size(min = 5, max = CstPropertiesLength.URL)
    @Column(name = "ressource_url", length = CstPropertiesLength.URL)
    // @Column(nullable=false) can't apply as single table strategy
    private String ressourceUrl;

    /**
     * Empty constructor of Resource.
     */
    public Resource() {
        super();
    }

    /**
     * Constructor of Resource.
     *
     * @param title
     * @param enclosure
     * @param ressourceUrl
     * @param startDate
     * @param endDate
     * @param validatedDate
     * @param validatedBy
     * @param status
     * @param summary
     * @param rssAllowed
     * @param organization
     * @param redactor
     */
    public Resource(final String title, final String enclosure,
                    final String ressourceUrl, final LocalDateTime startDate,
                    final LocalDateTime endDate, final Instant validatedDate,
                    final User validatedBy, final ItemStatus status,
                    final String summary, final Boolean rssAllowed,
                    final Boolean highlight, final Organization organization, final Redactor redactor) {
        super(title, enclosure, startDate, endDate, validatedDate, validatedBy,
            status, summary, rssAllowed, highlight, organization, redactor);
        this.ressourceUrl = ressourceUrl;
    }

}
