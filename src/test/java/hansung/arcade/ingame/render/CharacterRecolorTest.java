package hansung.arcade.ingame.render;

import hansung.arcade.core.ui.Oklch;
import hansung.arcade.ingame.entity.CharacterColor;
import hansung.arcade.ingame.entity.Mascot;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 실제 캐릭터 그림(resources/sprites/characters)의 모든 포즈를 다시 칠해서, 고정색 부분만 바뀌고
 * 외곽선·피부·눈·물풍선·이펙트는 그대로인지 확인한다.
 */
class CharacterRecolorTest {

    /** 캐릭터마다 있는 그림 파일 이름(id_ 뒤). 다음 연출에서 쓸 물풍선·죽음·바늘 그림까지 모두 */
    private static final List<String> POSES = List.of("front", "back", "left", "right",
            "walk_front", "walk_back", "walk_left", "walk_right",
            "bubble_1", "bubble_2", "bubble_3", "die_1", "die_2", "needle");
    /** 갇힘·죽음·바늘 그림. 물풍선 물빛과 이펙트가 들어 있다 */
    private static final List<String> EFFECT_POSES = List.of("bubble_1", "bubble_2", "bubble_3", "die_1", "die_2", "needle");

    /**
     * 캐릭터마다 바뀌면 안 되는 색(외곽선, 피부, 눈, 볼터치, 부리, 깃털, 양말, 배). 그림에 실제로 있는 색인지도 확인한다.
     * 꾸꾸 발과 꼬꼬 육수는 칠하는 부분(스카프·볏)과 같은 색이라 여기서 보지 않고 {@link #자리가_정해진_부분은_그_자리만_칠한다}에서 본다.
     */
    private static final Map<Mascot, int[]> KEPT = new EnumMap<>(Map.of(
            Mascot.SANGSANGBUGI, new int[]{0x101838, 0x0C162C, 0x46507A, 0xF4F6FD, 0xDCE2F2, 0xBCC4DE, 0x1A1C34,
                    0x9CBCEE, 0x8EC0F2, 0x7EC3F5},
            // 몸 외곽선, 흰 얼굴·몸, 눈
            Mascot.HANSUNGNYANGI, new int[]{0x46507A, 0xF4F6FD, 0xDCE2F2, 0xBCC4DE, 0x1A1C34},
            // 부리, 줄무늬 양말(물풍선 속·옅어진 물풍선 속 포함), 흰 몸, 외곽선, 눈
            Mascot.KKOKKO, new int[]{0xF48C3C, 0xDC6828, 0x76300C, 0x324E94, 0x243976, 0x1A2858, 0x4E6EB8,
                    0x4373B3, 0x3A649E, 0x335889, 0x569AD3, 0x5192C8, 0x4D8BBC,
                    0xA0A6BA, 0x6E748A, 0x323648, 0x46507A, 0xF4F6FD, 0x1A1C34},
            // 갈색 깃털, 몸 외곽선, 부리, 입 속, 눈
            Mascot.KKUKKU, new int[]{0xAC683C, 0x884C2C, 0x66361E, 0xCE8E5C, 0xEEBE90, 0x401E10, 0xF48C3C, 0xDC6828,
                    0x76300C, 0xFFBA70, 0xB02838, 0x9C5872, 0x1A1C34},
            Mascot.SANGZZI, new int[]{0x164022, 0xFFFCE2, 0xF4F0BE, 0xDEDA98, 0x1A1C34, 0x306963}));

    /** 정면 그림 한 장에서 다시 칠해지는 픽셀 수의 아래 한계. 고정색 부분이 통째로 빠지지 않았는지 본다 */
    private static final Map<Mascot, Integer> FRONT_MIN_CHANGED = new EnumMap<>(Map.of(
            Mascot.SANGSANGBUGI, 700, Mascot.HANSUNGNYANGI, 250, Mascot.KKOKKO, 120,
            Mascot.KKUKKU, 120, Mascot.SANGZZI, 1300));

