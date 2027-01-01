package com.patika.onlinecv.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.onlinecv.repository.AdminRepository;
import com.patika.onlinecv.repository.CvUserRepository;

/**
 * Loads either an HR admin or a CV user from the same login form. Optional#or composes the
 * two lookups without nested if-blocks.
 */
@Service
public class AccountUserDetailsService implements UserDetailsService {

    private final AdminRepository adminRepository;
    private final CvUserRepository cvUserRepository;

    public AccountUserDetailsService(AdminRepository adminRepository, CvUserRepository cvUserRepository) {
        this.adminRepository = adminRepository;
        this.cvUserRepository = cvUserRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return adminRepository.findByUsernameIgnoreCase(username)
                .map(AccountUserDetails::fromAdmin)
                .or(() -> cvUserRepository.findByUsernameIgnoreCase(username)
                        .map(AccountUserDetails::fromUser))
                .orElseThrow(() -> new UsernameNotFoundException("Kullanıcı bulunamadı: " + username));
    }
}
