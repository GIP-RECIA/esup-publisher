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

/**
 * The school holiday calendar API could not be reached at all (network error, timeout, host down).
 */
public class CalendarApiUnreachableException extends CalendarApiException {

    private static final long serialVersionUID = 1L;

    public CalendarApiUnreachableException(final URI calendarApiUri, final Throwable cause) {
        super(calendarApiUri, "Unable to reach the school holiday calendar API at " + calendarApiUri, cause);
    }
}