    @Test
    void 부분마다_대표색은_고른_색과_같은_sRGB가_된다() {
        for (Mascot mascot : Mascot.values()) {
            for (FixedColorPart part : FixedColorRegion.of(mascot).parts()) {
                int anchor = part.anchorRgb();
                assertTrue(colorsOf(mascot, List.of("front")).contains(anchor), mascot + " 정면 그림에 대표색이 있다");
                for (CharacterColor color : CharacterColor.values()) {
                    assertEquals(hex(color.rgb()), hex(CharacterRecolor.recolorRgb(mascot, color, anchor)),
                            mascot + " " + color);
                }
            }
        }
    }

    @Test
    void 고정색_부분끼리는_색이_겹치지_않는다() {
        for (Mascot mascot : Mascot.values()) {
            List<FixedColorPart> parts = FixedColorRegion.of(mascot).parts();
            for (int rgb : colorsOf(mascot, POSES)) {
                long owners = parts.stream().filter(part -> part.contains(rgb)).count();
                assertTrue(owners <= 1, mascot + " " + hex(rgb));
            }
        }
    }

    @Test
    void 자리가_정해진_부분은_그_자리만_칠한다() {
        CharacterColor purple = CharacterColor.PURPLE;
        // 꾸꾸: 볏·목 스카프는 칠하고, 스카프와 같은 노랑인 발과 기절할 때 머리 위 별은 그대로 둔다
        BufferedImage kkukku = recolored(Mascot.KKUKKU, "front", 0, purple);
        assertChanged(Mascot.KKUKKU, "front", 0, kkukku, 34, 6, "볏");
        assertChanged(Mascot.KKUKKU, "front", 0, kkukku, 33, 42, "스카프");
        assertKept(Mascot.KKUKKU, "front", 0, kkukku, 30, 61, "발");
        BufferedImage dizzy = recolored(Mascot.KKUKKU, "die_2", 0, purple);
        assertChanged(Mascot.KKUKKU, "die_2", 0, dizzy, 33, 49, "기절한 스카프");
        assertKept(Mascot.KKUKKU, "die_2", 0, dizzy, 22, 16, "별");
        // 꼬꼬: 볏·나비넥타이·사탕은 칠하고, 볏과 같은 빨강인 턱 밑 육수와 파란 양말은 그대로 둔다
        BufferedImage kkokko = recolored(Mascot.KKOKKO, "front", 0, purple);
        assertChanged(Mascot.KKOKKO, "front", 0, kkokko, 34, 6, "볏");
        assertChanged(Mascot.KKOKKO, "front", 0, kkokko, 33, 43, "나비넥타이");
        assertChanged(Mascot.KKOKKO, "front", 0, kkokko, 13, 33, "사탕");
        assertKept(Mascot.KKOKKO, "front", 0, kkokko, 36, 33, "육수");
        assertKept(Mascot.KKOKKO, "front", 0, kkokko, 30, 56, "양말");
        // 한성냥이: 귀·꼬리·배 글자는 칠하고 눈은 그대로 둔다
        BufferedImage nyangi = recolored(Mascot.HANSUNGNYANGI, "front", 0, purple);
        assertChanged(Mascot.HANSUNGNYANGI, "front", 0, nyangi, 22, 8, "귀");
        assertChanged(Mascot.HANSUNGNYANGI, "front", 0, nyangi, 52, 50, "꼬리");
        assertChanged(Mascot.HANSUNGNYANGI, "front", 0, nyangi, 30, 50, "배 글자");
        assertKept(Mascot.HANSUNGNYANGI, "front", 0, nyangi, 28, 24, "눈");
    }

