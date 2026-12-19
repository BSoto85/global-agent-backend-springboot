package com.globalagent.service;

import com.globalagent.exception.ResourceNotFoundException;
import com.globalagent.model.dto.RegisterRequest;
import com.globalagent.model.dto.UserDto;
import com.globalagent.model.entity.Stats;
import com.globalagent.model.entity.User;
import com.globalagent.repository.StatsRepository;
import com.globalagent.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private StatsRepository statsRepository;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerParsesDobAndCreatesStats() {
        RegisterRequest request = RegisterRequest.builder()
                .uid("uid-1")
                .email("a@b.com")
                .firstName("Ada")
                .lastName("Lovelace")
                .dob("1815-12-10")
                .photo("photo.png")
                .build();
        User saved = User.builder().id(1L).uid("uid-1").email("a@b.com").build();
        when(userRepository.save(any(User.class))).thenReturn(saved);

        UserDto dto = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getDob()).hasToString("1815-12-10");
        assertThat(userCaptor.getValue().getUid()).isEqualTo("uid-1");

        ArgumentCaptor<Stats> statsCaptor = ArgumentCaptor.forClass(Stats.class);
        verify(statsRepository).save(statsCaptor.capture());
        assertThat(statsCaptor.getValue().getUser()).isSameAs(saved);
        assertThat(dto.getUid()).isEqualTo("uid-1");
    }

    @Test
    void registerWithoutDobLeavesItNull() {
        RegisterRequest request = RegisterRequest.builder()
                .uid("uid-2")
                .email("c@d.com")
                .build();
        when(userRepository.save(any(User.class))).thenReturn(User.builder().id(2L).build());

        authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getDob()).isNull();
    }

    @Test
    void registerWithBlankDobLeavesItNull() {
        RegisterRequest request = RegisterRequest.builder()
                .uid("uid-3")
                .email("e@f.com")
                .dob("   ")
                .build();
        when(userRepository.save(any(User.class))).thenReturn(User.builder().id(3L).build());

        authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getDob()).isNull();
    }

    @Test
    void registerReturnsExistingUserWhenUidAlreadyRegistered() {
        RegisterRequest request = RegisterRequest.builder()
                .uid("uid-1")
                .email("a@b.com")
                .build();
        User existing = User.builder().id(9L).uid("uid-1").email("a@b.com").build();
        when(userRepository.findByUid("uid-1")).thenReturn(Optional.of(existing));

        UserDto dto = authService.register(request);

        assertThat(dto.getId()).isEqualTo(9L);
        verify(userRepository, never()).save(any(User.class));
        verify(statsRepository, never()).save(any(Stats.class));
    }

    @Test
    void getUserByUidReturnsDto() {
        User user = User.builder().id(4L).uid("uid-4").email("g@h.com").build();
        when(userRepository.findByUid("uid-4")).thenReturn(Optional.of(user));

        UserDto dto = authService.getUserByUid("uid-4");

        assertThat(dto.getId()).isEqualTo(4L);
        assertThat(dto.getEmail()).isEqualTo("g@h.com");
    }

    @Test
    void getUserByUidThrowsWhenMissing() {
        when(userRepository.findByUid("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.getUserByUid("ghost"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ghost");
    }
}