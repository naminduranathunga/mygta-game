package com.gta2d.ai;

import com.gta2d.world.CityMap;
import com.gta2d.world.TileType;

import java.util.Arrays;
import java.util.Comparator;
import java.util.PriorityQueue;

/**
 * Lightweight grid A* pathfinder for police vehicles (roads) and foot officers (walkable tiles).
 */
public class Pathfinder {
    private static final int[] DX = {1, -1, 0, 0};
    private static final int[] DY = {0, 0, 1, -1};

    private Pathfinder() {}

    public static double[] findNextStep(CityMap map, double startX, double startY,
                                        double goalX, double goalY, boolean roadOnly) {
        int sx = clampTile((int) (startX / CityMap.TILE_SIZE));
        int sy = clampTile((int) (startY / CityMap.TILE_SIZE));
        int gx = clampTile((int) (goalX / CityMap.TILE_SIZE));
        int gy = clampTile((int) (goalY / CityMap.TILE_SIZE));

        if (sx == gx && sy == gy) {
            return new double[]{goalX, goalY};
        }

        int n = CityMap.MAP_TILES;
        int total = n * n;
        int[] gScore = new int[total];
        int[] parent = new int[total];
        boolean[] closed = new boolean[total];
        Arrays.fill(gScore, Integer.MAX_VALUE);
        Arrays.fill(parent, -1);

        int startIdx = sy * n + sx;
        int goalIdx = gy * n + gx;
        gScore[startIdx] = 0;

        PriorityQueue<int[]> open = new PriorityQueue<>(Comparator.comparingInt(a -> a[1]));
        open.add(new int[]{startIdx, manhattan(sx, sy, gx, gy)});

        int expanded = 0;
        boolean found = false;

        while (!open.isEmpty() && expanded < 1400) {
            int[] cur = open.poll();
            int idx = cur[0];
            if (closed[idx]) continue;
            closed[idx] = true;
            expanded++;

            if (idx == goalIdx) {
                found = true;
                break;
            }

            int cx = idx % n;
            int cy = idx / n;

            for (int d = 0; d < 4; d++) {
                int nx = cx + DX[d];
                int ny = cy + DY[d];
                if (!map.inBounds(nx, ny)) continue;

                int nIdx = ny * n + nx;
                if (closed[nIdx]) continue;

                TileType t = map.getTile(nx, ny);
                boolean passable = (nIdx == goalIdx) || (roadOnly ? (t.isRoad() || t == TileType.PARKING) : t.isWalkable());
                if (!passable) continue;

                int tentative = gScore[idx] + 1;
                if (tentative < gScore[nIdx]) {
                    gScore[nIdx] = tentative;
                    parent[nIdx] = idx;
                    int f = tentative + manhattan(nx, ny, gx, gy);
                    open.add(new int[]{nIdx, f});
                }
            }
        }

        if (!found) {
            return new double[]{goalX, goalY};
        }

        int step = goalIdx;
        while (parent[step] != -1 && parent[step] != startIdx) {
            step = parent[step];
        }
        int stepX = step % n;
        int stepY = step / n;
        return new double[]{
                (stepX + 0.5) * CityMap.TILE_SIZE,
                (stepY + 0.5) * CityMap.TILE_SIZE
        };
    }

    private static int manhattan(int x1, int y1, int x2, int y2) {
        return Math.abs(x1 - x2) + Math.abs(y1 - y2);
    }

    private static int clampTile(int t) {
        return Math.max(0, Math.min(CityMap.MAP_TILES - 1, t));
    }
}