    @Test
    void 한성냥이_귀와_꼬리는_고른_색보다_옅게_칠하고_가방_글자는_고른_색_그대로다() {
        BufferedImage front = frames(Mascot.HANSUNGNYANGI, "front").get(0);
        assertEquals(hex(0xF07E72), hex(front.getRGB(22, 8)), "귀 바탕");
        assertEquals(hex(0xE43A3E), hex(front.getRGB(30, 50)), "배 글자");
        assertEquals(hex(0xD6605A), hex(front.getRGB(52, 50)), "꼬리");
        // 옅어진 물풍선 속 글자(범위)와 귀(색 목록)가 둘 다 남는다. 뒤에 더한 것이 앞의 것을 덮지 않는다
        FixedColorRegion region = FixedColorRegion.of(Mascot.HANSUNGNYANGI);
        assertTrue(region.isFaded(0x9A92B3), "옅어진 물풍선 속 글자");
        assertTrue(region.isFaded(0xA3BAD4), "옅어진 물풍선 속 귀");
        for (CharacterColor color : CharacterColor.values()) {
            BufferedImage painted = CharacterRecolor.recolor(front, Mascot.HANSUNGNYANGI, color);
            Oklch target = color.oklch();
            Oklch ear = Oklch.fromRgb(painted.getRGB(22, 8));
            Oklch tail = Oklch.fromRgb(painted.getRGB(52, 50));
            for (Oklch pale : List.of(ear, tail)) {
                assertTrue(pale.l() > target.l(), color + " 밝기 " + pale);
                assertTrue(pale.c() < 0.85 * target.c(), color + " 채도 " + pale);
            }
            assertEquals(hex(color.rgb()), hex(painted.getRGB(30, 50)), color + " 배 글자");
        }
    }

    @Test
    void 한성냥이_서_있는_그림과_걷는_그림에_눈이_있다() {
        int eye = 0x1A1C34;
        for (String pose : List.of("front", "walk_front")) {
            for (BufferedImage frame : frames(Mascot.HANSUNGNYANGI, pose)) {
                assertTrue(hasColorAround(frame, 28, 29, 22, 25, eye), pose + " 왼눈");
                assertTrue(hasColorAround(frame, 40, 41, 22, 25, eye), pose + " 오른눈");
            }
        }
        for (String pose : List.of("left", "walk_left")) {
            for (BufferedImage frame : frames(Mascot.HANSUNGNYANGI, pose)) {
                assertTrue(hasColorAround(frame, 21, 22, 22, 25, eye), pose + " 눈");
            }
        }
        for (String pose : List.of("right", "walk_right")) {
            for (BufferedImage frame : frames(Mascot.HANSUNGNYANGI, pose)) {
                assertTrue(hasColorAround(frame, 47, 48, 22, 25, eye), pose + " 눈");
            }
        }
        // 바늘로 빠져나온 마지막 장은 서 있는 모습이다
        BufferedImage escaped = frames(Mascot.HANSUNGNYANGI, "needle").get(4);
        assertTrue(hasColorAround(escaped, 28, 29, 22, 25, eye), "needle 왼눈");
        assertTrue(hasColorAround(escaped, 40, 41, 22, 25, eye), "needle 오른눈");
    }

    /** 게임에서 쓰는 그림 파일 (CharacterSprites가 읽는 것). die_1은 쓰지 않는다 */
    private static final List<String> GAME_POSES = List.of("front", "back", "left", "right",
            "walk_front", "walk_back", "walk_left", "walk_right", "bubble_1", "bubble_2", "bubble_3", "needle", "die_2");

    @Test
    void 꾸꾸_발은_어느_장에서도_칠하지_않고_스카프는_장마다_칠한다() {
        for (String pose : GAME_POSES) {
            List<BufferedImage> frames = frames(Mascot.KKUKKU, pose);
            for (int i = 0; i < frames.size(); i++) {
                BufferedImage frame = frames.get(i);
                BufferedImage painted = CharacterRecolor.recolor(frame, Mascot.KKUKKU, CharacterColor.PURPLE);
                int scarf = 0;
                for (int y = 0; y < frame.getHeight(); y++) {
                    for (int x = 0; x < frame.getWidth(); x++) {
                        if (frame.getRGB(x, y) == painted.getRGB(x, y)) {
                            continue;
                        }
                        // 발(55행 아래)과 기절할 때 머리 위 별(22행 위, die_2)은 칠하지 않는다
                        assertTrue(y < 55, "%s[%d] 발 (%d, %d)".formatted(pose, i, x, y));
                        assertTrue(!pose.equals("die_2") || y >= 22, "%s[%d] 별 (%d, %d)".formatted(pose, i, x, y));
                        if (y >= 37) {
                            scarf++;
                        }
                    }
                }
                // bubble_3은 고정색이 모두 물빛이 되어 칠할 것이 없다
                if (!pose.equals("bubble_3")) {
                    assertTrue(scarf > 0, "%s[%d] 스카프".formatted(pose, i));
                }
            }
        }
    }

