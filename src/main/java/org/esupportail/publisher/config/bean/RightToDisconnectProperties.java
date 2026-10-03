package org.esupportail.publisher.config.bean;

import java.time.Duration;

import lombok.Data;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

@Data
@Validated
public class RightToDisconnectProperties {

    @NotBlank
    private String calendarApiUrl;
    private String calendarCachePath;
    private String errorNotificationEmail;
    @Min(1)
    private int calendarPageSize;
    private Duration calendarRefreshInterval = Duration.ofDays(7);

    @Override
    public String toString() {
        return "{\n\"RightToDisconnectProperties\":{"
            + "\n \"calendarApiUrl\":\"" + calendarApiUrl + "\""
            + "\n \"calendarCachePath\":\"" + calendarCachePath + "\""
            + ",\n \"calendarPageSize\":\"" + calendarPageSize + "\""
            + ",\n \"calendarRefreshInterval\":\"" + calendarRefreshInterval + "\""
            + "\n}\n}";
    }
}
