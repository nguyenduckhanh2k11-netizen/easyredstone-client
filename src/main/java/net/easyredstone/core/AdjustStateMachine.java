package net.easyredstone.core;

/**
 * Pure Java 7-state machine for non-blocking Repeater delay / Comparator mode adjustment.
 */
public final class AdjustStateMachine {

    public enum State {
        IDLE,
        WAIT_BLOCK,
        WAIT_SYNC,
        DISABLE_SNEAK,
        SEND_CLICK,
        WAIT_VERIFY,
        DONE
    }

    public enum StepAction {
        NONE,
        REQUEST_DISABLE_SNEAK,
        SEND_RIGHT_CLICK,
        RESTORE_INPUT_AND_FINISH
    }

    private State state = State.IDLE;
    private int waitTicks;
    private int clicksSent;
    private int maxClicks;
    private boolean adjusting;

    public void start(int requiredClicks, int extraClickBuffer) {
        if (requiredClicks <= 0) {
            reset();
            return;
        }
        this.state = State.WAIT_BLOCK;
        this.waitTicks = 0;
        this.clicksSent = 0;
        this.maxClicks = requiredClicks + Math.max(0, extraClickBuffer);
        this.adjusting = false;
    }

    public void reset() {
        this.state = State.IDLE;
        this.waitTicks = 0;
        this.clicksSent = 0;
        this.maxClicks = 0;
        this.adjusting = false;
    }

    public State getState() {
        return state;
    }

    public boolean isActive() {
        return state != State.IDLE;
    }

    public boolean isAdjusting() {
        return adjusting;
    }

    public int getClicksSent() {
        return clicksSent;
    }

    public int getMaxClicks() {
        return maxClicks;
    }

    public StepAction tick(
            boolean blockPresent,
            boolean stateMatchesSchematic,
            int waitBlockTimeoutTicks,
            int waitSyncTicks,
            int waitVerifyTicks
    ) {
        switch (state) {
            case IDLE -> {
                return StepAction.NONE;
            }
            case WAIT_BLOCK -> {
                if (blockPresent) {
                    waitTicks = 0;
                    state = State.WAIT_SYNC;
                    return StepAction.NONE;
                }
                waitTicks++;
                if (waitTicks >= Math.max(1, waitBlockTimeoutTicks)) {
                    state = State.DONE;
                    return finishAndReset();
                }
                return StepAction.NONE;
            }
            case WAIT_SYNC -> {
                if (waitTicks >= Math.max(0, waitSyncTicks)) {
                    if (stateMatchesSchematic) {
                        state = State.DONE;
                        return finishAndReset();
                    }
                    waitTicks = 0;
                    state = State.DISABLE_SNEAK;
                    return StepAction.NONE;
                }
                waitTicks++;
                return StepAction.NONE;
            }
            case DISABLE_SNEAK -> {
                adjusting = true;
                state = State.SEND_CLICK;
                return StepAction.REQUEST_DISABLE_SNEAK;
            }
            case SEND_CLICK -> {
                if (stateMatchesSchematic || clicksSent >= maxClicks) {
                    state = State.DONE;
                    return finishAndReset();
                }
                clicksSent++;
                waitTicks = 0;
                state = State.WAIT_VERIFY;
                return StepAction.SEND_RIGHT_CLICK;
            }
            case WAIT_VERIFY -> {
                waitTicks++;
                if (waitTicks < Math.max(1, waitVerifyTicks)) {
                    return StepAction.NONE;
                }
                if (stateMatchesSchematic || clicksSent >= maxClicks) {
                    state = State.DONE;
                    return finishAndReset();
                }
                state = State.SEND_CLICK;
                return StepAction.NONE;
            }
            case DONE -> {
                return finishAndReset();
            }
        }
        return StepAction.NONE;
    }

    private StepAction finishAndReset() {
        boolean hadAdjusting = adjusting;
        reset();
        return hadAdjusting ? StepAction.RESTORE_INPUT_AND_FINISH : StepAction.NONE;
    }
}
