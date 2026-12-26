package com.ibeonennada.nada.draw;

import com.ibeonennada.nada.number.LottoGame;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** 동행복권 추첨 결과 페이지가 쓰는 공개 주소에서 당첨 번호를 가져온다. 로그인은 필요 없다. */
@Component
public class DrawResultClient {
    private static final String BASE_URL = "https://www.dhlottery.co.kr";

    private final RestClient restClient;

    @Autowired
    public DrawResultClient() {
        this(RestClient.builder().requestFactory(requestFactory()));
    }

    DrawResultClient(RestClient.Builder builder) {
        this.restClient = builder.baseUrl(BASE_URL).build();
    }

    private static JdkClientHttpRequestFactory requestFactory() {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        return factory;
    }

    /**
     * @return 아직 결과가 공개되지 않았으면 빈 값
     * @throws RuntimeException 접속하지 못했거나 응답 형식이 예상과 다를 때
     */
    public Optional<DrawResult> fetch(int drawNo) {
        Response response = restClient.get()
                .uri("/lt645/selectPstLt645Info.do?srchLtEpsd={drawNo}", drawNo)
                .retrieve().body(Response.class);
        if (response == null || response.data() == null || response.data().list() == null) {
            throw new IllegalStateException("추첨 결과 응답 형식이 예상과 다릅니다.");
        }
        return response.data().list().stream()
                .filter(item -> item.ltEpsd() == drawNo)
                // 추첨 직후 번호가 채워지지 않은 채 공개될 수 있다
                .filter(item -> item.tm1WnNo() > 0 && item.bnsWnNo() > 0)
                .findFirst().map(Item::toResult);
    }

    record Response(Data data) {}

    record Data(List<Item> list) {}

    record Item(int ltEpsd, int tm1WnNo, int tm2WnNo, int tm3WnNo, int tm4WnNo, int tm5WnNo, int tm6WnNo,
                int bnsWnNo, String ltRflYmd) {
        DrawResult toResult() {
            LottoGame game = new LottoGame(List.of(tm1WnNo, tm2WnNo, tm3WnNo, tm4WnNo, tm5WnNo, tm6WnNo));
            return new DrawResult(ltEpsd, game, bnsWnNo,
                    LocalDate.parse(ltRflYmd, DateTimeFormatter.BASIC_ISO_DATE));
        }
    }
}
