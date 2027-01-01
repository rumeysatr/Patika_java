package com.patika.jobfinder.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.patika.jobfinder.repository.AdminRepository;
import com.patika.jobfinder.repository.JobSeekerRepository;

/**
 * Loads either a company admin or a job seeker from the same login form. Optional#or composes
 * the two lookups without nested if-blocks.
 */
@Service
public class AccountUserDetailsService implements UserDetailsService {

    private final AdminRepository adminRepository;
    private final JobSeekerRepository jobSeekerRepository;

    public AccountUserDetailsService(AdminRepository adminRepository, JobSeekerRepository jobSeekerRepository) {
        this.adminRepository = adminRepository;
        this.jobSeekerRepository = jobSeekerRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return adminRepository.findByUsernameIgnoreCase(username)
                .map(AccountUserDetails::fromAdmin)
                .or(() -> jobSeekerRepository.findByUsernameIgnoreCase(username)
                        .map(AccountUserDetails::fromJobSeeker))
                .orElseThrow(() -> new UsernameNotFoundException("Kullanıcı bulunamadı: " + username));
    }
}
