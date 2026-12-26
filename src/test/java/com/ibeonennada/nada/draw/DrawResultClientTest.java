package com.ibeonennada.nada.draw;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;

class DrawResultClientTest {
    private static DrawResultClient respondingWith(ResponseCreator response) {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer.bindTo(builder).build()
                .expect(requestTo("https://www.dhlottery.co.kr/lt645/selectPstLt645Info.do?srchLtEpsd=1200"))
                .andRespond(response);
        return new DrawResultClient(builder);
    }

    private static DrawResultClient respondingWith(String json) {
        return respondingWith(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    /** 2026-12-26에 확인한 실제 응답에서 쓰지 않는 항목을 줄인 것이다. */
    @Test
    void parsesPublishedResult() {
        DrawResult result = respondingWith("""
                {"resultCode":null,"resultMessage":null,"data":{"list":[{"winType0":0,"ltEpsd":1200,
                "tm1WnNo":1,"tm2WnNo":2,"tm3WnNo":4,"tm4WnNo":16,"tm5WnNo":20,"tm6WnNo":32,"bnsWnNo":45,
                "ltRflYmd":"20251129","rnk1WnAmt":2357299875,"excelRnk":"1등"}]}}""").fetch(1200).orElseThrow();
        assertThat(result.getDrawNo()).isEqualTo(1200);
        assertThat(result.getGame().numbers()).containsExactly(1, 2, 4, 16, 20, 32);
        assertThat(result.getBonus()).isEqualTo(45);
        assertThat(result.getDrawnAt()).isEqualTo(LocalDate.of(2025, 11, 29));
    }

    @Test
    void isEmptyBeforePublished() {
        assertThat(respondingWith("""
                {"resultCode":null,"resultMessage":null,"data":{"list":[]}}""").fetch(1200)).isEmpty();
    }

    @Test
    void ignoresOtherDraw() {
        assertThat(respondingWith("""
                {"data":{"list":[{"ltEpsd":1199,"tm1WnNo":1,"tm2WnNo":2,"tm3WnNo":4,"tm4WnNo":16,
                "tm5WnNo":20,"tm6WnNo":32,"bnsWnNo":45,"ltRflYmd":"20251122"}]}}""").fetch(1200)).isEmpty();
    }

    @Test
    void failsOnUnexpectedResponse() {
        assertThatThrownBy(() -> respondingWith("{}").fetch(1200)).isInstanceOf(RuntimeException.class);
        assertThatThrownBy(() -> respondingWith(withServerError()).fetch(1200)).isInstanceOf(RuntimeException.class);
        assertThatThrownBy(() -> respondingWith(withSuccess("<html>점검 중</html>", MediaType.TEXT_HTML)).fetch(1200))
                .isInstanceOf(RuntimeException.class);
    }
}
