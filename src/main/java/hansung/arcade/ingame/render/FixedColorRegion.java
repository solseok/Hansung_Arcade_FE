package hansung.arcade.ingame.render;

import hansung.arcade.ingame.entity.Mascot;

import java.util.List;
import java.util.Optional;

/**
 * 캐릭터 그림에서 고정색으로 칠해진 부분을 고르는 기준. 그림이 8비트 팔레트 BMP라 쓰인 색이 몇십 개뿐이어서,
 * 캐릭터·포즈별 색 목록을 OKLCH로 늘어놓고 고정색 부분의 색만 들어가는 밝기·채도·색상각 범위나 색 목록을 정했다.
 *
 * <p>캐릭터마다 고정색 부분({@link FixedColorPart})이 하나 이상 있다. 상상부기 후드, 상찌 몸처럼 한 덩어리면 하나고,
 * 꾸꾸(볏 · 목 스카프), 꼬꼬(볏 · 나비넥타이와 사탕)는 둘이다. 부분마다 대표색이 따로 있어서 각 부분의 대표색이
 * 고른 색과 똑같아진다. 한성냥이 귀 · 꼬리는 책가방보다 옅게 남아야 해서 책가방 · 배 글자와 한 부분으로 둔다.</p>
 *
 * <p>캐릭터 몸 외곽선, 피부(흰 얼굴·배), 눈, 부리·발, 물풍선 물빛, 죽을 때 별·번개 같은 이펙트는 고정색이 아니다.
 * 다만 고정색 부분을 따로 둘러싼 같은 계열의 어두운 색(빨간 가방의 검붉은 테두리 등)은 그 부분의 그림자로 보고 넣었다.
 * 물풍선에 갇힌 그림(bubble, needle 앞 장)은 캐릭터가 물빛과 섞여 색이 달라지므로 그 색들을 따로 넣었다.</p>
 *
 * <p>원래 그림은 갇힌 시간이 지날수록 bubble_1 → 2 → 3 순서로 캐릭터가 물빛에 녹아 흐려진다. 그런데 옅어진 bubble_2의
 * 고정색은 물빛과 색상각이 같아서 흐려 보일 뿐 채도는 bubble_1 만큼 남아 있어, 고른 색으로 그대로 칠하면 오히려
 * bubble_1 보다 또렷해진다. 그래서 bubble_2의 고정색은 부분마다 옅은 색({@link FixedColorPart#withFaded})으로 따로 두고,
 * 고른 색으로 칠한 뒤 원래 물빛과 섞어 흐린 채로 둔다({@link CharacterRecolor}). bubble_3은 고정색이 모두 물빛이 되어
 * 어느 부분에도 들지 않는다.</p>
 *
 * <p>같은 팔레트 색이 고정색 부분 밖에도 쓰이면 색만으로는 가를 수 없어, 그림 한 장 안에서 칠할 자리({@link TopBlob})를 정한다.
 * 꾸꾸 스카프의 노랑은 발과 기절할 때 머리 위 별에도, 꼬꼬 볏의 빨강은 턱 밑 육수에도 쓰인다.</p>
 */
final class FixedColorRegion {
    // Eclipse 증분 컴파일이 이 record에서 멈춰서, 같은 모양의 불변 클래스로 둔다

    /** 꾸꾸 스카프: 30행 아래에서 시작하는 30픽셀 이상 덩어리 중 가장 위. 별(10~21행)·발·다리·반짝임은 빠진다 */
    static final TopBlob KKUKKU_SCARF = new TopBlob(30, 30);
    /** 꼬꼬 볏: 15픽셀 이상 덩어리 중 가장 위. 턱 밑 육수(6~24픽셀)는 볏보다 아래에 있다 */
    static final TopBlob KKOKKO_COMB = new TopBlob(15, 0);

    /** 고정색 부분들. 색이 서로 겹치지 않는다 */
    private final List<FixedColorPart> parts;

