package web.controller;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * /chat/conn 으로 접속한 클라이언트끼리 메시지를 서로 전달해주는 WebSocket 핸들러.
 * web.WebSocket.WebSocketConfig 에서 이 빈을 핸들러로 등록해서 사용한다.
 */
@Component
public class ChatController extends TextWebSocketHandler {

    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.put(session.getId(), session);
        System.out.printf("[ChatController] 접속 : sessionId=%s, 현재 접속자=%d명%n",
                session.getId(), sessions.size());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        String payload = message.getPayload();
        System.out.printf("[ChatController] 메시지 수신 : sessionId=%s, message=%s%n", session.getId(), payload);

        try {
            for (WebSocketSession s : sessions.values()) {
                if (s.isOpen()) {
                    s.sendMessage(new TextMessage(payload));
                }
            }
        } catch (Exception e) {
            System.out.println("[ChatController] handleTextMessage() Exception 발생 : " + e);
            e.printStackTrace();
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session.getId());
        System.out.printf("[ChatController] 종료 : sessionId=%s, 현재 접속자=%d명%n",
                session.getId(), sessions.size());
    }
}
