package com.tradingbot.intelligence.live;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/** Phase 187 — runtime toggle for background historical hydration. */
@Component
public class BackgroundHydrationRuntimeState {

    /** Fresh process is off. A profile or explicit control may turn it on. */
    private final AtomicBoolean enabled = new AtomicBoolean(false);

    public boolean isEnabled() {
        return enabled.get();
    }

    public void setEnabled(boolean value) {
        enabled.set(value);
    }
}
