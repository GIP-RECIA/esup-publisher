package org.esupportail.publisher.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDateTime;

import org.esupportail.publisher.domain.Organization;
import org.esupportail.publisher.domain.enums.SchoolHolidayZone;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class RightToDisconnectService {

    private final SchoolHolidayCalendarService schoolHolidayCalendarService;
    private final Clock clock;

    @Autowired
    public RightToDisconnectService(final SchoolHolidayCalendarService schoolHolidayCalendarService) {
        this(schoolHolidayCalendarService, Clock.systemUTC());
    }

    RightToDisconnectService(final SchoolHolidayCalendarService schoolHolidayCalendarService, final Clock clock) {
        this.schoolHolidayCalendarService = schoolHolidayCalendarService;
        this.clock = clock;
    }

    public LocalDateTime normalize(final LocalDateTime startDate, final Organization organization) {
        SchoolHolidayZone zone = organization.getSchoolHolidayZone();
        LocalDateTime now = LocalDateTime.now(clock.withZone(zone.getTimeZone()));
        LocalDateTime candidate = startDate.isBefore(now) ? now : startDate;
        if (candidate.getMinute() != 0 || candidate.getSecond() != 0 || candidate.getNano() != 0) {
            candidate = candidate.plusHours(1).withMinute(0).withSecond(0).withNano(0);
        }
        while (!isPermitted(candidate, zone)) {
            candidate = candidate.plusHours(1).withMinute(0).withSecond(0).withNano(0);
        }
        return candidate;
    }

    public boolean isDue(final LocalDateTime startDate, final Organization organization) {
        LocalDateTime now = LocalDateTime.now(clock.withZone(organization.getSchoolHolidayZone().getTimeZone()));
        return !startDate.isAfter(now);
    }

    private boolean isPermitted(final LocalDateTime dateTime, final SchoolHolidayZone zone) {
        DayOfWeek day = dateTime.getDayOfWeek();
        return day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY
            && dateTime.getHour() >= 7 && dateTime.getHour() <= 19
            && !schoolHolidayCalendarService.isSchoolHoliday(dateTime.toLocalDate(), zone);
    }
}
