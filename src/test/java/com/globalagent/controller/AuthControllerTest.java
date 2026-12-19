package com.globalagent.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.globalagent.model.dto.RegisterRequest;
import com.globalagent.model.dto.UserDto;
import com.globalagent.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController controller;

    private MockMvc mockMvc() {
        return MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void registerReturnsWrappedUser() throws Exception {
        UserDto dto = UserDto.builder().id(1L).uid("uid-1").email("a@b.com").build();
        when(authService.register(any(RegisterRequest.class))).thenReturn(dto);

        RegisterRequest request = RegisterRequest.builder()
                .uid("uid-1")
                .email("a@b.com")
                .firstName("Ada")
                .build();

        mockMvc().perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MAPPER.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.uid").value("uid-1"));
    }

    @Test
    void getUserByUidReturnsUser() throws Exception {
        UserDto dto = UserDto.builder().id(1L).uid("uid-1").email("a@b.com").build();
        when(authService.getUserByUid("uid-1")).thenReturn(dto);

        mockMvc().perform(get("/api/auth/user/uid-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uid").value("uid-1"));
    }
}