package com.patika.hr.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.hr.repository.AdminRepository;
import com.patika.hr.repository.EmployeeRepository;

/**
 * Loads either an HR admin or an employee from the same login form. Optional#or composes
 * the two lookups without nested if-blocks.
 */
@Service
public class AccountUserDetailsService implements UserDetailsService {

    private final AdminRepository adminRepository;
    private final EmployeeRepository employeeRepository;

    public AccountUserDetailsService(AdminRepository adminRepository, EmployeeRepository employeeRepository) {
        this.adminRepository = adminRepository;
        this.employeeRepository = employeeRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return adminRepository.findByUsernameIgnoreCase(username)
                .map(AccountUserDetails::fromAdmin)
                .or(() -> employeeRepository.findByUsernameIgnoreCase(username)
                        .map(AccountUserDetails::fromEmployee))
                .orElseThrow(() -> new UsernameNotFoundException("Kullanıcı bulunamadı: " + username));
    }
}
