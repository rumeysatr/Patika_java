package com.patika.atm.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.atm.repository.AdminRepository;
import com.patika.atm.repository.CustomerRepository;

/**
 * Loads either an admin or a customer from the same login form. Optional#or composes the
 * two lookups without nested if-blocks.
 */
@Service
public class AccountUserDetailsService implements UserDetailsService {

    private final AdminRepository adminRepository;
    private final CustomerRepository customerRepository;

    public AccountUserDetailsService(AdminRepository adminRepository, CustomerRepository customerRepository) {
        this.adminRepository = adminRepository;
        this.customerRepository = customerRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return adminRepository.findByUsernameIgnoreCase(username)
                .map(AccountUserDetails::fromAdmin)
                .or(() -> customerRepository.findByUsernameIgnoreCase(username)
                        .map(AccountUserDetails::fromCustomer))
                .orElseThrow(() -> new UsernameNotFoundException("Kullanıcı bulunamadı: " + username));
    }
}
