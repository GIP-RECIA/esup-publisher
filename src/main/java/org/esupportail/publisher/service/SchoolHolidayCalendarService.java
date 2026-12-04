package org.esupportail.publisher.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.zip.GZIPInputStream;

import jakarta.annotation.Nullable;

import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.esupportail.publisher.config.ESUPPublisherProperties;
import org.esupportail.publisher.domain.enums.SchoolHolidayZone;
import org.esupportail.publisher.service.exceptions.CalendarApiErrorResponseException;
import org.esupportail.publisher.service.exceptions.CalendarApiMalformedResponseException;
import org.esupportail.publisher.service.exceptions.CalendarApiUnreachableException;
import org.esupportail.publisher.web.rest.dto.SchoolHolidayPeriodDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
@Slf4j
public class SchoolHolidayCalendarService {

    private final ESUPPublisherProperties properties;
    private final MailService mailService;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    @Autowired
    public SchoolHolidayCalendarService(final ESUPPublisherProperties properties, final MailService mailService) {
        this(properties, mailService, HttpClient.newHttpClient(), new ObjectMapper());
    }

    SchoolHolidayCalendarService(final ESUPPublisherProperties properties, final MailService mailService,
                                 final HttpClient httpClient, final ObjectMapper objectMapper) {
        this.properties = properties;
        this.mailService = mailService;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelayString = "${app.right-to-disconnect.calendar-refresh-interval}")
    @SchedulerLock(name = "SchoolHolidayCalendarService_refresh", lockAtLeastFor = "PT1M", lockAtMostFor = "PT10M")
    public Boolean refresh() {
        try {
            writeCache(downloadCalendar());
            log.info("School holiday calendar cache refreshed");
            return true;
        } catch (CalendarApiUnreachableException | CalendarApiErrorResponseException exception) {
            log.warn("Unable to refresh the school holiday calendar; keeping the current cache: {}", exception.getMessage());
            notifyRefreshFailure(exception);
            return false;
        } catch (Exception exception) {
            log.error("Unable to refresh the school holiday calendar; keeping the current cache", exception);
            notifyRefreshFailure(exception);
            return false;
        }
    }

