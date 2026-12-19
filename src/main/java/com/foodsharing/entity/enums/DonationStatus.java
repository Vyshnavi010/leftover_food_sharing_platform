package com.foodsharing.entity.enums;

import java.util.EnumSet;
import java.util.Set;

public enum DonationStatus {
    POSTED("Posted", "badge-info", 1),
    UNDER_VALIDATION("Under Validation", "badge-warning", 2),
    MATCHED("Matched", "badge-primary", 3),
    ACCEPTED("Accepted", "badge-success", 4),
    VOLUNTEER_ASSIGNED("Volunteer Assigned", "badge-teal", 5),
    PICKED_UP("Picked Up", "badge-teal", 6),
    IN_TRANSIT("In Transit", "badge-purple", 7),
    DELIVERED("Delivered", "badge-success", 8),
    COMPLETED("Completed", "badge-completed", 9),
    REJECTED("Rejected", "badge-danger", 0),
    CANCELLED("Cancelled", "badge-secondary", 0),
    EXPIRED("Expired", "badge-expired", 0);

    private final String displayName;
    private final String cssClass;
    private final int stepOrder;

    DonationStatus(String displayName, String cssClass, int stepOrder) {
        this.displayName = displayName;
        this.cssClass = cssClass;
        this.stepOrder = stepOrder;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getCssClass() {
        return cssClass;
    }

    public int getStepOrder() {
        return stepOrder;
    }

    public boolean isTerminal() {
        return this == COMPLETED || this == REJECTED || this == CANCELLED || this == EXPIRED;
    }

    public boolean isExpirable() {
        return this == POSTED || this == UNDER_VALIDATION || this == MATCHED
                || this == ACCEPTED || this == VOLUNTEER_ASSIGNED;
    }

    public static Set<DonationStatus> expirableStatuses() {
        return EnumSet.of(POSTED, UNDER_VALIDATION, MATCHED, ACCEPTED, VOLUNTEER_ASSIGNED);
    }

    public static Set<DonationStatus> activeStatuses() {
        return EnumSet.of(POSTED, UNDER_VALIDATION, MATCHED, ACCEPTED, VOLUNTEER_ASSIGNED, PICKED_UP, IN_TRANSIT, DELIVERED);
    }
}