    private FixedColorRegion(FixedColorPart... parts) {
        this.parts = List.of(parts);
    }

    /** 고정색 부분들 */
    List<FixedColorPart> parts() {
        return parts;
    }

    /** rgb(0xRRGGBB)가 든 고정색 부분. 어느 부분의 색도 아니면 비어 있다 */
    Optional<FixedColorPart> partOf(int rgb) {
        for (FixedColorPart part : parts) {
            if (part.contains(rgb)) {
                return Optional.of(part);
            }
        }
        return Optional.empty();
    }

    static FixedColorRegion of(Mascot mascot) {
        return switch (mascot) {
            // 남색 후드(모자·몸)와 등딱지. 등딱지 윗부분이 후드와 같은 색이라 등딱지도 같이 칠한다.
            // 파란 볼터치 #9CBCEE, 몸 외곽선 #101838·#0C162C(밝기 0.22 아래), 얼굴 외곽선 #46507A(채도 0.070)는 빠진다.
            case SANGSANGBUGI -> new FixedColorRegion(new FixedColorPart(0x324E94,
                    // 후드 #4E6EB8 #324E94 #243976 #1A2858
                    new OklchRange(0.25, 0.60, 0.085, 0.13, 262, 272),
                    // 후드 꼭대기 하이라이트 #A0BAEA
                    new OklchRange(0.75, 0.82, 0.07, 0.08, 261, 265),
                    // 조금 더 청록빛인 등딱지·소매 끝 #142846 #1E385E #2A4C7A #406698
                    new OklchRange(0.26, 0.52, 0.055, 0.095, 255, 259),
                    // 등딱지 하이라이트 #80A2CA
                    new OklchRange(0.69, 0.72, 0.065, 0.075, 252, 254),
                    // 물풍선 속 후드 #4373B3 #5789CC #3A649E #335889. 물풍선 테두리 #0E4A9C 와 #1C7CD4 는 채도가 0.14 넘는다
                    new OklchRange(0.45, 0.70, 0.09, 0.13, 253, 258),
                    // 물풍선 속 후드 하이라이트 #90BEEF. 물풍선 속 볼터치 #8EC0F2 는 h 249.0
                    new OklchRange(0.78, 0.80, 0.08, 0.09, 249.8, 251.5),
                    // 물풍선 속 후드 아랫자락 #294B6A #2C4D72 #2E587C #35638D #3E71A0. 물풍선 속 몸 외곽선 #33506F 는 채도 0.063
                    new OklchRange(0.40, 0.54, 0.064, 0.095, 245, 253)).withFaded(
                    // 옅어진 물풍선 속 후드 #4884AC #4B8BB6 #4985B0 #5399C9 #4E91BF #4D8BBC #5192C8 #569AD3 #61A6E1.
                    // 사이에 낀 #5E9AC9(h 243.5, 얼굴)와 채도가 0.087 아래인 #4D87AF·#8AC6EF(몸 외곽선·얼굴)는 빠진다.
                    // 볼터치 #7EC3F5 와 후드 하이라이트 #80C3F4 는 색이 거의 같아서 둘 다 물빛 그대로 둔다(밝기 0.79)
                    new OklchRange(0.585, 0.75, 0.087, 0.115, 239.5, 243),
                    new OklchRange(0.60, 0.75, 0.095, 0.115, 243.8, 247)));
            // 빨간 책가방·멜빵·배의 HSU 글자와 분홍 귀·꼬리. 귀·꼬리는 원래 그림처럼 가방보다 옅게 남도록
            // 대표색을 따로 두지 않고 가방 빨강 기준으로 옮긴다. 밝은 귀 바탕 #F07E72 는 고른 색~흰색 사이 약 0.28 지점,
            // 채도는 고른 색의 약 0.7배가 된다 (#B64646·테두리 #802C32 처럼 대표색보다 어두운 색은 0~고른 색 사이 비율)
            case HANSUNGNYANGI -> new FixedColorRegion(new FixedColorPart(0xE43A3E,
                    // #941824 #C0242E #E43A3E #F86C66. 귀·꼬리 #F07E72 #D6605A #B64646 은 채도가 0.155 아래다
                    new OklchRange(0.40, 0.75, 0.155, 0.25, 15, 30),
                    // 옆모습 가방 하이라이트 #FFAAA0. 귀 안쪽 #FCA496 은 밝기 0.80, #FFB6B6 은 채도 0.085
                    new OklchRange(0.81, 0.83, 0.095, 0.11, 26, 28),
                    // 가방·멜빵 테두리 #640E1A. 귀·꼬리 테두리 #802C32 는 밝기 0.42 다
                    new OklchRange(0.30, 0.35, 0.11, 0.13, 17, 23),
                    // 물풍선 속 글자·멜빵 #C06576 #A7556B
                    new OklchRange(0.50, 0.65, 0.10, 0.13, 0, 12),
                    // 물풍선 속 멜빵 테두리 #66465D
                    OklchRange.exactly(0x66465D))
                    // 귀·꼬리 #F07E72 #FCA496 #D6605A #B64646 #FFB6B6, 테두리 #802C32
                    .withColors(0xF07E72, 0xFCA496, 0xD6605A, 0xB64646, 0xFFB6B6, 0x802C32,
                            // 물풍선 속 귀·꼬리 #D1AFB4 #C8949B #B67F8A #D3BBCA #A06D7C, 테두리 #7A5B6E
                            0xD1AFB4, 0xC8949B, 0xB67F8A, 0xD3BBCA, 0xA06D7C, 0x7A5B6E)
                    .withFaded(
                            // 옅어진 물풍선 속 글자·멜빵 #9A92B3 #8C8AAC
                            new OklchRange(0.62, 0.70, 0.04, 0.06, 285, 300))
                    // 옅어진 물풍선 속 귀·꼬리 #A3BAD4 #9EACC6 #94A0BD #A4C1E0 #8897B6, 테두리 #748DAE
                    .withFadedColors(0xA3BAD4, 0x9EACC6, 0x94A0BD, 0xA4C1E0, 0x8897B6, 0x748DAE));
            // 빨간 볏과 파란 나비넥타이·손에 든 사탕. 주황 부리, 턱 밑 육수, 파란 줄무늬 양말은 그대로 둔다.
            case KKOKKO -> new FixedColorRegion(
                    // 볏 #E43A3E #C0242E #F86C66 #941824 #FFAAA0, 테두리 #640E1A. 육수도 같은 색이라 가장 위 덩어리만 칠한다
                    FixedColorPart.ofColors(0xE43A3E, 0xE43A3E, 0xC0242E, 0xF86C66, 0x941824, 0xFFAAA0, 0x640E1A,
                                    // 물풍선 속 볏 #CE8892 #C06576 #A7556B #D3B3BB #884D64, 테두리 #66465D
                                    0xCE8892, 0xC06576, 0xA7556B, 0xD3B3BB, 0x884D64, 0x66465D)
                            // 옅어진 물풍선 속 볏 #A1A5C2 #9A92B3 #8C8AAC #A4BDD8 #7B85A9, 테두리 #6981A5
                            .withFadedColors(0xA1A5C2, 0x9A92B3, 0x8C8AAC, 0xA4BDD8, 0x7B85A9, 0x6981A5)
                            .onlyAt(KKOKKO_COMB),
                    // 나비넥타이·사탕 #C0D8FF #76A6F6 #4078E0 #2C58BC #1E3C94, 테두리 #102468.
                    // 양말 #4E6EB8 #324E94 #243976 #1A2858 은 빠진다
                    FixedColorPart.ofColors(0x4078E0, 0x4078E0, 0xC0D8FF, 0x76A6F6, 0x2C58BC, 0x1E3C94, 0x102468,
                                    // 물풍선 속 #A7D3FE #73B0F7 #4D90E8 #3F7ACF #3566B3 #2C5594.
                                    // 물풍선 속 양말 #4373B3 #3A649E #335889 는 빠진다
                                    0xA7D3FE, 0x73B0F7, 0x4D90E8, 0x3F7ACF, 0x3566B3, 0x2C5594)
                            // 옅어진 물풍선 속 #8CCEFC #70BBF8 #5BAAF0 #549DE2 #4E93D3 #498AC3.
                            // 옅어진 물풍선 속 양말 #569AD3 #5192C8 #4D8BBC 는 빠진다
                            .withFadedColors(0x8CCEFC, 0x70BBF8, 0x5BAAF0, 0x549DE2, 0x4E93D3, 0x498AC3));
            // 빨간 볏과 노란 목 스카프. 갈색 깃털·주황 부리와 입 속 #B02838 #9C5872 는 그대로 둔다.
            case KKUKKU -> new FixedColorRegion(
                    // 볏 #E43A3E #C0242E #F86C66 #941824 #FFAAA0, 테두리 #640E1A
                    FixedColorPart.ofColors(0xE43A3E, 0xE43A3E, 0xC0242E, 0xF86C66, 0x941824, 0xFFAAA0, 0x640E1A,
                                    // 물풍선 속 볏 #CE8892 #C06576 #A7556B, 테두리 #66465D
                                    0xCE8892, 0xC06576, 0xA7556B, 0x66465D)
                            // 옅어진 물풍선 속 볏 #A1A5C2 #9A92B3 #8C8AAC, 테두리 #6981A5
                            .withFadedColors(0xA1A5C2, 0x9A92B3, 0x8C8AAC, 0x6981A5),
                    // 스카프 #FFE678 #FAC832 #E2A21E #C27E14, 테두리 #7C4808. 발·별도 같은 색이라 자리를 가린다
                    FixedColorPart.ofColors(0xFAC832, 0xFAC832, 0xFFE678, 0xE2A21E, 0xC27E14, 0x7C4808,
                                    // 물풍선 속 스카프 #CFC86E #BFAD60, 테두리 #776E51
                                    0xCFC86E, 0xBFAD60, 0x776E51)
                            // 옅어진 물풍선 속 스카프 #A2C8AE #99BAA6, 테두리 #72979E
                            .withFadedColors(0xA2C8AE, 0x99BAA6, 0x72979E)
                            .onlyAt(KKUKKU_SCARF));
            // 초록 몸. 크림색 배와 눈은 그대로 둔다.
            case SANGZZI -> new FixedColorRegion(new FixedColorPart(0x70BE40,
                    // #D6F4A4 #9CDC60 #70BE40 #4E9430 #306C28. 몸 외곽선 #164022 는 빠진다
                    new OklchRange(0.40, 0.95, 0.10, 0.18, 124, 142),
                    // 물풍선 속 몸 #8ED68E #6FC178 #57A46D #428867
                    new OklchRange(0.55, 0.85, 0.085, 0.14, 143, 162),
                    // 물풍선 속 머리 하이라이트 #B6E7BE
                    new OklchRange(0.87, 0.90, 0.07, 0.08, 147, 152)).withFaded(
                    // 옅어진 물풍선 속 몸 #7ED0BF #6EC4B3 #61B4AD #94D9D9 #55A5AA #4B94A8
                    new OklchRange(0.60, 0.85, 0.06, 0.09, 175, 219)));
        };
    }

    /** rgb(0xRRGGBB)가 어느 고정색 부분의 색인지. 옅어진 물풍선 속 고정색도 든다 */
    boolean contains(int rgb) {
        return partOf(rgb).isPresent();
    }

    /** rgb(0xRRGGBB)가 옅어진 물풍선 속 고정색이라 다시 칠한 뒤 원래 색과 섞을 색인지 */
    boolean isFaded(int rgb) {
        return partOf(rgb).map(part -> part.isFaded(rgb)).orElse(false);
    }
}
