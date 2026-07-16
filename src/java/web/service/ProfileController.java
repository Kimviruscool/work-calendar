package web.service;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import web.model.dao.UserDAO;
import web.model.dto.UserDTO;

import java.io.File;
import java.time.LocalDate;

/**
 * 내 프로필(이름 / 비밀번호 / 프로필 사진) 수정 화면 매핑
 */
@Controller
public class ProfileController {

    private final UserDAO userDAO;

    @Value("${app.upload.dir}")
    private String uploadDir;

    public ProfileController(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    private static final String[] MONTH_NAMES = {
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
    };

    /** 프로필 수정 화면 */
    @GetMapping("/profile")
    public String profileForm(@RequestParam(required = false) String error,
                               @RequestParam(required = false) String success,
                               HttpSession session, Model model) {
        System.out.printf("[ProfileController] profileForm() 실행%n");
        try {
            UserDTO loginUser = (UserDTO) session.getAttribute("loginUser");
            if (loginUser == null) {
                System.out.printf("[ProfileController] 비로그인 접근 -> /login 이동%n");
                return "redirect:/login";
            }

            // 좌측에 표시할 오늘 날짜
            LocalDate today = LocalDate.now();
            String bigDay = String.format("%02d", today.getDayOfMonth());
            String dateText = bigDay + " " + MONTH_NAMES[today.getMonthValue() - 1] + " " + today.getYear();

            model.addAttribute("bigDay", bigDay);
            model.addAttribute("weekday", today.getDayOfWeek().toString());
            model.addAttribute("dateText", dateText);
            model.addAttribute("username", loginUser.getUsername());
            model.addAttribute("name", loginUser.getName());
            model.addAttribute("userName", loginUser.getName());
            model.addAttribute("profileImage", loginUser.getProfileImage());
            model.addAttribute("msg", buildMessage(error, success));

            return "profile";
        } catch (Exception e) {
            System.out.println("[ProfileController] profileForm() Exception 발생 : " + e);
            e.printStackTrace();
            return "redirect:/calendar";
        }
    }

    /** 프로필 수정 처리 (이름 / 비밀번호 / 프로필 사진) */
    @PostMapping("/profile")
    public String updateProfile(@RequestParam String name,
                                 @RequestParam(required = false, defaultValue = "") String password,
                                 @RequestParam(required = false) MultipartFile profileImage,
                                 HttpSession session) {
        try {
            UserDTO loginUser = (UserDTO) session.getAttribute("loginUser");
            if (loginUser == null) {
                System.out.printf("[ProfileController] 비로그인 접근 -> /login 이동%n");
                return "redirect:/login";
            }

            System.out.printf("[ProfileController] updateProfile() 실행 : userId=%d, name=%s, hasImage=%b%n",
                    loginUser.getUserId(), name, profileImage != null && !profileImage.isEmpty());

            if (name == null || name.trim().isEmpty()) {
                System.out.printf("[ProfileController] 프로필 수정 실패 : 이름 미입력%n");
                return "redirect:/profile?error=empty";
            }

            boolean result = userDAO.updateProfile(loginUser.getUserId(), name.trim(), password);

            if (!result) {
                System.out.printf("[ProfileController] 프로필 수정 실패 : DB 저장 오류%n");
                return "redirect:/profile?error=db";
            }

            // 세션에 저장된 로그인 정보도 최신화해서 화면에 바로 반영되도록 한다
            loginUser.setName(name.trim());
            if (password != null && !password.isEmpty()) {
                loginUser.setPassword(password);
            }

            // 프로필 사진을 함께 올렸으면 저장
            if (profileImage != null && !profileImage.isEmpty()) {
                String savedFileName = saveProfileImage(loginUser.getUserId(), profileImage);
                if (savedFileName == null) {
                    return "redirect:/profile?error=image";
                }
                userDAO.updateProfileImage(loginUser.getUserId(), savedFileName);
                loginUser.setProfileImage(savedFileName);
            }

            session.setAttribute("loginUser", loginUser);

            System.out.printf("[ProfileController] 프로필 수정 성공 : %s%n", loginUser);
            return "redirect:/profile?success=1";
        } catch (Exception e) {
            System.out.println("[ProfileController] updateProfile() Exception 발생 : " + e);
            e.printStackTrace();
            return "redirect:/profile?error=db";
        }
    }

    /**
     * 업로드된 사진 파일을 uploads 폴더에 저장하고, 저장된 파일명을 리턴한다.
     * 실패하면 null 리턴
     */
    private String saveProfileImage(int userId, MultipartFile file) {
        System.out.printf("[ProfileController] saveProfileImage() 실행 : userId=%d, original=%s, size=%d%n",
                userId, file.getOriginalFilename(), file.getSize());

        try {
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                System.out.printf("[ProfileController] 프로필 사진 저장 실패 : 이미지 파일이 아님 (%s)%n", contentType);
                return null;
            }

            String original = file.getOriginalFilename();
            String ext = "";
            if (original != null && original.contains(".")) {
                ext = original.substring(original.lastIndexOf('.'));
            }
            String filename = "user_" + userId + "_" + System.currentTimeMillis() + ext;

            // transferTo() 에 상대경로를 주면 톰캣 임시 작업 폴더 기준으로 해석되어 엉뚱한 곳을 찾으므로
            // 반드시 절대경로로 변환해서 사용한다
            File dir = new File(uploadDir).getAbsoluteFile();
            if (!dir.exists()) {
                dir.mkdirs();
            }

            File dest = new File(dir, filename);
            file.transferTo(dest);

            System.out.printf("[ProfileController] 프로필 사진 저장 성공 : %s%n", dest.getAbsolutePath());
            return filename;
        } catch (Exception e) {
            System.out.println("[ProfileController] saveProfileImage() Exception 발생 : " + e);
            e.printStackTrace();
            return null;
        }
    }

    private String buildMessage(String error, String success) {
        if ("1".equals(success)) return "프로필이 수정되었습니다.";
        if ("empty".equals(error)) return "이름을 입력해 주세요.";
        if ("image".equals(error)) return "이미지 파일만 업로드할 수 있습니다.";
        if ("db".equals(error)) return "처리 중 오류가 발생했습니다. 다시 시도해 주세요.";
        return "";
    }
}