    private String downloadCalendar() throws IOException, InterruptedException {
        List<String> records = new ArrayList<>();
        int pageSize = properties.getRightToDisconnect().getCalendarPageSize();
        for (int offset = 0;; offset += pageSize) {
            URI pageUri = URI.create(properties.getRightToDisconnect().getCalendarApiUrl() + "?limit=" + pageSize + "&offset=" + offset);
            HttpResponse<byte[]> response;
            try {
                response = httpClient.send(HttpRequest.newBuilder(pageUri).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
            } catch (IOException exception) {
                throw new CalendarApiUnreachableException(pageUri, exception);
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new CalendarApiErrorResponseException(pageUri, response.statusCode());
            }
            String body = decodeBody(response);
            if (!isCalendar(body, pageUri)) {
                throw new CalendarApiMalformedResponseException(pageUri, "response body has no 'results' array");
            }
            JsonNode page = objectMapper.readTree(body).path("results");
            page.forEach(record -> records.add(record.toString()));
            if (page.size() < pageSize) {
                break;
            }
        }
        return "{\"results\":[" + records.stream().collect(Collectors.joining(",")) + "]}";
    }

    public boolean isSchoolHoliday(final LocalDate date, final SchoolHolidayZone zone) {
        JsonNode results = readCalendarResults();
        if (results == null) {
            // A missing cache must not silently permit a restricted publication.
            return true;
        }
        final String apiZone = zone.getLocation();
        final ZoneId localZone = zone.getTimeZone();
        for (JsonNode holiday : results) {
            if (apiZone.equals(holiday.path("location").asString()) && isWithinHoliday(date, holiday, localZone)) {
                return true;
            }
        }
        return false;
    }

    public Map<String, List<SchoolHolidayPeriodDTO>> getCurrentSchoolYearPeriods() {
        Map<String, List<SchoolHolidayPeriodDTO>> periods = new LinkedHashMap<>();
        JsonNode results = readCalendarResults();
        if (results == null) {
            return periods;
        }
        LocalDate today = LocalDate.now();
        LocalDate schoolYearStart = LocalDate.of(today.getYear() - (today.getMonthValue() < 9 ? 1 : 0), 9, 1);
        LocalDate schoolYearEnd = schoolYearStart.plusYears(1);
        for (JsonNode holiday : results) {
            addCurrentSchoolYearPeriod(periods, holiday, schoolYearStart, schoolYearEnd);
        }
        return periods;
    }

    private String decodeBody(final HttpResponse<byte[]> response) throws IOException {
        boolean gzipped = response.headers().firstValue("Content-Encoding")
            .map(encoding -> encoding.equalsIgnoreCase("gzip"))
            .orElse(false);
        try (InputStream rawStream = new ByteArrayInputStream(response.body());
             InputStream decodedStream = gzipped ? new GZIPInputStream(rawStream) : rawStream) {
            return new String(decodedStream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private boolean isCalendar(final String content, final URI pageUri) throws CalendarApiMalformedResponseException {
        try {
            return objectMapper.readTree(content).path("results").isArray();
        } catch (RuntimeException exception) {
            throw new CalendarApiMalformedResponseException(pageUri, "response body is not valid JSON", exception);
        }
    }

    private boolean isWithinHoliday(final LocalDate date, final JsonNode holiday, final ZoneId localZone) {
        try {
            LocalDate start = Instant.parse(holiday.path("start_date").asString()).atZone(localZone).toLocalDate();
            LocalDate end = Instant.parse(holiday.path("end_date").asString()).atZone(localZone).toLocalDate();
            return !date.isBefore(start) && date.isBefore(end);
        } catch (RuntimeException exception) {
            log.warn("Ignoring invalid school holiday record {}", holiday, exception);
            return false;
        }
    }

    private void addCurrentSchoolYearPeriod(final Map<String, List<SchoolHolidayPeriodDTO>> periods,
                                             final JsonNode holiday, final LocalDate schoolYearStart, final LocalDate schoolYearEnd) {
        String zone = holiday.path("location").asString();
        SchoolHolidayZone academy = SchoolHolidayZone.fromLocation(zone);
        if (academy == null) {
            return;
        }
        ZoneId localZone = academy.getTimeZone();
        try {
            LocalDate start = Instant.parse(holiday.path("start_date").asString()).atZone(localZone).toLocalDate();
            LocalDate end = Instant.parse(holiday.path("end_date").asString()).atZone(localZone).toLocalDate();
            if (start.isBefore(schoolYearEnd) && end.isAfter(schoolYearStart)) {
                periods.computeIfAbsent(zone, key -> new ArrayList<>())
                    .add(new SchoolHolidayPeriodDTO(holiday.path("description").asString(), start, end.minusDays(1)));
            }
        } catch (RuntimeException exception) {
            log.warn("Ignoring invalid school holiday record {}", holiday, exception);
        }
    }

    @Nullable
    private JsonNode readCalendarResults() {
        try {
            return objectMapper.readTree(Files.readString(cachePath())).path("results");
        } catch (IOException exception) {
            log.error("Unable to read the school holiday calendar cache", exception);
            return null;
        }
    }

    private void writeCache(final String content) throws IOException {
        Path cache = cachePath();
        Files.createDirectories(cache.getParent());
        Path temporaryFile = Files.createTempFile(cache.getParent(), cache.getFileName().toString(), ".tmp");
        try {
            Files.writeString(temporaryFile, content, StandardCharsets.UTF_8);
            try {
                Files.move(temporaryFile, cache, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporaryFile, cache, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    private Path cachePath() {
        return Path.of(properties.getRightToDisconnect().getCalendarCachePath()).toAbsolutePath();
    }

    private void notifyRefreshFailure(final Exception exception) {
        String recipient = properties.getRightToDisconnect().getErrorNotificationEmail();
        if (recipient == null || recipient.isBlank()) {
            log.warn("No right-to-disconnect error notification recipient is configured");
            return;
        }
        mailService.sendEmail(recipient, "School holiday calendar refresh failed",
            "The school holiday calendar could not be refreshed. The existing local cache remains in use.\n\n" + exception,
            false, false);
    }
}
