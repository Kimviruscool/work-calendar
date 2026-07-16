package web.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import web.client.GoogleCalendarClient;
import web.client.NotionClient;
import web.model.dao.BookingDAO;
import web.model.dao.UserDAO;
import web.model.dto.BookingDTO;
import web.model.dto.ImportedEventDTO;
import web.model.dto.UserDTO;

import java.net.URI;
import java.util.List;

/**
 * Google 캘린더(iCal) / Notion 캘린더에서 일정을 불러와
 * 선택한 것만 내 캘린더(Team/Personal)에 추가하는 화면 매핑
 */
@Controller
@RequestMapping("/import")
public class ImportController {

    private final UserDAO userDAO;
    private final BookingDAO bookingDAO;
    private final GoogleCalendarClient googleCalendarClient;
    private final NotionClient notionClient;

    public ImportController(UserDAO userDAO, BookingDAO bookingDAO,
                             GoogleCalendarClient googleCalendarClient, NotionClient notionClient) {
        this.userDAO = userDAO;
        this.bookingDAO = bookingDAO;
        this.googleCalendarClient = googleCalendarClient;
        this.notionClient = notionClient;
    }

    /** 가져오기 화면 */
    @GetMapping
    public String importForm(@RequestParam(required = false) String error,
                              @RequestParam(required = false) String fetched,
                              HttpSession session, Model model) {
        System.out.printf("[ImportController] importForm() 실행%n");
        try {
            UserDTO loginUser = (UserDTO) session.getAttribute("loginUser");
            if (loginUser == null) {
                System.out.printf("[ImportController] 비로그인 접근 -> /login 이동%n");
                return "redirect:/login";
            }

            model.addAttribute("userName", loginUser.getName());
            model.addAttribute("profileImage", loginUser.getProfileImage());
            model.addAttribute("googleIcalUrl", loginUser.getGoogleIcalUrl());
            model.addAttribute("notionToken", loginUser.getNotionToken());
            model.addAttribute("notionDatabaseId", loginUser.getNotionDatabaseId());

            @SuppressWarnings("unchecked")
            List<ImportedEventDTO> pendingImport = (List<ImportedEventDTO>) session.getAttribute("pendingImport");
            model.addAttribute("pendingImport", pendingImport);
            model.addAttribute("msg", buildMessage(error, fetched));

            return "import";
        } catch (Exception e) {
            System.out.println("[ImportController] importForm() Exception 발생 : " + e);
            e.printStackTrace();
            return "redirect:/calendar";
        }
    }

    /** Google 캘린더(iCal 주소)에서 불러오기 */
    @PostMapping("/google")
    public String importGoogle(@RequestParam String icalUrl, HttpSession session) {
        try {
            UserDTO loginUser = (UserDTO) session.getAttribute("loginUser");
            if (loginUser == null) {
                System.out.printf("[ImportController] 비로그인 접근 -> /login 이동%n");
                return "redirect:/login";
            }

            System.out.printf("[ImportController] importGoogle() 실행 : userId=%d%n", loginUser.getUserId());

            if (icalUrl == null || icalUrl.trim().isEmpty()) {
                return "redirect:/import?error=empty";
            }

            // 구글 캘린더 주소인지 확인 (엉뚱한 내부 주소를 서버가 대신 요청하는 것을 막기 위함)
            String host = URI.create(icalUrl.trim()).getHost();
            if (host == null || !host.endsWith("calendar.google.com")) {
                System.out.printf("[ImportController] Google 가져오기 실패 : 허용되지 않은 호스트(%s)%n", host);
                return "redirect:/import?error=host";
            }

            userDAO.updateGoogleIcalUrl(loginUser.getUserId(), icalUrl.trim());
            loginUser.setGoogleIcalUrl(icalUrl.trim());
            session.setAttribute("loginUser", loginUser);

            List<ImportedEventDTO> events = googleCalendarClient.fetchEvents(icalUrl.trim());
            session.setAttribute("pendingImport", events);

            System.out.printf("[ImportController] Google 가져오기 성공 : %d건%n", events.size());
            return "redirect:/import?fetched=" + events.size();
        } catch (Exception e) {
            System.out.println("[ImportController] importGoogle() Exception 발생 : " + e);
            e.printStackTrace();
            return "redirect:/import?error=db";
        }
    }

