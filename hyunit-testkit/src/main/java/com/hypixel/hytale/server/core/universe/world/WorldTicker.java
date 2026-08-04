package com.hypixel.hytale.server.core.universe.world;

import lombok.RequiredArgsConstructor;

import java.util.concurrent.atomic.AtomicInteger;

@RequiredArgsConstructor
public class WorldTicker {

    private final World world;

    // Written by command, test and Netty threads; read by the world thread, which spins in
    // its own loop and would otherwise never observe the change.
    private volatile boolean stepManual = false;
    private volatile boolean keepManual = false;
    private final AtomicInteger stepsLeft = new AtomicInteger();

    public void tick(float dt){
        if(!stepManual)
        {
            world.tick(dt);
            return;
        }
        if(stepsLeft.get() <= 0){
            // Manual with nothing pending. On a frozen world that is the freeze, and returning is
            // correct. On a running one it can only be the race between stepTicks and a drain
            // finishing — stepTicks adds the steps and then sets the flag, so a drain that
            // completes in between clears the flag and the caller sets it again with no steps
            // behind it. Latching there wedged the world permanently: every later tick returned
            // here, nothing advanced, and a join waiting on world-thread progress timed out with
            // no indication why.
            if(!keepManual){
                stepManual = false;
                world.tick(dt);
            }
            return;
        }
        var startTime = System.nanoTime();
        while (stepsLeft.get() > 0 && System.nanoTime() - startTime < world.getTickStepNanos()) {
            for(var i = 0; stepsLeft.get() > 0 && i < 10; i++){
                world.tick(dt);
                stepsLeft.decrementAndGet();
            }
        }

        if(stepsLeft.get() <= 0){
            stepManual = keepManual;
        }
    }

    public void stopBaseTicks(){
        stepManual = true;
        keepManual = true;
    }

    public void resumeBaseTicks(){
        keepManual = false;
        stepManual = false;
        stepsLeft.set(0);
    }

    /** Queues {@code ticks} additional manual ticks, on top of any already pending. */
    public void stepTicks(int ticks){
        stepsLeft.addAndGet(ticks);
        stepManual = true;
    }

    public int pendingSteps(){
        return Math.max(0, stepsLeft.get());
    }

    /**
     * Whether the world is currently advancing under manual control. {@link #stepTicks} sets this
     * on a world the engine is still ticking, so it is not a test for a frozen world — that is
     * {@link #keepManual()}.
     */
    public boolean stepManual(){
        return stepManual;
    }

    /** Whether base ticking is stopped, so the world advances only while manual ticks are queued. */
    public boolean keepManual(){
        return keepManual;
    }
}
