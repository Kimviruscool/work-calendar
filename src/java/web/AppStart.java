package web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 로컬 실행용 시작점.
 * 이 클래스를 그대로 실행(Run)하면 내장 톰캣이 떠서 로컬에서 바로 테스트할 수 있다.
 * 패키지 최상위가 web 이므로 하위 패키지(web.service, web.model.dao/dto, web.config, web.controller)는
 * 기본 컴포넌트 스캔 범위에 전부 포함된다.
 */
@SpringBootApplication
public class AppStart {

    public static void main(String[] args) {
        System.out.printf("[Application] Work Calendar 서버 시작 중...%n");

        try {
            SpringApplication.run(AppStart.class, args);
            System.out.printf("[Application] 서버 시작 완료 : http://localhost:8080/login%n");
        } catch (Exception e) {
            System.out.println("[Application] 서버 시작 중 Exception 발생 : " + e);
            e.printStackTrace();
        }
    }
}
