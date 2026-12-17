package hansung.arcade.outgame;

import hansung.arcade.outgame.GameResult.Outcome;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ResultVoiceTest {

    @Test
    void 이기면_Win_지면_Lose_비기면_Draw_목소리다() {
        assertEquals(Optional.of("Ntc_Lose"), ResultVoice.key(Outcome.LOSE));
        assertEquals(Optional.of("Ntc_Draw"), ResultVoice.key(Outcome.DRAW));
        assertEquals(Optional.of("Ntc_Win"), ResultVoice.key(Outcome.WIN));
    }

    @Test
    void 목소리_파일이_있다() {
        for (String key : ResultVoice.keys()) {
            assertNotNull(getClass().getResource("/sounds/" + key + ".mp3"), key);
        }
    }

    private static GameResult result(Outcome first, Outcome second, Outcome third) {
        return new GameResult(List.of(new GameResult.Standing(1, "부기", first, 0, 0),
                new GameResult.Standing(2, "냥이", second, 0, 0), new GameResult.Standing(3, "꾸꾸", third, 0, 0)));
    }

    @Test
    void 이_컴퓨터의_플레이어_결과_중_가장_좋은_것을_고른다() {
        GameResult result = result(Outcome.LOSE, Outcome.WIN, Outcome.DRAW);
        assertEquals(Optional.of(Outcome.LOSE), ResultVoice.localOutcome(result, Set.of(1)));
        assertEquals(Optional.of(Outcome.WIN), ResultVoice.localOutcome(result, Set.of(1, 2)));
        assertEquals(Optional.of(Outcome.DRAW), ResultVoice.localOutcome(result, Set.of(1, 3)));
        assertEquals(Optional.empty(), ResultVoice.localOutcome(result, Set.of(9)));
        assertEquals(Optional.empty(), ResultVoice.localOutcome(new GameResult(List.of()), Set.of(1)));
    }
}
