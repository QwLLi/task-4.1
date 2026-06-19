package com.itm.space.backendresources;

import com.itm.space.backendresources.api.request.UserRequest;
import com.itm.space.backendresources.api.response.UserResponse;
import com.itm.space.backendresources.exception.BackendResourcesException;
import com.itm.space.backendresources.mapper.UserMapper;
import com.itm.space.backendresources.service.UserServiceImpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.RoleMappingResource;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.GroupRepresentation;
import org.keycloak.representations.idm.MappingsRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Response;
import java.net.URI;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private Keycloak keycloakClient;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserServiceImpl userService;

    private static final String REALM = "ITM";
    private static final UUID USER_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(userService, "realm", REALM);
    }

    @Test
    @DisplayName("Создание юзера")
    void createUser() {
        UserRequest request = new UserRequest("testuser",
                "test@mail.ru",
                "1",
                "Test",
                "User");
        RealmResource realmResource = mock(RealmResource.class);
        UsersResource usersResource = mock(UsersResource.class);
        Response response = mock(Response.class);

        when(keycloakClient.realm(REALM)).thenReturn(realmResource);
        when(realmResource.users()).thenReturn(usersResource);
        when(usersResource.create(any(UserRepresentation.class))).thenReturn(response);
        when(response.getLocation()).thenReturn(URI.create("/path/to/" + USER_ID));
        when(response.getStatusInfo()).thenReturn(Response.Status.CREATED);

        userService.createUser(request);

        verify(usersResource).create(any(UserRepresentation.class));
    }

    @Test
    @DisplayName("Ошибка при создании юзера")
    void createUserException() {
        UserRequest request = new UserRequest("testuser", "test@test.com", "password123", "Test", "User");
        RealmResource realmResource = mock(RealmResource.class);
        UsersResource usersResource = mock(UsersResource.class);

        when(keycloakClient.realm(REALM)).thenReturn(realmResource);
        when(realmResource.users()).thenReturn(usersResource);
        when(usersResource.create(any(UserRepresentation.class))).thenThrow(new WebApplicationException("error", 500));

        BackendResourcesException exception = assertThrows(BackendResourcesException.class,
                () -> userService.createUser(request));

        assertEquals("error", exception.getMessage());
        assertNotNull(exception.getHttpStatus());
    }

    @Test
    @DisplayName("Получение юзера")
    void getUserById() {
        UserRepresentation userRepresentation = mock(UserRepresentation.class);
        RoleRepresentation roleRepresentation = mock(RoleRepresentation.class);
        GroupRepresentation groupRepresentation = mock(GroupRepresentation.class);
        UserResponse expectedResponse = mock(UserResponse.class);
        MappingsRepresentation mappings = new MappingsRepresentation();
        mappings.setRealmMappings(List.of(roleRepresentation));

        RealmResource realmResource = mock(RealmResource.class);
        UsersResource usersResource = mock(UsersResource.class);
        UserResource userResource = mock(UserResource.class);
        RoleMappingResource roleMappingResource = mock(RoleMappingResource.class);

        when(keycloakClient.realm(REALM)).thenReturn(realmResource);
        when(realmResource.users()).thenReturn(usersResource);
        when(usersResource.get(String.valueOf(USER_ID))).thenReturn(userResource);
        when(userResource.toRepresentation()).thenReturn(userRepresentation);
        when(userResource.roles()).thenReturn(roleMappingResource);
        when(roleMappingResource.getAll()).thenReturn(mappings);
        when(userResource.groups()).thenReturn(List.of(groupRepresentation));
        when(userMapper.userRepresentationToUserResponse(
                userRepresentation, List.of(roleRepresentation), List.of(groupRepresentation)))
                .thenReturn(expectedResponse);

        UserResponse actualResponse = userService.getUserById(USER_ID);

        assertSame(expectedResponse, actualResponse);
        verify(userMapper).userRepresentationToUserResponse(
                userRepresentation, List.of(roleRepresentation), List.of(groupRepresentation));
    }


    @Test
    @DisplayName("Ошибка при получении юзера")
    void getUserByIdException() {
        RealmResource realmResource = mock(RealmResource.class);
        UsersResource usersResource = mock(UsersResource.class);
        UserResource userResource = mock(UserResource.class);

        when(keycloakClient.realm(REALM)).thenReturn(realmResource);
        when(realmResource.users()).thenReturn(usersResource);
        when(usersResource.get(String.valueOf(USER_ID))).thenReturn(userResource);
        when(userResource.toRepresentation()).thenThrow(new RuntimeException("keycloak error"));

        BackendResourcesException exception = assertThrows(BackendResourcesException.class,
                () -> userService.getUserById(USER_ID));

        assertTrue(exception.getMessage().contains("keycloak error"));
        assertNotNull(exception.getHttpStatus());
    }
}
