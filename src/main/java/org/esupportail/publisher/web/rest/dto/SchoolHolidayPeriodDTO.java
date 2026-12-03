package org.esupportail.publisher.web.rest.dto;

import java.time.LocalDate;

public record SchoolHolidayPeriodDTO(String description, LocalDate startDate, LocalDate endDate) {
}
