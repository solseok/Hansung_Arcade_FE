package hansung.arcade.ingame.render;

import hansung.arcade.core.ui.Oklch;

/**
 * OKLCH 밝기·채도·색상각이 모두 범위 안인 색들. 경계값도 범위 안이다.
 * 색상각은 fromH 에서 시계 방향으로 toH 까지이며, fromH가 toH보다 크면 0도를 넘어 이어진다(예: 340~10).
 */
record OklchRange(double minL, double maxL, double minC, double maxC, double fromH, double toH) {

    /** 계산 오차만 허용하는 폭. 같은 sRGB 색은 늘 같은 OKLCH로 바뀌므로 그 색 하나만 든다 */
    private static final double EXACT = 1e-9;

    /** sRGB 색 rgb(0xRRGGBB) 하나만 드는 범위. 팔레트 그림에서 이웃 색과 가까워 범위로 가르기 어려운 색에 쓴다 */
    static OklchRange exactly(int rgb) {
        Oklch color = Oklch.fromRgb(rgb);
        return new OklchRange(color.l() - EXACT, color.l() + EXACT, Math.max(0, color.c() - EXACT), color.c() + EXACT,
                color.h() - EXACT, color.h() + EXACT);
    }

    boolean contains(Oklch color) {
        return color.l() >= minL && color.l() <= maxL
                && color.c() >= minC && color.c() <= maxC
                && hueInRange(color.h());
    }

    private boolean hueInRange(double h) {
        return fromH <= toH ? h >= fromH && h <= toH : h >= fromH || h <= toH;
    }
}