    @Test
    void 꼬꼬_턱_밑_육수는_어느_장에서도_칠하지_않는다() {
        FixedColorPart comb = FixedColorRegion.of(Mascot.KKOKKO).parts().get(0);
        for (String pose : GAME_POSES) {
            List<BufferedImage> frames = frames(Mascot.KKOKKO, pose);
            for (int i = 0; i < frames.size(); i++) {
                BufferedImage frame = frames.get(i);
                BufferedImage painted = CharacterRecolor.recolor(frame, Mascot.KKOKKO, CharacterColor.GREEN);
                for (int y = 28; y < frame.getHeight(); y++) {
                    for (int x = 0; x < frame.getWidth(); x++) {
                        int argb = frame.getRGB(x, y);
                        if ((argb >>> 24) != 0 && comb.contains(argb & 0xFFFFFF)) {
                            assertEquals(hex(argb), hex(painted.getRGB(x, y)), "%s[%d] 육수 (%d, %d)".formatted(pose, i, x, y));
                        }
                    }
                }
            }
        }
    }

    @Test
    void 외곽선_피부_눈_같은_다른_부분은_바뀌지_않는다() {
        for (Mascot mascot : Mascot.values()) {
            Set<Integer> used = colorsOf(mascot, POSES);
            for (int kept : KEPT.get(mascot)) {
                assertTrue(used.contains(kept), mascot + " 그림에 " + hex(kept) + " 이 있다");
                for (CharacterColor color : CharacterColor.values()) {
                    assertEquals(hex(kept), hex(CharacterRecolor.recolorRgb(mascot, color, kept)), mascot + " " + color);
                }
            }
        }
    }

    @Test
    void 모든_캐릭터가_같이_쓰는_물풍선_물빛과_이펙트_색은_바뀌지_않는다() {
        Set<Integer> shared = null;
        for (Mascot mascot : Mascot.values()) {
            Set<Integer> colors = colorsOf(mascot, EFFECT_POSES);
            if (shared == null) {
                shared = colors;
            } else {
                shared.retainAll(colors);
            }
        }
        // 물풍선 테두리·물빛·반짝임, 죽을 때 터지는 빛·번개·별
        for (int known : new int[]{0x0E4A9C, 0x1C7CD4, 0x38A6EE, 0x6CCCFC, 0xAEE8FF, 0xF6FDFF, 0x2880BE, 0x1CCCD0,
                0xFAC832, 0x7C4808}) {
            assertTrue(shared.contains(known), hex(known));
        }
        for (Mascot mascot : Mascot.values()) {
            FixedColorRegion region = FixedColorRegion.of(mascot);
            for (CharacterColor color : CharacterColor.values()) {
                for (int rgb : shared) {
                    // 꾸꾸 스카프는 별과 같은 노랑이라 색으로는 들지만, 칠할 자리가 정해져 있어 별은 칠하지 않는다
                    if (region.partOf(rgb).flatMap(FixedColorPart::placement).isPresent()) {
                        continue;
                    }
                    assertEquals(hex(rgb), hex(CharacterRecolor.recolorRgb(mascot, color, rgb)), mascot + " " + color);
                }
            }
        }
        // 위에서 건너뛴 별은 그림에서 그대로인지 본다
        for (CharacterColor color : CharacterColor.values()) {
            for (int i = 0; i < 3; i++) {
                BufferedImage dizzy = frames(Mascot.KKUKKU, "die_2").get(i);
                BufferedImage recolored = CharacterRecolor.recolor(dizzy, Mascot.KKUKKU, color);
                for (int y = 0; y < 22; y++) {
                    for (int x = 0; x < dizzy.getWidth(); x++) {
                        assertEquals(dizzy.getRGB(x, y), recolored.getRGB(x, y), "꾸꾸 별 (%d, %d) %s".formatted(x, y, color));
                    }
                }
            }
        }
    }

