package org.example.demo.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.demo.dto.UserDto;
import org.example.demo.entity.User;
import org.example.demo.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;

    public List<UserDto> getUserList() {
        return userRepository.findAll()
                .stream()
                .map(this::toUserDto)
                .toList();
    }

    public void addUser(UserDto userDto) {
        if(userRepository.existsByEmail(userDto.getEmail())) {
            throw new IllegalArgumentException("이미 존재하는 이메일입니다.");
        }

        User user = new User();
        user.setName(userDto.getName());
        user.setEmail(userDto.getEmail());

        user.setPassword(userDto.getPassword());

        userRepository.save(user);
    }

    public UserDto updateUser(Long id, UserDto userDto) {
        User foundUser = userRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("[USER] 존재하지 않는 회원입니다. id={}", id);
                    return new RuntimeException("존재하지 않는 회원입니다.");
                });

        foundUser.setName(userDto.getName());
        foundUser.setEmail(userDto.getEmail());

        return toUserDto(userRepository.save(foundUser));
    }

    public void deleteUser(Long id) {
        User foundUser = userRepository.findById(id)
                .orElseThrow(() -> {
                    log.error("[USER] 존재하지 않는 회원입니다. id={}", id);
                    return new RuntimeException("존재하지 않는 회원입니다.");
                });

        userRepository.delete(foundUser);
    }

    public UserDto toUserDto(User user) {
        UserDto userDto = new UserDto();
        userDto.setId(user.getId());
        userDto.setEmail(user.getEmail());
        userDto.setName(user.getName());

        return userDto;
    }
}
