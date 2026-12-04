package hansung.arcade.ingame.render;

import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.IntPredicate;

/**
 * 고정색 부분 하나({@link FixedColorPart})가 그림 한 장 안에서 칠해질 자리.
 * 그 부분의 색이 부분 밖에도 쓰여 색만으로 가를 수 없을 때 쓴다. 꾸꾸 목 스카프는 발·기절할 때 머리 위 별과,
 * 꼬꼬 볏은 턱 밑 육수와 같은 팔레트 색이다.
 *
 * <p>그 부분의 색인 픽셀이 8방향으로 이어진 덩어리들 가운데, {@code fromRow} 행이나 그 아래에서 시작하고
 * {@code minPixels}개 이상인 덩어리 중 가장 위에서 시작하는 하나만 칠한다. 나머지 덩어리는 원래 색 그대로 둔다.
 * 스카프는 발보다 위에 있고 별은 머리 위(30행 위)에 있으며, 볏은 육수보다 위에 있다.
 * 바늘로 빠져나올 때 둘레에 튀는 반짝임은 몇 픽셀짜리라 {@code minPixels}에 걸러진다.</p>
 *
 * @param minPixels 칠할 덩어리의 최소 픽셀 수
 * @param fromRow   칠할 덩어리가 시작할 수 있는 가장 위 행(그림 한 장 안의 y)
 */
record TopBlob(int minPixels, int fromRow) {

    /**
     * image 가운데 (x0, 0)에서 시작하는 width × image 높이 칸에서 칠할 덩어리의 픽셀.
     *
     * @param member 이 부분의 색(0xRRGGBB)인지
     * @return [y][x - x0] 가 true면 칠할 픽셀
     */
    boolean[][] pick(BufferedImage image, int x0, int width, IntPredicate member) {
        int height = image.getHeight();
        boolean[][] candidate = new boolean[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = image.getRGB(x0 + x, y);
                candidate[y][x] = (argb >>> 24) != 0 && member.test(argb & 0xFFFFFF);
            }
        }
        boolean[][] seen = new boolean[height][width];
        List<int[]> best = List.of();
        int bestTop = Integer.MAX_VALUE;
        // 위에서부터 훑으므로 처음 만난 픽셀이 덩어리의 가장 위 행이다
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (!candidate[y][x] || seen[y][x]) {
                    continue;
                }
                List<int[]> blob = flood(candidate, seen, x, y);
                if (y >= fromRow && blob.size() >= minPixels && y < bestTop) {
                    best = blob;
                    bestTop = y;
                }
            }
        }
        boolean[][] picked = new boolean[height][width];
        for (int[] p : best) {
            picked[p[1]][p[0]] = true;
        }
        return picked;
    }

    private static List<int[]> flood(boolean[][] candidate, boolean[][] seen, int startX, int startY) {
        int height = candidate.length;
        int width = candidate[0].length;
        List<int[]> blob = new ArrayList<>();
        Deque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{startX, startY});
        seen[startY][startX] = true;
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            blob.add(p);
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int nx = p[0] + dx;
                    int ny = p[1] + dy;
                    if (nx >= 0 && ny >= 0 && nx < width && ny < height && candidate[ny][nx] && !seen[ny][nx]) {
                        seen[ny][nx] = true;
                        queue.add(new int[]{nx, ny});
                    }
                }
            }
        }
        return blob;
    }
}
