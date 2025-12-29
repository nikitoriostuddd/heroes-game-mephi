package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.*;

/**
 * Генератор армии противника с использованием жадного алгоритма.
 * Сложность: O(n log n), где n - количество типов юнитов.
 */
public class GeneratePresetImpl implements GeneratePreset {
    private static final int ARMY_WIDTH = 3;
    private static final int ARMY_HEIGHT = 21;
    private static final int MAX_UNITS_PER_TYPE = 11;
    private final Random random = new Random();

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        // Этап 1: Сортировка по эффективности (attack/cost, затем health/cost)
        // Сложность: O(n log n)
        unitList.sort((u1, u2) -> {
            double attackRatio1 = (double) u1.getBaseAttack() / u1.getCost();
            double attackRatio2 = (double) u2.getBaseAttack() / u2.getCost();
            if (Math.abs(attackRatio1 - attackRatio2) > 1e-9) {
                return Double.compare(attackRatio2, attackRatio1);
            }
            double healthRatio1 = (double) u1.getHealth() / u1.getCost();
            double healthRatio2 = (double) u2.getHealth() / u2.getCost();
            return Double.compare(healthRatio2, healthRatio1);
        });

        Army army = new Army();
        List<Unit> tempList = new ArrayList<>();
        Set<String> occupiedPositions = new HashSet<>();
        int remainingPoints = maxPoints;
        int unitCounter = 0;

        // Этап 2: Жадный выбор юнитов
        // Сложность: O(n * m), где m - среднее количество юнитов каждого типа
        // В худшем случае m ≤ 11, поэтому O(n)
        for (Unit unit : unitList) {
            if (remainingPoints < unit.getCost()) {
                continue; // Не хватает очков даже на одного юнита
            }

            // Рассчитываем максимальное количество юнитов этого типа
            int maxUnits = Math.min(MAX_UNITS_PER_TYPE, remainingPoints / unit.getCost());
            int actualCount = 0;

            // Пытаемся разместить maxUnits юнитов
            // Внутренний цикл ограничен константой (≤11)
            for (int i = 0; i < maxUnits; i++) {
                // Генерация уникальных координат
                // В худшем случае O(1) амортизированно, т.к. поле большое (3x21=63 клетки)
                String position = generateUniquePosition(occupiedPositions);
                if (position == null) {
                    break; // Нет свободных клеток
                }

                String[] coords = position.split(",");
                int x = Integer.parseInt(coords[0]);
                int y = Integer.parseInt(coords[1]);

                Unit newUnit = new Unit(
                        unit.getName() + " " + (unitCounter + 1),
                        unit.getUnitType(),
                        unit.getHealth(),
                        unit.getBaseAttack(),
                        unit.getCost(),
                        unit.getAttackType(),
                        unit.getAttackBonuses(),
                        unit.getDefenceBonuses(),
                        x,
                        y
                );

                tempList.add(newUnit);
                occupiedPositions.add(position);
                remainingPoints -= unit.getCost();
                unitCounter++;
                actualCount++;
            }
        }

        army.setUnits(tempList);
        return army;
    }

    /**
     * Генерирует уникальную позицию на поле.
     * Сложность: O(1) амортизированно при малой плотности заполнения.
     * В худшем случае (почти заполненное поле): O(W*H) = O(1) для фиксированного поля.
     */
    private String generateUniquePosition(Set<String> occupied) {
        int maxAttempts = ARMY_WIDTH * ARMY_HEIGHT * 2; // Защита от бесконечного цикла
        int attempts = 0;

        while (attempts < maxAttempts) {
            int x = random.nextInt(ARMY_WIDTH);
            int y = random.nextInt(ARMY_HEIGHT);
            String position = x + "," + y;

            if (!occupied.contains(position)) {
                return position;
            }
            attempts++;
        }

        return null; // Нет свободных клеток
    }
}