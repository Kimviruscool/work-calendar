package web.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import web.model.dto.ImportedEventDTO;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Notion 데이터베이스를 캘린더처럼 사용하는 경우, Integration 토큰으로 페이지 목록을 읽어와
 * (제목 속성 + 날짜 속성) 을 일정 목록으로 변환한다.
 * 사용법 : notion.so/my-integrations 에서 Internal Integration 을 만들고,
 * 캘린더로 쓸 Notion 데이터베이스에 그 Integration 을 연결한 뒤 토큰과 데이터베이스 ID 를 입력한다.
 */
@Component
public class NotionClient {

    private static final String NOTION_VERSION = "2022-06-28";

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<ImportedEventDTO> fetchEvents(String token, String databaseId) {
        System.out.printf("[NotionClient] fetchEvents() 실행 : databaseId=%s%n", databaseId);

        List<ImportedEventDTO> result = new ArrayList<>();
        try {
            String url = "https://api.notion.com/v1/databases/" + databaseId + "/query";

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(token);
            headers.set("Notion-Version", NOTION_VERSION);
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<String> request = new HttpEntity<>("{}", headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode results = root.get("results");

            if (results != null) {
                for (JsonNode page : results) {
                    ImportedEventDTO dto = parsePage(page);
                    if (dto != null) {
                        result.add(dto);
                    }
                }
            }

            System.out.printf("[NotionClient] fetchEvents() 결과 : %d건%n", result.size());
        } catch (Exception e) {
            System.out.println("[NotionClient] fetchEvents() Exception 발생 : " + e);
            e.printStackTrace();
        }
        return result;
    }

    /**
     * Notion 페이지 하나를 파싱한다.
     * 데이터베이스마다 속성 이름이 다르므로, "title 타입" 속성을 제목으로,
     * "date 타입" 속성을 날짜/시간으로 사용한다 (둘 중 하나라도 없으면 건너뜀).
     */
    private ImportedEventDTO parsePage(JsonNode page) {
        try {
            JsonNode properties = page.get("properties");
            if (properties == null) {
                return null;
            }

            String title = null;
            LocalDate date = null;
            String timeSlot = "종일";

            Iterator<Map.Entry<String, JsonNode>> fields = properties.fields();
            while (fields.hasNext()) {
                JsonNode prop = fields.next().getValue();
                String type = prop.path("type").asText();

                if ("title".equals(type) && title == null) {
                    JsonNode titleArr = prop.get("title");
                    if (titleArr != null && titleArr.size() > 0) {
                        title = titleArr.get(0).path("plain_text").asText();
                    }
                }

                if ("date".equals(type) && date == null) {
                    JsonNode dateObj = prop.get("date");
                    if (dateObj != null && !dateObj.isNull() && dateObj.hasNonNull("start")) {
                        String start = dateObj.get("start").asText();
                        date = LocalDate.parse(start.substring(0, 10));

                        if (start.length() > 10) {
                            String startTime = start.substring(11, 16);
                            String endTime = "23:59";

                            if (dateObj.hasNonNull("end")) {
                                String end = dateObj.get("end").asText();
                                if (end.length() > 10) {
                                    endTime = end.substring(11, 16);
                                }
                            }
                            timeSlot = startTime + " - " + endTime;
                        }
                    }
                }
            }

            if (title == null || date == null) {
                System.out.printf("[NotionClient] parsePage() 건너뜀 : title 또는 date 속성을 찾지 못함%n");
                return null;
            }

            return new ImportedEventDTO(title, date, timeSlot, "NOTION");
        } catch (Exception e) {
            System.out.println("[NotionClient] parsePage() Exception 발생 : " + e);
            e.printStackTrace();
            return null;
        }
    }
}
