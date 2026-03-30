package com.cydeo.service.impl;

import com.cydeo.config.KeycloakProperties;
import com.cydeo.service.KeycloakService;
import org.keycloak.adapters.springsecurity.account.SimpleKeycloakAccount;
import org.keycloak.adapters.springsecurity.token.KeycloakAuthenticationToken;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.representations.idm.ClientRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class KeycloakServiceImpl implements KeycloakService {

    private final KeycloakProperties keycloakProperties;

    public KeycloakServiceImpl(KeycloakProperties keycloakProperties) {
        this.keycloakProperties = keycloakProperties;
    }

    @Override
    public String getAccessToken() {
        KeycloakAuthenticationToken auth = getAuthentication();
        if (auth == null || auth.getAccount() == null
                || auth.getAccount().getKeycloakSecurityContext() == null) {
            throw new IllegalStateException("SecurityContext is empty. No authentication token available.");
        }
        return "Bearer " + auth.getAccount().getKeycloakSecurityContext().getTokenString();
    }

    @Override
    public String getUsername() {
        KeycloakAuthenticationToken auth = getAuthentication();
        if (auth == null) {
            throw new IllegalStateException("SecurityContext is empty.");
        }
        SimpleKeycloakAccount account = (SimpleKeycloakAccount) auth.getAccount();
        if (account == null || account.getKeycloakSecurityContext() == null) {
            throw new IllegalStateException("KeycloakAccount is null.");
        }
        return account.getKeycloakSecurityContext().getToken().getPreferredUsername();
    }

    @Override
    public List<String> getUserClientRoles(String username) {
        // For currently logged-in user, read roles from JWT token
        try {
            String loggedInUsername = getUsername();
            if (loggedInUsername != null && loggedInUsername.equalsIgnoreCase(username)) {
                SimpleKeycloakAccount account = (SimpleKeycloakAccount) getAuthentication().getAccount();
                org.keycloak.representations.AccessToken token = account.getKeycloakSecurityContext().getToken();
                return collectRealmAndClientRoles(token);
            }
        } catch (Exception ignored) {
            // Fall through to Admin API
        }

        // Fallback: call Keycloak Admin API
        try (Keycloak keycloak = getKeycloakInstance()) {
            RealmResource realmResource = keycloak.realm(keycloakProperties.getRealm());
            List<UserRepresentation> users = realmResource.users().search(username);
            if (users.isEmpty()) {
                return Collections.emptyList();
            }

            ClientRepresentation appClient = realmResource.clients()
                    .findByClientId(keycloakProperties.getClientId()).get(0);
            String clientId = appClient.getId();

            List<RoleRepresentation> roles = realmResource.users().get(users.get(0).getId())
                    .roles().clientLevel(clientId).listEffective();
            return roles.stream().map(RoleRepresentation::getName).collect(Collectors.toList());
        }
    }

    @Override
    public boolean hasClientRole(String username, String role) {
        if (role == null) return false;
        return getUserClientRoles(username).stream().anyMatch(role::equalsIgnoreCase);
    }

    private List<String> collectRealmAndClientRoles(org.keycloak.representations.AccessToken token) {
        LinkedHashSet<String> merged = new LinkedHashSet<>();
        String appClientId = keycloakProperties.getClientId();
        if (appClientId != null) {
            org.keycloak.representations.AccessToken.Access clientAccess = token.getResourceAccess(appClientId);
            if (clientAccess != null && clientAccess.getRoles() != null) {
                merged.addAll(clientAccess.getRoles());
            }
        }
        org.keycloak.representations.AccessToken.Access realmAccess = token.getRealmAccess();
        if (realmAccess != null && realmAccess.getRoles() != null) {
            merged.addAll(realmAccess.getRoles());
        }
        return merged.isEmpty() ? Collections.emptyList() : new ArrayList<>(merged);
    }

    private KeycloakAuthenticationToken getAuthentication() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof KeycloakAuthenticationToken) {
            return (KeycloakAuthenticationToken) authentication;
        }
        return null;
    }

    private Keycloak getKeycloakInstance() {
        return Keycloak.getInstance(
                keycloakProperties.getAuthServerUrl(),
                keycloakProperties.getMasterRealm(),
                keycloakProperties.getMasterUser(),
                keycloakProperties.getMasterUserPswd(),
                keycloakProperties.getMasterClient());
    }

}
