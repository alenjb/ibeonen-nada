package com.ibeonennada.nada.draw;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ibeonennada.nada.number.LottoGame;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class DrawResultServiceTest {
    @Autowired DrawResultService service;
    @MockitoBean DrawResultClient client;

    @Test
    void retriesUntilPublishedAndThenUsesSavedResult() {
        DrawResult result = new DrawResult(1200, new LottoGame(List.of(1, 2, 4, 16, 20, 32)), 45,
                LocalDate.of(2025, 11, 29));
        when(client.fetch(1200)).thenThrow(new IllegalStateException("점검 중"))
                .thenReturn(Optional.empty()).thenReturn(Optional.of(result));

        assertThat(service.collect(1200)).isEmpty();
        assertThat(service.collect(1200)).isEmpty();
        assertThat(service.collect(1200)).isPresent();
        assertThat(service.collect(1200)).isPresent();
        verify(client, times(3)).fetch(1200);
    }
}
