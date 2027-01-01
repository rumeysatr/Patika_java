package com.patika.hr.domain.enums;

/**
 * Application roles. Each role maps to a Spring Security authority.
 */
public enum Role {

    ADMIN("İnsan Kaynakları", "ROLE_ADMIN"),
    EMPLOYEE("Çalışan", "ROLE_EMPLOYEE");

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
