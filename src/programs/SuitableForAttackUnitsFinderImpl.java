package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.*;

/**
 * Поиск юнитов, доступных для атаки (не прикрытых союзниками).
 * Сложность: O(N), где N - общее количество юнитов во всех рядах.
 */
public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {

    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        List<Unit> suitableUnits = new ArrayList<>();

        // Проходим по каждому ряду: O(R), где R - количество рядов (≤6)
        for (List<Unit> row : unitsByRow) {
            if (row.isEmpty()) {
                continue;
            }

            // Этап 1: Собираем занятые Y-координаты в текущем ряду - O(U)
            // где U - количество юнитов в ряду
            Set<Integer> occupiedYCoords = new HashSet<>();
            for (Unit unit : row) {
                occupiedYCoords.add(unit.getyCoordinate());
            }

            // Этап 2: Проверяем каждого юнита - O(U)
            int offset = isLeftArmyTarget ? -1 : 1;

            for (Unit unit : row) {
                int checkY = unit.getyCoordinate() + offset;

                // Юнит доступен для атаки, если перед ним нет союзника
                if (!occupiedYCoords.contains(checkY)) {
                    suitableUnits.add(unit);
                }
            }
        }

        // Общая сложность: O(R * U) = O(N)
        // где N - общее количество юнитов
        return suitableUnits;
    }
}