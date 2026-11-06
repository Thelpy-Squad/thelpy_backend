package thelpy.thelpy_backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.auth.GoogleAuthRequestDto;
import thelpy.thelpy_backend.dto.auth.LoginRequestDto;
import thelpy.thelpy_backend.dto.auth.TherapistProfileDto;
import thelpy.thelpy_backend.dto.auth.UpdateTherapistProfileDto;
import thelpy.thelpy_backend.entity.Therapist;
import thelpy.thelpy_backend.exception.AuthenticationFailedException;
import thelpy.thelpy_backend.exception.DuplicateResourceException;
import thelpy.thelpy_backend.exception.ResourceNotFoundException;
import thelpy.thelpy_backend.mapper.TherapistMapper;
import thelpy.thelpy_backend.repository.TherapistRepository;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class TherapistService {

    private final TherapistRepository therapistRepository;
    private final PasswordEncoder passwordEncoder;
    private final TherapistMapper therapistMapper;

    @Transactional(readOnly = true)
    public TherapistProfileDto authenticate(LoginRequestDto dto) {
        Therapist therapist = therapistRepository.findByEmail(dto.getEmail())
                .orElseThrow(() -> new AuthenticationFailedException("Invalid email or password."));

        if (therapist.getPasswordHash() == null || !passwordEncoder.matches(dto.getPassword(), therapist.getPasswordHash())) {
            throw new AuthenticationFailedException("Invalid email or password.");
        }

        return therapistMapper.toProfileDto(therapist);
    }

    public TherapistProfileDto authenticateGoogle(GoogleAuthRequestDto dto) {
        Optional<Therapist> byGoogleId = therapistRepository.findByGoogleId(dto.getGoogleId());
        if (byGoogleId.isPresent()) {
            return therapistMapper.toProfileDto(byGoogleId.get());
        }

        Optional<Therapist> byEmail = therapistRepository.findByEmail(dto.getEmail());
        if (byEmail.isPresent()) {
            Therapist therapist = byEmail.get();
            therapist.setGoogleId(dto.getGoogleId());
            Therapist saved = therapistRepository.save(therapist);
            return therapistMapper.toProfileDto(saved);
        }

        // Register new therapist via Google OAuth
        Therapist newTherapist = Therapist.builder()
                .googleId(dto.getGoogleId())
                .email(dto.getEmail())
                .name(dto.getName())
                .surname(dto.getSurname())
                .build();

        Therapist saved = therapistRepository.save(newTherapist);
        return therapistMapper.toProfileDto(saved);
    }

    public TherapistProfileDto register(String email, String rawPassword, String name, String surname, String title) {
        if (therapistRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Therapist with email " + email + " already exists.");
        }

        Therapist therapist = Therapist.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .name(name)
                .surname(surname)
                .title(title)
                .build();

        Therapist saved = therapistRepository.save(therapist);
        return therapistMapper.toProfileDto(saved);
    }

    @Transactional(readOnly = true)
    public TherapistProfileDto getProfile(UUID therapistId) {
        Therapist therapist = therapistRepository.findById(therapistId)
                .orElseThrow(() -> new ResourceNotFoundException("Therapist not found with id: " + therapistId));

        return therapistMapper.toProfileDto(therapist);
    }

    public TherapistProfileDto updateProfile(UUID therapistId, UpdateTherapistProfileDto dto) {
        Therapist therapist = therapistRepository.findById(therapistId)
                .orElseThrow(() -> new ResourceNotFoundException("Therapist not found with id: " + therapistId));

        therapist.setName(dto.getName());
        therapist.setSurname(dto.getSurname());
        if (dto.getTitle() != null) {
            therapist.setTitle(dto.getTitle());
        }

        Therapist saved = therapistRepository.save(therapist);
        return therapistMapper.toProfileDto(saved);
    }
}
