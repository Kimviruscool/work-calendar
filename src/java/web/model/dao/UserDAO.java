package web.model.dao;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import web.model.dto.UserDTO;

import java.sql.PreparedStatement;
import java.sql.Statement;

/**
 * 회원 관련 DB 처리 (Spring JdbcTemplate 사용)
 */
@Repository
public class UserDAO {

    private final JdbcTemplate jdbcTemplate;

    public UserDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 로그인 : 아이디 + 비밀번호가 일치하는 회원을 찾는다.
     * 없으면 null 리턴
     */
    public UserDTO login(String username, String password) {
        System.out.printf("[UserDAO] login() 실행 : username=%s%n", username);

        String sql = "SELECT user_id, username, password, name, profile_image, google_ical_url, notion_token, notion_database_id "
                + "FROM users WHERE username = ? AND password = ?";
        try {
            UserDTO user = jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
                UserDTO u = new UserDTO();
                u.setUserId(rs.getInt("user_id"));
                u.setUsername(rs.getString("username"));
                u.setPassword(rs.getString("password"));
                u.setName(rs.getString("name"));
                u.setProfileImage(rs.getString("profile_image"));
                u.setGoogleIcalUrl(rs.getString("google_ical_url"));
                u.setNotionToken(rs.getString("notion_token"));
                u.setNotionDatabaseId(rs.getString("notion_database_id"));
                return u;
            }, username, password);

            System.out.printf("[UserDAO] login() 결과 : %s%n", user);
            return user;
        } catch (EmptyResultDataAccessException e) {
            // 일치하는 회원이 없는 정상적인 경우
            System.out.printf("[UserDAO] login() 결과 : 일치하는 회원 없음%n");
            return null;
        } catch (Exception e) {
            System.out.println("[UserDAO] login() Exception 발생 : " + e);
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 회원가입 : 새 회원을 저장한다.
     * 성공하면 true, 실패하면 false
     */
    public boolean insertUser(UserDTO user) {
        System.out.printf("[UserDAO] insertUser() 실행 : %s%n", user);

        String sql = "INSERT INTO users (username, password, name) VALUES (?, ?, ?)";
        try {
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, user.getUsername());
                ps.setString(2, user.getPassword());
                ps.setString(3, user.getName());
                return ps;
            }, keyHolder);

            if (keyHolder.getKey() != null) {
                user.setUserId(keyHolder.getKey().intValue());
            }

            System.out.printf("[UserDAO] insertUser() 성공 : userId=%d%n", user.getUserId());
            return true;
        } catch (Exception e) {
            System.out.println("[UserDAO] insertUser() Exception 발생 : " + e);
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 프로필 수정 : 이름은 항상 수정, 비밀번호는 입력된 경우에만 수정
     */
    public boolean updateProfile(int userId, String name, String password) {
        System.out.printf("[UserDAO] updateProfile() 실행 : userId=%d, name=%s, passwordChanged=%b%n",
                userId, name, password != null && !password.isEmpty());

        try {
            int updated;
            if (password != null && !password.isEmpty()) {
                String sql = "UPDATE users SET name = ?, password = ? WHERE user_id = ?";
                updated = jdbcTemplate.update(sql, name, password, userId);
            } else {
                String sql = "UPDATE users SET name = ? WHERE user_id = ?";
                updated = jdbcTemplate.update(sql, name, userId);
            }

            System.out.printf("[UserDAO] updateProfile() 결과 : %d건 수정%n", updated);
            return updated > 0;
        } catch (Exception e) {
            System.out.println("[UserDAO] updateProfile() Exception 발생 : " + e);
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 프로필 사진 파일명 저장
     */
    public boolean updateProfileImage(int userId, String profileImage) {
        System.out.printf("[UserDAO] updateProfileImage() 실행 : userId=%d, profileImage=%s%n", userId, profileImage);

        String sql = "UPDATE users SET profile_image = ? WHERE user_id = ?";
        try {
            int updated = jdbcTemplate.update(sql, profileImage, userId);
            System.out.printf("[UserDAO] updateProfileImage() 결과 : %d건 수정%n", updated);
            return updated > 0;
        } catch (Exception e) {
            System.out.println("[UserDAO] updateProfileImage() Exception 발생 : " + e);
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 구글 캘린더 비공개 iCal 주소 저장
     */
    public boolean updateGoogleIcalUrl(int userId, String icalUrl) {
        System.out.printf("[UserDAO] updateGoogleIcalUrl() 실행 : userId=%d%n", userId);

        String sql = "UPDATE users SET google_ical_url = ? WHERE user_id = ?";
        try {
            int updated = jdbcTemplate.update(sql, icalUrl, userId);
            System.out.printf("[UserDAO] updateGoogleIcalUrl() 결과 : %d건 수정%n", updated);
            return updated > 0;
        } catch (Exception e) {
            System.out.println("[UserDAO] updateGoogleIcalUrl() Exception 발생 : " + e);
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Notion Integration 토큰 + 데이터베이스 ID 저장
     */
    public boolean updateNotionConfig(int userId, String notionToken, String notionDatabaseId) {
        System.out.printf("[UserDAO] updateNotionConfig() 실행 : userId=%d, databaseId=%s%n", userId, notionDatabaseId);

        String sql = "UPDATE users SET notion_token = ?, notion_database_id = ? WHERE user_id = ?";
        try {
            int updated = jdbcTemplate.update(sql, notionToken, notionDatabaseId, userId);
            System.out.printf("[UserDAO] updateNotionConfig() 결과 : %d건 수정%n", updated);
            return updated > 0;
        } catch (Exception e) {
            System.out.println("[UserDAO] updateNotionConfig() Exception 발생 : " + e);
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 아이디 중복 확인 : 이미 존재하면 true
     */
    public boolean existsUsername(String username) {
        System.out.printf("[UserDAO] existsUsername() 실행 : username=%s%n", username);

        String sql = "SELECT COUNT(*) FROM users WHERE username = ?";
        try {
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, username);
            System.out.printf("[UserDAO] existsUsername() 결과 : count=%d%n", count);
            return count != null && count > 0;
        } catch (Exception e) {
            System.out.println("[UserDAO] existsUsername() Exception 발생 : " + e);
            e.printStackTrace();
            return false;
        }
    }
}
