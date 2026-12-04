package org.esupportail.publisher.web.rest;

import jakarta.inject.Inject;

import org.esupportail.publisher.security.SecurityConstants;
import org.esupportail.publisher.service.SchoolHolidayCalendarService;
import org.esupportail.publisher.web.rest.dto.SchoolHolidayPeriodDTO;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/right-to-disconnect")
public class SchoolHolidayCalendarResource {

    @Inject
    private SchoolHolidayCalendarService schoolHolidayCalendarService;

    @PostMapping("/school-holidays/refresh")
    @PreAuthorize(SecurityConstants.IS_ROLE_ADMIN)
    public ResponseEntity<Void> refreshSchoolHolidays() {
        return Boolean.TRUE.equals(schoolHolidayCalendarService.refresh())
            ? ResponseEntity.noContent().build()
            : ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
    }

    @org.springframework.web.bind.annotation.GetMapping("/school-holidays")
    @PreAuthorize(SecurityConstants.IS_ROLE_ADMIN)
    public Map<String, List<SchoolHolidayPeriodDTO>> getSchoolHolidays() {
        return schoolHolidayCalendarService.getCurrentSchoolYearPeriods();
    }
}
