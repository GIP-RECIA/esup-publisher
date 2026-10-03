package org.esupportail.publisher.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.esupportail.publisher.domain.Organization;
import org.esupportail.publisher.domain.enums.SchoolHolidayZone;
import org.junit.jupiter.api.Test;

class RightToDisconnectServiceTest {

    @Test
    void normalizeKeepsPermittedWholeHourInOrganizationTimezone() {
        SchoolHolidayCalendarService calendar = mock(SchoolHolidayCalendarService.class);
        RightToDisconnectService service = service(calendar, "2026-10-19T03:00:00Z");

        assertEquals(LocalDateTime.of(2026, 10, 19, 7, 0), service.normalize(LocalDateTime.of(2026, 10, 19, 7, 0), organization(SchoolHolidayZone.REUNION)));
    }

    @Test
    void normalizeMovesInvalidHourAndWeekendToMondayMorning() {
        SchoolHolidayCalendarService calendar = mock(SchoolHolidayCalendarService.class);
        RightToDisconnectService service = service(calendar, "2026-10-16T18:00:00Z");

        assertEquals(LocalDateTime.of(2026, 10, 19, 7, 0), service.normalize(LocalDateTime.of(2026, 10, 16, 20, 0), organization(SchoolHolidayZone.ORLEANS_TOURS)));
    }

    @Test
    void normalizeMovesPastStartToNextWholeHour() {
        SchoolHolidayCalendarService calendar = mock(SchoolHolidayCalendarService.class);
        RightToDisconnectService service = service(calendar, "2026-10-19T08:30:00Z");

        assertEquals(LocalDateTime.of(2026, 10, 19, 11, 0), service.normalize(LocalDateTime.of(2026, 10, 19, 8, 0), organization(SchoolHolidayZone.ORLEANS_TOURS)));
    }

    @Test
    void normalizeSkipsSchoolHolidaysAndRoundsToNextWholeHour() {
        SchoolHolidayCalendarService calendar = mock(SchoolHolidayCalendarService.class);
        when(calendar.isSchoolHoliday(LocalDate.of(2026, 10, 19), SchoolHolidayZone.ORLEANS_TOURS)).thenReturn(true);
        RightToDisconnectService service = service(calendar, "2026-10-19T06:00:00Z");

        assertEquals(LocalDateTime.of(2026, 10, 20, 7, 0), service.normalize(LocalDateTime.of(2026, 10, 19, 7, 30), organization(SchoolHolidayZone.ORLEANS_TOURS)));
    }

    private RightToDisconnectService service(final SchoolHolidayCalendarService calendar, final String now) {
        return new RightToDisconnectService(calendar, Clock.fixed(Instant.parse(now), ZoneOffset.UTC));
    }

    private Organization organization(final SchoolHolidayZone zone) {
        Organization organization = new Organization();
        organization.setSchoolHolidayZone(zone);
        return organization;
    }
}