    @Test
    void 정면_그림과_물풍선에_갇힌_그림_모두_고정색_부분이_바뀐다() {
        for (Mascot mascot : Mascot.values()) {
            BufferedImage front = firstFrame(mascot, "front");
            BufferedImage bubble = firstFrame(mascot, "bubble_1");
            for (CharacterColor color : CharacterColor.values()) {
                String what = mascot + " " + color;
                int frontChanged = changedPixels(front, CharacterRecolor.recolor(front, mascot, color));
                assertTrue(frontChanged >= FRONT_MIN_CHANGED.get(mascot), what + " 정면 " + frontChanged);
                int bubbleChanged = changedPixels(bubble, CharacterRecolor.recolor(bubble, mascot, color));
                assertTrue(bubbleChanged >= 25, what + " 물풍선 " + bubbleChanged);
            }
        }
    }

    /** 물풍선 물빛. 갇힌 그림은 bubble_1 → 2 → 3으로 갈수록 고정색이 이 색에 녹아 흐려진다 */
    private static final Oklch WATER = Oklch.fromRgb(0x38A6EE);

    @Test
    void 물풍선에_갇힌_그림을_다시_칠해도_bubble_2가_bubble_1보다_흐리다() {
        for (Mascot mascot : Mascot.values()) {
            for (CharacterColor color : CharacterColor.values()) {
                // 하늘·파랑은 물빛과 색상각이 가까워(45도 안) 두 단계 모두 물빛과 구별이 잘 안 된다.
                // 물빛 쪽으로 섞으면 채도가 물빛 채도만큼 오를 수 있어 이 비교에서 뺀다
                if (hueDistance(color.oklch().h(), WATER.h()) <= 45) {
                    continue;
                }
                double[] first = fading(mascot, "bubble_1", color);
                double[] second = fading(mascot, "bubble_2", color);
                assertTrue(second[2] > 0, mascot + " bubble_2 에도 칠한 픽셀이 있다");
                String what = "%s %s bubble_1 %.3f/%.3f, bubble_2 %.3f/%.3f".formatted(mascot, color,
                        first[0], first[1], second[0], second[1]);
                assertTrue(second[0] < 0.8 * first[0], "채도 " + what);
                assertTrue(second[1] < 0.8 * first[1], "물빛과의 대비 " + what);
            }
        }
    }

    @Test
    void 옅어진_물풍선_속_고정색은_다시_칠한_색과_원래_색의_가운데다() {
        // 상상부기 옅어진 물풍선 속 후드
        FixedColorRegion region = FixedColorRegion.of(Mascot.SANGSANGBUGI);
        int faded = 0x569AD3;
        assertTrue(region.isFaded(faded));
        Oklch original = Oklch.fromRgb(faded);
        Oklch red = CharacterColor.RED.oklch();
        Oklch full = CharacterRecolor.shift(original, region.parts().get(0).anchor(), red).inGamut();
        Oklch half = Oklch.fromRgb(CharacterRecolor.recolorRgb(Mascot.SANGSANGBUGI, CharacterColor.RED, faded));

        assertEquals((original.l() + full.l()) / 2, half.l(), 0.005);
        // 원래 물빛보다 붉고, 다 칠한 색보다 채도가 낮다
        assertTrue(hueDistance(half.h(), red.h()) < hueDistance(original.h(), red.h()));
        assertTrue(half.c() < full.c());
        // bubble_1의 물풍선 속 후드는 섞지 않고 다 칠한다
        assertFalse(region.isFaded(0x4373B3));
        assertTrue(region.contains(0x4373B3));
    }

    @Test
    void 고정색_부분의_밝기_순서는_다시_칠해도_그대로다() {
        for (Mascot mascot : Mascot.values()) {
            for (FixedColorPart part : FixedColorRegion.of(mascot).parts()) {
                List<Integer> partColors = new ArrayList<>(colorsOf(mascot, List.of("front", "back", "left")).stream()
                        .filter(part::contains).toList());
                partColors.sort(Comparator.comparingDouble(rgb -> Oklch.fromRgb(rgb).l()));
                for (CharacterColor color : CharacterColor.values()) {
                    double previous = -1;
                    for (int rgb : partColors) {
                        double l = Oklch.fromRgb(CharacterRecolor.recolorRgb(mascot, color, rgb)).l();
                        // sRGB 정수로 반올림하면서 밝기가 0.005 안쪽으로 흔들릴 수 있다
                        assertTrue(l >= previous - 0.005, "%s %s %s".formatted(mascot, color, hex(rgb)));
                        previous = l;
                    }
                }
            }
        }
    }

