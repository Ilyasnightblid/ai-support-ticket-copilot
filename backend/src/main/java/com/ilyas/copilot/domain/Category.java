package com.ilyas.copilot.domain;

public enum Category {
    ACCOUNT_ACCESS(Team.IDENTITY),
    BILLING(Team.FINANCE),
    BUG(Team.APPLICATION),
    NETWORK(Team.INFRASTRUCTURE),
    HARDWARE(Team.WORKPLACE_IT),
    FEATURE_REQUEST(Team.PRODUCT),
    GENERAL(Team.SERVICE_DESK);

    private final Team team;

    Category(Team team) {
        this.team = team;
    }

    /** Routing is a business rule, so it is decided here and never by a model. */
    public Team team() {
        return team;
    }
}
