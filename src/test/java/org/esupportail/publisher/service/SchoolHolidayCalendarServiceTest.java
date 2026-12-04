package org.esupportail.publisher.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import org.esupportail.publisher.config.ESUPPublisherProperties;
import org.esupportail.publisher.domain.enums.SchoolHolidayZone;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.junit.jupiter.MockitoExtension;

import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class SchoolHolidayCalendarServiceTest {

    private static final String CALENDAR = "{\"results\":[{\"location\":\"Orléans-Tours\",\"start_date\":\"2026-10-16T22:00:00+00:00\",\"end_date\":\"2026-11-02T23:00:00+00:00\"}]}";

    @Test
    void refreshWritesValidCalendarAndUsesIt(@TempDir final Path temporaryDirectory) throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        @SuppressWarnings("unchecked")
        HttpResponse<byte[]> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn(CALENDAR.getBytes(StandardCharsets.UTF_8));
        when(response.headers()).thenReturn(HttpHeaders.of(java.util.Map.of(), (name, value) -> true));
        when(httpClient.<byte[]>send(any(), any())).thenReturn(response);

        SchoolHolidayCalendarService service = new SchoolHolidayCalendarService(properties(temporaryDirectory), mock(MailService.class), httpClient, new ObjectMapper());
        service.refresh();

        assertEquals(true, service.isSchoolHoliday(LocalDate.of(2026, 10, 19), SchoolHolidayZone.ORLEANS_TOURS));
        assertEquals(false, service.isSchoolHoliday(LocalDate.of(2026, 11, 3), SchoolHolidayZone.ORLEANS_TOURS));
    }

    @Test
    void refreshFailurePreservesCacheAndSendsNotification(@TempDir final Path temporaryDirectory) throws Exception {
        ESUPPublisherProperties properties = properties(temporaryDirectory);
        properties.getRightToDisconnect().setErrorNotificationEmail("ops@example.org");
        Path cache = Path.of(properties.getRightToDisconnect().getCalendarCachePath());
        Files.writeString(cache, CALENDAR);
        HttpClient httpClient = mock(HttpClient.class);
        when(httpClient.send(any(), any())).thenThrow(new java.io.IOException("API unavailable"));
        MailService mailService = mock(MailService.class);

        SchoolHolidayCalendarService service = new SchoolHolidayCalendarService(properties, mailService, httpClient, new ObjectMapper());
        service.refresh();

        assertEquals(CALENDAR, Files.readString(cache));
        verify(mailService).sendEmail(eq("ops@example.org"), any(), any(), eq(false), eq(false));
    }

    private ESUPPublisherProperties properties(final Path directory) {
        ESUPPublisherProperties properties = new ESUPPublisherProperties();
        properties.getRightToDisconnect().setCalendarApiUrl("https://example.org/calendar");
        properties.getRightToDisconnect().setCalendarCachePath(directory.resolve("school-holidays.json").toString());
        properties.getRightToDisconnect().setCalendarPageSize(100);
        return properties;
    }
}
