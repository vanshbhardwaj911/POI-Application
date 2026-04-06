package com.TrackingProject.demo.mapper;

import com.TrackingProject.demo.dto.UserDTO;
import com.TrackingProject.demo.dto.UserResponseDTO;
import com.TrackingProject.demo.entity.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    private final PasswordEncoder passwordEncoder;

    public UserMapper(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    public User toEntity(UserDTO userDTO){

        if (userDTO == null){
            return null;
        }

        return User.builder()
                .name(userDTO.getName())
                .email(userDTO.getEmail())
                .password(passwordEncoder.encode(userDTO.getPassword()))
                .consent(userDTO.isConsent())
                .build();
    }

    public UserResponseDTO toUserDTO(User user){
        if (user == null){
            return null;
        }

        return UserResponseDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .consent(user.getConsent())
                .createdAt(user.getCreatedAt())
                .build();

    }

}
