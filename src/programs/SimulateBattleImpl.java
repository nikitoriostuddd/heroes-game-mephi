package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.*;

/**
 * Симулятор боя между двумя армиями.
 * Сложность: O(R * N log N), где R - количество раундов, N - количество живых юнитов.
 * В худшем случае R = O(N), что дает O(N^2 log N).
 */
public class SimulateBattleImpl implements SimulateBattle {
    private PrintBattleLog printBattleLog;

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        int round = 1;

        // Основной цикл боя: O(R), где R - количество раундов
        // В худшем случае R ≈ N (по одному юниту умирает за раунд)
        while (true) {
            // Этап 1: Фильтрация живых юнитов - O(N)
            List<Unit> alivePlayerUnits = getAliveUnits(playerArmy);
            List<Unit> aliveComputerUnits = getAliveUnits(computerArmy);

            // Проверка условия окончания боя
            if (alivePlayerUnits.isEmpty() || aliveComputerUnits.isEmpty()) {
                break;
            }

            // Этап 2: Объединение и сортировка по атаке - O(N log N)
            List<Unit> allUnits = new ArrayList<>(alivePlayerUnits.size() + aliveComputerUnits.size());
            allUnits.addAll(alivePlayerUnits);
            allUnits.addAll(aliveComputerUnits);

            // Сортировка по убыванию атаки
            allUnits.sort(Comparator.comparingInt(Unit::getBaseAttack).reversed());

            // Этап 3: Обработка атак - O(N)
            // Внутри цикла attack() может быть O(N) в худшем случае (поиск цели)
            // Но в среднем O(1), если цели выбираются эффективно
            Set<Unit> killedThisRound = new HashSet<>();

            for (Unit attacker : allUnits) {
                // Пропускаем мертвых и убитых в этом раунде
                if (!attacker.isAlive() || killedThisRound.contains(attacker)) {
                    continue;
                }

                // Получаем цель от программы юнита
                Unit target = attacker.getProgram().attack();

                // Проверяем валидность цели
                if (target != null && target.isAlive() && !killedThisRound.contains(target)) {
                    printBattleLog(attacker, target);
                    performAttack(attacker, target);

                    // Проверяем смерть цели
                    if (target.getHealth() <= 0) {
                        target.setHealth(0);
                        target.setAlive(false);
                        killedThisRound.add(target);
                    }
                }
            }

            round++;
        }
    }

    /**
     * Извлекает живых юнитов из армии.
     * Сложность: O(N), где N - размер армии.
     */
    private List<Unit> getAliveUnits(Army army) {
        List<Unit> aliveUnits = new ArrayList<>();
        for (Unit unit : army.getUnits()) {
            if (unit.isAlive()) {
                aliveUnits.add(unit);
            }
        }
        return aliveUnits;
    }

    /**
     * Выполняет атаку с учетом бонусов и штрафов.
     * Сложность: O(1) - константное количество операций.
     */
    private void performAttack(Unit attacker, Unit target) {
        int baseDamage = attacker.getBaseAttack();
        double multiplier = 1.0;

        // Применяем бонусы атакующего
        Map<String, Double> attackBonuses = attacker.getAttackBonuses();
        if (attackBonuses != null && attackBonuses.containsKey(target.getUnitType())) {
            multiplier *= attackBonuses.get(target.getUnitType());
        }

        // Применяем защиту цели
        Map<String, Double> defenceBonuses = target.getDefenceBonuses();
        if (defenceBonuses != null && defenceBonuses.containsKey(attacker.getAttackType())) {
            multiplier /= defenceBonuses.get(attacker.getAttackType());
        }

        int finalDamage = (int) Math.round(baseDamage * multiplier);
        target.setHealth(target.getHealth() - finalDamage);
    }

    private void printBattleLog(Unit attacker, Unit target) {
        if (printBattleLog != null) {
            printBattleLog.printBattleLog(attacker, target);
        }
    }
}