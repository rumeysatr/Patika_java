package com.patika.onlinecv.domain.enums;

/**
 * Application roles. Each role maps to a Spring Security authority.
 */
public enum Role {

    ADMIN("İnsan Kaynakları", "ROLE_ADMIN"),
    USER("Kullanıcı", "ROLE_USER");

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
