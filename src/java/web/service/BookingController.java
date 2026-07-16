package web.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import web.model.dao.BookingDAO;
import web.model.dto.BookingDTO;
import web.model.dto.UserDTO;

import java.time.LocalDate;

/**
 * 일정 등록 / 삭제 매핑
 */
@Controller
public class BookingController {

    private final BookingDAO bookingDAO;

    public BookingController(BookingDAO bookingDAO) {
        this.bookingDAO = bookingDAO;
    }

    /** 일정 등록 (SAVE 버튼 - 새 일정) */
    @PostMapping("/booking")
    public String book(@RequestParam String category, @RequestParam String bookDate,
                        @RequestParam String timeSlot, @RequestParam String title,
                        @RequestParam(required = false, defaultValue = "") String content,
                        HttpSession session) {
        try {
            UserDTO loginUser = (UserDTO) session.getAttribute("loginUser");
            if (loginUser == null) {
                System.out.printf("[BookingController] 비로그인 접근 -> /login 이동%n");
                return "redirect:/login";
            }

            System.out.printf("[BookingController] 일정 등록 요청 : category=%s, date=%s, slot=%s, title=%s%n",
                    category, bookDate, timeSlot, title);

            if (bookDate == null || bookDate.isEmpty() || timeSlot == null || timeSlot.isEmpty()
                    || title == null || title.trim().isEmpty()) {
                System.out.printf("[BookingController] 일정 등록 실패 : 날짜/시간/제목 미입력%n");
                return "redirect:/calendar?error=empty";
            }

            // 날짜가 지난 일정도 등록 가능하도록 과거 날짜 제한 없음
            LocalDate date = LocalDate.parse(bookDate);

            // 중복 예약 체크 (같은 날짜 + 같은 시간)
            if (bookingDAO.existsBooking(loginUser.getUserId(), date, timeSlot)) {
                System.out.printf("[BookingController] 일정 등록 실패 : 이미 같은 시간에 일정 존재%n");
                return "redirect:/calendar?error=dup";
            }

            BookingDTO booking = new BookingDTO();
            booking.setUserId(loginUser.getUserId());
            booking.setCategory(category);
            booking.setBookDate(date);
            booking.setTimeSlot(timeSlot);
            booking.setTitle(title.trim());
            booking.setContent(content);

            boolean result = bookingDAO.insertBooking(booking);

            if (result) {
                System.out.printf("[BookingController] 일정 등록 성공 : %s%n", booking);
                return "redirect:/calendar?booked=1";
            } else {
                System.out.printf("[BookingController] 일정 등록 실패 : DB 저장 오류%n");
                return "redirect:/calendar?error=db";
            }
        } catch (Exception e) {
            System.out.println("[BookingController] book() Exception 발생 : " + e);
            e.printStackTrace();
            return "redirect:/calendar?error=db";
        }
    }

    /** 일정 수정 (기존 일정 SAVE) : 지난 날짜의 일정도 수정 가능 */
    @PostMapping("/booking/update")
    public String update(@RequestParam int bookingId, @RequestParam String category,
                          @RequestParam String bookDate, @RequestParam String timeSlot,
                          @RequestParam String title,
                          @RequestParam(required = false, defaultValue = "") String content,
                          HttpSession session) {
        try {
            UserDTO loginUser = (UserDTO) session.getAttribute("loginUser");
            if (loginUser == null) {
                System.out.printf("[BookingController] 비로그인 접근 -> /login 이동%n");
                return "redirect:/login";
            }

            System.out.printf("[BookingController] 일정 수정 요청 : bookingId=%d, category=%s, date=%s, slot=%s, title=%s%n",
                    bookingId, category, bookDate, timeSlot, title);

            if (bookDate == null || bookDate.isEmpty() || timeSlot == null || timeSlot.isEmpty()
                    || title == null || title.trim().isEmpty()) {
                System.out.printf("[BookingController] 일정 수정 실패 : 날짜/시간/제목 미입력%n");
                return "redirect:/calendar?error=empty";
            }

            LocalDate date = LocalDate.parse(bookDate);

            // 중복 예약 체크 (자기 자신은 제외하고 같은 날짜 + 같은 시간 확인)
            if (bookingDAO.existsBookingExceptSelf(loginUser.getUserId(), date, timeSlot, bookingId)) {
                System.out.printf("[BookingController] 일정 수정 실패 : 이미 같은 시간에 다른 일정 존재%n");
                return "redirect:/calendar?error=dup";
            }

            BookingDTO booking = new BookingDTO();
            booking.setBookingId(bookingId);
            booking.setUserId(loginUser.getUserId());
            booking.setCategory(category);
            booking.setBookDate(date);
            booking.setTimeSlot(timeSlot);
            booking.setTitle(title.trim());
            booking.setContent(content);

            boolean result = bookingDAO.updateBooking(booking);

            if (result) {
                System.out.printf("[BookingController] 일정 수정 성공 : %s%n", booking);
                return "redirect:/calendar?updated=1";
            } else {
                System.out.printf("[BookingController] 일정 수정 실패 : DB 저장 오류%n");
                return "redirect:/calendar?error=db";
            }
        } catch (Exception e) {
            System.out.println("[BookingController] update() Exception 발생 : " + e);
            e.printStackTrace();
            return "redirect:/calendar?error=db";
        }
    }

    /** 일정 삭제 */
    @PostMapping("/booking/delete")
    public String delete(@RequestParam int bookingId, HttpSession session) {
        try {
            UserDTO loginUser = (UserDTO) session.getAttribute("loginUser");
            if (loginUser == null) {
                System.out.printf("[BookingController] 비로그인 접근 -> /login 이동%n");
                return "redirect:/login";
            }

            System.out.printf("[BookingController] 일정 삭제 요청 : bookingId=%d, userId=%d%n",
                    bookingId, loginUser.getUserId());

            boolean deleted = bookingDAO.deleteBooking(bookingId, loginUser.getUserId());

            System.out.printf("[BookingController] 일정 삭제 결과 : %b%n", deleted);
            return "redirect:/calendar";
        } catch (Exception e) {
            System.out.println("[BookingController] delete() Exception 발생 : " + e);
            e.printStackTrace();
            return "redirect:/calendar?error=db";
        }
    }
}
