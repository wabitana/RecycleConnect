package com.recycleconnect.services;

import com.recycleconnect.dto.ProfileUpdateRequest;
import com.recycleconnect.dto.UserDto;
import com.recycleconnect.enums.UserRole;
import com.recycleconnect.exceptions.NotFoundException;
import com.recycleconnect.models.User;
import com.recycleconnect.repositories.CompanyRepository;
import com.recycleconnect.repositories.UserRepository;
import com.recycleconnect.validators.InputValidator;

import java.util.LinkedHashMap;
import java.util.Map;

public class UserService {
    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;

    public UserService(UserRepository userRepository, CompanyRepository companyRepository) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
    }

    public UserDto updateProfile(long userId, ProfileUpdateRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        InputValidator.requireNonBlank(errors, "fullName", req.getFullName(), "Full name", 150);
        InputValidator.requireNonBlank(errors, "city", req.getCity(), "City", 100);
        InputValidator.throwIfHasErrors(errors);

        userRepository.updateProfile(
                userId,
                req.getFullName().trim(),
                InputValidator.clean(req.getPhone()),
                req.getCity().trim(),
                InputValidator.clean(req.getRegion()),
                InputValidator.clean(req.getCountry()),
                InputValidator.clean(req.getAddress()),
                InputValidator.clean(req.getBio())
        );

        User updated = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        UserDto dto = UserDto.fromUser(updated);
        if (updated.getRole() == UserRole.RECYCLING_COMPANY) {
            companyRepository.findByUserId(updated.getId()).ifPresent(dto::withCompany);
        }
        return dto;
    }

    public Map<String, Object> getPublicProfile(long targetUserId) {
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("id", user.getId());
        profile.put("fullName", user.getFullName());
        profile.put("role", user.getRole().name());
        profile.put("city", user.getCity());
        profile.put("region", user.getRegion());
        profile.put("country", user.getCountry());
        profile.put("bio", user.getBio());
        profile.put("createdAt", user.getCreatedAt());
        if (user.getRole() == UserRole.RECYCLING_COMPANY) {
            companyRepository.findByUserId(user.getId()).ifPresent(company -> {
                profile.put("companyName", company.getCompanyName());
                profile.put("companyVerificationStatus", company.getVerificationStatus().name());
            });
        }
        return profile;
    }
}
