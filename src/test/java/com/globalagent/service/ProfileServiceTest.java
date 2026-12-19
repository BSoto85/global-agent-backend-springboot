package com.globalagent.service;

import com.globalagent.exception.ResourceNotFoundException;
import com.globalagent.model.dto.UpdateProfileRequest;
import com.globalagent.model.dto.UserDto;
import com.globalagent.model.entity.User;
import com.globalagent.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProfileService profileService;

    @Test
    void getProfileByUidReturnsDto() {
        User user = User.builder().id(1L).uid("uid-1").email("a@b.com").build();
        when(userRepository.findByUid("uid-1")).thenReturn(Optional.of(user));

        UserDto dto = profileService.getProfileByUid("uid-1");

        assertThat(dto.getId()).isEqualTo(1L);
    }

    @Test
    void getProfileByUidThrowsWhenMissing() {
        when(userRepository.findByUid("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> profileService.getProfileByUid("ghost"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateProfileThrowsWhenUserMissing() {
        UpdateProfileRequest request = UpdateProfileRequest.builder().firstName("New").build();
        when(userRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> profileService.updateProfile(404L, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateProfileAppliesEveryProvidedField() {
        User user = User.builder().id(1L).uid("uid-1").firstName("Old").lastName("Name").build();
        UpdateProfileRequest request = UpdateProfileRequest.builder()
                .firstName("New")
                .lastName("Surname")
                .dob("1990-01-02")
                .photo("new.png")
                .build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        UserDto dto = profileService.updateProfile(1L, request);

        assertThat(user.getFirstName()).isEqualTo("New");
        assertThat(user.getLastName()).isEqualTo("Surname");
        assertThat(user.getDob()).hasToString("1990-01-02");
        assertThat(user.getPhoto()).isEqualTo("new.png");
        assertThat(dto.getFirstName()).isEqualTo("New");
    }

    @Test
    void updateProfileSkipsNullDob() {
        User user = User.builder().id(3L).uid("uid-3").build();
        UpdateProfileRequest request = UpdateProfileRequest.builder().dob(null).build();
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        profileService.updateProfile(3L, request);

        assertThat(user.getDob()).isNull();
    }

    @Test
    void updateProfileIgnoresNullsAndBlankDob() {
        User user = User.builder().id(2L).uid("uid-2").firstName("Keep").photo("keep.png").build();
        UpdateProfileRequest request = UpdateProfileRequest.builder()
                .firstName(null)
                .lastName(null)
                .dob("  ")
                .photo(null)
                .build();
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        profileService.updateProfile(2L, request);

        assertThat(user.getFirstName()).isEqualTo("Keep");
        assertThat(user.getPhoto()).isEqualTo("keep.png");
        assertThat(user.getDob()).isNull();
    }
}