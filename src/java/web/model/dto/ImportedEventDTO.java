package web.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Google/Notion 에서 불러온 뒤 아직 내 캘린더에 저장하지 않은 "가져온 일정" 임시 객체.
 * 세션에 잠깐 담아두고, 사용자가 선택한 것만 booking 테이블에 저장한다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImportedEventDTO implements Serializable {

    private String title;
    private LocalDate date;
    private String timeSlot;   // "HH:MM - HH:MM" 또는 종일 일정이면 "종일"
    private String source;     // GOOGLE / NOTION
}
