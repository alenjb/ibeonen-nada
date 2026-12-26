package com.ibeonennada.nada.notification;

import com.ibeonennada.nada.draw.DrawResult;
import com.ibeonennada.nada.number.LottoGame;
import com.ibeonennada.nada.prize.PrizeSummary;
import com.ibeonennada.nada.ticket.Ticket;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 회차 결과 알림 내용
 *
 * @param summary 푸시 알림에 쓰는 한 줄
 * @param detail 이메일 본문
 */
public record DrawMessage(String title, String summary, String detail) {
    /** 등수 계산이 끝난 번호만 넘겨야 한다. */
    public static DrawMessage of(DrawResult result, List<Ticket> tickets) {
        PrizeSummary prizes = new PrizeSummary(tickets.stream().map(Ticket::getPrize).toList());
        boolean win = prizes.best().isWin();

        String title = result.getDrawNo() + "회 " + (win ? prizes.best().label() + " 당첨!" : "결과가 나왔어요");
        String summary = win
                ? tickets.size() + "게임 중 " + prizes.winCounts() + " 당첨" + amount(prizes)
                : tickets.size() + "게임 모두 낙첨이에요. 다음엔 나다!";
        String games = tickets.stream()
                .map(ticket -> format(ticket.getGame()) + "  " + ticket.getPrize().label())
                .collect(Collectors.joining("\n"));
        String detail = """
                %s

                당첨 번호: %s + 보너스 %d

                내가 산 번호
                %s

                정확한 당첨 여부와 당첨금은 동행복권에서 꼭 확인해 주세요.
                """.formatted(summary, format(result.getGame()), result.getBonus(), games);
        return new DrawMessage(title, summary, detail);
    }

    private static String amount(PrizeSummary prizes) {
        return prizes.fixedAmount() > 0 ? " (%,d원)".formatted(prizes.fixedAmount()) : "";
    }

    private static String format(LottoGame game) {
        return game.numbers().stream().map(String::valueOf).collect(Collectors.joining(", "));
    }
}
