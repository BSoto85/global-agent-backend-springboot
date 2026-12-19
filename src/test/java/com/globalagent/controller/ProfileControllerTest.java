package com.globalagent.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.globalagent.model.dto.UpdateProfileRequest;
import com.globalagent.model.dto.UserDto;
import com.globalagent.service.ProfileService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ProfileControllerTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Mock
    private ProfileService profileService;

    @InjectMocks
    private ProfileController controller;

    private MockMvc mockMvc() {
        return MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void getProfileReturnsUser() throws Exception {
        when(profileService.getProfileByUid("uid-1"))
                .thenReturn(UserDto.builder().id(1L).uid("uid-1").build());

        mockMvc().perform(get("/api/profile/uid-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uid").value("uid-1"));
    }

    @Test
    void updateProfileReturnsUser() throws Exception {
        when(profileService.updateProfile(eq(1L), any(UpdateProfileRequest.class)))
                .thenReturn(UserDto.builder().id(1L).firstName("New").build());

        mockMvc().perform(put("/api/profile/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MAPPER.writeValueAsString(
                                UpdateProfileRequest.builder().firstName("New").build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("New"));
    }
}