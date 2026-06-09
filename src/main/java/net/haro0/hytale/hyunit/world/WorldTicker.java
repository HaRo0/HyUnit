package com.hypixel.hytale.server.core.universe.world;

import lombok.RequiredArgsConstructor;
import lombok.Setter;

@RequiredArgsConstructor
public class WorldTicker {

    private final World world;

    private boolean stepManual = false;
    private boolean keepManual = false;
    private int stepsLeft = 0;

    public void tick(float dt){
        if(!stepManual)
        {
            world.tick(dt);
            return;
        }
        if(stepsLeft <= 0) return;
        var startTime = System.nanoTime();
        while (stepsLeft >0 &&System.nanoTime() - startTime < world.getTickStepNanos()) {
            for(var i = 0; stepsLeft > 0 && i < 10; i++){
                world.tick(dt);
                stepsLeft--;
            }
        }

        if(stepsLeft <= 0){
            stepManual = keepManual;
        }
    }

    public void stopBaseTicks(){
        stepManual = true;
        keepManual = true;
    }
    public void stepTicks(int ticks){
        stepManual = true;
        stepsLeft = ticks;
    }
}