    @Test
    void 대표색보다_어두운_색은_0까지의_비율을_밝은_색은_1까지의_비율을_지킨다() {
        Oklch anchor = new Oklch(0.4, 0.1, 265);
        Oklch target = new Oklch(0.8, 0.15, 100);

        // 대표색 밝기의 절반 → 고른 색 밝기의 절반, 채도도 대표색 대비 비율 그대로
        Oklch shadow = CharacterRecolor.shift(new Oklch(0.2, 0.05, 270), anchor, target);
        assertEquals(0.4, shadow.l(), 1e-12);
        assertEquals(0.075, shadow.c(), 1e-12);
        assertEquals(100, shadow.h(), 1e-12);

        // 대표색~흰색의 가운데 → 고른 색~흰색의 가운데
        Oklch highlight = CharacterRecolor.shift(new Oklch(0.7, 0.05, 260), anchor, target);
        assertEquals(0.9, highlight.l(), 1e-12);

        Oklch same = CharacterRecolor.shift(anchor, anchor, target);
        assertEquals(target, same);
    }

    @Test
    void 색을_고르지_않으면_원본을_그대로_돌려준다() {
        BufferedImage front = firstFrame(Mascot.SANGZZI, "front");
        assertSame(front, CharacterRecolor.recolor(front, Mascot.SANGZZI, null));
        assertEquals(0x70BE40, CharacterRecolor.recolorRgb(Mascot.SANGZZI, null, 0x70BE40));
    }

