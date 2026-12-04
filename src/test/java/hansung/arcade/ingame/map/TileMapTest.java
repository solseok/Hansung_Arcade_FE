package hansung.arcade.ingame.map;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TileMapTest {

    private static TileMap map(String... rows) {
        return MapLoader.parse("fixture/tilemap", List.of(rows));
    }

    /** 한 줄짜리 층 형식 맵. 스폰 1은 (0, 0)이다 */
    private static TileMap layered(String floor, String block) {
        return MapLoader.parse("fixture/tilemap", List.of("[floor]", floor, "[block]", block,
                "[spawn]", "1" + ".".repeat(floor.length() - 1)));
    }

    @Test
    void 일반_블럭은_한_번_맞으면_부서져_바닥이_된다() {
        TileMap map = map("1B.");

        assertTrue(map.hitBlock(1, 0));

        assertEquals(Tile.FLOOR, map.tileAt(1, 0));
        assertFalse(map.isSolid(1, 0));
    }

    @Test
    void 세_번_맞아야_하는_블럭은_세_번째에_부서진다() {
        TileMap map = map("1c.");

        assertFalse(map.hitBlock(1, 0));
        assertEquals(Tile.HARD_BLOCK_2, map.tileAt(1, 0));
        assertFalse(map.hitBlock(1, 0));
        assertEquals(Tile.HARD_BLOCK_1, map.tileAt(1, 0));
        assertTrue(map.hitBlock(1, 0));
        assertEquals(Tile.FLOOR, map.tileAt(1, 0));
    }

    @Test
    void 부서지지_않는_칸과_덤불과_맵_밖은_맞아도_그대로다() {
        TileMap map = map("1#T");

        assertFalse(map.hitBlock(1, 0));
        assertFalse(map.hitBlock(2, 0));
        assertFalse(map.hitBlock(3, 0));
        assertFalse(map.hitBlock(-1, 0));

        assertEquals(Tile.STATUE, map.tileAt(1, 0));
        assertEquals(Tile.BUSH, map.tileAt(2, 0));
    }

    @Test
    void 줄임_형식에서_블럭이_없는_칸의_바닥은_그_칸_타일이고_블럭과_덤불_밑은_일반_바닥이다() {
        TileMap map = map("1_|=!BT");

        assertEquals(Tile.ROAD, map.groundAt(1, 0));
        assertEquals(Tile.ROAD_LANE, map.groundAt(2, 0));
        assertEquals(Tile.CROSSWALK, map.groundAt(3, 0));
        assertEquals(Tile.SPIKE, map.groundAt(4, 0));
        assertEquals(Tile.FLOOR, map.groundAt(5, 0));
        assertEquals(Tile.FLOOR, map.groundAt(6, 0));
    }

    @Test
    void 상자를_길_위로_밀었다가_다시_빼면_길이_그대로_드러난다() {
        TileMap map = map("1P_.");

        map.moveBlock(1, 0, 2, 0);
        assertEquals(Tile.FLOOR, map.tileAt(1, 0));
        assertEquals(Tile.PUSH_BOX, map.tileAt(2, 0));
        assertEquals(Tile.ROAD, map.groundAt(2, 0));
        assertTrue(map.isSolid(2, 0));

        map.moveBlock(2, 0, 3, 0);
        assertEquals(Tile.ROAD, map.tileAt(2, 0));
        assertEquals(Tile.PUSH_BOX, map.tileAt(3, 0));
    }

    @Test
    void 길_위의_상자가_부서지면_길이_드러난다() {
        TileMap map = map("1P_");
        map.moveBlock(1, 0, 2, 0);

        assertTrue(map.hitBlock(2, 0));

        assertEquals(Tile.ROAD, map.tileAt(2, 0));
    }

    @Test
    void 밀리는_블럭이_아니거나_바닥이_아닌_칸으로는_옮길_수_없다() {
        TileMap map = map("1BP#T.");

        assertThrows(IllegalArgumentException.class, () -> map.moveBlock(1, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> map.moveBlock(2, 0, 3, 0));
        assertThrows(IllegalArgumentException.class, () -> map.moveBlock(2, 0, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> map.moveBlock(2, 0, 2, -1));
        assertEquals(Tile.PUSH_BOX, map.tileAt(2, 0));
    }

    @Test
    void 블럭이_부서지면_바닥_층에_적힌_바닥이_드러난다() {
        TileMap map = layered("._|=", ".PBc");

        assertTrue(map.hitBlock(1, 0));
        assertEquals(Tile.ROAD, map.tileAt(1, 0));
        assertTrue(map.hitBlock(2, 0));
        assertEquals(Tile.ROAD_LANE, map.tileAt(2, 0));
        assertFalse(map.hitBlock(3, 0));
        assertEquals(Tile.HARD_BLOCK_2, map.tileAt(3, 0));
        assertEquals(Tile.CROSSWALK, map.groundAt(3, 0));
    }

    @Test
    void 상자를_밀면_떠난_칸은_그_칸의_바닥이_드러나고_상자_밑은_도착한_칸의_바닥이다() {
        TileMap map = layered("._|=", ".P..");

        map.moveBlock(1, 0, 2, 0);

        assertEquals(Tile.ROAD, map.tileAt(1, 0));
        assertFalse(map.isSolid(1, 0));
        assertEquals(Tile.PUSH_BOX, map.tileAt(2, 0));
        assertEquals(Tile.ROAD_LANE, map.groundAt(2, 0));

        map.moveBlock(2, 0, 3, 0);

        assertEquals(Tile.ROAD_LANE, map.tileAt(2, 0));
        assertEquals(Tile.PUSH_BOX, map.tileAt(3, 0));
        assertEquals(Tile.CROSSWALK, map.groundAt(3, 0));
        assertTrue(map.hitBlock(3, 0));
        assertEquals(Tile.CROSSWALK, map.tileAt(3, 0));
    }

    @Test
    void 상자는_다른_블럭이_놓인_칸이나_맵_밖으로_옮길_수_없다() {
        TileMap map = layered("._._", ".PBT");

        assertThrows(IllegalArgumentException.class, () -> map.moveBlock(1, 0, 2, 0));
        map.moveBlock(1, 0, 0, 0);
        assertThrows(IllegalArgumentException.class, () -> map.moveBlock(0, 0, 0, 1));
        assertEquals(Tile.PUSH_BOX, map.tileAt(0, 0));
        assertEquals(Tile.ROAD, map.tileAt(1, 0));
        assertEquals(Tile.BLOCK, map.tileAt(2, 0));
        assertFalse(map.canTakeBlock(2, 0));
        assertTrue(map.canTakeBlock(3, 0), "덤불 칸에는 옮겨 놓을 수 있다");
    }

    @Test
    void 상자를_덤불로_옮기면_덤불이_상자를_덮고_밀려_나가면_덤불이_다시_드러난다() {
        TileMap map = layered("....", ".PT.");

        map.moveBlock(1, 0, 2, 0);
        assertEquals(Tile.PUSH_BOX, map.tileAt(2, 0));
        assertTrue(map.hasBush(2, 0));
        assertFalse(map.hasBush(1, 0));

        map.moveBlock(2, 0, 3, 0);
        assertEquals(Tile.BUSH, map.tileAt(2, 0));
        assertTrue(map.hasBush(2, 0));
        assertEquals(Tile.PUSH_BOX, map.tileAt(3, 0));
        assertFalse(map.hasBush(3, 0));
    }

    @Test
    void 덤불_속_상자가_부서지면_덤불이_남고_보강된_상자는_맞아도_덤불_속에_있다() {
        TileMap map = layered(".....", ".PTcT");
        map.moveBlock(1, 0, 2, 0);
        map.moveBlock(3, 0, 4, 0);

        assertTrue(map.hitBlock(2, 0), "상자가 다 부서졌다");
        assertEquals(Tile.BUSH, map.tileAt(2, 0));

        assertFalse(map.hitBlock(4, 0));
        assertEquals(Tile.HARD_BLOCK_2, map.tileAt(4, 0));
        assertTrue(map.hasBush(4, 0));
    }

    @Test
    void 서버가_덤불_속_상자_칸을_바닥이나_덤불로_알려_오면_덤불만_남는다() {
        TileMap map = layered("...", ".PT");
        map.moveBlock(1, 0, 2, 0);
        map.setBlock(2, 0, Tile.FLOOR);
        assertEquals(Tile.BUSH, map.tileAt(2, 0));

        map.setBlock(2, 0, Tile.PUSH_BOX);
        map.setBlock(2, 0, Tile.BUSH);
        assertEquals(Tile.BUSH, map.tileAt(2, 0));
        map.setBlock(2, 0, Tile.FLOOR);
        assertEquals(Tile.FLOOR, map.tileAt(2, 0), "덤불이라고 알려 온 뒤에는 덤불 밑 상자가 없다");
    }
}
