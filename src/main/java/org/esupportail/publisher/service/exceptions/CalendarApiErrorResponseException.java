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
package org.esupportail.publisher.service.exceptions;

import java.net.URI;

import lombok.Getter;

/**
 * The school holiday calendar API answered with a non-2xx HTTP status.
 */
@Getter
public class CalendarApiErrorResponseException extends CalendarApiException {

    private static final long serialVersionUID = 1L;

    private final int statusCode;

    public CalendarApiErrorResponseException(final URI calendarApiUri, final int statusCode) {
        super(calendarApiUri, "School holiday calendar API returned status " + statusCode + " for " + calendarApiUri);
        this.statusCode = statusCode;
    }
}
