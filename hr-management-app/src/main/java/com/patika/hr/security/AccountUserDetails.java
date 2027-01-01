package com.patika.hr.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.patika.hr.domain.Admin;
import com.patika.hr.domain.Employee;
import com.patika.hr.domain.enums.AccountStatus;
import com.patika.hr.domain.enums.Role;

/**
 * Adapter between the domain account entities and Spring Security's UserDetails.
 */
public class AccountUserDetails implements UserDetails {

    private final Long id;
    private final String username;
    private final String password;
    private final String displayName;
    private final String email;
    private final Role role;
    private final boolean accountNonLocked;
    private final boolean enabled;

    private AccountUserDetails(Long id, String username, String password, String displayName,
                               String email, Role role, boolean accountNonLocked, boolean enabled) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.displayName = displayName;
        this.email = email;
        this.role = role;
        this.accountNonLocked = accountNonLocked;
        this.enabled = enabled;
    }

    public static AccountUserDetails fromAdmin(Admin admin) {
        return new AccountUserDetails(admin.getId(), admin.getUsername(), admin.getPasswordHash(),
                admin.getFullName(), admin.getEmail(), Role.ADMIN, true, admin.isEnabled());
    }

    public static AccountUserDetails fromEmployee(Employee employee) {
        return new AccountUserDetails(employee.getId(), employee.getUsername(), employee.getPasswordHash(),
                employee.getFullName(), employee.getEmail(), Role.EMPLOYEE,
                employee.getAccountStatus() == AccountStatus.ACTIVE, true);
    }

    public Long getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.getAuthority()));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return accountNonLocked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
