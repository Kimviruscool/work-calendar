package web.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * booking 테이블과 매핑되는 일정(예약) DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BookingDTO {

    private int bookingId;
    private int userId;
    private String category;     // WORK / PERSONAL
    private LocalDate bookDate;
    private String timeSlot;     // 예: 10:00 - 11:00
    private String title;        // 일정 제목
    private String content;      // 일정 메모 내용
}
