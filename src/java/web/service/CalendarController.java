package web.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import web.model.dao.BookingDAO;
import web.model.dto.BookingDTO;
import web.model.dto.UserDTO;

import java.util.List;

/**
 * 캘린더(메인) 화면 매핑
 */
@Controller
public class CalendarController {

    private final BookingDAO bookingDAO;

    public CalendarController(BookingDAO bookingDAO) {
        this.bookingDAO = bookingDAO;
    }

    @GetMapping("/calendar")
    public String calendar(@RequestParam(required = false) String error,
                            @RequestParam(required = false) String booked,
                            @RequestParam(required = false) String updated,
                            @RequestParam(required = false) String imported,
                            HttpSession session, Model model) {
        try {
            // 로그인 체크 : 로그인 안 했으면 로그인 화면으로
            UserDTO loginUser = (UserDTO) session.getAttribute("loginUser");
            if (loginUser == null) {
                System.out.printf("[CalendarController] 비로그인 접근 -> /login 이동%n");
                return "redirect:/login";
            }

            System.out.printf("[CalendarController] calendar() 실행 : userId=%d, name=%s%n",
                    loginUser.getUserId(), loginUser.getName());

            // 내 일정 전체 조회 후 화면으로 전달 (Thymeleaf JS 인라인으로 JSON 변환됨)
            List<BookingDTO> bookingList = bookingDAO.getBookingsByUser(loginUser.getUserId());

            model.addAttribute("bookingList", bookingList);
            model.addAttribute("userName", loginUser.getName());
            model.addAttribute("profileImage", loginUser.getProfileImage());
            model.addAttribute("msg", buildMessage(error, booked, updated, imported));

            System.out.printf("[CalendarController] 일정 %d건 조회 완료 -> calendar 화면 이동%n", bookingList.size());
            return "calendar";
        } catch (Exception e) {
            System.out.println("[CalendarController] calendar() Exception 발생 : " + e);
            e.printStackTrace();
            return "redirect:/login";
        }
    }

    private String buildMessage(String error, String booked, String updated, String imported) {
        if ("1".equals(booked)) return "일정이 등록되었습니다.";
        if ("1".equals(updated)) return "일정이 수정되었습니다.";
        if (imported != null) return imported + "건의 일정을 가져왔습니다.";
        if ("empty".equals(error)) return "날짜, 시간, 제목을 먼저 입력해 주세요.";
        if ("dup".equals(error)) return "이미 같은 시간에 일정이 있습니다.";
        if ("db".equals(error)) return "처리 중 오류가 발생했습니다. 다시 시도해 주세요.";
        return "";
    }
}
