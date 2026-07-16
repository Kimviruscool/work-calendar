package web.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import web.model.dao.UserDAO;
import web.model.dto.UserDTO;

import java.time.LocalDate;

/**
 * 로그인 / 회원가입 / 로그아웃 화면 매핑
 */
@Controller
public class LoginController {

    private final UserDAO userDAO;

    public LoginController(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    private static final String[] MONTH_NAMES = {
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
    };

    /** 처음 웹 접근 시 로그인 화면으로 이동 */
    @GetMapping("/")
    public String index() {
        System.out.printf("[LoginController] 첫 접근 -> /login 이동%n");
        return "redirect:/login";
    }

    /** 로그인 화면 */
    @GetMapping("/login")
    public String loginForm(@RequestParam(required = false) String error,
                             @RequestParam(required = false) String joined,
                             HttpSession session, Model model) {
        System.out.printf("[LoginController] loginForm() 실행%n");
        try {
            // 이미 로그인 되어 있으면 캘린더로 바로 이동
            if (session.getAttribute("loginUser") != null) {
                System.out.printf("[LoginController] 이미 로그인 상태 -> /calendar 이동%n");
                return "redirect:/calendar";
            }

            // 좌측에 표시할 오늘 날짜
            LocalDate today = LocalDate.now();
            String bigDay = String.format("%02d", today.getDayOfMonth());
            String dateText = bigDay + " " + MONTH_NAMES[today.getMonthValue() - 1] + " " + today.getYear();

            model.addAttribute("bigDay", bigDay);
            model.addAttribute("weekday", today.getDayOfWeek().toString());
            model.addAttribute("dateText", dateText);
            model.addAttribute("msg", buildMessage(error, joined));

            return "login";
        } catch (Exception e) {
            System.out.println("[LoginController] loginForm() Exception 발생 : " + e);
            e.printStackTrace();
            return "login";
        }
    }

    /** 로그인 처리 */
    @PostMapping("/login")
    public String login(@RequestParam String username, @RequestParam String password, HttpSession session) {
        System.out.printf("[LoginController] login() 실행 : username=%s%n", username);
        try {
            UserDTO user = userDAO.login(username, password);

            if (user != null) {
                session.setAttribute("loginUser", user);
                System.out.printf("[LoginController] 로그인 성공 : %s -> /calendar 이동%n", user.getName());
                return "redirect:/calendar";
            } else {
                System.out.printf("[LoginController] 로그인 실패 : username=%s%n", username);
                return "redirect:/login?error=fail";
            }
        } catch (Exception e) {
            System.out.println("[LoginController] login() Exception 발생 : " + e);
            e.printStackTrace();
            return "redirect:/login?error=db";
        }
    }

    /** 회원가입 처리 */
    @PostMapping("/register")
    public String register(@RequestParam String username, @RequestParam String password,
                            @RequestParam String name) {
        System.out.printf("[LoginController] register() 실행 : username=%s, name=%s%n", username, name);
        try {
            if (username == null || username.trim().isEmpty()
                    || password == null || password.trim().isEmpty()
                    || name == null || name.trim().isEmpty()) {
                System.out.printf("[LoginController] 회원가입 실패 : 빈 값 존재%n");
                return "redirect:/login?error=empty";
            }

            if (userDAO.existsUsername(username)) {
                System.out.printf("[LoginController] 회원가입 실패 : 아이디 중복 username=%s%n", username);
                return "redirect:/login?error=dup";
            }

            UserDTO user = new UserDTO();
            user.setUsername(username.trim());
            user.setPassword(password.trim());
            user.setName(name.trim());

            boolean result = userDAO.insertUser(user);

            if (result) {
                System.out.printf("[LoginController] 회원가입 성공 : username=%s%n", username);
                return "redirect:/login?joined=1";
            } else {
                System.out.printf("[LoginController] 회원가입 실패 : DB 저장 오류%n");
                return "redirect:/login?error=db";
            }
        } catch (Exception e) {
            System.out.println("[LoginController] register() Exception 발생 : " + e);
            e.printStackTrace();
            return "redirect:/login?error=db";
        }
    }

    /** 로그아웃 */
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        System.out.printf("[LoginController] logout() 실행%n");
        try {
            session.invalidate();
        } catch (Exception e) {
            System.out.println("[LoginController] logout() Exception 발생 : " + e);
            e.printStackTrace();
        }
        return "redirect:/login";
    }

    private String buildMessage(String error, String joined) {
        if ("fail".equals(error)) return "아이디 또는 비밀번호가 일치하지 않습니다.";
        if ("dup".equals(error)) return "이미 사용 중인 아이디입니다.";
        if ("empty".equals(error)) return "모든 항목을 입력해 주세요.";
        if ("db".equals(error)) return "처리 중 오류가 발생했습니다. 다시 시도해 주세요.";
        if ("1".equals(joined)) return "회원가입이 완료되었습니다. 로그인해 주세요.";
        return "";
    }
}
