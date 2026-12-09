package sg.isc.registration.auth;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import sg.isc.registration.common.IscProperties;

/** Creates the single counter account on first start from {@code isc.admin.*}; an existing account is left as is. */
@Slf4j
@Component
@RequiredArgsConstructor
public class CounterUserSeeder implements ApplicationRunner {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final IscProperties iscProperties;

    @Override
    public void run(ApplicationArguments args) {
        IscProperties.Admin admin = iscProperties.admin();
        if (appUserRepository.findByUsername(admin.username()).isPresent()) {
            return;
        }
        appUserRepository.save(buildCounterUser(admin));
        log.info("Created counter account username={}", admin.username());
    }

    private AppUser buildCounterUser(IscProperties.Admin admin) {
        AppUser user = new AppUser();
        user.setUsername(admin.username());
        user.setPasswordHash(passwordEncoder.encode(admin.password()));
        user.setDisplayName(admin.displayName());
        return user;
    }
}
