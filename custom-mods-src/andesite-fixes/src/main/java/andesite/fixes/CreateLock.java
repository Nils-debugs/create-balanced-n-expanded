package andesite.fixes;

import com.simibubi.create.api.contraption.BlockMovementChecks;

/** Create contraptions may not pick up blocks of a locked building (loaded only when Create is installed). */
final class CreateLock {
    private CreateLock() {}
    static void register() {
        BlockMovementChecks.registerMovementAllowedCheck((state, level, pos) ->
            StructureLock.lockedAt(level, pos) ? BlockMovementChecks.CheckResult.FAIL : BlockMovementChecks.CheckResult.PASS);
    }
}
