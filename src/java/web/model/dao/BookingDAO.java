package web.model.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import web.model.dto.BookingDTO;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 일정(예약) 관련 DB 처리 (Spring JdbcTemplate 사용)
 */
@Repository
public class BookingDAO {

    private final JdbcTemplate jdbcTemplate;

    public BookingDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 특정 회원의 전체 일정 목록 조회
     */
    public List<BookingDTO> getBookingsByUser(int userId) {
        System.out.printf("[BookingDAO] getBookingsByUser() 실행 : userId=%d%n", userId);

        String sql = "SELECT booking_id, user_id, category, book_date, time_slot, title, content "
                + "FROM booking WHERE user_id = ? ORDER BY book_date, time_slot";
        List<BookingDTO> list = new ArrayList<>();
        try {
            list = jdbcTemplate.query(sql, (rs, rowNum) -> {
                BookingDTO b = new BookingDTO();
                b.setBookingId(rs.getInt("booking_id"));
                b.setUserId(rs.getInt("user_id"));
                b.setCategory(rs.getString("category"));
                b.setBookDate(rs.getDate("book_date").toLocalDate());
                b.setTimeSlot(rs.getString("time_slot"));
                b.setTitle(rs.getString("title"));
                b.setContent(rs.getString("content"));
                return b;
            }, userId);

            System.out.printf("[BookingDAO] getBookingsByUser() 결과 : %d건%n", list.size());
        } catch (Exception e) {
            System.out.println("[BookingDAO] getBookingsByUser() Exception 발생 : " + e);
            e.printStackTrace();
        }
        return list;
    }

    /**
     * 같은 날짜 + 같은 시간에 이미 일정이 있는지 확인 (중복 예약 방지)
     */
    public boolean existsBooking(int userId, LocalDate bookDate, String timeSlot) {
        System.out.printf("[BookingDAO] existsBooking() 실행 : userId=%d, date=%s, slot=%s%n",
                userId, bookDate, timeSlot);

        String sql = "SELECT COUNT(*) FROM booking WHERE user_id = ? AND book_date = ? AND time_slot = ?";
        try {
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class,
                    userId, Date.valueOf(bookDate), timeSlot);
            System.out.printf("[BookingDAO] existsBooking() 결과 : count=%d%n", count);
            return count != null && count > 0;
        } catch (Exception e) {
            System.out.println("[BookingDAO] existsBooking() Exception 발생 : " + e);
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 같은 날짜 + 같은 시간에 다른 일정이 있는지 확인 (수정 시 자기 자신은 제외하고 중복 체크)
     */
    public boolean existsBookingExceptSelf(int userId, LocalDate bookDate, String timeSlot, int excludeBookingId) {
        System.out.printf("[BookingDAO] existsBookingExceptSelf() 실행 : userId=%d, date=%s, slot=%s, excludeId=%d%n",
                userId, bookDate, timeSlot, excludeBookingId);

        String sql = "SELECT COUNT(*) FROM booking "
                + "WHERE user_id = ? AND book_date = ? AND time_slot = ? AND booking_id != ?";
        try {
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class,
                    userId, Date.valueOf(bookDate), timeSlot, excludeBookingId);
            System.out.printf("[BookingDAO] existsBookingExceptSelf() 결과 : count=%d%n", count);
            return count != null && count > 0;
        } catch (Exception e) {
            System.out.println("[BookingDAO] existsBookingExceptSelf() Exception 발생 : " + e);
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 일정 등록
     */
    public boolean insertBooking(BookingDTO booking) {
        System.out.printf("[BookingDAO] insertBooking() 실행 : %s%n", booking);

        String sql = "INSERT INTO booking (user_id, category, book_date, time_slot, title, content) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try {
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                ps.setInt(1, booking.getUserId());
                ps.setString(2, booking.getCategory());
                ps.setDate(3, Date.valueOf(booking.getBookDate()));
                ps.setString(4, booking.getTimeSlot());
                ps.setString(5, booking.getTitle());
                ps.setString(6, booking.getContent());
                return ps;
            }, keyHolder);

            if (keyHolder.getKey() != null) {
                booking.setBookingId(keyHolder.getKey().intValue());
            }

            System.out.printf("[BookingDAO] insertBooking() 성공 : bookingId=%d%n", booking.getBookingId());
            return true;
        } catch (Exception e) {
            System.out.println("[BookingDAO] insertBooking() Exception 발생 : " + e);
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 일정 수정 (본인 일정만 수정 가능) : 지난 날짜의 일정도 수정 가능
     */
    public boolean updateBooking(BookingDTO booking) {
        System.out.printf("[BookingDAO] updateBooking() 실행 : %s%n", booking);

        String sql = "UPDATE booking SET category = ?, book_date = ?, time_slot = ?, title = ?, content = ? "
                + "WHERE booking_id = ? AND user_id = ?";
        try {
            int updated = jdbcTemplate.update(sql,
                    booking.getCategory(),
                    Date.valueOf(booking.getBookDate()),
                    booking.getTimeSlot(),
                    booking.getTitle(),
                    booking.getContent(),
                    booking.getBookingId(),
                    booking.getUserId());

            System.out.printf("[BookingDAO] updateBooking() 결과 : %d건 수정%n", updated);
            return updated > 0;
        } catch (Exception e) {
            System.out.println("[BookingDAO] updateBooking() Exception 발생 : " + e);
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 일정 삭제 (본인 일정만 삭제 가능)
     */
    public boolean deleteBooking(int bookingId, int userId) {
        System.out.printf("[BookingDAO] deleteBooking() 실행 : bookingId=%d, userId=%d%n", bookingId, userId);

        String sql = "DELETE FROM booking WHERE booking_id = ? AND user_id = ?";
        try {
            int deleted = jdbcTemplate.update(sql, bookingId, userId);
            System.out.printf("[BookingDAO] deleteBooking() 결과 : %d건 삭제%n", deleted);
            return deleted > 0;
        } catch (Exception e) {
            System.out.println("[BookingDAO] deleteBooking() Exception 발생 : " + e);
            e.printStackTrace();
            return false;
        }
    }
}
