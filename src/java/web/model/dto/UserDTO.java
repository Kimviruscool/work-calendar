package web.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * users 테이블과 매핑되는 회원 DTO
 * 세션(HttpSession)에 저장되므로 Serializable 을 구현한다.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO implements Serializable {

    private int userId;
    private String username;
    private String password;
    private String name;
    private String profileImage;      // 업로드된 프로필 사진 파일명 (없으면 null)
    private String googleIcalUrl;     // 구글 캘린더 비공개 iCal 주소
    private String notionToken;       // Notion Integration 토큰
    private String notionDatabaseId;  // Notion 데이터베이스 ID
}
