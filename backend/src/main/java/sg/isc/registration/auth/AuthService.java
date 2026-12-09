package sg.isc.registration.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final AppUserRepository appUserRepository;

    // Bad credentials surface as an AuthenticationException, mapped to 401 by the global handler.
    public MeResponse login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        Authentication authentication =
                authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                        request.username().trim(), request.password()));

        // Prevent session fixation, then persist the authenticated context in the session.
        httpRequest.getSession(true);
        httpRequest.changeSessionId();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        log.info("Counter login username={}", authentication.getName());
        return me(authentication.getName());
    }

    @Transactional(readOnly = true)
    public MeResponse me(String username) {
        String displayName = appUserRepository
                .findByUsername(username)
                .map(AppUser::getDisplayName)
                .orElse(username);
        return new MeResponse(username, displayName);
    }
}
