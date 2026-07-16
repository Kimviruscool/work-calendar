package web.client;

import net.fortuna.ical4j.data.CalendarBuilder;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.Date;
import net.fortuna.ical4j.model.DateTime;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.property.DtEnd;
import net.fortuna.ical4j.model.property.DtStart;
import org.springframework.stereotype.Component;

import web.model.dto.ImportedEventDTO;

import java.net.URI;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Google 캘린더의 "비공개 주소(iCal 형식)" 를 읽어서 일정 목록으로 변환한다.
 * OAuth 로그인 없이, 사용자가 구글 캘린더 설정에서 복사한 iCal 주소만으로 동작한다.
 */
@Component
public class GoogleCalendarClient {

    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    public List<ImportedEventDTO> fetchEvents(String icalUrl) {
        System.out.printf("[GoogleCalendarClient] fetchEvents() 실행 : url=%s%n", icalUrl);

        List<ImportedEventDTO> result = new ArrayList<>();
        try {
            CalendarBuilder builder = new CalendarBuilder();
            Calendar calendar;
            try (var inputStream = URI.create(icalUrl).toURL().openStream()) {
                calendar = builder.build(inputStream);
            }

            for (Object componentObj : calendar.getComponents(net.fortuna.ical4j.model.Component.VEVENT)) {
                VEvent event = (VEvent) componentObj;
                ImportedEventDTO dto = toDto(event);
                if (dto != null) {
                    result.add(dto);
                }
            }

            System.out.printf("[GoogleCalendarClient] fetchEvents() 결과 : %d건%n", result.size());
        } catch (Exception e) {
            System.out.println("[GoogleCalendarClient] fetchEvents() Exception 발생 : " + e);
            e.printStackTrace();
        }
        return result;
    }

    private ImportedEventDTO toDto(VEvent event) {
        try {
            String title = event.getSummary() != null ? event.getSummary().getValue() : "(제목 없음)";

            DtStart dtStart = event.getStartDate();
            if (dtStart == null) {
                return null;
            }

            Date startDate = dtStart.getDate();
            boolean hasTime = startDate instanceof DateTime;

            ZonedDateTime startZdt = toZonedDateTime(startDate);
            String timeSlot = "종일";

            if (hasTime) {
                String startTime = String.format("%02d:%02d", startZdt.getHour(), startZdt.getMinute());
                String endTime = "23:59";

                DtEnd dtEnd = event.getEndDate();
                if (dtEnd != null && dtEnd.getDate() instanceof DateTime) {
                    ZonedDateTime endZdt = toZonedDateTime(dtEnd.getDate());
                    endTime = String.format("%02d:%02d", endZdt.getHour(), endZdt.getMinute());
                }
                timeSlot = startTime + " - " + endTime;
            }

            return new ImportedEventDTO(title, startZdt.toLocalDate(), timeSlot, "GOOGLE");
        } catch (Exception e) {
            System.out.println("[GoogleCalendarClient] toDto() Exception 발생 : " + e);
            e.printStackTrace();
            return null;
        }
    }

    private ZonedDateTime toZonedDateTime(Date date) {
        Instant instant = Instant.ofEpochMilli(date.getTime());
        return instant.atZone(ZONE);
    }
}
