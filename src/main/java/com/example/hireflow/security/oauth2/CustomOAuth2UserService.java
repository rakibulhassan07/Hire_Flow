package com.example.hireflow.security.oauth2;

import com.example.hireflow.entity.User;
import com.example.hireflow.entity.UserAuthAccount;
import com.example.hireflow.entity.type.AccountStatus;
import com.example.hireflow.entity.type.AuthProvider;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.repository.UserAuthAccountRepository;
import com.example.hireflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService
        implements OAuth2UserService<OidcUserRequest, OidcUser> {

    private final UserRepository userRepository;
    private final UserAuthAccountRepository userAuthAccountRepository;

    private final OidcUserService delegate = new OidcUserService();

    @Override
    @Transactional
    public OidcUser loadUser(
            OidcUserRequest userRequest
    ) throws OAuth2AuthenticationException {

        OidcUser oidcUser = delegate.loadUser(userRequest);

        String email = oidcUser.getEmail();

        String firstName = oidcUser.getGivenName();

        String lastName = oidcUser.getFamilyName();

        String providerUserId = oidcUser.getSubject();

        if (email == null || email.isBlank()) {
            throw new OAuth2AuthenticationException(
                    "Email not provided by OAuth2 provider"
            );
        }

        // Default fallback for nullable fields
        if (firstName == null || firstName.isBlank()) {
            firstName = email.split("@")[0];
        }
        if (lastName == null || lastName.isBlank()) {
            lastName = "";
        }
        if (providerUserId == null || providerUserId.isBlank()) {
            providerUserId = email;
        }

        // Find or create the User
        String finalFirstName = firstName;
        String finalLastName = lastName;
        User user = userRepository.findByEmail(email)
                .orElseGet(() -> {

                    User newUser = User.builder()
                            .email(email)
                            .firstName(finalFirstName)
                            .lastName(finalLastName)
                            .role(RoleType.APPLICANT)
                            .accountStatus(AccountStatus.ACTIVE)
                            .emailVerified(true)
                            .build();

                    return userRepository.save(newUser);
                });

        // Find or create the UserAuthAccount link
        String finalProviderUserId = providerUserId;
        userAuthAccountRepository.findByProviderAndProviderUserId(
                AuthProvider.GOOGLE, finalProviderUserId
        ).orElseGet(() -> {

            UserAuthAccount authAccount = UserAuthAccount.builder()
                    .user(user)
                    .provider(AuthProvider.GOOGLE)
                    .providerUserId(finalProviderUserId)
                    .providerEmail(email)
                    .build();

            return userAuthAccountRepository.save(authAccount);
        });

        return oidcUser;
    }
}