    /** Notion 캘린더(데이터베이스)에서 불러오기 */
    @PostMapping("/notion")
    public String importNotion(@RequestParam String notionToken, @RequestParam String notionDatabaseId,
                                HttpSession session) {
        try {
            UserDTO loginUser = (UserDTO) session.getAttribute("loginUser");
            if (loginUser == null) {
                System.out.printf("[ImportController] 비로그인 접근 -> /login 이동%n");
                return "redirect:/login";
            }

            System.out.printf("[ImportController] importNotion() 실행 : userId=%d, databaseId=%s%n",
                    loginUser.getUserId(), notionDatabaseId);

            if (notionToken == null || notionToken.trim().isEmpty()
                    || notionDatabaseId == null || notionDatabaseId.trim().isEmpty()) {
                return "redirect:/import?error=empty";
            }

            userDAO.updateNotionConfig(loginUser.getUserId(), notionToken.trim(), notionDatabaseId.trim());
            loginUser.setNotionToken(notionToken.trim());
            loginUser.setNotionDatabaseId(notionDatabaseId.trim());
            session.setAttribute("loginUser", loginUser);

            List<ImportedEventDTO> events = notionClient.fetchEvents(notionToken.trim(), notionDatabaseId.trim());
            session.setAttribute("pendingImport", events);

            System.out.printf("[ImportController] Notion 가져오기 성공 : %d건%n", events.size());
            return "redirect:/import?fetched=" + events.size();
        } catch (Exception e) {
            System.out.println("[ImportController] importNotion() Exception 발생 : " + e);
            e.printStackTrace();
            return "redirect:/import?error=db";
        }
    }

    /** 미리보기에서 선택한 일정만 내 캘린더에 추가 (Team / Personal 카테고리 선택) */
    @PostMapping("/add")
    public String addSelected(@RequestParam(required = false) List<Integer> selectedIndex,
                               @RequestParam String category, HttpSession session) {
        try {
            UserDTO loginUser = (UserDTO) session.getAttribute("loginUser");
            if (loginUser == null) {
                System.out.printf("[ImportController] 비로그인 접근 -> /login 이동%n");
                return "redirect:/login";
            }

            @SuppressWarnings("unchecked")
            List<ImportedEventDTO> pending = (List<ImportedEventDTO>) session.getAttribute("pendingImport");

            if (pending == null || pending.isEmpty() || selectedIndex == null || selectedIndex.isEmpty()) {
                System.out.printf("[ImportController] 추가 실패 : 선택된 일정 없음%n");
                return "redirect:/import?error=empty";
            }

            int added = 0;
            int skipped = 0;

            for (int idx : selectedIndex) {
                if (idx < 0 || idx >= pending.size()) {
                    continue;
                }
                ImportedEventDTO ev = pending.get(idx);

                if (bookingDAO.existsBooking(loginUser.getUserId(), ev.getDate(), ev.getTimeSlot())) {
                    System.out.printf("[ImportController] 중복으로 건너뜀 : %s %s%n", ev.getDate(), ev.getTimeSlot());
                    skipped++;
                    continue;
                }

                BookingDTO booking = new BookingDTO();
                booking.setUserId(loginUser.getUserId());
                booking.setCategory(category);
                booking.setBookDate(ev.getDate());
                booking.setTimeSlot(ev.getTimeSlot());
                booking.setTitle(ev.getTitle());
                booking.setContent("[" + ev.getSource() + "] 에서 가져온 일정");

                if (bookingDAO.insertBooking(booking)) {
                    added++;
                }
            }

            session.removeAttribute("pendingImport");

            System.out.printf("[ImportController] 선택 일정 추가 완료 : %d건 추가, %d건 중복 건너뜀%n", added, skipped);
            return "redirect:/calendar?imported=" + added;
        } catch (Exception e) {
            System.out.println("[ImportController] addSelected() Exception 발생 : " + e);
            e.printStackTrace();
            return "redirect:/import?error=db";
        }
    }

    private String buildMessage(String error, String fetched) {
        if (fetched != null) return fetched + "건을 불러왔습니다. 추가할 일정을 선택해 주세요.";
        if ("empty".equals(error)) return "필요한 값을 모두 입력해 주세요.";
        if ("host".equals(error)) return "Google 캘린더 주소(calendar.google.com)만 사용할 수 있습니다.";
        if ("db".equals(error)) return "처리 중 오류가 발생했습니다. 다시 시도해 주세요.";
        return "";
    }
}
