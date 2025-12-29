package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.*;

/**
 * Поиск кратчайшего пути на поле боя с использованием алгоритма A*.
 * Сложность: O(N + V log V), где:
 * - N - количество юнитов (для построения карты препятствий)
 * - V - количество клеток на поле (W * H)
 * Для фиксированного поля 27x21: O(N + 567 log 567) = O(N)
 */
public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int STRAIGHT_COST = 10;
    private static final int DIAGONAL_COST = 14;

    // 8 направлений движения (включая диагонали)
    private static final int[][] DIRECTIONS = {
            {-1, 0}, {1, 0}, {0, -1}, {0, 1},      // Прямые
            {-1, -1}, {-1, 1}, {1, -1}, {1, 1}     // Диагонали
    };

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        // Проверка валидности цели
        if (targetUnit == null || !targetUnit.isAlive()) {
            return Collections.emptyList();
        }

        // Этап 1: Построение карты препятствий - O(N)
        boolean[][] obstacles = buildObstacleMap(attackUnit, targetUnit, existingUnitList);

        Node start = new Node(attackUnit.getxCoordinate(), attackUnit.getyCoordinate());
        Node goal = new Node(targetUnit.getxCoordinate(), targetUnit.getyCoordinate());

        // Проверка валидности начальной и конечной точек
        if (!isValid(start, obstacles) || !isValid(goal, obstacles)) {
            return Collections.emptyList();
        }

        // Тривиальный случай: юниты на одной клетке
        if (start.equals(goal)) {
            return Collections.singletonList(new Edge(start.x, start.y));
        }

        // Этап 2: Запуск A* - O(V log V)
        return findPathAStar(start, goal, obstacles);
    }

    /**
     * Построение карты препятствий.
     * Сложность: O(N), где N - количество юнитов.
     */
    private boolean[][] buildObstacleMap(Unit attacker, Unit target, List<Unit> units) {
        boolean[][] obstacles = new boolean[WIDTH][HEIGHT];

        for (Unit unit : units) {
            // Пропускаем атакующего и цель
            if (unit == attacker || unit == target) {
                continue;
            }

            // Отмечаем живых юнитов как препятствия
            if (unit.isAlive()) {
                int x = unit.getxCoordinate();
                int y = unit.getyCoordinate();
                if (x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT) {
                    obstacles[x][y] = true;
                }
            }
        }

        return obstacles;
    }

    /**
     * Алгоритм A* для поиска кратчайшего пути.
     * Сложность: O(V log V), где V = W * H - количество клеток.
     *
     * Обоснование:
     * - В худшем случае посещаем все V клеток
     * - Каждая операция с PriorityQueue: O(log V)
     * - Для каждой клетки проверяем 8 соседей (константа)
     * Итого: O(V * 8 * log V) = O(V log V)
     */
    private List<Edge> findPathAStar(Node start, Node goal, boolean[][] obstacles) {
        // PriorityQueue для открытого множества
        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingInt(n -> n.f));

        // Множество посещенных узлов для предотвращения повторной обработки
        Set<String> closedSet = new HashSet<>();

        // Карта для восстановления пути
        Map<String, Node> cameFrom = new HashMap<>();

        // Карты для хранения стоимостей
        Map<String, Integer> gScore = new HashMap<>();

        String startKey = nodeKey(start);
        String goalKey = nodeKey(goal);

        // Инициализация начального узла
        start.g = 0;
        start.h = heuristic(start, goal);
        start.f = start.h;

        openSet.add(start);
        gScore.put(startKey, 0);

        // Основной цикл A*
        while (!openSet.isEmpty()) {
            Node current = openSet.poll();
            String currentKey = nodeKey(current);

            // Достигли цели
            if (current.equals(goal)) {
                return reconstructPath(cameFrom, current);
            }

            // Добавляем в закрытое множество
            closedSet.add(currentKey);

            // Проверяем всех соседей
            for (int[] dir : DIRECTIONS) {
                Node neighbor = new Node(current.x + dir[0], current.y + dir[1]);
                String neighborKey = nodeKey(neighbor);

                // Пропускаем невалидные или посещенные узлы
                if (!isValid(neighbor, obstacles) || closedSet.contains(neighborKey)) {
                    continue;
                }

                // Рассчитываем стоимость движения
                boolean isDiagonal = Math.abs(dir[0]) == 1 && Math.abs(dir[1]) == 1;
                int moveCost = isDiagonal ? DIAGONAL_COST : STRAIGHT_COST;
                int tentativeG = gScore.getOrDefault(currentKey, Integer.MAX_VALUE) + moveCost;

                // Если нашли лучший путь
                if (tentativeG < gScore.getOrDefault(neighborKey, Integer.MAX_VALUE)) {
                    cameFrom.put(neighborKey, current);
                    gScore.put(neighborKey, tentativeG);

                    int h = heuristic(neighbor, goal);
                    int f = tentativeG + h;

                    Node neighborNode = new Node(neighbor.x, neighbor.y);
                    neighborNode.g = tentativeG;
                    neighborNode.h = h;
                    neighborNode.f = f;

                    // Обновляем в очереди (удаляем старую версию и добавляем новую)
                    openSet.removeIf(n -> n.x == neighbor.x && n.y == neighbor.y);
                    openSet.add(neighborNode);
                }
            }
        }

        // Путь не найден
        return Collections.emptyList();
    }

    /**
     * Эвристическая функция (Chebyshev distance для 8-направленного движения).
     * Улучшение: используем Chebyshev distance вместо Manhattan для точной оценки.
     * Сложность: O(1)
     */
    private int heuristic(Node a, Node b) {
        int dx = Math.abs(a.x - b.x);
        int dy = Math.abs(a.y - b.y);

        // Chebyshev distance: max(dx, dy) * STRAIGHT_COST + (min(dx, dy) * (DIAGONAL_COST - STRAIGHT_COST))
        // Упрощенно: max(dx, dy) * 10 + min(dx, dy) * 4
        return Math.max(dx, dy) * STRAIGHT_COST + Math.min(dx, dy) * (DIAGONAL_COST - STRAIGHT_COST);
    }

    /**
     * Проверка валидности узла.
     * Сложность: O(1)
     */
    private boolean isValid(Node node, boolean[][] obstacles) {
        return node.x >= 0 && node.x < WIDTH &&
                node.y >= 0 && node.y < HEIGHT &&
                !obstacles[node.x][node.y];
    }

    /**
     * Восстановление пути от цели к началу.
     * Сложность: O(P), где P - длина пути (обычно P << V).
     */
    private List<Edge> reconstructPath(Map<String, Node> cameFrom, Node current) {
        LinkedList<Edge> path = new LinkedList<>();
        String currentKey = nodeKey(current);

        // Добавляем конечную точку
        path.add(new Edge(current.x, current.y));

        // Восстанавливаем путь в обратном порядке
        while (cameFrom.containsKey(currentKey)) {
            current = cameFrom.get(currentKey);
            currentKey = nodeKey(current);
            path.addFirst(new Edge(current.x, current.y));
        }

        return new ArrayList<>(path);
    }

    /**
     * Создание ключа для узла.
     * Сложность: O(1)
     */
    private String nodeKey(Node node) {
        return node.x + "," + node.y;
    }

    /**
     * Внутренний класс для представления узла в A*.
     */
    private static class Node {
        final int x, y;
        int g; // Стоимость пути от старта
        int h; // Эвристическая оценка до цели
        int f; // f = g + h

        Node(int x, int y) {
            this.x = x;
            this.y = y;
            this.g = 0;
            this.h = 0;
            this.f = 0;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof Node)) return false;
            Node node = (Node) obj;
            return x == node.x && y == node.y;
        }

        @Override
        public int hashCode() {
            return Objects.hash(x, y);
        }
    }
}