    @Test
    void 원본은_그대로_두고_크기와_투명한_곳이_같은_새_그림을_만든다() {
        // 죽는 그림 넷째 장: 캐릭터 둘레에 번개 이펙트가 있다
        BufferedImage frame = SpriteSheet.find(CharacterSprites.DIRECTORY + "kkukku_die_1.bmp").orElseThrow()
                .frames(CharacterSprites.FRAME_SIZE).get(3);
        int w = frame.getWidth();
        int h = frame.getHeight();
        int[] before = frame.getRGB(0, 0, w, h, null, 0, w);

        BufferedImage recolored = CharacterRecolor.recolor(frame, Mascot.KKUKKU, CharacterColor.PURPLE);

        assertNotSame(frame, recolored);
        assertEquals(w, recolored.getWidth());
        assertEquals(h, recolored.getHeight());
        assertArrayEquals(before, frame.getRGB(0, 0, w, h, null, 0, w), "원본 픽셀");
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                assertEquals(frame.getRGB(x, y) >>> 24, recolored.getRGB(x, y) >>> 24, "(%d, %d)".formatted(x, y));
            }
        }
    }

    private static List<BufferedImage> frames(Mascot mascot, String pose) {
        return SpriteSheet.find(CharacterSprites.DIRECTORY + mascot.id() + "_" + pose + ".bmp").orElseThrow()
                .frames(CharacterSprites.FRAME_SIZE);
    }

    private static BufferedImage recolored(Mascot mascot, String pose, int frame, CharacterColor color) {
        return CharacterRecolor.recolor(frames(mascot, pose).get(frame), mascot, color);
    }

    private static void assertChanged(Mascot mascot, String pose, int frame, BufferedImage recolored, int x, int y,
                                      String what) {
        int before = frames(mascot, pose).get(frame).getRGB(x, y);
        assertTrue((before >>> 24) != 0, mascot + " " + what + " 자리가 비어 있지 않다");
        assertTrue(before != recolored.getRGB(x, y), "%s %s (%d, %d) %s".formatted(mascot, what, x, y, hex(before)));
    }

    private static void assertKept(Mascot mascot, String pose, int frame, BufferedImage recolored, int x, int y,
                                   String what) {
        int before = frames(mascot, pose).get(frame).getRGB(x, y);
        assertTrue((before >>> 24) != 0, mascot + " " + what + " 자리가 비어 있지 않다");
        assertEquals(hex(before), hex(recolored.getRGB(x, y)), "%s %s (%d, %d)".formatted(mascot, what, x, y));
    }

    /** frame의 x0~x1, y0~y1 칸 안에 rgb 색 픽셀이 있는지. 걸을 때 한 줄씩 오르내리므로 세로는 넉넉히 본다 */
    private static boolean hasColorAround(BufferedImage frame, int x0, int x1, int y0, int y1, int rgb) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                if ((frame.getRGB(x, y) & 0xFFFFFF) == rgb && (frame.getRGB(x, y) >>> 24) != 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static BufferedImage firstFrame(Mascot mascot, String pose) {
        return SpriteSheet.find(CharacterSprites.DIRECTORY + mascot.id() + "_" + pose + ".bmp").orElseThrow()
                .frames(CharacterSprites.FRAME_SIZE).get(0);
    }

    /** 캐릭터 그림들에 쓰인 불투명한 색(0xRRGGBB) */
    private static Set<Integer> colorsOf(Mascot mascot, List<String> poses) {
        Set<Integer> colors = new HashSet<>();
        for (String pose : poses) {
            String path = CharacterSprites.DIRECTORY + mascot.id() + "_" + pose + ".bmp";
            for (BufferedImage frame : SpriteSheet.find(path).orElseThrow().frames(CharacterSprites.FRAME_SIZE)) {
                for (int y = 0; y < frame.getHeight(); y++) {
                    for (int x = 0; x < frame.getWidth(); x++) {
                        int argb = frame.getRGB(x, y);
                        if ((argb >>> 24) != 0) {
                            colors.add(argb & 0xFFFFFF);
                        }
                    }
                }
            }
        }
        return colors;
    }

    /**
     * mascot의 pose 그림을 color로 다시 칠했을 때 칠해진(바뀐) 픽셀의 평균 채도, 물빛과의 평균 OKLab 거리, 픽셀 수
     */
    private static double[] fading(Mascot mascot, String pose, CharacterColor color) {
        double chroma = 0;
        double contrast = 0;
        int count = 0;
        for (BufferedImage frame : frames(mascot, pose)) {
            BufferedImage painted = CharacterRecolor.recolor(frame, mascot, color);
            for (int y = 0; y < frame.getHeight(); y++) {
                for (int x = 0; x < frame.getWidth(); x++) {
                    int argb = frame.getRGB(x, y);
                    if ((argb >>> 24) == 0 || argb == painted.getRGB(x, y)) {
                        continue;
                    }
                    Oklch recolored = Oklch.fromRgb(painted.getRGB(x, y));
                    chroma += recolored.c();
                    contrast += labDistance(recolored, WATER);
                    count++;
                }
            }
        }
        return count == 0 ? new double[]{0, 0, 0} : new double[]{chroma / count, contrast / count, count};
    }

    private static double labDistance(Oklch p, Oklch q) {
        double da = p.c() * Math.cos(Math.toRadians(p.h())) - q.c() * Math.cos(Math.toRadians(q.h()));
        double db = p.c() * Math.sin(Math.toRadians(p.h())) - q.c() * Math.sin(Math.toRadians(q.h()));
        return Math.sqrt((p.l() - q.l()) * (p.l() - q.l()) + da * da + db * db);
    }

    /** 두 색상각 사이의 각도(0~180) */
    private static double hueDistance(double h1, double h2) {
        double d = Math.abs(h1 - h2) % 360;
        return Math.min(d, 360 - d);
    }

    private static int changedPixels(BufferedImage before, BufferedImage after) {
        int changed = 0;
        for (int y = 0; y < before.getHeight(); y++) {
            for (int x = 0; x < before.getWidth(); x++) {
                if (before.getRGB(x, y) != after.getRGB(x, y)) {
                    changed++;
                }
            }
        }
        return changed;
    }

    private static String hex(int rgb) {
        return "#%06X".formatted(rgb & 0xFFFFFF);
    }
}
