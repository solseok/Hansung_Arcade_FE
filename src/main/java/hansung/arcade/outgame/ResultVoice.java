package hansung.arcade.outgame;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 경기가 끝났을 때 이 컴퓨터의 플레이어 승패에 따라 나는 목소리. 이기면 "Win!", 지면 "Lose..", 비기면 "Draw".
 * Ntc_Lose·Ntc_Draw는 사용자가 준 음원 묶음(zmdk)의 파일이다. zmdk·zmdk2에 이길 때 목소리가 없어,
 * Ntc_Win은 사용자가 준 GAME-CrazyAcade 프로젝트의 예전 Win.wav를 MP3로 바꿔 넣었다.
 *
 * <p>예전에 끝날 때 내던 Ntc_GameEnd는 로그아웃 때 나는 "bye bye" 곡이라 경기 결과에는 쓰지 않는다.</p>
 */
public final class ResultVoice {

    private ResultVoice() {
    }

    /** outcome에 맞는 목소리 파일 이름(확장자 빼고) */
    public static Optional<String> key(GameResult.Outcome outcome) {
        return switch (outcome) {
            case WIN -> Optional.of("Ntc_Win");
            case LOSE -> Optional.of("Ntc_Lose");
            case DRAW -> Optional.of("Ntc_Draw");
        };
    }

    /** 모든 목소리 파일 이름. 게임에 들어가기 전에 미리 풀어 둘 때 쓴다 */
    public static List<String> keys() {
        return List.of("Ntc_Win", "Ntc_Lose", "Ntc_Draw");
    }

    /**
     * 이 컴퓨터의 플레이어들(local)이 받은 결과 가운데 가장 좋은 것. 한 키보드 2인이 서로 다른 편이라
     * 한 명은 이기고 한 명은 졌으면 이 컴퓨터에서 누군가 이긴 것으로 본다.
     * 결과에 이 컴퓨터의 플레이어가 없으면(서버가 빈 standings를 보낸 경우 등) 비어 있다.
     */
    public static Optional<GameResult.Outcome> localOutcome(GameResult result, Collection<Integer> local) {
        return result.standings().stream()
                .filter(standing -> local.contains(standing.playerId()))
                .map(GameResult.Standing::outcome)
                .min((a, b) -> Integer.compare(a.order(), b.order()));
    }
}
