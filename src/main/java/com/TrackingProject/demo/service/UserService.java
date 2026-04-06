package com.TrackingProject.demo.service;

import com.TrackingProject.demo.dto.ConsentDTO;
import com.TrackingProject.demo.dto.LogInDTO;
import com.TrackingProject.demo.dto.UserDTO;
import com.TrackingProject.demo.dto.UserResponseDTO;

public interface UserService {
    UserResponseDTO postAnUser(UserDTO userDTO);
    UserResponseDTO updateConsent(Long userId, ConsentDTO consentDTO);
    UserResponseDTO loginUser(LogInDTO logInDTO);
}
