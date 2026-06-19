package com.itm.space.backendresources;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itm.space.backendresources.api.request.UserRequest;
import com.itm.space.backendresources.api.response.UserResponse;
import com.itm.space.backendresources.controller.UserController;
import com.itm.space.backendresources.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

@Test
    @DisplayName("Создаем юзера через контроллер")
    @WithMockUser(roles = "MODERATOR")
    void createUserController() throws Exception {
        UserRequest request = new UserRequest("testuser", "test@test.com", "password123", "Test", "User");
        doNothing().when(userService).createUser(any(UserRequest.class));

        mockMvc.perform(post("/api/users")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(userService).createUser(any(UserRequest.class));
    }

    @Test
    @DisplayName("Получение юзера  через контроллер")
    @WithMockUser(roles = "MODERATOR")
    void getUserByIdController() throws Exception {
        UUID id = UUID.randomUUID();
        UserResponse response = new UserResponse(
                "Test", "User", "test@test.com", List.of("ROLE_MODERATOR"), List.of("Moderators"));
        when(userService.getUserById(id)).thenReturn(response);

        mockMvc.perform(get("/api/users/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Test"))
                .andExpect(jsonPath("$.lastName").value("User"))
                .andExpect(jsonPath("$.email").value("test@test.com"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_MODERATOR"))
                .andExpect(jsonPath("$.groups[0]").value("Moderators"));

        verify(userService).getUserById(id);
    }

    @Test
    @DisplayName("Получение имени юзера")
    @WithMockUser(roles = "MODERATOR")
    void getNameUser() throws Exception {
        mockMvc.perform(get("/api/users/hello"))
                .andExpect(status().isOk())
                .andExpect(content().string("user"));
    }
}
