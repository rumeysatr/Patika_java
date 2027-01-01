package com.patika.jobfinder.domain.enums;

/**
 * Application roles. Each role maps to a Spring Security authority.
 */
public enum Role {

    ADMIN("Şirket", "ROLE_ADMIN"),
    JOB_SEEKER("İş Arayan", "ROLE_JOB_SEEKER");

    private final String label;
    private final String authority;

    Role(String label, String authority) {
        this.label = label;
        this.authority = authority;
    }

    public String getLabel() {
        return label;
    }

    public String getAuthority() {
        return authority;
    }
}
