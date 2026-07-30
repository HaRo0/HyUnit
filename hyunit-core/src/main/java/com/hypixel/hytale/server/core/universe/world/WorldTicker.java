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
        if(stepsLeft.get() <= 0) return;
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
}
