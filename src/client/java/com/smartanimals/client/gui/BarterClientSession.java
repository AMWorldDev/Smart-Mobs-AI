package com.smartanimals.client.gui;

import com.smartanimals.ai.BarterDataSnapshot;

public final class BarterClientSession {

    private static final BarterClientSession INSTANCE =
            new BarterClientSession();

    public static BarterClientSession get() {

        return INSTANCE;
    }

    private BarterDataSnapshot snapshot;

    private BarterClientSession() {
    }

    public void apply(
            BarterDataSnapshot snapshot
    ) {

        this.snapshot =
                snapshot;

    }

    public void reset() {

        this.snapshot =
                null;

    }

    public boolean hasData() {

        return snapshot != null;
    }

    public BarterDataSnapshot getSnapshot() {

        return snapshot;
    }

}
