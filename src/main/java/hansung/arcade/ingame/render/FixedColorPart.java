package hansung.arcade.ingame.render;

import hansung.arcade.core.ui.Oklch;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 캐릭터 그림에서 고른 색({@link hansung.arcade.ingame.entity.CharacterColor})으로 칠하는 부분 하나(예: 꾸꾸 볏).
 * 한 캐릭터에 여러 부분이 있으면({@link FixedColorRegion}) 부분마다 대표색이 달라서, 빨간 볏과 노란 스카프가
 * 둘 다 고른 색이 된다. 대표색 하나로 모두 옮기면 대표색과 밝기가 먼 부분은 고른 색의 아주 옅은 색이 되어 잘 안 보인다.
 */
final class FixedColorPart {
    // FixedColorRegion(Eclipse 증분 컴파일이 그 record에서 멈췄다)과 같은 모양의 불변 클래스로 둔다

    /**
     * 이 부분을 대표하는 원래 색. 다시 칠하면 이 색이 고른 색과 똑같아지고, 나머지 색은 이 색과의
     * 밝기·채도 차이를 지킨다. 정면 그림의 이 부분에서 가장 넓게 칠해진 색이다
     */
    private final int anchorRgb;
    /** 이 부분의 색 범위들 */
    private final List<OklchRange> ranges;
    /** 옅어진 물풍선 속(bubble_2) 이 부분의 색 범위들. 다시 칠한 뒤 원래 색과 섞는다 */
    private final List<OklchRange> fadedRanges;
    /** 그림 한 장에서 칠할 자리. 비어 있으면 이 부분의 색인 픽셀을 모두 칠한다 */
    private final TopBlob placement;

    private FixedColorPart(int anchorRgb, List<OklchRange> ranges, List<OklchRange> fadedRanges, TopBlob placement) {
        this.anchorRgb = anchorRgb;
        this.ranges = List.copyOf(ranges);
        this.fadedRanges = List.copyOf(fadedRanges);
        this.placement = placement;
    }

    FixedColorPart(int anchorRgb, OklchRange... ranges) {
        this(anchorRgb, List.of(ranges), List.of(), null);
    }

    /** 대표색과 sRGB 색 목록(0xRRGGBB)으로 만든 부분. 목록의 색만 들고, 대표색도 목록에 있어야 한다 */
    static FixedColorPart ofColors(int anchorRgb, int... colors) {
        FixedColorPart part = new FixedColorPart(anchorRgb, exactly(colors));
        if (!part.contains(anchorRgb)) {
            throw new IllegalArgumentException("대표색 #%06X 이 색 목록에 없습니다.".formatted(anchorRgb));
        }
        return part;
    }

    /** sRGB 색 목록(0xRRGGBB)을 이 부분의 색으로 더한 부분. 이 색들도 같은 대표색 기준으로 옮긴다 */
    FixedColorPart withColors(int... colors) {
        return new FixedColorPart(anchorRgb, concat(ranges, exactly(colors)), fadedRanges, placement);
    }

    /** 옅어진 물풍선 속 색 범위 faded를 더한 부분 */
    FixedColorPart withFaded(OklchRange... faded) {
        return new FixedColorPart(anchorRgb, ranges, concat(fadedRanges, faded), placement);
    }

    /** 옅어진 물풍선 속 sRGB 색 목록을 더한 부분 */
    FixedColorPart withFadedColors(int... faded) {
        return withFaded(exactly(faded));
    }

    /** 그림 한 장에서 placement 자리만 칠하는 부분 */
    FixedColorPart onlyAt(TopBlob placement) {
        return new FixedColorPart(anchorRgb, ranges, fadedRanges, placement);
    }

    int anchorRgb() {
        return anchorRgb;
    }

    Oklch anchor() {
        return Oklch.fromRgb(anchorRgb);
    }

    Optional<TopBlob> placement() {
        return Optional.ofNullable(placement);
    }

    /** rgb(0xRRGGBB)가 이 부분의 색인지. 옅어진 물풍선 속 색도 든다 */
    boolean contains(int rgb) {
        Oklch color = Oklch.fromRgb(rgb);
        return anyContains(ranges, color) || anyContains(fadedRanges, color);
    }

    /** rgb(0xRRGGBB)가 옅어진 물풍선 속 이 부분의 색이라 다시 칠한 뒤 원래 색과 섞을 색인지 */
    boolean isFaded(int rgb) {
        Oklch color = Oklch.fromRgb(rgb);
        return !anyContains(ranges, color) && anyContains(fadedRanges, color);
    }

    private static List<OklchRange> concat(List<OklchRange> first, OklchRange... more) {
        List<OklchRange> all = new ArrayList<>(first);
        all.addAll(List.of(more));
        return all;
    }

    private static OklchRange[] exactly(int... colors) {
        OklchRange[] ranges = new OklchRange[colors.length];
        for (int i = 0; i < colors.length; i++) {
            ranges[i] = OklchRange.exactly(colors[i]);
        }
        return ranges;
    }

    private static boolean anyContains(List<OklchRange> ranges, Oklch color) {
        for (OklchRange range : ranges) {
            if (range.contains(color)) {
                return true;
            }
        }
        return false;
    }
}
