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

import java.io.IOException;
import java.net.URI;

import lombok.Getter;

/**
 * Common parent for the school holiday calendar API failure modes, so callers can tell
 * a transient outage apart from an unexpected response shape instead of a generic IOException.
 */
@Getter
public abstract class CalendarApiException extends IOException {

    private static final long serialVersionUID = 1L;

    private final URI calendarApiUri;

    protected CalendarApiException(final URI calendarApiUri, final String message) {
        super(message);
        this.calendarApiUri = calendarApiUri;
    }

    protected CalendarApiException(final URI calendarApiUri, final String message, final Throwable cause) {
        super(message, cause);
        this.calendarApiUri = calendarApiUri;
    }
}
