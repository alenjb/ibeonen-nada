package com.ibeonennada.nada.draw;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class DrawResultService {
    private static final Logger log = LoggerFactory.getLogger(DrawResultService.class);

    private final DrawResultRepository results;
    private final DrawResultClient client;

    public DrawResultService(DrawResultRepository results, DrawResultClient client) {
        this.results = results;
        this.client = client;
    }

    /** 저장된 결과가 없으면 동행복권에서 가져와 저장한다. 아직 공개 전이거나 가져오지 못하면 빈 값을 돌려준다. */
    public synchronized Optional<DrawResult> collect(int drawNo) {
        Optional<DrawResult> saved = results.findById(drawNo);
        if (saved.isPresent()) return saved;
        try {
            return client.fetch(drawNo).map(results::save);
        } catch (RuntimeException exception) {
            log.warn("{}회 추첨 결과를 가져오지 못했습니다: {}", drawNo, exception.toString());
            return Optional.empty();
        }
    }
}
